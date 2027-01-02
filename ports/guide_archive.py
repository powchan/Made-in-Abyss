"""Build the distributable offline guide from the exact reviewed records.

Does not build games, create worlds, read player profiles or publish anything.
Run with --check-links to inspect the local guide before the final report exists.
"""
import argparse
from base64 import b64decode,b64encode
from hashlib import sha256
from html.parser import HTMLParser
import json
from pathlib import Path
import posixpath
import re
import tempfile
from urllib.parse import unquote
import zipfile

from bundle import ROOT, MOD_VERSION

BOOKS = ROOT/'review/探窟纪行'
TITLE = 'Made-in-Abyss-' + MOD_VERSION
JAR_DIR = '安装包/'
PAGES = ('入门手册.html', '七层探窟手记.html', '设定对照.html')
DOCS = ('README.md', 'COMPATIBILITY.md', 'docs/canon-review.md', 'docs/registry-audit.tsv',
        'docs/field/orth.png', 'docs/field/quay-windmill.jpg', 'docs/field/quay-ascent.jpg',
        'docs/field/31-second.jpg', 'docs/field/05-house.jpg','docs/field/08-reunion.jpg',
        'docs/field/pot-miso.jpg', 'ports/README.md', 'ports/versions.json',
        'docs/scale/README.md', 'docs/scale/control.csv', 'docs/scale/tall.csv',
        'docs/scale/control-2-up.png', 'docs/scale/tall-2-up.png',
        'docs/scale/control-view5.png', 'docs/scale/tall-view5.png')
FILES = ('先读我.txt', *PAGES, '入门手册.pdf', '实测记录.json', '安装包校验.json', JAR_DIR+'SHA256SUMS.txt')


def checked(condition, label):
    if not condition:
        raise ValueError(label)


def digest(raw):
    return sha256(raw).hexdigest()


def read(name):
    folder = ROOT if name in DOCS else BOOKS
    file = folder/name
    checked(file.is_file() and not file.is_symlink() and file.resolve().is_relative_to(folder), name)
    raw = file.read_bytes()
    if not name.endswith(('.jar', '.pdf', '.png', '.jpg')):
        raw.decode('utf8')
        for s in (b'F:/mod', b'F:\\mod', b'C:\\Users\\', b'file:///', b'accessToken', b'Bearer ', b'id="qa-report"'):
            checked(s not in raw, 'Local data in '+name)
    return raw


class Links(HTMLParser):
    def __init__(self, text):
        super().__init__()
        self.ids = set()
        self.links = []
        self.feed(text)
        self.close()

    def handle_starttag(self, tag, attrs):
        for key, value in attrs:
            if key == 'id':
                checked(value not in self.ids, 'Duplicate HTML id '+value)
                self.ids.add(value)
            if key in ('href','src') and value and not value.startswith('data:'):
                self.links.append(value)


def photographs(page,expected):
    field=ROOT/'docs/field'
    journal=json.loads((field/'journal/manifest.json').read_bytes())
    walks=json.loads((field/'manifest.json').read_bytes())
    checked(journal['version']==walks['version']==MOD_VERSION,'Photo version')
    checked(journal['sha256']==expected.get(journal['jar']),'Journal archive')
    # Parse the actual embedded images as delivered. A valid manifest alone
    # cannot detect a swapped or missing page in the offline HTML.
    cards=re.findall(r'<section class="animal" id="entry-([a-z0-9_]+)"[^>]*>\s*'
                     r'<button [^>]*class="zoom specimen"[^>]*><img [^>]*src="data:image/png;base64,([^"]+)"',page)
    found={name:digest(b64decode(data,validate=True)) for name,data in cards}
    checked(len(cards)==len(found)==30 and found=={k:v['sha256'] for k,v in journal['pages'].items()},
            'Specimen card changed')
    jpg={digest(b64decode(data,validate=True)) for data in re.findall(r'src="data:image/jpeg;base64,([^"]+)"',page)}
    for stem,record in walks['captures'].items():
        checked(re.fullmatch(r'[a-z0-9-]+',stem) and record['loader'] in ('Fabric','Forge'),'Invalid field photo key')
        jar=f"Made-in-Abyss-{record['game']}-{record['loader']}-{MOD_VERSION}.jar"
        checked(record['archive_sha256']==expected.get(jar),'Stale photo source '+stem)
        checked(record['jpeg']==digest((field/(stem+'.jpg')).read_bytes()),'Changed photo '+stem)
    checked(digest(read('docs/field/orth.png'))==walks['captures']['orth']['source'],'Changed cover photo')
    expected_jpg={entry['jpeg'] for entry in walks['captures'].values()}
    checked(len(walks['captures'])==len(expected_jpg)==166 and expected_jpg<=jpg,'Walk photos missing')
    for key in ('control-2-up','tall-2-up','control-view5','tall-view5'):
        image=b64encode(read('docs/scale/'+key+'.png')).decode('ascii')
        checked(page.count('src="data:image/png;base64,'+image+'"')==1,'Scale photograph missing: '+key)
    print('Checked 30 original game journal images and 166 field photos')


def check_bundle():
    rows = json.loads(read('安装包校验.json'))['checked']
    expected = {row['filename']:row['sha256'] for row in rows}
    checked(len(rows)==len(expected)==32, 'Missing or duplicate archive')
    for name, checksum in expected.items():
        checked(re.fullmatch(r'Made-in-Abyss-[0-9.]+-(Forge|Fabric)-'+re.escape(MOD_VERSION)+r'\.jar',name),
                'Unexpected archive '+name)
        checked(digest(read(JAR_DIR+name))==checksum, 'Mismatched JAR '+name)
    listed = {}
    for line in read(JAR_DIR+'SHA256SUMS.txt').decode('utf-8-sig').splitlines():
        h, k = line.split('  ',1)
        checked(k not in listed, 'Duplicate SHA '+k)
        listed[k] = h
    checked(listed==expected, 'JAR checksum list')
    checked(read('入门手册.pdf')==(ROOT/'output/pdf'/(TITLE+'-Guide.pdf')).read_bytes(), 'PDF bytes')
    files = (*FILES,*DOCS,*(JAR_DIR+k for k in sorted(expected)))
    pages = {k:read(k).decode('utf8') for k in PAGES}
    photographs(pages[PAGES[1]],expected)
    indexed = {k:Links(s) for k,s in pages.items()}
    revision_ids=None
    for name in PAGES[:2]:
        nav=json.loads(pages[name].split('id="directory">')[1].split('</script>')[0])
        checked(nav['url']==JAR_DIR and nav['version']==MOD_VERSION,name+' download root')
        versions=re.findall(r'data-release="([^"]+)"',pages[name])
        checked(versions and versions[0]==MOD_VERSION and len(versions)==len(set(versions)),
                name+' changelog missing, duplicated or obsolete')
        checked(all('changelog/'+v in indexed[name].ids for v in versions),name+' missing chapter anchors')
        if revision_ids is None:revision_ids=versions
        checked(versions==revision_ids,name+' inconsistent change history')
        links = {v['file']:v['sha'] for group in nav['catalog'].values() for v in group.values()}
        checked(links==expected and indexed[name].links.count('入门手册.pdf')==3,name+' downloads')
        # Hash routes are resolved by the reader. Validate the category as well as the ID.
        for group, key in re.findall(r'<section class="(animal|find)" id="entry-([a-z0-9_]+)"', pages[name]):
            indexed[name].ids.add(('life/' if group=='animal' else 'finds/')+key)
        registry=nav.get('register',{})
        if name==PAGES[1]:
            checked(len(registry)==708,'Incomplete item and block index')
        for key, record in registry.items():
            checked(record[0] in ('items','blocks') and re.fullmatch(r'[a-z0-9_]+',key),'Bad index entry')
            indexed[name].ids.add(record[0]+'/'+key)
        for key, record in registry.items():
            for target in record[6]+nav['loot'].get(key,[]):
                checked(target in indexed[name].ids, 'Unknown article '+target+' for '+key)
    links = {k:v.links for k,v in indexed.items()}
    for name in DOCS:
        if name.endswith('.md'):
            links[name]=re.findall(r'\]\(([^)]+)\)',read(name).decode('utf8'))
    subjects=set()
    count=0
    for name,targets in links.items():
        for url in targets:
            if url.startswith('https://'):
                continue
            path,_,fragment=unquote(url).partition('#')
            target=posixpath.normpath(posixpath.join(posixpath.dirname(name),path)) if path else name
            checked(target in files, name+' -> '+url[:128])
            count+=1
            if fragment and target in indexed and fragment not in indexed[target].ids:
                m=re.fullmatch(r'(life|finds)/([a-z0-9_]+)',fragment)
                checked(m and target==PAGES[-1] and name==PAGES[1] and
                        'entry-'+m[2] in indexed[name].ids, 'Missing chapter '+fragment)
                subjects.add(fragment)
    checked(len(subjects)==44, 'Broken subject links')
    print('Checked',count,'relative links,',len(subjects),'subjects and',len(expected),'archives')
    return files,expected


def put(archive, name, content):
    info=zipfile.ZipInfo(name,date_time=(2026,1,1,0,0,0))
    info.create_system=3
    info.external_attr=0o100644<<16
    mode=zipfile.ZIP_STORED if name.endswith(('.pdf','.jar','.png','.jpg')) else zipfile.ZIP_DEFLATED
    archive.writestr(info,content,compress_type=mode,compresslevel=6)


def pack(directory, files, expected):
    report=json.loads(read('实测记录.json'))
    checked(report['version']==MOD_VERSION and report.get('timings') and
            len(report.get('additional_play',{}))>=78,'Run the full report with --field-cases first')
    checked(len(report.get('dedicated_pairs',{}))==4, 'Missing multiplayer restart reports')
    plan=report.get('village_plan',{})
    plan_file=(ROOT/'tools/guide/market.json').read_bytes().replace(b'\r\n',b'\n')
    checked(len(plan.get('paths',{}))==18 and plan.get('guide_data_sha256_lf')==digest(plan_file)
            and plan.get('profiles')==report['terrain_sample']['profiles'],
            'The two-page village sketch does not match this release')
    respawns=report.get('village_respawns',{})
    checked(set(respawns)=={'fabric','forge'},'Missing village respawn checks')
    for proof in respawns.values():
        checked(proof['result']=='pass' and proof['survival_deaths']==2 and proof['max_health']==[16,20]
                and proof['deposited_pearls']==16 and expected.get(proof['filename'])==proof['sha256'],
                'Missing evidence for life after respawn')
    household=report.get('village_pairs',{})
    checked(set(household)=={'fabric','forge'},'Missing two-player village reports')
    for info in household.values():
        checked(expected.get(info['filename'])==info['sha256'] and len(info['rounds'])==3,
                'Wrong build for village pair')
        checked([(row['life'],row['former'],row['orders'],row['gifts']) for row in info['saves']]==
                [(1,0,1,0),(2,1,0,0),(2,1,0,1)],'Missing handoff or gift')
        checked([(row['paid'],row['collected']) for row in info['saves']]==
                [(5,0),(5,0),(0,5)],'Missing payment to an offline resident or mistaken payee')
    plates=json.loads((ROOT/'docs/field/journal/manifest.json').read_bytes())
    checked(report['additional_play']['walk']['game_journal']==plates['pages'],'Unmatched game journal')
    if 'height_experiment' in report:
        lab=report['height_experiment']
        checked(lab['distance']==10 and lab['sha256'] in expected.values(),'Unknown scale experiment build')
        for key,profile in lab['profiles'].items():
            checked(key in ('control','tall'),'Unknown terrain profile')
            shot=key+'-2-up.png'
            checked(digest(read('docs/scale/'+shot))==profile['photos'][shot],'Wrong scale photograph')
            near=lab['reference_distance']['profiles'][key]['photos'][shot]
            checked(digest(read('docs/scale/'+key+'-view5.png'))==near,'Wrong 5-chunk photograph')
            checked(digest(read('docs/scale/'+key+'.csv').replace(b'\r\n',b'\n'))==profile['trace'],'Wrong scale trace')
    if 'field_photos' in report:
        walks=json.loads((ROOT/'docs/field/manifest.json').read_bytes())
        checked(report['field_photos']==walks['captures'],'Unmatched walk photos')
    for kind in ('server','round_trip_clients'):
        group=report[kind]
        checked(len(group)==len(expected) and {r['filename']:r['sha256'] for r in group}==expected, kind)
        checked(all(r['result']=='pass' and not r['diagnostics'] and
                    r['closed_save']['pending_returns']==0 for r in group),kind+' results')
    checked(len(set(files))==len(files),'Duplicate output')
    directory.mkdir(parents=True,exist_ok=True)
    target=directory/(TITLE+'-Guide.zip')
    checked(not target.is_symlink(),'Unexpected output')
    with tempfile.TemporaryDirectory(dir=directory,prefix='guide-build-') as temp:
        stage=Path(temp)/target.name
        checks=''
        with zipfile.ZipFile(stage,'w') as z:
            for name in files:
                data=read(name)
                if name.endswith('.jar'):
                    checked(expected[name[len(JAR_DIR):]]==digest(data),name)
                checks+=digest(data)+'  '+name+'\n'
                put(z,name,data)
            put(z,'SHA256SUMS.txt',checks.encode('utf8'))
        with zipfile.ZipFile(stage) as z:
            checked(z.testzip() is None and z.namelist()==[*files,'SHA256SUMS.txt'],'Zip round trip')
            for line in z.read('SHA256SUMS.txt').decode('utf8').splitlines():
                checksum,name=line.split('  ',1)
                checked(digest(z.read(name))==checksum==digest(read(name)),name+' changed')
        stage.replace(target)
    print(target.name,len(files)+1,'files,',target.stat().st_size,'bytes')
    print(digest(target.read_bytes()))


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check-links',action='store_true',help='Check all offline links and JARs without packaging')
    parser.add_argument('--output',type=Path,default=ROOT/'build/guides',help='Output directory for verified guide')
    args=parser.parse_args()
    verified=check_bundle()
    if not args.check_links:
        pack(args.output,*verified)

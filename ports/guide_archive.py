"""Build the distributable offline guide from the exact reviewed records.

Does not build games, create worlds, read player profiles or publish anything.
Run with --check-links to inspect the local guide before the final report exists.
"""
import argparse
from base64 import b64decode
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
        'docs/field/orth.png', 'ports/README.md', 'ports/versions.json')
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
    if not name.endswith(('.jar', '.pdf', '.png')):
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
    checked(len(cards)==len(found)==28 and found=={k:v['sha256'] for k,v in journal['pages'].items()},
            'Specimen card changed')
    jpg={digest(b64decode(data,validate=True)) for data in re.findall(r'src="data:image/jpeg;base64,([^"]+)"',page)}
    expected_jpg={entry['jpeg'] for entry in walks['captures'].values()}
    checked(len(walks['captures'])==75 and expected_jpg<=jpg,'Walk photos missing')
    print('Checked 28 original game journal images and 75 field photos')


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
    for name in PAGES[:2]:
        nav=json.loads(pages[name].split('id="directory">')[1].split('</script>')[0])
        checked(nav['url']==JAR_DIR and nav['version']==MOD_VERSION,name+' download root')
        links = {v['file']:v['sha'] for group in nav['catalog'].values() for v in group.values()}
        checked(links==expected and indexed[name].links.count('入门手册.pdf')==2,name+' downloads')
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
    checked(len(subjects)==42, 'Broken subject links')
    print('Checked',count,'relative links,',len(subjects),'subjects and',len(expected),'archives')
    return files,expected


def put(archive, name, content):
    info=zipfile.ZipInfo(name,date_time=(2026,1,1,0,0,0))
    info.create_system=3
    info.external_attr=0o100644<<16
    mode=zipfile.ZIP_STORED if name.endswith(('.pdf','.jar','.png')) else zipfile.ZIP_DEFLATED
    archive.writestr(info,content,compress_type=mode,compresslevel=6)


def pack(directory, files, expected):
    report=json.loads(read('实测记录.json'))
    checked(report['version']==MOD_VERSION and report.get('timings') and
            len(report.get('additional_play',{}))>=40,'Run the full report with --field-cases first')
    plates=json.loads((ROOT/'docs/field/journal/manifest.json').read_bytes())
    checked(report['additional_play']['walk']['game_journal']==plates['pages'],'Unmatched game journal')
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

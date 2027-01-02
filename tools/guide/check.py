"""Exercise the offline books and the Pages build in a disposable browser profile.

Run after tools/landmark_guide.py --packages --web. The test harness is only
ever appended to temporary copies and never to a distributed file.
"""
import argparse
import hashlib
import html
import json
import os
import re
import shutil
import subprocess
import tempfile
from pathlib import Path

if __package__:
    from .changes import history_for
else:
    from changes import history_for

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
BOOKS = ROOT / 'review/探窟纪行'
SITE = BOOKS / '网页'
CASES = (
    ('index.html', (1440, 900, 768, 390, 320)),
    ('primer.html', (375,)),
    ('canon.html', (1200, 380)),
    ('七层探窟手记.html', (1240,)),
    ('入门手册.html', (390,)),
    ('设定对照.html', (320,)),
)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def check_history(markup, version, complete_name, complete_ids):
    """Check every release against its source, including links out of the primer."""
    expected = history_for(version)
    notes = markup.split('data-page="changelog"',1)[1].split('</article>',1)[0]
    assert re.findall(r'data-release="([^"]+)"', notes) == [row.version for row in expected]
    assert re.findall(r'<time datetime="([^"]+)"', notes.split('data-release="',1)[1]) == [row.day for row in expected]
    ids = set(re.findall(r' id="([^"]+)"', markup))
    for row in expected:
        entry = notes.split(f'data-release="{row.version}"',1)[1].split('</div>',1)[0]
        text = html.unescape(re.sub('<[^>]*>', '', entry))
        sections = [part for section in row.details for part in (section.title, *section.lines)]
        for line in (row.title, row.opening, *sections, row.upgrade):
            plain = re.sub(r'\[\[([^|]+)\|([^]]+)]]',r'\2',line)
            assert plain in text,(row.version, plain)
            for target in re.findall(r'\[\[([^|]+)\|',line):
                assert target in complete_ids, (row.version, target)
                prefix = '' if target.split('/')[0] in ids else complete_name
                assert f'href="{prefix}#{target}"' in entry, (row.version, target)
    return re.sub('<[^>]*>','',notes)


def anchors(markup, directory):
    ids = re.findall(r' id="([^"]+)"', markup)
    assert len(set(ids)) == len(ids), "Duplicate ID"
    ids = set(ids)
    for target in re.findall(r'class="(?:find|animal)" id="entry-([a-z_]+)"', markup):
        group = 'life' if f'class="animal" id="entry-{target}"' in markup else 'finds'
        ids.add(group + '/' + target)
    ids.update(f'{data[0]}/{key}' for key,data in directory.get('register', {}).items())
    return ids


def check_links(markup, directory, full, full_ids):
    local = anchors(markup, directory)
    for file, target in re.findall(r'href="([^"#]*)#([^"]+)"', markup):
        if not file:
            assert target in local, ('local',target)
        elif file == full:
            assert target in full_ids, (file, target)
        else:
            assert file in ('canon.html','设定对照.html'), (file, target)
    records = directory.get('register', {})
    if directory['short']:
        assert not records
        return
    assert sum(v[0] == 'items' for v in records.values()) == 227
    assert sum(v[0] == 'blocks' for v in records.values()) == 481
    for key,(group,name,en,area,layers,limit,paths,note,img) in records.items():
        assert name and en and group in ('items','blocks'), key
        for target in paths + directory['loot'].get(key, []):
            assert target in local, (key, target)
    for key,(_,_,_,_,product) in directory['recipes'].items():
        assert product in records or (key,product)==('spine_arrows','spectral_arrow'), key
    assert 'blocks/echo_ore' in directory['loot']['echo_flake']
    assert 'sea/whistle' in records['white_whistle'][6]


def check_data():
    files = json.loads((BOOKS/'网页清单.json').read_bytes())
    assert len(files) == len(set(files))
    assert {k for k in files if not k.startswith('assets/')} == {'index.html','canon.html','primer.html'}
    for name in files:
        if name.startswith('assets/'):
            match = re.fullmatch(r'assets/[a-z0-9-]+\.([a-f0-9]{12})\.(?:jpg|png)',name)
            assert match and sha((SITE/name).read_bytes()).startswith(match[1]),name
    entries = {}
    release_text = None
    version, = re.findall(r'^mod_version=(\S+)$', (ROOT/'gradle.properties').read_text('utf8'), re.M)
    complete_ids = None
    for web, offline in [('index.html','七层探窟手记.html'),('primer.html','入门手册.html')]:
        def directory(text):
            return json.loads(text.split('id="directory">')[1].split('</script>')[0])
        page = directory((SITE/web).read_text('utf8'))
        local = directory((BOOKS/offline).read_text('utf8'))
        if complete_ids is None:
            complete_ids = anchors((SITE/web).read_text('utf8'), page)
        check_links((SITE/web).read_text('utf8'), page, 'index.html', complete_ids)
        check_links((BOOKS/offline).read_text('utf8'), local, '七层探窟手记.html', complete_ids)
        pdf = page['url']+'Made-in-Abyss-'+page['version']+'-Guide.pdf'
        assert (SITE/web).read_text('utf8').count('href="'+pdf+'"') == 3
        offline_pdf='入门手册.pdf' if (BOOKS/'入门手册.pdf').is_file() else pdf
        assert (BOOKS/offline).read_text('utf8').count('href="'+offline_pdf+'"') == 3
        for html,button in [((SITE/web).read_text('utf8'),'https://github.com/powchan/Made-in-Abyss/releases/latest'),((BOOKS/offline).read_text('utf8'),'#install')]:
            assert page['version'] == version
            full_book = '七层探窟手记.html' if button == '#install' else 'index.html'
            copy = check_history(html, version, full_book, complete_ids)
            if release_text is None:
                release_text = copy
            assert copy == release_text
            for tag in re.findall(r'/releases/(?:download|tag)/v([^/"?#]+)',html):
                assert tag == page['version'],tag
            assert 'class="action get" href="'+button+'"' in html
            assert '预发布版' not in html and '/wiki/beta/' not in html and '2.1 正式版' not in html
            assert 'href="#install"' in html and 'href="https://github.com/powchan/Made-in-Abyss/releases/latest"' in html
        assert page.pop('url') == 'https://github.com/powchan/Made-in-Abyss/releases/download/v'+page['version']+'/'
        assert local.pop('url') == '安装包/'
        assert page == local
        assert len(local['catalog']) == 17
        for game, options in local['catalog'].items():
            for loader, entry in options.items():
                file = 'Made-in-Abyss-'+game+'-'+loader+'-'+local['version']+'.jar'
                assert entry['file'] == file
                assert entry['sha'] == sha((BOOKS/'安装包'/file).read_bytes()),file
                if file in entries:
                    assert entries[file] == entry
                entries[file] = entry
    assert len(entries) == 32
    portraits=json.loads((ROOT/'docs/field/journal/manifest.json').read_bytes())
    assert len(portraits['pages'])==30
    assert len([x for x in files if x.endswith('.png')])==34
    import base64
    for layer in ("control-2-up","tall-2-up","control-view5","tall-view5"):
        path=ROOT/"docs/scale"/(layer+".png")
        name="assets/"+path.stem+"."+sha(path.read_bytes())[:12]+".png"
        assert name in files and (SITE/name).read_bytes()==path.read_bytes()
        assert name in (SITE/"index.html").read_text("utf8")
        assert base64.b64encode(path.read_bytes()) in (BOOKS/'七层探窟手记.html').read_bytes()
    for record in portraits['pages'].values():
        name='assets/journal-'+str(record['page'])+'.'+record['sha256'][:12]+'.png'
        assert name in files and sha((SITE/name).read_bytes())==record['sha256']
    assert portraits['sha256']==entries[portraits['jar']]['sha']
    data = (BOOKS/'设定对照.html').read_text('utf8')
    assert data.replace('七层探窟手记.html','index.html') == (SITE/'canon.html').read_text('utf8')
    index=json.loads(data.split('id="data" type="application/json">')[1].split('</script>')[0])
    assert len(set(index['relics']))==14 and 'recollection' in index['terms'] and 'recollection' not in index['relics']
    active={('life' if row[0]=='生物' else 'finds')+'/'+row[1].split(':')[1]
            for row in index['rows'] if row[5]=='否' and
            (row[0]=='生物' or row[0]=='物品' and row[1].split(':')[1] in index['relics'])}
    assert len(active)==44
    for path, target in [(SITE/'index.html','canon.html'),(BOOKS/'七层探窟手记.html','设定对照.html')]:
        deep_links=re.findall(r'href="'+re.escape(target)+r'#(.*?)"',path.read_text('utf8'))
        assert len(deep_links)==len(active) and set(deep_links)==active


def check(browser, temp, source, width):
    # Chromium rate-limits history changes per frame. Exercise all the section
    # jumps in a second copy so rapid-fire tests do not hit that browser limit.
    check_copy(browser, temp, source, width, False)
    if source in ('index.html','七层探窟手记.html'):
        with tempfile.TemporaryDirectory(dir=temp, ignore_cleanup_errors=True) as extra:
            check_copy(browser, Path(extra), source, width, True)


def check_copy(browser, temp, source, width, sections):
    web = source.isascii()
    markup = ((SITE if web else BOOKS)/source).read_text('utf8')
    script = 'check-canon.js' if source in ('canon.html','设定对照.html') else 'check-book.js'
    if script=='check-book.js' and source in ('index.html','七层探窟手记.html'):
        # Only the disposable profile sees these previous and current reading marks.
        storage = """<script id="progress-fixture">
const entryPrefix='abyss-book/2.2.0-beta.5/';
for(const entry of ['life-city_turbinid','life-city_mist','finds-sun_sphere','kit-1']) {
  localStorage.setItem(entryPrefix+entry,'1');
}
const atlasVersion=JSON.parse(document.querySelector('#directory').textContent).version;
localStorage.setItem('abyss-book/'+atlasVersion+'/life-city_mist','0');
</script>"""
        head, tail = markup.split('id="directory">',1)
        markup = head+'id="directory">'+tail.replace('</script>', '</script>'+storage, 1)
    markup = markup.replace('loading="lazy"','loading="eager"')
    # Load the same local image directory even when testing the Pages copy.
    assets = (SITE/'assets').as_uri()+'/'
    markup = markup.replace('src="assets/', 'src="'+assets)
    if sections:
        markup = markup.replace('</body>', '<div hidden id="sections-fixture"></div></body>')
    markup = markup.replace('</body>', '<script>'+(HERE/script).read_text('utf8')+'</script></body>')
    path = temp/'test.html'
    path.write_text(markup,'utf8')
    if width < 520:
        # Some desktop Chromium builds clamp the native window width.
        path = temp/'frame.html'
        path.write_text('<!doctype html><meta charset="utf-8"><pre id="qa-report"></pre>'
                        '<script>onmessage=e=>{document.querySelector("pre").textContent=e.data}</script>'
                        f'<iframe src="test.html" width="{width}" height="844"></iframe>','utf8')
    command = [str(browser),'--headless=new','--no-first-run','--no-default-browser-check',
        '--disable-background-networking','--disable-gpu','--disable-sync','--disable-extensions',
        '--hide-scrollbars','--force-device-scale-factor=1','--user-data-dir='+str(temp/'profile'),
        '--window-size='+str(max(540,width))+',920','--virtual-time-budget=6400',
        '--run-all-compositor-stages-before-draw','--dump-dom',path.as_uri()]
    proc = subprocess.run(command, cwd=temp, capture_output=True, timeout=110, check=True,
                          creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0))
    match = re.search(r'<pre id="qa-report">([^<>]+)</pre>',proc.stdout.decode('utf8','replace'))
    if not match:
        raise RuntimeError('Browser did not finish the checks for '+source)
    data = json.loads(html.unescape(match[1]))
    print(source,data,flush=True)
    assert data['checks']>200 and not data['errors'],(source,width,data)
    assert width>=520 or data['width']==width
    if sections:
        assert data['detours']==117


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--browser',type=Path,help='Local Edge or Chromium executable')
    args=parser.parse_args()
    if not __debug__:parser.error('Run with assertions enabled')
    check_data()
    default = Path(os.environ.get('ProgramFiles(x86)',''))/'Microsoft/Edge/Application/msedge.exe'
    browser = args.browser or (default if default.is_file() else shutil.which('chromium'))
    if not browser or not Path(browser).is_file():parser.error('Specify a Chromium executable with --browser')
    base=ROOT/'.cache'
    base.mkdir(exist_ok=True)
    for page, widths in CASES:
        for size in widths:
            with tempfile.TemporaryDirectory(prefix='guide-qa-',dir=base,ignore_cleanup_errors=True) as directory:
                check(Path(browser).resolve(),Path(directory),page,size)

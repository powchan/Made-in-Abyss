"""Build a local upload set. Never edits remote resources or an existing release.

Run from the project root after both-side verification, the additional test
suites, Wiki export and PDF inspection. Use Python 3.11+ with assertions on.
"""
from __future__ import annotations
import argparse,base64,hashlib,json,re,shutil,zipfile
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import unquote

from bundle import ROOT,OUT,MOD_VERSION,encode,writejar
from catalog import INDEX, catalog
from evidence import require,collect_matrix,collect_scenarios,performance,photo_paths
from fetch import CACHE,configs,digest
from report_page import page

PREFIX='Made-in-Abyss-'+MOD_VERSION
RELEASE=ROOT/'release'/PREFIX
PDF=ROOT/f'output/pdf/{PREFIX}-Guide.pdf'
WIKI=ROOT/'wiki/来自深渊-Wiki.html'
LATEST='https://github.com/powchan/Made-in-Abyss/releases/latest'
WEBSITE='https://powchan.github.io/made-in-abyss/wiki/'

def sha(b):return hashlib.sha256(b).hexdigest()

def hashes(files):
    return ''.join(f'{sha(b)}  {k}\n' for k,b in sorted(files.items())).encode('utf8')

def validate_wiki(rows):
    html=WIKI.read_text('utf8')
    data=json.loads(html.split('<script>const DB=',1)[1].split(';</script>',1)[0])
    require(len(data['pages'])==956 and len(data['course'])==22 and len(data['shots'])==68,'Wiki counts')
    require(len(data['journey'])==10 and all(len(x['checks'])==3 for x in data['journey'].values()),
            'Missing travel chapters or checkpoints')
    require({'journey','hands',*data['journey']} <= data['pages'].keys(),'Missing travel pages')
    require(data['pages']['hands']['body'].count('class="jr-action"')==55,'Missing controls')
    require(set(data['art'])=={'rim','descent'} and LATEST in html,'Homepage')
    require(len(data['downloads'])==len(rows),'Wiki distributions')
    for row,pkg in zip(rows,data['downloads']):
        require(all(pkg.get(k)==val for k,val in row.items()),row['filename'])
        if row['loader']=='fabric':require(pkg['api_id']==configs()[row['game']]['api_id'],'API version link')
    require(next(row['sha256'] for row in rows if row['game']=='1.20.4' and row['loader']=='fabric') in
            data['pages']['settings']['body'],'Wrong source for encyclopedia')
    for k,uri in data['art'].items():
        require(base64.b64decode(uri.split(',',1)[1])==(ROOT/'wiki-src/art'/(k+'.jpg')).read_bytes(),k)
    for k,uri in data['shots'].items():
        require(base64.b64decode(uri.split(',',1)[1])==(ROOT/'.cache/wiki-v2-photos'/(k+'.jpg')).read_bytes(),k)
    b=PDF.read_bytes()
    require(b.startswith(b'%PDF-') and b'%%EOF' in b[-1024:],'Unreadable PDF')
    require(len(re.findall(rb'/Type\s*/Page\b',b))==24,'Expected 24 guide pages')

class Links(HTMLParser):
    def __init__(self,names):
        super().__init__()
        self.names=set(names)
        self.references=set()
    def handle_starttag(self,tag,attrs):
        for name,value in attrs:
            if name not in ('src','href') or not value:continue
            if value.startswith('#'):continue
            require(unquote(value) in self.names,'Missing offline link '+value)
            self.references.add(unquote(value))

def report(rows):
    files={}
    from parity import verify as check_content
    files['evidence/content.json']=encode(check_content(rows))
    matrix=collect_matrix(rows,files)
    checks=collect_scenarios(rows,files)
    micro,paired=performance(rows,files)
    files['index.html']=page(matrix,checks,micro,paired)
    files['SHA256SUMS.txt']=hashes(files)
    parser=Links(files)
    parser.feed(files['index.html'].decode('utf8'))
    require(len(parser.references)>=3*len(rows),'Unlinked checks')
    require(not any(p.endswith(('.jar','.class','.log','.properties','.dat','.mca')) for p in files),'Non-report data')
    return files

def archive(file,items):
    writejar(file,sorted(items.items()))
    with zipfile.ZipFile(file) as z:
        require(len(items)==len(z.namelist()) and z.testzip() is None,file.name)
        for path,b in items.items():require(z.read(path)==b,path)

def player_docs():
    readme=f"""Made in Abyss · 来自深渊 {MOD_VERSION}

先解压，保留 HTML 和 PDF 在同一个文件夹。
用浏览器打开「来自深渊-Wiki.html」。点“走完七层”，从第一口井读起。
已经下井了？在“你现在走到哪儿了”里选最接近的情况。章节里的配方可以展开。
卡在某个方块前，可以搜“主副手”，查手里要拿什么、准星对哪里、是否需要潜行。
全程攻略有 10 章、30 个可勾选的路标。另有 22 篇分项教程、55 种操作和七层地图。

「来自深渊-探窟入门.pdf」共 24 页，适合 A4 打印。点击目录和页码可以离线翻页。
第 4 页准备第一趟所需的工具，第 9 至 15 页分层走，第 18 页打甲皇、做冠冕。
要回家就翻第 22 页。第 24 页可单独打印，记下两端井口的坐标。

模组与依赖需另行下载。请查看启动器中的完整 Minecraft 版本和加载器，
在百科首页选择匹配的组合。每个实例只放一个本模组 JAR。联机时请同步客户端和独立服的选择。
Fabric 还要安装匹配的 Fabric API。安装或更新前请完整备份存档和配置。
阅读两份资料都能离线进行。下载模组、查外部依赖或打开在线详解需要联网。
笔记和进度保存在当前浏览器，不会读取游戏存档。换浏览器或移动文件前，请先导出记录。

在线百科　{WEBSITE}
最新正式版　{LATEST}

本项目是受《来自深渊》启发的非官方同人模组。封面与七层剖面为示意插画。
"""
    return {WIKI.name:WIKI.read_bytes(),'来自深渊-探窟入门.pdf':PDF.read_bytes(),'阅读说明.txt':readme.encode('utf8')}

def package(rows,folder):
    require(not folder.exists(),'Use a fresh destination to preserve earlier artifacts')
    require(folder.resolve().is_relative_to((ROOT/'release').resolve()),'Output must be under release/')
    require(rows==json.loads(INDEX.read_bytes()),'Refresh the release manifest before building the Wiki')
    validate_wiki(rows)
    bundle=report(rows)
    docs=player_docs()
    dest=folder/'assets'
    dest.mkdir(parents=True)
    for row in rows:
        name=row['filename']
        shutil.copyfile(OUT/name,dest/name)
        require(digest(dest/name,'sha256')==row['sha256'],name)
    archive(dest/(PREFIX+'-report.zip'),bundle)
    archive(dest/(PREFIX+'-Wiki.zip'),docs)
    shutil.copyfile(PDF,dest/PDF.name)
    by_name={}
    for asset in sorted(dest.iterdir()):
        require(re.fullmatch(r'Made-in-Abyss-[a-zA-Z0-9.-]+\.(?:jar|zip|pdf)',asset.name),asset.name)
        by_name[asset.name]=dict(size=asset.stat().st_size,sha256=digest(asset,'sha256'))
    require(len(by_name)==len(rows)+3,'Wrong asset count')
    manifest=dest/'SHA256SUMS.txt'
    manifest.write_bytes(''.join(f'{a["sha256"]}  {k}\n' for k,a in by_name.items()).encode('ascii'))
    by_name[manifest.name]=dict(size=manifest.stat().st_size,sha256=digest(manifest,'sha256'))
    (folder/'assets.json').write_bytes(encode(by_name))
    for name,b in bundle.items():
        dst=folder/'report'/name
        dst.parent.mkdir(parents=True,exist_ok=True)
        dst.write_bytes(b)
    print('Verified artifacts',len(by_name),'report files',len(bundle),'bytes',sum(a['size'] for a in by_name.values()))

def main():
    if not __debug__:raise SystemExit('Assertions required')
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--output',type=Path,default=RELEASE)
    p.add_argument('--photo-paths',action='store_true')
    a=p.parse_args()
    if a.photo_paths:
        # Useful while the remaining platforms are still being tested.
        from catalog import identity
        paths=photo_paths([identity('1.20.4','fabric')])
        print(json.dumps({k:str(v) for k,v in paths.items()}))
        return
    package(catalog(),a.output)

if __name__=='__main__':main()

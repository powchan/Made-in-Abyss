"""Assemble a local preview after the individual builds. Never writes release metadata."""
from __future__ import annotations
from collections import Counter
import argparse
import json
from pathlib import Path
import shutil
import subprocess
import sys
from zipfile import ZipFile
from catalog import identity, pairs, proofs, inspect
from parity import verify
from bundle import OUT, ROOT, MOD_VERSION
from fetch import CACHE, digest

DEST=ROOT/'review'/'大穴'
PACK=DEST/'安装包'
SITES=('rim','forest','fault','goblets','sea','city','vortex')
VER='2.2.0-beta.4'

def save(name,obj):
    (DEST/name).write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n','utf8')

def package(rows):
    PACK.mkdir(parents=True,exist_ok=True)
    for row in rows:
        inspect(row)
        with ZipFile(OUT/row['filename']) as archive:
            keys=set(archive.namelist())
            for file in ('wild/Shallows','world/Landmark','world/FossilCity','wild/AerialHunt','world/HollowVillage','world/LastDive','world/CliffRefuge','ruins/SiteUse'):
                assert f'dev/deepwell/{file}.class' in keys
            assert 'deepwell-site-fauna.json' in keys
            assert b'containsLandmarks' in archive.read('dev/deepwell/world/Landform.class')
            assert b'historical' in archive.read('dev/deepwell/wild/HuntingGround.class')
            assert b'columns' in archive.read('dev/deepwell/explore/WhistleItem.class')
            assert b'expose' in archive.read('dev/deepwell/world/DigSites.class')
            assert b'hypot' in archive.read('dev/deepwell/block/AnchorBlock.class')
            assert 'dev/deepwell/item/DrillItem.class' not in keys
            assert 'dev/deepwell/item/LegacyCompassItem.class' in keys
            assert not any(k.endswith('/bedrock_drill.json') and k.startswith('data/') for k in keys)
            assert sum(k.startswith('data/deepwell/recipe') and k.endswith('/star_compass.json') for k in keys)==1
            assert 'dev/deepwell/field/RelayIndex.class' not in keys
            assert b'<clinit>' not in archive.read('dev/deepwell/world/FossilCity.class')
            for kind in ('relay','deep_relay'):
                loot,=[q for q in keys if q.endswith('/blocks/'+kind+'.json') and q.startswith('data/deepwell/loot_table')]
                assert b'minecraft:copper_ingot' in archive.read(loot)
            for name in ('relay','deep_relay','calling_bell','rim_token','city_arm','vortex_trophy'):
                assert not any(k.endswith('/'+name+'.json') and k.startswith('data/deepwell/recipe') for k in keys),name
            for name in ('city_turbinid','rim_crimsonjaw','city_mist'):
                assert f'assets/deepwell/textures/entity/{name}.png' in keys
            for layer in SITES:
                assert f'assets/deepwell/models/item/{layer}_imprint.json' in keys
                assert f'assets/deepwell/blockstates/{layer}_landmark.json' in keys
            assert 'assets/deepwell/blockstates/vortex_atlas.json' in keys
    print('Checked JAR layout, resources and dependencies',len(rows),flush=True)
    data=verify(rows)
    print('Standard recipes',data['common_recipes'],'in',len(data['checked']),'packages',flush=True)
    for row in rows:
        file=PACK/row['filename']
        if not file.exists() or digest(file,'sha256')!=row['sha256']:
            shutil.copyfile(OUT/file.name,file)
        assert digest(file,'sha256')==row['sha256']
    (PACK/'SHA256SUMS.txt').write_text(''.join(row['sha256']+'  '+row['filename']+'\n' for row in rows),'ascii',newline='\n')
    save('安装包校验.json',data)

def photos(row):
    runs=[]
    shots={digest(p,'sha256'):p.name for p in sorted((DEST/'实拍').glob('*.png'))}
    for summary in sorted((CACHE/'play').glob('1.20.4-fabric-*/landmarks.json')):
        wd=summary.parent
        jar=wd/'mods'/row['filename']
        if not jar.is_file() or digest(jar,'sha256')!=row['sha256']:continue
        data=json.loads(summary.read_bytes())
        if data['diagnostics'] or not any('all seven sites checked again' in msg for msg in data['events']):continue
        match={}
        for f in sorted((wd/'proof').glob('*/*.png')):
            sha=digest(f,'sha256')
            if sha in shots:match[shots[sha]]=dict(source=f.name,sha256=sha)
        runs.append(dict(result='pass',screenshots=data['screenshots'],files=match,
                         events=[e for e in data['events'] if e.startswith('[PLAYTEST]') and 'survival world' not in e]))
    assert {'turbinid.png','crimsonjaw.png','mist.png','nest.png','vortex.png'} <= set(shots.values())
    assert runs,'No screenshot session matched these exact bytes'
    assert set(shots.values())=={k for item in runs for k in item['files']},'Unattributed photos'
    return runs

def report(rows):
    previous=json.loads((DEST/'安装包校验.json').read_bytes())
    assert [r['sha256'] for r in rows]==[r['sha256'] for r in previous['checked']]
    for row in rows:
        assert digest(PACK/row['filename'],'sha256')==row['sha256']
    import xml.etree.ElementTree as ET
    suites={}
    tests=sorted((ROOT/'build/test-results/test').glob('TEST-*.xml'))
    for kind,files in [('unit',tests),('gameTest',[ROOT/'build/gametest.xml'])]:
        suites[kind]=[]
        for xml in files:
            doc=ET.parse(xml)
            for case in doc.iter('testcase'):
                failures=[el.tag for el in case if el.tag in ('error','failure','skipped')]
                assert not failures,(case.attrib,failures)
                suites[kind].append(case.get('classname')+' '+case.get('name'))
    assert len(suites['unit'])>=34 and len(suites['gameTest'])>=40
    tested=[]
    clients=[]
    for row in rows:
        checks=proofs(row)
        for kind in ['client']:
            if kind in checks:
                clients.append({k:checks[kind][k] for k in ('game','loader','sha256','filename','events','result','diagnostics')})
        server=checks.get('server')
        if server:
            tested.append({k:server[k] for k in ('game','loader','sha256','filename','events','result','diagnostics')})
    client=next(q for q in rows if q['game']=='1.20.4' and q['loader']=='fabric')
    sessions=photos(client)
    assert any('aerial fauna passed' in e for run in sessions for e in run['events'])
    assert all(any('MATRIX ascent round='+str(n) in e for run in tested for e in run['events']) for n in (1,2))
    assert any('debt-reload+reparation' in e for run in tested for e in run['events'])
    save('实测记录.json',dict(version=VER,archive_count=len(rows),server=tested,suites=suites,round_trip_clients=clients,
        client=dict(filename=client['filename'],sha256=client['sha256'],sessions=sessions)))
    counts=Counter(r['loader'] for r in rows)
    versions=len({r['game'] for r in rows})
    names='、'.join(f"{s['game']} {s['loader'].title()}" for s in tested)
    extra='、'.join(f"{c['game']} {c['loader'].title()}" for c in clients)
    round_trip=f"另用 {extra} 客户端复测了七层连通、自然力场、读档和返回主世界。\n" if extra else ""
    (DEST/'先读我.txt').write_text(f"""来自深渊   {VER}   大穴

先双击《七层地标手记.html》。手记可以离线看，里面有七层实拍、主副手对照和选包入口。下载时请保留旁边的“安装包”文件夹，也可以直接在文件夹里取包。

第一次试建议用 Minecraft Java 1.20.4 Fabric，并在对应的游戏实例里安装 Fabric API。喜欢 Forge 也可以用 1.20.1 Forge。请按游戏小版本和加载器各自匹配，mods 目录只留一份来自深渊。多人联机时，客户端和服务端用相同的模组包。

这一版把每隔 176 格重复的井口合为一座大穴。一层警戒石只会响，二层最多引来附近已有的一只泣尸鸟。\n打开《设定对照.html》查名称、玩法和出处。原始资料在 canon-review.md 和 registry-audit.tsv。\n\n新旧存档里的导流锚均已失效。七到六、六到五，上升前都要主手拿一件一级或特级遗物，潜行朝空气右键消耗。每件只保护当前层。未受保护时触发上升诅咒，或直接上穿层界，七层会死亡，六层会成骸。回到主世界后再用同样方法消耗一件才能复原。\n\n用新世界，或者先备份再用存档副本。旧区块不会补建。新旧区块的交界处可能只有半座地标。升级后请勿把同一个存档交回旧版打开。
在工作台正中放指南针，正上方放钻石，正下方放红石粉，指南针两侧各放一块铜锭。主世界里站在安全地面上，拿星之罗盘朝空气右键就能进入第一层。主世界不会放置入口方块。记住深渊侧的返程锚门，右键它就能回到这次出发的位置。多人共用时各自返回。旧存档里的基岩钻首次朝空气使用会换成罗盘。
进深渊后，主手测线盘，副手纸，朝空气右键。每层只生成一处主地标，潜行也指向同一处。主手换成纸点地标台面能带走拓片。收齐七种，加一枚指南针，在工作台做七层立体地图。可以跳过收集，全程没有剧情锁。

这个版本有 {versions} 个游戏版本，Fabric {counts['fabric']} 份、Forge {counts['forge']} 份。所有 JAR 都核对了内容、配方、战利品、双语资源和哈希值。文件名与详情见《安装包校验.json》。
1.20.4 Fabric 开发环境通过 {len(suites['unit'])} 项单元测试和 {len(suites['gameTest'])} 项 GameTest。\n{round_trip}地标实拍用的是 1.20.4 Fabric 客户端。测试先在主世界使用星之罗盘，再用测试程序移到自然生成的地标，切换创造模式和夜视拍摄。野兽由测试程序摆位拍摄，广场两位居民由游戏生成。
实际启动并重载独立服的组合有 {names}。其中 1.20.4 Fabric 以两名模拟玩家另测越层保护、成骸存档、诊疗、交易、刻名、欠账与还款。完整记录在发布页对应的 report.json 里。没有逐包进入游戏，也没有用纯生存从头走完七层。

这是 2.2.0 预发布版。GitHub 正式包和在线攻略仍对应 2.1.0。
""",'utf-8-sig')
    print('Dedicated reloads:',names,'photo sessions:',len(sessions))
    subprocess.run([sys.executable,'-X','utf8',str(ROOT/'tools/landmark_guide.py'),'--packages'],check=True)

if __name__=='__main__':
    if not __debug__ or MOD_VERSION!=VER:raise RuntimeError('Use the matching preview source and enable assertions')
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('step',choices=['package','report'])
    option=parser.parse_args()
    rows=[identity(v,l) for v,l in pairs()]
    assert len(rows)==32
    (package if option.step=='package' else report)(rows)

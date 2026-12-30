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
from catalog import identity, pairs, proofs, inspect, catalog
from parity import verify
from bundle import OUT, ROOT, MOD_VERSION
from fetch import CACHE, digest

DEST=ROOT/'review'/'探窟纪行'
PACK=DEST/'安装包'
SITES=('rim','forest','fault','goblets','sea','city','vortex')
VER='2.2.0-beta.6'

def save(name,obj):
    (DEST/name).write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n','utf8')

def package(rows):
    PACK.mkdir(parents=True,exist_ok=True)
    for row in rows:
        inspect(row)
        with ZipFile(OUT/row['filename']) as archive:
            keys=set(archive.namelist())
            for file in ('wild/Shallows','wild/JournalIndex','world/Landmark','world/FossilCity','wild/AerialHunt','world/HollowVillage','world/LastDive','world/CliffRefuge','ruins/SiteUse',
                         'world/FossilGrove','world/BurialTower','world/FaultMouth','world/SpringRuins','world/WindForest',
                         'world/Orth','world/CrownWalk','world/ClockMeadow','world/Whorl','explore/DivingBellEntity','explore/GondolaEntity',
                         'wild/ShellLizard','wild/Swoop','explore/MemoryItem','field/ExpeditionWeather',
                         'world/RimWalk','world/BeakRoost','world/RootShaft','world/RefugeSpring','world/LightTide',
                         'wild/Bait','wild/BeakFlight','wild/NestGuard','wild/SpringSchool','wild/TideFlock',
                         'explore/BeakNest','explore/BeakSkull','explore/Dressing','explore/OldPaving','explore/VibrationLamp',
                         'explore/VillageMap','client/VillageSheet','client/SpringColour'):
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
            for cls in ('RelayIndex','FlowGrid'):
                assert 'dev/deepwell/field/'+cls+'.class' not in keys
            assert b'<clinit>' not in archive.read('dev/deepwell/world/FossilCity.class')
            for kind in ('relay','deep_relay'):
                loot,=[q for q in keys if q.endswith('/blocks/'+kind+'.json') and q.startswith('data/deepwell/loot_table')]
                assert b'minecraft:copper_ingot' in archive.read(loot)
            for name in ('relay','deep_relay','calling_bell','rim_token','city_arm','vortex_trophy'):
                assert not any(k.endswith('/'+name+'.json') and k.startswith('data/deepwell/recipe') for k in keys),name
            for name in ('city_turbinid','rim_crimsonjaw','city_mist','rim_hammerbeak','goblets_springfish','vortex_tidebird'):
                assert f'assets/deepwell/textures/entity/{name}.png' in keys
            for item in ('stone_lamp_hat','kelp_bait','village_map','ritual_crystal','field_dressing',
                         'hammerbeak_nest','hammerbeak_skull','adjustment_lens','miso_stick','riko_soup','smoked_gankimasu_liver'):
                assert f'assets/deepwell/models/item/{item}.json' in keys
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

def suites():
    import xml.etree.ElementTree as ET
    checked={}
    tests=sorted((ROOT/'build/test-results/test').glob('TEST-*.xml'))
    for kind,files,minimum in [('unit',tests,46),('gameTest',[ROOT/'build/gametest.xml'],111)]:
        checked[kind]=[]
        for xml in files:
            doc=ET.parse(xml)
            for case in doc.iter('testcase'):
                failures=[el.tag for el in case if el.tag in ('error','failure','skipped')]
                assert not failures,(case.attrib,failures)
                checked[kind].append(case.get('classname')+' '+case.get('name'))
        assert len(checked[kind])>=minimum,(kind,len(checked[kind]))
    return checked


def result(row,record):
    """Export only public test identifiers and measurements. Leave raw game logs in the test profile."""
    from save_check import inspect_save
    assert record['kind'] in ('server','client') and record['result']=='pass'
    assert all(row[k]==record[k] for k in row) and not record['diagnostics']
    keep=('MATRIX blocks=', 'MATRIX recipes=', 'MATRIX compass round=', 'MATRIX ascent round=',
          'MATRIX rooms round=', 'MATRIX village round=', 'MATRIX PASS round=', 'MATRIX notes=',
          'MATRIX journal round=', 'MATRIX brush=', '[PLAYTEST] all six boundaries crossed',
          '[PLAYTEST] landing and departure persisted', '[PLAYTEST] survival drop ', '[PLAYTEST] PASS. Returned')
    events=[s for s in record['events'] if s.startswith(keep)]
    if record['kind']=='server':
        assert all(any('MATRIX compass round='+str(n)+' shared-landing=ok independent-origins=ok' in e
                       for e in events) for n in (1,2))
    else:
        for expected in ('all six boundaries crossed','landing and departure persisted','PASS. Returned'):
            assert any(expected in e for e in events),(row['filename'],expected)
    return dict(row,result='pass',diagnostics=[],events=events,closed_save=inspect_save(record))


def report(rows,cases=None,link_test=False,photos=False):
    previous=json.loads((DEST/'安装包校验.json').read_bytes())
    assert [r['sha256'] for r in rows]==[r['sha256'] for r in previous['checked']]
    for row in rows:
        assert digest(PACK/row['filename'],'sha256')==row['sha256']
    clients=[]
    servers=[]
    for row in rows:
        checks=proofs(row)
        servers.append(result(row,checks['server']))
        clients.append(result(row,checks['client']))
    assert len(clients)==len(servers)==32
    settlement=next(r for r in servers if r['game']=='1.20.4' and r['loader']=='fabric')
    for expected in ('MATRIX ascent round=1','MATRIX ascent round=2','debt-reload+reparation','MATRIX rooms round=2'):
        assert any(expected in e for e in settlement['events']),expected
    tests=suites()
    out=dict(version=VER,archive_count=len(rows),server=servers,suites=tests,round_trip_clients=clients)
    if cases:
        from field_cases import checks, published_frames
        from field_bench import results as timings
        from section_probe import verification as section_check
        out['additional_play']=checks(cases)
        if photos:
            out['field_photos']=published_frames(cases,out['additional_play'])
        out['terrain_sample']=section_check(cases)
        out['timings']=timings()
        out['scope']=[
            'Profiles were created for testing. Some routes used staged positions, equipment and controlled spawns.',
            'The compass and legacy pair cases in additional_play use one local client and a second registered survival player with a simulated connection.',
            'In the 32-build matrix the individual clients run separately from the dedicated server restarts.',
            'Timing samples are local callback durations, not a server capacity guarantee.',
            'The terrain sample compares block identifiers in two intersecting strips in one seed. No block properties, biomes or NBT were compared there.'
        ]
    if link_test:
        if not cases:raise ValueError('Loopback report requires the field test profiles')
        from loopback import results as link_results
        out['dedicated_pairs']=link_results()
        out['scope'].append('dedicated_pairs uses separate clients and a loopback server. Each side has its own process. '
                            'Results cover three Fabric builds and one Forge build and include a check of the closed worlds.')
    save('实测记录.json',out)
    counts=Counter(r['loader'] for r in rows)
    games=len({r['game'] for r in rows})
    (DEST/'先读我.txt').write_text(f"""来自深渊　·　探窟纪行
Made in Abyss　v{VER}　Minecraft Java 版非官方同人模组

1. 先把整个压缩包解压到新文件夹。打开《入门手册.html》，选游戏版本和加载器。
   也可以直接去「安装包」里挑一个文件名完全对得上的 JAR。不要把整个文件夹放进 mods。
   1.19 到 1.20.4 使用 Java 17，其后使用 Java 21。Fabric 还要装匹配的 Fabric API。
   1.20.5 和 1.21.2 只提供 Fabric。联机请让客户端和服务器使用相同版本。

2. 第一次下井，主手拿星之罗盘，在主世界站稳后朝空气右键。找木桥尽头两盏灯之间的绳子。
   想走得更远，打开《七层探窟手记.html》。能查 Y 坐标、出没层、配方、返程代价和安装包的校验值。
   想在一层多待一会儿？看「跟锤嘴鸟找巢」和「在瀑布边煮莉可汤」。
   点「大穴剖面」，选一层看看实物。两张图都取自种子 750714 拍摄存档，坐标只供参考。
   手机上可以打开《入门手册.pdf》。目录能跳页，第 17 页讲回家，第 18 页查遗物。
   图片和教程都能离线看。要打开发布页、下载依赖或查看原作网页才需要联网。

3. 别空手从六层或七层往上爬。上升前主手拿一级或特级遗物，潜行朝空气右键。
   七到六、六到五各用一件，每个人都要单独用。没保护，六层会成骸，七层会死。
   导流锚已经停用。旧门仍能通行。升级前先备份并在副本里试，新地形请在新世界体验。

4. 《设定对照.html》按层列出资料来源、待核项和模组改编。封面和首页长图是示意插画。
   正文使用游戏画面，部分展示机位使用夜视和测试摆位。
   要看更新和下载最新版，请打开 https://github.com/powchan/Made-in-Abyss/releases/latest

本版覆盖 {games} 个游戏版本，Fabric {counts['fabric']} 份，Forge {counts['forge']} 份。
32 个成品逐个实测客户端与本机独立服，独立服每组启动两轮。保存并退出后另核对测试存档。
1.20.4 Fabric 开发环境通过 {len(tests['unit'])} 项单元测试和 {len(tests['gameTest'])} 项 GameTest。
测试有预设物资、受控移动和模拟玩家，详细范围见《实测记录.json》和发布页说明。
""",'utf-8-sig',newline='\n')
    print('Verified',len(clients),'clients,',len(servers),'dedicated servers,',len(tests['gameTest']),'GameTests')
    subprocess.run([sys.executable,'-X','utf8',str(ROOT/'tools/landmark_guide.py'),'--packages','--web'],check=True)


if __name__=='__main__':
    if not __debug__ or MOD_VERSION!=VER:raise RuntimeError('Use the matching preview source and enable assertions')
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('step',choices=['package','report'])
    parser.add_argument('--field-cases',type=Path,help='Check extra play profiles and attach both timing runs')
    parser.add_argument('--photos',action='store_true',help='Check release photographs against the original client PNGs')
    parser.add_argument('--link-test',action='store_true',help='Attach all four local multiplayer profiles after --field-cases')
    option=parser.parse_args()
    if option.photos and not option.field_cases:parser.error('--photos requires --field-cases')
    if option.link_test and not option.field_cases:parser.error('--link-test also requires --field-cases')
    if option.field_cases and option.step!='report':parser.error('Extra verification is for report only')
    if option.step=='package':
        rows=[identity(v,l) for v,l in pairs()]
        assert len(rows)==32
        package(rows)
    else:
        report(catalog(),option.field_cases,option.link_test,option.photos)

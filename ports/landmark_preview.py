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
VER=MOD_VERSION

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
                         'world/UnderMarket','explore/ItemTrail','explore/VillageBook','explore/VillageWork','explore/VillageLives',
                         'explore/ChoiceBoard','explore/Reparation','explore/Errands','wild/Town','wild/LowerStreet','wild/Gallery','wild/Market',
                         'wild/Footwork','wild/FieldPractice','wild/PressureBout','wild/WhitePost','wild/Observation',
                         'client/HollowForm','client/LedgerScreen','client/LedgerScreen$ReadingCopy',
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
    for kind,files,minimum in [('unit',tests,46),('gameTest',[ROOT/'build/gametest.xml'],129)]:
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
          'MATRIX journal round=', 'MATRIX temptation ', 'MATRIX Rohana ', 'MATRIX keepsake ', 'MATRIX brush=', '[PLAYTEST] all six boundaries crossed',
          '[PLAYTEST] landing and departure persisted', '[PLAYTEST] survival drop ', '[PLAYTEST] PASS. Returned')
    events=[s for s in record['events'] if s.startswith(keep)]
    if record['kind']=='server':
        assert all(any('MATRIX compass round='+str(n)+' shared-landing=ok independent-origins=ok' in e
                       for e in events) for n in (1,2))
    else:
        for expected in ('all six boundaries crossed','landing and departure persisted','PASS. Returned'):
            assert any(expected in e for e in events),(row['filename'],expected)
    return dict(row,result='pass',diagnostics=[],events=events,closed_save=inspect_save(record))


def readme(rows, tests):
    """Write instructions independently of the immutable play-test report."""
    counts=Counter(r['loader'] for r in rows)
    games=len({r['game'] for r in rows})
    (DEST/'先读我.txt').write_text(f"""来自深渊　·　离线 Wiki 与安装包
Made in Abyss　v{VER}　Minecraft Java 版非官方同人模组

安装与升级

完整解压压缩包，保留各文件的相对位置。用浏览器打开《入门手册.html》，选择“下载与安装”。
核对启动器中的游戏版本和加载器后，只把对应的1个JAR放入游戏实例的mods文件夹。
1.19至1.20.4使用Java 17，1.20.5至1.21.4使用Java 21。Fabric还需安装对应的Fabric API。
1.20.5和1.21.2仅提供Fabric版本。联机时客户端和服务器需使用相同的模组版本。
升级前先停服并备份存档与配置。旧门仍可使用，导流锚已停用。旧区块不会补建新地标。

查阅 Wiki

《七层探窟手记.html》是完整的离线 Wiki。按 / 键或单击页顶的搜索栏可以查名称、材料、ID和版本号。
“教程”中的“首次探窟”介绍用星之罗盘下井、刷取月纹遗物、回家鉴定太阳玉的全过程。
“从井口到观测崖”以取得七处拓片、合成七层立体地图为目标。游戏本身没有强制任务。
“方块”和“物品”列出配方及相关教程。打开“版本记录”可查各个Beta版的改动。
《设定对照.html》区分原作资料、模组改编和待核内容。正文和插图可离线查阅，外部来源需要联网。
《入门手册.pdf》共40页。第2页是七层路线目录，第17页讲深层返程，第20页是专题目录。第32至39页介绍遗物试验、两处驻站和留在村里的生活。

第六、七层返程

在深层开始上升前，主手拿1件一级或特级遗物，潜行对空右键。出现本层的保护提示后再攀爬。
从第七层到第六层、从第六层到第五层各消耗1件。每人单独使用，保护不会延续到下一层。
未受保护时，触发上升诅咒或向上越层会导致第六层成骸、第七层死亡。
因六层上升成骸，回到主世界后另耗1件一级或特级遗物即可恢复人性。

在村里留下的人

自愿向眼底献身与上升成骸不同。献身后永久不能离村。每项身体交易都要在第二页等2秒，再右键确认。
想让下一代出发，先到旅舍卧茧取货或撤单，再收好背包。给前代的帽子和纪念品也可以都不留。
交接后，前代永远由村子照料。下一代空手从主世界出发，仍能沿原来的路回村见他。
在 Wiki 里搜“一支苍笛”，可以改动笛子上的刻记，试试谁愿意收下它。试选不会影响你的存档。
出售的成书能从陈列架翻阅，交出去的影像和坐标也会公开。在多人存档里，请先检查内容。

版本与测试

本版覆盖 {games} 个游戏版本，Fabric {counts['fabric']} 份，Forge {counts['forge']} 份。
发布时逐个检查了{len(rows)}个安装包的客户端和本机独立服，独立服每组启动两轮，另核对了保存后的测试存档。
1.20.4 Fabric开发环境通过{len(tests['unit'])}项单元测试和{len(tests['gameTest'])}项GameTest。
部分场景使用预设物资、受控移动和模拟玩家，详见《实测记录.json》与发布页说明。
1.20.1 Forge曾出现多人登录超时，详见Wiki“安装与升级”。
正文截图取自测试世界，部分使用夜视和预设布景。页眉、封面与目录剖面为示意图。

在线 Wiki　https://powchan.github.io/made-in-abyss/wiki/
最新发布　https://github.com/powchan/Made-in-Abyss/releases/latest
""",'utf-8-sig',newline='\n')


def report(rows,cases=None,link_test=False,photos=False,street_test=False):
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
        from village_route import verification as street_check
        out['additional_play']=checks(cases)
        if photos:
            out['field_photos']=published_frames(cases,out['additional_play'])
        out['terrain_sample']=section_check(cases)
        out['village_plan']=street_check(cases)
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
        from households import results as household_results
        out['dedicated_pairs']=link_results()
        out['village_pairs']=household_results()
        from continuity import results as continuity_results
        out['village_respawns']=continuity_results()
        out['village_sight']=continuity_results(sight=True)
        out['scope'].extend([
            'village_sight separately checks a nonresident selling the left eye. The fixture skips the climb, then interacts with the real landing, drinks milk at the departure point and restarts the save.',
            'village_respawns uses survival clients with an integrated server, deliberate deaths and real respawn packets. The test removes the lodge cocoon, moves the player across dimensions and stores the sale price in an ender chest. It verifies normal handoff controls, separate health limits and the number of payment items.',
            'village_pairs tests the village handoff on 1.20.4 Fabric and 1.20.1 Forge. Three full boots per server, two separate clients each time. The depositor disconnects before the courier pays compensation in two instalments and makes a delivery. Village ledger and both player files checked after each shutdown.',
            'Practice tests advance the survival clock under controlled conditions. Posts use client keys and the visible combat warnings. The six body portraits use staged choices.',
            'The 1152-block height experiment is a test-only comparison of bare terrain in two isolated worlds. The shipping dimension remains 672 blocks high.'
        ])
        out['scope'].append('dedicated_pairs uses separate clients and a loopback server. Each side has its own process. '
                            'Results cover three Fabric builds and one Forge build and include a check of the closed worlds.')
    if street_test:
        from town_bench import results as street_results
        out['street_benchmark']=street_results()
    save('实测记录.json',out)
    readme(rows, tests)
    print('Verified',len(clients),'clients,',len(servers),'dedicated servers,',len(tests['gameTest']),'GameTests')
    subprocess.run([sys.executable,'-X','utf8',str(ROOT/'tools/landmark_guide.py'),'--packages','--web'],check=True)


if __name__=='__main__':
    if not __debug__ or MOD_VERSION!=VER:raise RuntimeError('Use the matching preview source and enable assertions')
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('step',choices=['package','report'])
    parser.add_argument('--field-cases',type=Path,help='Check extra play profiles and attach both timing runs')
    parser.add_argument('--photos',action='store_true',help='Check release photographs against the original client PNGs')
    parser.add_argument('--link-test',action='store_true',help='Attach four trips, two village pairs and two survival respawn checks after --field-cases')
    parser.add_argument('--street-test',action='store_true',help='Attach the 4096-record 1.20.4 Fabric stress test')
    option=parser.parse_args()
    if option.street_test and option.step!='report':parser.error('--street-test is for report only')
    if option.photos and not option.field_cases:parser.error('--photos requires --field-cases')
    if option.link_test and not option.field_cases:parser.error('--link-test also requires --field-cases')
    if option.field_cases and option.step!='report':parser.error('Extra verification is for report only')
    if option.step=='package':
        rows=[identity(v,l) for v,l in pairs()]
        assert len(rows)==32
        package(rows)
    else:
        report(catalog(),option.field_cases,option.link_test,option.photos,option.street_test)

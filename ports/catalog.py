"""Generate a download catalog from exact verified production bytes, never from file names alone."""
from __future__ import annotations
import argparse, json, os, re, sys, tomllib, zipfile, struct, zlib
from pathlib import Path
from bundle import ROOT, OUT, MOD_VERSION, jar_name, encode
from fetch import CACHE, configs, digest
from prepare import version, needs_registry_preparation
from port_data import RETIRED_BOSSES,RETIRED_RECIPES,site_profiles

REPORTS=CACHE/'reports'
INDEX=ROOT/'wiki-src/distributions.json'
BOTH=('server','client')

def verify_texture(path,data):
    """All generated mod PNGs are RGBA8. Check their actual decoded rows too.
    A valid zip and a valid PNG signature alone do not rule out a broken model."""
    assert data[:8]==b'\x89PNG\r\n\x1a\n',path
    assert data[12:16]==b'IHDR' and data[24:29]==b'\x08\x06\0\0\0',path
    width,height=struct.unpack('>II',data[16:24])
    assert width and height,path
    if path.endswith('/entity/remnant.png'):assert (width,height)==(64,16),path
    cursor=8
    compressed=bytearray()
    last=None
    while cursor<len(data):
        size=struct.unpack_from('>I',data,cursor)[0]
        end=cursor+8+size
        tag=data[cursor+4:cursor+8]
        assert end+4<=len(data) and zlib.crc32(data[cursor+4:end])==struct.unpack_from('>I',data,end)[0],path
        if tag==b'IDAT':compressed.extend(data[cursor+8:end])
        last=tag
        cursor=end+4
    assert last==b'IEND' and cursor==len(data),path
    raw=zlib.decompress(compressed)
    stride=1+width*4
    assert len(raw)==height*stride and max(raw[::stride])<5,path

def pairs():
    for v,cfg in reversed(list(configs().items())):
        for loader in ('fabric','forge'):
            if loader=='forge' and not cfg.get('forge'):continue
            yield v,loader

def identity(v,loader):
    cfg=configs()[v]
    jar=OUT/jar_name(v,loader)
    return dict(game=v,loader=loader,loader_version=cfg['forge'] if loader=='forge' else cfg['loader'],
                api=cfg['api'] if loader=='fabric' else None,java=cfg['java'],version=MOD_VERSION,
                filename=jar.name,sha256=digest(jar,'sha256'))

def proofs(row,kinds=BOTH):
    result={}
    for kind in kinds:
        key=f"{row['game']}-{row['loader']}-{kind}-{row['sha256'][:12]}"
        p=REPORTS/(key+'.json')
        if not p.exists():continue
        test=json.loads(p.read_bytes())
        if not all(test.get(k)==v for k,v in row.items()):continue
        if test['result']!='pass' or test.get('diagnostics') or test.get('kind')!=kind:continue
        events=test.get('events',[])
        if kind in ('server','load'):
            if sum('MATRIX PASS round=' in s for s in events)!=2:continue
            if kind=='server' and row['game']=='1.20.4' and row['loader']=='fabric':
                if events.count('MATRIX Rohana sugar=2 lights=2 pearl=1 cooldown=checked')!=1:continue
                if events.count('MATRIX keepsake blue_whistle VI=0/0+0/9 VII=0/0+0/12 sang=18/0+20/12')!=1:continue
            old=version(row['game'])<(1,20,0)
            if sum(f'MATRIX recipes={846 if old else 845} biomes=7' in s for s in events)!=2:continue
            if old and sum('MATRIX brush=feather+copper+stick' in s for s in events)!=2:continue
            if sum('MATRIX notes=98 sounds=8' in s for s in events)!=2:continue
            if version(row['game'])>=(1,21,2) and events.count('MATRIX temptation types=44 range=10 goal=checked')!=2:continue
            counts=f'MATRIX blocks=539 items={945 if old else 944} eggs=90 mobs=98 other=5'
            if sum(counts in s for s in events)!=2:continue
            if not all(any(f'MATRIX journal round={n} profiles=98 eggs=90 slots=72+73+74+75..97 index=30+68' in s for s in events)
                       for n in (1,2)):continue
        if kind=='client':
            if not test.get('screenshots') or not any('PASS. Returned' in s for s in events):continue
        result[kind]=test
    return result

def inspect(row):
    jar=OUT/row['filename']
    v=row['game']
    mc=version(v)
    with zipfile.ZipFile(jar) as z:
        keys=set(z.namelist())
        assert len(keys)==len(z.namelist()) and z.testzip() is None,jar
        for path in keys:
            if path.startswith('assets/deepwell/') and path.endswith('.png'):
                verify_texture(path,z.read(path))
        assert 'dev/deepwell/Deepwell.class' in keys
        armor='textures/models/armor/'
        alias='assets/minecraft/'+armor+'deepwell_'
        legacy_layers={k for k in keys if k.startswith(alias)}
        if row['loader']=='fabric' and mc<(1,19,2):
            originals={k for k in keys if k.startswith('assets/deepwell/'+armor)}
            assert len(originals)==15 and {alias+Path(k).name for k in originals}==legacy_layers,jar
            for k in originals:
                assert z.read(k)==z.read(alias+Path(k).name),(jar,k)
            material=z.read('dev/deepwell/depth/Gear$Protective.class')
            assert b'deepwell_' in material and b'deepwell:' not in material,jar
        else:
            assert not legacy_layers,jar
        warm=needs_registry_preparation(v,row['loader'])
        assert ('dev/deepwell/RegistryPreparation.class' in keys)==warm,jar
        assert 'dev/deepwell/client/HollowForm.class' in keys and 'assets/deepwell/textures/entity/hollow.png' in keys
        assert 'dev/deepwell/client/BalloonRenderer.class' in keys and 'assets/deepwell/textures/entity/dispatch.png' in keys
        for feature in ('client/LedgerScreen','client/MarketCast','client/HollowForm$Shroud',
                        'explore/ChoiceBoard','explore/ItemTrail','explore/VillageBook','explore/Errands',
                        'explore/VillageLives','explore/VillageWork','explore/Reparation','world/UnderMarket',
                        'wild/Market','wild/Town','wild/LowerStreet','wild/Gallery','wild/WhitePost',
                        'wild/PressureBout','wild/FieldPractice','wild/Footwork','wild/Observation',
                        'client/CompassView','client/HeadLight','client/MillRenderer','client/VillageSheet',
                        'explore/BeakNest','explore/BeakSkull','explore/Dressing','explore/MillSpindle','explore/OldPaving',
                        'wild/Bait','wild/BeakFlight','wild/SpringSchool','wild/TideFlock',
                        'world/LightTide','world/RefugeSpring','world/RimWalk','world/RootShaft','world/StoneSteps',
                        'client/BasinMist','client/FaultVision','explore/StillBottle','explore/CampScope','world/CupBasin',
                        'client/RemnantRenderer','explore/RemnantEntity','explore/CurseVessel','explore/PrayerRemains','world/BurialTower','world/SpringRuins','explore/DiveTime'):
            assert 'dev/deepwell/'+feature+'.class' in keys,(jar,feature)
        for tex in ('block/cave_rope','block/praying_skeleton','block/curse_vessel','entity/remnant','block/cup_vapour','block/dairakazura_fibre','item/geburo_tuft',
                    'mob_effect/blessing','mob_effect/deprivation',
                    'mob_effect/village_oath','mob_effect/diving','mob_effect/fault_vision','mob_effect/hollowing','mob_effect/masked_trail'):
            assert z.read('assets/deepwell/textures/'+tex+'.png').startswith(b'\x89PNG\r\n\x1a\n'),(jar,tex)
        cues=json.loads(z.read('assets/deepwell/sounds.json'))
        assert set(cues)=={'peep','signal','resonance','talons','wings','shell','quills','bellow'}
        for name,event in cues.items():
            assert event['sounds']==['deepwell:'+name]
            clip=z.read('assets/deepwell/sounds/'+name+'.ogg')
            assert clip.startswith(b'OggS') and clip[29:35]==b'vorbis' and clip[39]==1 and len(clip)>3600
        for locale in ('en_us','zh_cn'):
            lang=json.loads(z.read('assets/deepwell/lang/'+locale+'.json'))
            assert all(lang.get(event['subtitle']) for event in cues.values())
        for k in keys:
            assert not ('..' in k.split('/') or k.startswith(('/','\\')) or '\\' in k)
            if k.endswith('.class'):
                assert k.startswith('dev/deepwell/') and '/probe/' not in k and 'ServerProbe' not in k,k
                data=z.read(k)
                assert int.from_bytes(data[6:8],'big')<=row['java']+44
                if row['loader']=='forge': assert b'net/fabricmc/' not in data,k
                else: assert b'net/minecraftforge/' not in data,k
            assert not k.endswith(('.jar','.dat','.log','.py','.class.old','.java')),k
        if row['loader']=='forge':
            assert 'fabric.mod.json' not in keys
            meta=tomllib.loads(z.read('META-INF/mods.toml').decode('utf8'))
            mod=meta['mods'][0]
            assert mod['modId']=='deepwell' and mod['version']==MOD_VERSION
            deps={dep['modId']:dep['versionRange'] for dep in meta['dependencies']['deepwell']}
            assert deps['minecraft']=='['+v+']' and row['loader_version'] in deps['forge']
        else:
            assert 'META-INF/mods.toml' not in keys
            meta=json.loads(z.read('fabric.mod.json'))
            assert meta['id']=='deepwell' and meta['version']==MOD_VERSION
            assert meta['entrypoints'].get('server')==(['dev.deepwell.RegistryPreparation'] if warm else None),jar
            assert meta['depends']['minecraft']=='='+v
            assert meta['depends']['java']=='>='+str(row['java'])
            assert 'fabric-api' in meta['depends'] or mc<(1,19,2) and 'fabric' in meta['depends']
            for mixin in meta.get('mixins',[]):
                assert mixin in keys
        def files(directory):
            return {k for k in keys if k.startswith(directory+'/') and k.endswith('.json')}
        suffix='s' if mc<(1,21,0) else ''
        recipes=files('data/deepwell/recipe'+suffix)
        unlocks=files('data/deepwell/advancement'+suffix+'/recipes')
        assert len(recipes)==len(unlocks)==(846 if mc<(1,20,0) else 845)
        ids={Path(k).stem for k in recipes}
        assert ids=={Path(k).stem for k in unlocks} and ids.isdisjoint(RETIRED_RECIPES)
        assert 'star_compass' in ids and 'bedrock_drill' not in ids
        for boss in RETIRED_BOSSES:
            loot=json.loads(z.read(f'data/deepwell/loot_table{suffix}/entities/{boss}.json'))
            assert loot['type']=='minecraft:entity' and loot['pools']==[],boss
        if mc<(1,20,0):
            for lang in ('zh_cn','en_us'):
                messages=json.loads(z.read('assets/deepwell/lang/'+lang+'.json'))
                assert messages['item.deepwell.brush'] in messages['deepwell.dig.hint']
            advance=json.loads(z.read('data/deepwell/advancements/recipes/field_brush.json'))
            assert advance['criteria']['have']['conditions']['items'][0]['items']==['minecraft:feather']
            assert advance['rewards']['recipes']==['deepwell:field_brush']
            field=json.loads(z.read('data/deepwell/recipes/field_brush.json'))
            assert field['type']=='minecraft:crafting_shaped' and field['pattern']==['F','C','S']
            assert [field['key'][k]['item'] for k in 'FCS']==['minecraft:feather','minecraft:copper_ingot','minecraft:stick']
            for recipe in ('field_brush','brush_kit'):
                assert json.loads(z.read('data/deepwell/recipes/'+recipe+'.json'))['result']=={'item':'deepwell:brush','count':1}
        assert len(files('data/deepwell/worldgen/biome'))==7
        assert len(files('assets/deepwell/blockstates'))==539
        item_count=945 if mc<(1,20,0) else 944
        models=files('assets/deepwell/models/item')
        assert len(models)==item_count
        eggs={k for k in models if k.endswith('_spawn_egg.json')}
        assert len(eggs)==90 and len(models-eggs)==item_count-len(eggs)
        for model in eggs:
            assert json.loads(z.read(model))['parent']=='minecraft:item/template_spawn_egg',model
        sites=site_profiles(z.read('deepwell-site-fauna.json'))
        for animal in sites:
            name=animal['id']
            assert f'assets/deepwell/models/item/{name}_spawn_egg.json' in eggs
            assert f'assets/deepwell/textures/entity/{name}.png' in keys
        for lang in ('zh_cn','en_us'):
            names=json.loads(z.read('assets/deepwell/lang/'+lang+'.json'))
            assert '30' in names['deepwell.journal.progress'] and '98' not in names['deepwell.journal.progress']
            for animal in sites:
                name=animal['id']
                assert all(names[k].strip() for k in ('entity.deepwell.'+name,'item.deepwell.'+name+'_spawn_egg',
                                                       'deepwell.journal.note.'+name))
        if mc>=(1,21,4):
            definitions=files('assets/deepwell/items')
            assert {m.replace('/models/item/','/items/') for m in models}==definitions
            for key in definitions:
                model=json.loads(z.read(key))['model']
                if key.endswith('_spawn_egg.json'):
                    assert model['model']=='deepwell:item/'+Path(key).stem
                    tints=model['tints']
                    assert len(tints)==2 and all(t['type']=='minecraft:constant' for t in tints)
                else:assert 'tints' not in model
            for animal in sites:
                key=f"assets/deepwell/items/{animal['id']}_spawn_egg.json"
                assert json.loads(z.read(key))['model']['tints'][0]['value']==int(animal['tint'],16)-0x1000000
        if mc>=(1,21,2):
            for k in files('data/deepwell/worldgen/biome'):
                assert json.loads(z.read(k))['carvers']==[]
            assert len(files('data/deepwell/tags/item/repair'))==7
            assert len(files('assets/deepwell/'+('models/' if mc<(1,21,4) else '')+'equipment'))==8
        assert 'data/deepwell/dimension/abyss.json' in keys

def catalog(quick=False,partial=False):
    from save_check import inspect_save
    rows=[]
    incomplete=[]
    for v,loader in pairs():
        try:
            row=identity(v,loader)
            tests=proofs(row)
            if len(tests)!=2:
                incomplete.append((v,loader,sorted(set(BOTH)-tests.keys())))
                continue
            if not quick:
                inspect(row)
                for kind,rec in tests.items():
                    try:inspect_save(rec)
                    except Exception as error:
                        raise ValueError(f'Closed world verification failed for {v} {loader} {kind}') from error
            rows.append(row)
        except FileNotFoundError:
            incomplete.append((v,loader,['build']))
    if incomplete:
        print('Missing evidence',incomplete,flush=True)
        if not partial:raise SystemExit('Incomplete compatibility matrix')
    print('Verified files',len(rows),'MC versions',len({r['game'] for r in rows}),flush=True)
    return rows

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--preview',action='store_true',help='Output a local preview of completed rows only')
    p.add_argument('--write',action='store_true',help='Update the shipping Wiki manifest after all checks')
    o=p.parse_args()
    if o.preview and o.write:p.error('A preview is not a shipping manifest')
    data=catalog(o.preview,o.preview)
    if o.preview:(CACHE/'downloads-preview.json').write_bytes(encode(data))
    if o.write:INDEX.write_bytes(encode(data))

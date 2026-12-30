"""Package production code and data only. Never include game libraries or the test driver."""
from pathlib import Path
import io, json, re, zipfile
from prepare import version, needs_registry_preparation
from port_data import adapt as update_data
from fetch import ROOT,CACHE,configs

MOD_VERSION=re.search(r'(?m)^mod_version=(\S+)',(ROOT/'gradle.properties').read_text('utf8'))[1]
NAME='Made in Abyss（来自深渊）'
OUT=ROOT/'build'/'ports'
HERE=Path(__file__).parent

def jar_name(v,loader):
    return f'Made-in-Abyss-{v}-{loader.capitalize()}-{MOD_VERSION}.jar'

def encode(obj):
    return (json.dumps(obj,ensure_ascii=False,indent=2)+'\n').encode('utf8')

def mods_toml(v,cfg):
    major=cfg['forge'].split('.')[0]
    return f"""modLoader="javafml"
loaderVersion="[{major},)"
license="License not specified"
issueTrackerURL="https://github.com/powchan/Made-in-Abyss/issues"
[[mods]]
modId="deepwell"
version="{MOD_VERSION}"
displayName="{NAME}"
authors="Deepwell"
displayURL="https://powchan.github.io/made-in-abyss/wiki/"
logoFile="assets/deepwell/icon.png"
description='''用星之罗盘进入七层相连的深渊。躲避龙鬃螺鸩的毒雨，探访生骸村。进入六层前，先准备好回程的遗物。非官方同人模组。'''
[[dependencies.deepwell]]
modId="forge"
mandatory=true
versionRange="[{cfg['forge']},)"
ordering="NONE"
side="BOTH"
[[dependencies.deepwell]]
modId="minecraft"
mandatory=true
versionRange="[{v}]"
ordering="NONE"
side="BOTH"
""".encode('utf8')

def resources(v,loader):
    base=ROOT/'src/main/resources'
    cfg=configs()[v]
    release=version(v)
    if loader=='forge':
        yield 'META-INF/mods.toml',mods_toml(v,cfg)
        transform=(HERE/'forge/META-INF/accesstransformer.cfg').read_bytes()
        if cfg['java']>=21:transform=transform.replace(b'm_53444_(',b'setFlammable(')
        if v=='1.21':transform+=b'\npublic net.minecraft.client.gui.Gui layers\n'
        yield 'META-INF/accesstransformer.cfg',transform
    if release>=(1,21,2):
        from port_data import equipment
        yield from equipment(base,release,encode)
    if version(v)<(1,20,0):
        from legacy import brush_model
        yield 'assets/deepwell/models/item/brush.json',encode(brush_model())
        # Before archaeology, the normal pre-dive brush must be possible with
        # overworld materials. Keep the alternate shapeless silk recipe.
        yield 'data/deepwell/recipes/field_brush.json',encode({
            'type':'minecraft:crafting_shaped','pattern':['F','C','S'],
            'key':{c:{'item':'minecraft:'+item} for c,item in
                   [('F','feather'),('C','copper_ingot'),('S','stick')]},
            'result':{'item':'deepwell:brush','count':1}})
        unlock=json.loads((base/'data/deepwell/advancements/recipes/brush_kit.json').read_bytes())
        unlock['criteria']['have']['conditions']['items'][0]['items']=['minecraft:feather']
        unlock['criteria']['known']['conditions']['recipe']='deepwell:field_brush'
        unlock['rewards']['recipes']=['deepwell:field_brush']
        yield 'data/deepwell/advancements/recipes/field_brush.json',encode(unlock)
    for file in sorted(base.rglob('*')):
        if not file.is_file():continue
        rel=file.relative_to(base).as_posix()
        data=file.read_bytes()
        if loader=='fabric' and release<(1,19,2) and rel.startswith('assets/deepwell/textures/models/armor/'):
            # Fabric API 0.58.x uses vanilla's fixed armor path. Keep every
            # layer, including leggings and the separate lamp hat, mod-prefixed.
            yield 'assets/minecraft/textures/models/armor/deepwell_'+file.name,data
        if rel=='fabric.mod.json':
            if loader!='fabric':continue
            meta=json.loads(data)
            if not needs_registry_preparation(v,loader):meta['entrypoints'].pop('server')
            meta['version']=MOD_VERSION
            meta['name']=NAME
            meta['depends']={'fabricloader':'>='+cfg['loader'],('fabric' if v in ('1.19','1.19.1') else 'fabric-api'):'>='+cfg['api'].split('+')[0],
                             'minecraft':'='+v, 'java':'>='+str(cfg['java'])}
            meta['contact']={'homepage':'https://powchan.github.io/made-in-abyss/wiki/',
                             'sources':'https://github.com/powchan/Made-in-Abyss'}
            data=encode(meta)
        elif rel=='pack.mcmeta':
            pack=cfg['pack']
            data=encode({'pack':{'pack_format':pack,'description':NAME}})
        if version(v)<(1,20,0):
            if rel=='data/deepwell/recipes/brush_kit.json':
                data=data.replace(b'minecraft:brush',b'deepwell:brush')
            elif rel.startswith('assets/deepwell/lang/'):
                strings=json.loads(data)
                brush='探窟刷' if 'zh_cn' in rel else 'Excavation Brush'
                strings['item.deepwell.brush']=brush
                strings['deepwell.dig.hint']=('用探窟刷右键三次。直接挖碎只能得到陶片。' if 'zh_cn' in rel else
                        'Use an Excavation Brush three times. Mining only yields pottery.')
                data=encode(strings)
            elif '/loot_tables/' in rel:
                data=data.replace(b'minecraft:any_of',b'minecraft:alternative')
            elif version(v)<(1,19,4) and '/worldgen/biome/' in rel:
                biome=json.loads(data)
                biome['precipitation']='rain' if biome.pop('has_precipitation') else 'none'
                data=encode(biome)
        if release>=(1,20,5):rel,data=update_data(rel,data,release,encode)
        yield rel,data

def writejar(file,items):
    file.parent.mkdir(parents=True,exist_ok=True)
    seen=set()
    with zipfile.ZipFile(file,'w',compression=zipfile.ZIP_DEFLATED) as target:
        for key,data in items:
            if key in seen or '..' in key.split('/') or key.startswith('/'):
                raise ValueError('Invalid entry '+key)
            seen.add(key)
            z=zipfile.ZipInfo(key,date_time=(1980,1,1,0,0,0))
            z.external_attr=0o100644<<16
            target.writestr(z,data,compress_type=zipfile.ZIP_DEFLATED,compresslevel=7)

def package(file,mapped,entries,loader):
    with zipfile.ZipFile(mapped) as jar:
        def files():
            yield 'META-INF/MANIFEST.MF',b'Manifest-Version: 1.0\r\n\r\n'
            for name in sorted(jar.namelist()):
                if not name.endswith('.class'):continue
                data=jar.read(name)
                if not name.startswith('dev/deepwell/') or (loader=='forge' and b'net/fabricmc/' in data):
                    raise ValueError('Unexpected class/dependency '+name)
                yield name,data
            yield from entries
        writejar(file,files())
    with zipfile.ZipFile(file) as finished:
        assert not finished.testzip()
    return file

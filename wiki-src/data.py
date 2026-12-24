"""Read the shipped mod itself. All icons and recipe inputs are project assets."""
from pathlib import Path
from base64 import b64encode
from zipfile import ZipFile
from hashlib import sha256
from collections import Counter
import json, re

SRC=Path(__file__).resolve().parent
ROOT=SRC.parent
OUT=ROOT/'wiki'
# Read the production artifact. A developer preview can explicitly read resources
# before remapping, but is never written over the published offline file.
import os
draft=os.environ.get("DEEPWELL_DRAFT")=='1'
SOURCE=ROOT/'release/Made-in-Abyss-2.1.0'
JAR=ROOT/'build/ports/Made-in-Abyss-1.20.4-Fabric-2.1.0.jar'
if not JAR.is_file():JAR=SOURCE/'assets'/JAR.name
if not draft:
    z=ZipFile(JAR)
    HASH=sha256(JAR.read_bytes()).hexdigest()
    assert json.loads(z.read('fabric.mod.json'))['version']=='2.1.0'
else:
    class Resources:
        folder=ROOT/'src/main/resources'
        def __init__(self):self.files=[p.relative_to(self.folder).as_posix() for p in self.folder.rglob('*') if p.is_file()]
        def namelist(self):return self.files
        def read(self,name):return (self.folder/name).read_bytes()
    HASH='preview'
    z=Resources()
bands=json.loads(z.read('deepwell-depths.json'))
newids={'field_journal','ruin_chart'}
for b in bands:
    newids.update(b['id']+'_'+k for k in [*b['items'],*b['blocks']])
    newids.update(s['id']+'_spawn_egg' for s in b['animals'] if s['slot']!=8)
assert len(newids)==737
a='assets/deepwell/'
d='data/deepwell/'
def j(n):return json.loads(z.read(n))
def inline(b,mime='png'):return 'data:image/'+mime+';base64,'+b64encode(b).decode('ascii')
cn=j(a+'lang/zh_cn.json')
en=j(a+'lang/en_us.json')
icons={'badge':inline(z.read(a+'icon.png'))}
shot_dir=ROOT/'.cache/wiki-v2-photos'
if draft and not (shot_dir/'02-together.jpg').is_file():shot_dir=ROOT/'.cache/wiki-photos'
shots={f.stem:inline(f.read_bytes(),'jpeg') for f in sorted(shot_dir.glob('*.jpg'))}
assert len(shots)==68 or (draft and len(shots)==23), 'Prepare the 68 screenshots with pack-v2.ps1'
def paths(prefix):
    return sorted(p[len(prefix):-5] for p in z.namelist() if p.startswith(prefix) and p.endswith('.json'))
itemfiles=paths(a+'models/item/')
blockfiles=paths(a+'blockstates/')
assert (len(itemfiles),len(blockfiles))==(805,488)
assert newids <= set(itemfiles)
items=sorted(set(itemfiles)-newids)
blocks=sorted(set(blockfiles)-newids)
allids=sorted(set(items+blocks))
assert (len(items),len(blocks),len(allids))==(68,33,77)
layer_ids='rim forest fault goblets sea city vortex'.split()
roman='Ⅰ Ⅱ Ⅲ Ⅳ Ⅴ Ⅵ Ⅶ'.split()
han=list('一二三四五六七')
whistles='red_whistle blue_whistle moon_whistle black_whistle white_whistle'.split()
creatures='leafear spineback lantern_claw abyss_emperor'.split()
supplies='pottery_shard soft_fluff cliff_silk cup_dew sea_salt value_pearl wellstar'.split()
special='deprivation hollowing blessing'.split()
vanilla=dict(amethyst_shard='紫水晶碎片',bell='钟',brush='刷子',chest='箱子',compass='指南针',copper_ingot='铜锭',
        crafting_table='工作台',diamond='钻石',feather='羽毛',flint='燧石',glass='玻璃',glowstone_dust='荧石粉',
        gold_ingot='金锭',gold_nugget='金粒',iron_ingot='铁锭',paper='纸',redstone='红石粉',spectral_arrow='光灵箭',
        stick='木棍',stone='石头',stone_bricks='石砖',string='线',planks='任意木板',beef='生牛肉',bone='骨头',
        glass_bottle='玻璃瓶',bowl='碗',empty='空手',campfire='点燃的营火')
vanilla.update(book='书',sugar='糖',wheat='小麦',torch='火把')
names=vanilla.copy()
english={}
for k,label in cn.items():
    if re.fullmatch(r'(item|block|entity|effect|biome)\.deepwell\.\w+',k):
        key=k.split('.')[-1]
        names[key]=label.removeprefix('遗物 · ')
        english[key]=en[k]
assert all(key in names for key in allids)
models={}
def icon(key,path):
    icons[key]=inline(z.read(a+'textures/'+path+'.png'))
for key in allids:
    if a+'textures/item/'+key+'.png' in z.namelist():
        icon(key,'item/'+key)
    elif key.startswith('relic_bed_'):
        icon(key,'block/'+key+'_sun0')
    elif key.endswith('_spawn_egg'):
        continue
    elif key in ['eternal_flower','lantern_bush','cup_bulb','glow_spore']:
        icon(key,'block/'+key)
    else:
        model=j(a+'models/block/'+key+'.json')
        tex=model['textures']
        faces=[]
        if 'elements' in model:
            for e in model['elements']:
                faces.append([e['from'],e['to'],*[tex[e['faces'][f]['texture'][1:]] for f in ['up','south','east']]])
        else:
            side=tex.get('all',tex.get('side'))
            faces=[[[0,0,0],[16,16,16],tex.get('end',side),side,side]]
        for f in faces:
            for t in f[2:]:
                if t not in icons:icon(t,t.split(':')[1])
        models[key]=faces
for k in special:icon(k,'mob_effect/'+k)
for k in layer_ids:
    for phase in ['sun','moon']:
        for progress in range(3):icon(k+'_'+phase+str(progress),'block/relic_bed_'+k+'_'+phase+str(progress))
for plant in ['eternal_flower','lantern_bush','cup_bulb']: icon(plant+'_bud','block/'+plant+'_bud')
relics=[]
source=(ROOT/'src/main/java/dev/deepwell/explore/Relic.java').read_text('utf-8')
for match in re.finditer(r'([A-Z_]+)\((\d+), (\d+), (\d+)\)',source):
    name,n,grade,cd=match.groups()
    assert int(n)==len(relics)
    key=name.lower()
    relics.append(dict(key=key,level=int(n)//2,moon=int(n)%2,grade=int(grade),rank=cn['deepwell.grade.'+grade],
               cd=int(cd),use=cn['item.deepwell.'+key+'.tip']))
assert len(relics)==15
relic_ids=[r['key'] for r in relics]
order='bedrock_drill field_meter red_whistle appraisal_bench cave_rope relay blue_whistle mail_balloon mail_box expedition_pot moon_whistle black_whistle deep_relay star_chime relic_stand value_scale calling_bell silk_rope'.split()
def outname(r):
    v=r['result']
    return (v if isinstance(v,str) else v['item']).split(':')[1]
allrecipes={k:j(d+'recipes/'+k+'.json') for k in paths(d+'recipes/')}
order+=sorted({k for k,r in allrecipes.items() if outname(r) not in newids}-set(order))
recipes={}
def ingredient(tag):
    key=(tag.get('item') or tag.get('tag')).split(':')[1]
    assert key in names
    return key
for key in order:
    r=j(d+'recipes/'+key+'.json')
    free='ingredients' in r
    slots=[None]*9
    if free:
        for i,t in enumerate(r['ingredients']):slots[i]=ingredient(t)
    else:
        pat=r['pattern']
        for y,line in enumerate(pat):
            for x,c in enumerate(line):
                if c!=' ':slots[(y+(3-len(pat))//2)*3+x+(3-len(line))//2]=ingredient(r['key'][c])
    out=ingredient(r['result'])
    recipes[key]=dict(out=out,count=r['result'].get('count',1),slots=slots,free=free,cost=dict(Counter(t for t in slots if t)))
assert len(recipes)==27
loot={}
for entity in creatures:
    loot[entity]=[]
    for pool in j(d+'loot_tables/entities/'+entity+'.json')['pools']:
        t=pool['entries'][0]
        v=t['name'].split(':')[-1]
        if 'functions' in t:
            count=t['functions'][0]['count']
            amount=str(count['min'])+'–'+str(count['max'])
        else: amount='1'
        loot[entity].append((v,amount))
habitats={k:[idx for idx,l in enumerate(layer_ids) if any(e['type']=='deepwell:'+k for group in j(d+'worldgen/biome/'+l+'.json')['spawners'].values() for e in group)] for k in creatures}
if __name__=='__main__':print(len(items),len(blocks),len(icons),len(models),len(recipes),habitats,loot)

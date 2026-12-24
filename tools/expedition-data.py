"""Generate 1.20.4 survival data. No code or assets are read from an installed game."""
from pathlib import Path
import json
ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/data'
D=ROOT/'deepwell'
LAYERS='rim forest fault goblets sea city vortex'.split()
def save(p,obj):
    p=p.with_suffix('.json')
    p.parent.mkdir(exist_ok=True,parents=True)
    p.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n',encoding='utf8')
def read(p):
    return json.loads(p.with_suffix('.json').read_text('utf8'))
def dw(s):
    return 'deepwell:'+s
def full(s):
    return 'minecraft:'+s[1:] if s[0]=='@' else dw(s)
def ing(s):
    return {'tag':'minecraft:'+s[1:]} if s.startswith('#') else {'item':full(s)}
def recipe(name,inputs,have,amount=1,output=None,pattern=()):
    data={'type':'minecraft:crafting_'+('shaped' if pattern else 'shapeless'),'category':'misc'}
    if pattern:
        data.update(pattern=pattern,key={c:ing(s) for c,s in inputs.items()})
    else:
        data['ingredients']=[ing(s) for s in inputs.split()]
    data['result']={'item':full(output or name),'count':amount}
    save(D/'recipes'/name,data)
    save(D/'advancements/recipes'/name,{'parent':'minecraft:recipes/root',
        'criteria':{'have':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[full(have)]}]}},
                    'known':{'trigger':'minecraft:recipe_unlocked','conditions':{'recipe':dw(name)}}},
        'requirements':[['have','known']],'rewards':{'recipes':[dw(name)]}})

recipe('red_whistle',dict(S='@string',C='@copper_ingot',R='@redstone'),'@diamond',pattern=['S ','CR','C '])
recipe('blue_whistle','red_whistle soft_fluff echo_flake','red_whistle')
recipe('moon_whistle','blue_whistle cliff_silk @amethyst_shard','blue_whistle')
recipe('black_whistle','moon_whistle prism sea_salt','moon_whistle')
recipe('appraisal_bench',dict(C='@copper_ingot',G='@glass',P='#planks',W='@crafting_table'),'@diamond',pattern=['CGC','PWP'])
recipe('mail_balloon',dict(P='@paper',S='@string',F='soft_fluff',C='@chest'),'soft_fluff',2,pattern=['PPP','SFS',' C '])
recipe('mail_box',dict(P='@paper',I='@copper_ingot',C='@chest'),'@diamond',pattern=[' P ','ICI'])
recipe('expedition_pot',dict(I='@iron_ingot',C='@copper_ingot'),'@diamond',pattern=['I I',' C '])
recipe('cave_rope',dict(S='@string'),'@diamond',8,pattern=['S','S','S'])
recipe('silk_rope','cliff_silk','cliff_silk',12,'cave_rope')
recipe('prayer_stone','pottery_shard @stone @stone','pottery_shard',4)
recipe('engraved_stone','prayer_stone prayer_stone echo_flake','prayer_stone',2)
recipe('sun_tile','engraved_stone engraved_stone @gold_nugget','engraved_stone',2)
recipe('gold_inlay','sun_tile @gold_ingot','sun_tile')
recipe('shell_bricks','lantern_shell @stone_bricks','lantern_shell',8)
recipe('beacon_lamp','lantern_berry @glowstone_dust @glass echo_flake','lantern_berry',2)
recipe('inverted_planks','inverted_log','inverted_log',4)
recipe('relic_stand',dict(E='echo_flake',P='prayer_stone',C='@copper_ingot'),'pottery_shard',pattern=[' E ','CPC','PPP'])
recipe('value_scale',dict(G='@gold_ingot',C='value_pearl',S='sun_tile'),'value_pearl',pattern=['GCG',' G ','SSS'])
recipe('calling_bell',dict(G='gold_inlay',B='@bell',S='wellstar',P='prism'),'wellstar',pattern=[' P ','GBG','GSG'])
recipe('spine_arrows','venom_spine @flint @stick @feather','venom_spine',8,'@spectral_arrow')
recipe('brush_kit','cliff_silk @copper_ingot @stick','cliff_silk',1,'@brush')

def table(path,table_type,outputs):
    data={'type':'minecraft:'+table_type,'pools':[]}
    for item,count in outputs:
        entry={'type':'minecraft:item','name':full(item)}
        if count!=1:
            value={'type':'minecraft:uniform','min':count[0],'max':count[1]} if isinstance(count,tuple) else count
            entry['functions']=[{'function':'minecraft:set_count','count':value}]
        pool={'rolls':1,'entries':[entry]}
        if table_type=='block': pool['conditions']=[{'condition':'minecraft:survives_explosion'}]
        data['pools'].append(pool)
    save(D/'loot_tables'/path,data)
stones='prayer_stone engraved_stone sun_tile gold_inlay shell_bricks beacon_lamp salt_rock'.split()
stations='appraisal_bench value_scale mail_box calling_bell relic_stand expedition_pot'.split()
wood='inverted_log inverted_planks'.split()
for name in stones+stations+wood+'cave_rope eternal_flower lantern_bush cup_bulb'.split():
    table('blocks/'+name,'block',[('sea_salt',(2,4))] if name=='salt_rock' else [(name,1)])
for idx,layer in enumerate(LAYERS):
    name='relic_bed_'+layer
    table('blocks/'+name,'block',[('pottery_shard',1)])
    path=D/'worldgen/biome'/layer
    b=read(path)
    for k,spawns in b['spawners'].items():
        b['spawners'][k]=[p for p in spawns if not p['type'].startswith('deepwell:')]
    if idx in (0,1,3):
        b['spawners'].setdefault('creature',[]).append(dict(type=dw('leafear'),weight=35,minCount=1,maxCount=2))
    if idx in (2,3,4,5,6):
        species='spineback' if idx<4 else 'lantern_claw'
        b['spawners']['monster'].append(dict(type=dw(species),weight=44 if idx<6 else 23,minCount=1,maxCount=1))
    save(path,b)

table('entities/spineback','entity',[('venom_spine',(1,3)),('cliff_silk',(1,2))])
table('entities/lantern_claw','entity',[('lantern_shell',(1,2)),('sea_salt',(1,2))])
table('entities/abyss_emperor','entity',[('primal_heart',1),('lantern_shell',(2,4)),('value_pearl',(3,6))])
table('entities/leafear','entity',[])
def tag(name,ids,kind='blocks'):
    file=ROOT/'minecraft/tags'/kind/name
    existing=read(file)['values'] if file.with_suffix('.json').exists() else []
    save(file,{'replace':False,'values':list(dict.fromkeys(existing+list(map(dw,ids))))})
tag('mineable/pickaxe',stones+stations)
tag('mineable/axe',wood)
tag('mineable/shovel',['relic_bed_'+layer for layer in LAYERS])
tag('climbable',['cave_rope'])
tag('logs_that_burn',['inverted_log'])
tag('planks',['inverted_planks'])
tag('logs_that_burn',['inverted_log'],'items')
tag('planks',['inverted_planks'],'items')
print('Expedition data ready. Recipes in total',len(list((D/'recipes').glob('*.json'))))

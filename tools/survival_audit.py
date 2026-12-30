"""Verify recipe supply chains for a new expedition, independent of creative tabs.

Only seed specific harvesting rules and the canonical gathering locations.
Follow the real block/entity loot tables, then take a fixed point over the
installed recipes. The result is a consistency audit, not a pathfinding proof.
Run after generating assets. The GameTests separately sample generated strata.
"""
from pathlib import Path
import argparse
import json
import re
from collections import Counter

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT/'src/main/resources'
DATA = RES/'data/deepwell'
JAVA = ROOT/'src/main/java/dev/deepwell'
LAYERS = ('rim','forest','fault','goblets','sea','city','vortex')

def read(file):
    return json.loads(file.read_bytes())

def code(name):
    return (JAVA/(name+'.java')).read_text('utf8')

def prove(condition, why):
    if not condition:
        raise ValueError(why)

def local(key):
    return key.split(':',1)[1]

def loot_items(item):
    if isinstance(item,list):
        for obj in item:
            yield from loot_items(obj)
    if isinstance(item,dict):
        if item.get('type')=='minecraft:item' and item.get('name','').startswith('deepwell:'):
            yield local(item['name'])
        for obj in item.values():
            yield from loot_items(obj)

def recipes():
    records={}
    folder=DATA/'recipes'
    unlocks=DATA/'advancements/recipes'
    prove({p.stem for p in folder.glob('*.json')}=={p.stem for p in unlocks.glob('*.json')},'Recipe/unlock mismatch')
    for file in sorted(folder.glob('*.json')):
        key=file.stem
        info=read(file)
        rewards=read(unlocks/file.name)['rewards']['recipes']
        prove(rewards==['deepwell:'+key],'Unlock '+key)
        output=info.pop('result')
        if isinstance(output,dict):
            output=output['item']
        inputs=set()
        for ingredient in list(info.get('key',{}).values())+info.get('ingredients',[])+([info['ingredient']] if 'ingredient' in info else []):
            if 'item' in ingredient and ingredient['item'].startswith('deepwell:'):
                inputs.add(local(ingredient['item']))
            else:
                prove(ingredient.get('item','').startswith('minecraft:') or ingredient.get('tag')=='minecraft:planks',
                      'Unreviewed ingredient '+str(ingredient))
        # One recipe here yields vanilla arrows. Its inputs still need proving.
        records[key]=(local(info['type']),inputs,local(output) if output.startswith('deepwell:') else output)
    return records

def build():
    table=recipes()
    bases={}
    def seed(item,source):
        prove((RES/'assets/deepwell/models/item'/(item+'.json')).exists(),'Missing item model '+item)
        bases.setdefault(item,source)
    def mined(block,want,where):
        data=read(DATA/'loot_tables/blocks'/(block+'.json'))
        prove(want in set(loot_items(data)),block+' cannot drop '+want)
        seed(want,where)
    byproduct=('pottery_shard','soft_fluff','cliff_silk','cup_dew','sea_salt','value_pearl','wellstar')
    for i,layer in enumerate(LAYERS):
        display=('一','二','三','四','五','六','七')[i]+'层'
        ore=layer+'_ore'
        mined(ore,ore,display+'矿石，精准采集')
        mined(ore,layer+'_raw',display+'矿石，普通镐')
        t=read(DATA/'loot_tables/blocks'/(ore+'.json'))['pools'][0]['entries'][0]
        prove(t['type']=='minecraft:alternatives' and 'minecraft:silk_touch' in json.dumps(t['children'][0]),'Silk '+ore)
        mined(layer+'_crag',layer+'_crag',display+'岩层')
        seed(byproduct[i],display+'遗物土，刷三次')
        seed(layer+'_imprint',display+'地标，主手拿纸')
        if i in (0,1,3):
            for k,plant in [('fruit','berry'),('mushroom','cap'),('leaf','herb')]:
                seed(layer+'_'+k,display+'成熟植株 '+layer+'_'+plant)
    for block,item,where in [
        ('echo_ore','echo_flake','岩层中的回声矿'),('prism_ore','prism','第四层起的矿脉'),
        ('inverted_log','inverted_log','二层倒悬林'),('baracocha_root','baracocha_root','三层横穴的根系'),
        ('hanging_ice','hanging_ice','五层悬冰'),('hot_sinter','hot_sinter','六层温泉边'),
        ('iron_slag','iron_slag','六层温泉铁渣'),('whorl_tissue','whorl_tissue','七层旋道的软组织'),
        ('whorl_rib','whorl_rib','七层旋道的肋骨')]:
        mined(block,item,where)
    sites={row['id'] for row in read(RES/'deepwell-site-fauna.json') if row['skill']!='lurefin'}
    for animal,drop in [('rim_gankimasu','gankimasu'),('rim_hammerbeak','hammerbeak_meat'),('forest_rohana','rohana_tail'),
                        ('forest_ottobasu','ottobasu_meat'),('fault_neritantan','neritantan_meat'),
                        ('goblets_orbpiercer','venom_spine'),('sea_hamashirama','hamashirama'),
                        ('city_daiokaburi','lantern_shell')]:
        prove(animal in sites and drop in set(loot_items(read(DATA/'loot_tables/entities'/(animal+'.json')))),
              'Unobtainable animal product '+drop)
        seed(drop,'生物掉落 '+animal)
    harvest=code('explore/CavePlant')
    terrain=code('world/NaturalSites')+code('world/Understory')
    for block,product,where in [('BUSH','lantern_berry','二层瀑布下游的发光灌木'),
            ('FRUIT_VINE','baracocha','三层根下挂果'),('NEST','dark_egg','四层高枝鸟巢'),
            ('WATER_CAP','water_mushroom','四层成熟水菇'),('THERMAL','mizoujack_egg','六层温泉旁的巢')]:
        prove('Catalog.'+block in terrain and 'Catalog.'+block in harvest,'Plant '+block)
        seed(product,where)
    prove('StrippableBlockRegistry.register(block("log"),block("stripped_log"))' in code('depth/Band'),'Axe stripping')
    prove('Catalog.HOT_EGG' in code('explore/FieldBlock'),'Hot spring egg')
    # Trace the by-products through actual interactions. The soup cannot be
    # made until the stick of miso is reachable in the ordinary crafting tree.
    pan=code('explore/PotBlock')
    for field in ('TROUT','SPICE','MISO','SAINONA','LIVER','RIKO_SOUP'):
        prove('Catalog.'+field in pan,'Missing fireside ingredient or product '+field)
    for field in ('FLOWER','SAINONA'):
        prove('Catalog.'+field in code('world/RimWalk'),'Missing bank plant '+field)
    prove('Catalog.SPICE' in harvest,'Missing eternal fruit')
    seed('eternal_fruit','瀑布边采成熟的永恒香')
    seed('sainona','采摘白穗的赛诺娜香草')
    prove('Catalog.PAVING' in code('world/LastDive') and 'Catalog.PRISM' in code('explore/OldPaving'),'Gallery deposit')
    seed('ritual_crystal','前线基地旧祭场，空手取下长满的结晶')
    pending={key:inputs for key,(_,inputs,_) in table.items()}
    known=set(bases)
    paths={}
    steps=[]
    while True:
        if {'gankimasu','eternal_fruit','sainona','miso_stick','expedition_pot'}<=known:
            known.update(('gankimasu_liver','riko_soup'))
            paths['gankimasu_liver']='在锅里做好鱼汤，用空碗盛出时一起收下'
            paths['riko_soup']='岸木鳟和永恒香果煮开，化开棒味噌，熄火再撒赛诺娜香草'
        if 'mizoujack_egg' in known:
            known.add('spring_egg')
            paths['spring_egg']='空前蜥蛋点水下喷口'
        for layer in LAYERS:
            if layer+'_log' in known:
                known.add(layer+'_stripped_log')
                paths[layer+'_stripped_log']='对原木使用斧头'
        now=[k for k,v in pending.items() if v<=known]
        if not now:break
        for key in now:
            pending.pop(key)
            out=table[key][2]
            paths.setdefault(out,key)
            known.add(out)
        steps.append(len(now))
    prove(not pending,'Missing sources '+str({k:sorted(v-known) for k,v in pending.items()}))
    for key in ('star_compass','red_whistle','black_whistle','mail_balloon','field_meter','ruin_chart','vortex_atlas','stone_lamp_hat','kelp_bait',
                'miso_gankimasu_liver','adjustment_lens','field_dressing'):
        prove(key in known,'Missing exploration tool '+key)
    prove(len(table)==845,'Recipe coverage '+str(len(table)))
    return dict(recipes=len(table),sources=bases,made=paths,rounds=steps,
                types=Counter(v[0] for v in table.values()),
                scope='假定原版材料可得。按掉落表和已列出的采集方式推导配方，不证明每个种子都有畅通路线。')

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output',type=Path)
    opts=parser.parse_args()
    data=build()
    if opts.output:
        opts.output.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n','utf8')
    print(data['recipes'],'recipes reachable in rounds',data['rounds'],dict(data['types']))

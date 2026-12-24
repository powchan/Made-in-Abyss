"""Version 2 index. Catalog, recipes, models and strings come from the same game JAR."""
from lib import *
from data import ingredient as parse_ingredient
from collections import defaultdict
from functools import lru_cache
by_id={}
wild={}
species={}
eggs={}
regions={}
labels={'food':'植物与料理','station':'探窟设备','stone':'石作与矿石','wood':'林木与木作','gear':'武器与装备',
        'field':'遗物土与效果','materials':'原料与兽材','tools':'探窟工具','ruins':'遗迹与机关','eggs':'刷怪蛋'}
tables={'crafting_shaped':'工作台','crafting_shapeless':'工作台','stonecutting':'切石机','smelting':'熔炉','blasting':'高炉','campfire_cooking':'营火','smoking':'烟熏炉'}
halls=['hall-'+s for s in layer_ids]
# Entity and block registries are separate. Keep both the warning lamp and the stag searchable.
def mobpage(raw):return 'entity-'+raw if raw in newids else raw
def bandkey(i,k):return layer_ids[i]+'_'+k
def local(i,k,short=''):return link(bandkey(i,k),short)
def page_layer(i):return roman[i]+' '+titles[layer_ids[i]]
def classify(b,k):
    ty=b['blocks'].get(k) or b['items'].get(k)
    if k.endswith('_spawn_egg'):return 'eggs'
    if k in 'prize arm token'.split() or ty in ('rune','device','switch'):return 'ruins'
    if k in 'herb berry cap fruit leaf mushroom tea skewer meal ration'.split():return 'food'
    if k in 'binding sword pickaxe axe hoe shovel helmet chestplate boots leggings'.split():return 'gear'
    if k in ('thorn','jet','nest'):return 'station'
    if k in b['blocks']:
        if k in list(b['blocks'])[:16]:return 'wood'
        return 'stone'
    return 'materials'
def faces(ty):
    if ty=='stairs':return [(0,0,0,16,8,16),(0,8,0,16,16,8)]
    if ty=='slab':return [(0,0,0,16,8,16)]
    if ty=='wall_inventory':return [(1,0,4,7,16,12),(10,0,4,16,16,12),(7,0,5,10,13,11)]
    if ty=='fence_inventory':return [(2,0,6,6,16,10),(10,0,6,14,16,10),(6,5,7,10,7,9),(6,11,7,10,13,9)]
    if ty=='template_fence_gate':return [(0,3,7,2,16,9),(14,3,7,16,16,9),(2,6,7,14,8,9),(2,12,7,14,14,9),(7,6,7,9,14,9)]
    if 'trapdoor' in ty:return [(0,0,0,16,3,16)]
    if 'pressure_plate' in ty or ty=='carpet':return [(0,0,0,16,1,16)]
    if 'button' in ty:return [(4,5,4,12,10,11)]
    return [(0,0,0,16,16,16)]
@lru_cache(None)
def tex(path):
    return inline(z.read(a+'textures/'+path.split(':')[-1]+'.png'))
def modelof(key):
    o=j(a+'models/item/'+key+'.json')
    if key.endswith('_spawn_egg'):return
    if 'textures' in o:
        icons[key]=tex(o['textures']['layer0']);return
    obj=j(a+'models/'+o['parent'].split(':')[-1]+'.json')
    t=obj['textures']
    side=t.get('side') or t.get('texture') or t.get('wall') or t.get('all') or t.get('top') or t.get('wool')
    assert side,(key,t)
    top=t.get('top') or t.get('end') or side
    for q in (side,top):icons[q]=tex(q)
    boxes=faces(obj['parent'].split('/')[-1])
    models[key]=[[list(v[:3]),list(v[3:]),top,side,side] for v in boxes]
def expand(inv,cat,recipe_group):
    colors=['8ee2a0','56d9b0','f0a56f','ed98c5','80d4ff','f8cb69','c6a2ff']
    titles.update(ruins='七座遗迹与工坊',equipment='装备与野炊',habitat='植被与矿脉',rewards='遗迹珍宝与首领武器')
    sections.insert(1,('深入七层',[('ruins','layers'),('habitat','compass'),('equipment','box'),('rewards','gem')]))
    for k in ['field_journal','ruin_chart']:
        inv.append(k);cat[k]='tools';modelof(k)
    for i,b in enumerate(bands):
        titles[halls[i]]=b['hall'][0]
        for k in list(b['blocks'])+list(b['items'])+[a['skill']+'_spawn_egg' for a in b['animals'][:-1]]:
            name=bandkey(i,k)
            by_id[name]=(i,k)
            cat[name]=classify(b,k)
            inv.append(name)
            regions[name]=i
            modelof(name)
        for a0 in b['animals']:
            raw=a0['id']
            k=mobpage(raw)
            a0['name_id']=raw
            a0['id']=k
            titles[k]=cn['entity.deepwell.'+raw]
            english[k]=en['entity.deepwell.'+raw]
            if raw!=k:
                titles[raw]=names[raw]=cn['block.deepwell.'+raw]
                english[raw]=en['block.deepwell.'+raw]
            species[k]=(i,a0)
            creatures.append(k)
            regions[k]=i
            wild[bandkey(i,a0['reward'])]=k
            if a0['slot']!=8:eggs[raw+'_spawn_egg']=['#'+a0['tint'],'#'+colors[i]]
        regions[halls[i]]=i
    allids.extend(sorted(newids))
    for k,r in allrecipes.items():
        if k in recipes:continue
        mode=r['type'].split(':')[-1]
        dest=outname(r);slots=[None]*9
        if 'ingredients' in r:
            for i,t in enumerate(r['ingredients']):slots[i]=parse_ingredient(t)
        elif 'ingredient' in r:slots[4]=parse_ingredient(r['ingredient'])
        else:
            pat=r['pattern']
            for y,row in enumerate(pat):
                for x,c in enumerate(row):
                    if c!=' ':slots[3*(y+(3-len(pat))//2)+x+(3-len(row))//2]=parse_ingredient(r['key'][c])
        cnt=r['result'].get('count',1) if isinstance(r['result'],dict) else r.get('count',1)
        recipes[k]=dict(out=dest,slots=slots,free='ingredients' in r,mode=mode,count=cnt,seconds=r.get('cookingtime',0)//20,
            cost=dict(Counter(x for x in slots if x)))
        recipe_group[k]=('stonecutting' if mode=='stonecutting' else 'cook' if mode in ('smoking','campfire_cooking') or dest.endswith('_meal') else
           'ore' if mode in ('smelting','blasting') else dict(gear='gear',ruins='ruins',food='supply',tools='start',materials='supply',station='upgrade').get(cat[dest],'build'))
    assert set(newids)==set(by_id)|{'field_journal','ruin_chart'}
    assert set(allrecipes)==set(recipes)
    assert len(set(inv))==len(inv)==819
    assert len(creatures)==67
    assert len(eggs)==56
def photo_update():
    extra=ROOT/'.cache/wiki-v2-photos'
    if draft:
        for f in sorted(extra.glob('*.jpg')):shots[f.stem]=inline(f.read_bytes(),'jpeg')
    need={prefix+str(i+1) for i in range(7) for prefix in ('hall-','node-','post-')}
    need.update(f'fauna-{i+1}-{k}' for i in range(7) for k in (1,2,3))
    need.update(['journal-0','journal-62','seven-sets'])
    for n in need-set(shots):
        if draft:shots[n]=shots['04-fauna']
        else:raise ValueError('Required production capture absent: '+n)
def tip(k):
    return cn.get('block.deepwell.'+k+'.tip') or cn.get('item.deepwell.'+k+'.tip','')
def intercept(key,summary=None,before='',after='',icon=None,keywords=''):
    pg=pages[key];pg['body']=before+pg['body']+after
    if summary is not None:pg['summary']=rich(summary)
    if icon:pg['icon']=icon
    pg['tags']+=' '+keywords
    pg['text']=re.sub(r'\s+',' ',unescape(re.sub(r'<[^>]*>',' ',pg['summary']+' '+pg['body']))).strip()

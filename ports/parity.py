"""Verify gameplay data equivalence in the final mod files.

Decode the old and new data formats independently of the packer. Do not use
port_data.adapt here. A packer regression should not change the expected data.
"""
from __future__ import annotations
from collections import Counter
from pathlib import Path
import json,re,zipfile

from bundle import OUT,ROOT
from functools import lru_cache
from catalog import identity,pairs
from fetch import digest


def require(test,detail):
    if not test:raise ValueError(detail)


def ingredient(obj):
    if isinstance(obj,str):
        return obj
    if isinstance(obj,list):
        return [ingredient(option) for option in obj]
    if set(obj)=={'tag'}:
        return '#'+obj['tag']
    if set(obj)=={'item'}:
        return obj['item']
    raise ValueError(f'Unrecognized ingredient {obj}')


def canonical(obj,legacy):
    raw=dict(obj)
    if 'key' in raw:
        raw['key']={k:ingredient(v) for k,v in raw['key'].items()}
    for field in ('ingredient','ingredients'):
        if field in raw:raw[field]=ingredient(raw[field])
    result=raw.pop('result')
    if isinstance(result,str):
        name=result
        quantity=raw.pop('count',1)
    else:
        result=dict(result)
        name=result.pop('id' if 'id' in result else 'item')
        quantity=result.pop('count',1)
        require(not result,('Unexpected result data',result))
    require(isinstance(quantity,int) and quantity>0,('Bad count',name))
    if legacy and name=='deepwell:brush':name='minecraft:brush'
    raw['output']=[name,quantity]
    return raw


def advancements(obj):
    # Some predicates now encode a one-item list as a single registry ID.
    if isinstance(obj,list):return [advancements(x) for x in obj]
    if not isinstance(obj,dict):return obj
    return {k:([v] if k=='items' and isinstance(v,str) else advancements(v)) for k,v in obj.items()}


def references(node):
    if isinstance(node,list):
        for child in node:yield from references(child)
    if not isinstance(node,dict):return
    for k,v in node.items():
        if k in ('parent','model') and isinstance(v,str) and v.startswith('deepwell:'):
            yield 'models/'+v.split(':',1)[1]+'.json'
        elif k=='textures' and isinstance(v,dict):
            for tex in v.values():
                if isinstance(tex,str) and tex.startswith('deepwell:'):
                    yield 'textures/'+tex.split(':',1)[1]+'.png'
        elif isinstance(v,(dict,list)):yield from references(v)


def normalize_loot(obj):
    """Unify the two predicate formats without changing drop counts or odds."""
    if isinstance(obj,list):
        return [normalize_loot(v) for v in obj]
    if not isinstance(obj,dict):return obj
    value={k:normalize_loot(v) for k,v in obj.items()}
    if value.get('condition')=='minecraft:alternative':
        value['condition']='minecraft:any_of'
    if value.get('condition')=='minecraft:match_tool':
        pred=value['predicate']
        if isinstance(pred.get('items'),str):
            pred['items']=[pred['items']]
        if 'predicates' in pred:
            subs=pred['predicates']
            if 'minecraft:enchantments' in subs:
                rules=subs.pop('minecraft:enchantments')
                require('enchantments' not in pred,'Ambiguous enchantment predicate')
                for rule in rules:rule['enchantment']=rule.pop('enchantments')
                pred['enchantments']=rules
                if not subs:del pred['predicates']
    return value


def messages(z,keys,items,legacy):
    en,zh=[json.loads(z.read('assets/deepwell/lang/'+s+'.json')) for s in ('en_us','zh_cn')]
    require(en.keys()==zh.keys(),'Translation IDs differ')
    for k,v in en.items():
        require(v.strip() and zh[k].strip() and v.count('%s')==zh[k].count('%s'),k)
    for path in keys:
        if path.startswith('assets/deepwell/blockstates/'):
            require('block.deepwell.'+Path(path).stem in zh,path)
    for item in items:
        require('item.deepwell.'+item in zh or 'block.deepwell.'+item in zh,item)
    if legacy:
        for table,word in [(zh,'探窟刷'),(en,'Excavation Brush')]:
            require(table.pop('item.deepwell.brush')==word and word in table['deepwell.dig.hint'],word)
            del table['deepwell.dig.hint']
    else:
        require('原版刷子' in zh.pop('deepwell.dig.hint'),'brush hint')
        require('brush' in en.pop('deepwell.dig.hint'),'brush hint')
    return {'zh_cn':zh,'en_us':en}


@lru_cache(maxsize=1)
def expected_ids():
    source=ROOT/'src/main/resources/data'
    loot=source/'deepwell/loot_tables'
    tags=source/'minecraft/tags'
    tables={p.relative_to(loot).with_suffix('').as_posix() for p in loot.rglob('*.json')}
    labels=set()
    for path in tags.rglob('*.json'):
        kind,sub=path.relative_to(tags).with_suffix('').as_posix().split('/',1)
        labels.add(kind.removesuffix('s')+'/'+sub)
    counts=Counter(k.split('/')[0] for k in tables)
    require(counts=={'blocks':529,'entities':96} and len(labels)==48,(counts,len(labels)))
    return tables,labels


def read(row):
    jar=OUT/row['filename']
    require(digest(jar,'sha256')==row['sha256'],jar.name)
    legacy=row['game'].startswith('1.19')
    with zipfile.ZipFile(jar) as z:
        keys=set(z.namelist())
        require(len(keys)==len({k.casefold() for k in keys})==len(z.namelist()),'Archive name collision')
        rc,ac,loot,tags,repair={},{},{},{},{}
        assets=set()
        items={Path(k).stem for k in keys if k.startswith('assets/deepwell/models/item/') and k.endswith('.json')}
        for k in z.namelist():
            if not k.endswith('.json'):continue
            table=re.fullmatch(r'data/deepwell/loot_tables?/(.+)\.json',k)
            tag=re.fullmatch(r'data/minecraft/tags/(block|entity_type|item)s?/(.+)\.json',k)
            if table:
                require(table[1] not in loot,k)
                loot[table[1]]=normalize_loot(json.loads(z.read(k)))
            if tag:
                name=tag[1]+'/'+tag[2]
                require(name not in tags,k)
                tags[name]=json.loads(z.read(k))
            if k.startswith('data/deepwell/tags/item/repair/'):
                repair[Path(k).stem]=json.loads(z.read(k))
            if re.match(r'^data/deepwell/recipes?/',k):
                name=Path(k).stem
                require(name not in rc,k)
                data=json.loads(z.read(k))
                recipe=canonical(data,legacy)
                for identifier in re.findall(r'(?<!#)deepwell:([a-z0-9_]+)',json.dumps(recipe)):
                    require(identifier in items,(jar.name,k,identifier))
                rc[name]=recipe
            if re.match(r'^data/deepwell/advancements?/recipes/',k):
                name=Path(k).stem
                require(name not in ac,k)
                record=json.loads(z.read(k))
                require(record['rewards']['recipes']==['deepwell:'+name],(jar.name,k))
                ac[name]=advancements(record)
            if k.startswith(('assets/deepwell/models/','assets/deepwell/blockstates/','assets/deepwell/items/')):
                for ref in references(json.loads(z.read(k))):
                    require('assets/deepwell/'+ref in keys,(jar.name,k,ref))
                    assets.add(ref)
        translated=messages(z,keys,items,legacy)
        loot_ids,tag_ids=expected_ids()
        for kind,expected,observed in [('loot',loot_ids,loot.keys()),('tag',tag_ids,tags.keys())]:
            require(observed==expected,(jar.name,kind,'unexpected or missing',sorted(expected^observed)[:5]))
        layers='rim forest fault goblets sea city vortex'.split()
        split_equipment=tuple(map(int,row['game'].split('.')))>=(1,21,2)
        require(repair==({k:{'values':['deepwell:'+k+'_ingot']} for k in layers} if split_equipment else {}),jar.name+' repair tags')
        require(rc.keys()==ac.keys(),jar.name+' missing unlock')
        info=dict(game=row['game'],loader=row['loader'],filename=jar.name,sha256=row['sha256'],
                  recipes=len(rc),unlocks=len(ac),referenced_models_and_textures=len(assets),
                  loot_tables=len(loot),vanilla_tags=len(tags),repair_tags=len(repair),
                  translations_per_language=len(translated['zh_cn'])+1+int(legacy))
        if legacy:
            recipe=rc.pop('field_brush')
            require(recipe==dict(type='minecraft:crafting_shaped',pattern=['F','C','S'],
                    key={'F':'minecraft:feather','C':'minecraft:copper_ingot','S':'minecraft:stick'},
                    output=['minecraft:brush',1]),'Incorrect legacy brush')
            ac.pop('field_brush')
        require(len(rc)==832,jar.name)
        return (rc,ac,loot,tags,translated),info


def verify(rows):
    base=next(r for r in rows if r['game']=='1.20.4' and r['loader']=='fabric')
    expected,_=read(base)
    report=[]
    for row in rows:
        current,info=read(row)
        for index,section in enumerate(('recipe','unlock','loot','tag','language')):
            candidates=expected[index].keys()|current[index].keys()
            diff=sorted(k for k in candidates if expected[index].get(k)!=current[index].get(k))
            require(not diff,(row['filename'],section,diff[:5]))
        report.append(info)
    return dict(reference=base['filename'],common_recipes=len(expected[0]),
                types=Counter(x['type'] for x in expected[0].values()),checked=report)


if __name__=='__main__':
    results=verify([identity(v,l) for v,l in pairs()])
    print(len(results['checked']),'archives',sum(row['recipes'] for row in results['checked']),
          'recipes and unlocks verified. Common recipes:',results['common_recipes'])
    print(dict(results['types']))
    print(sum(row['loot_tables'] for row in results['checked']),'loot tables,',
          sum(row['translations_per_language'] for row in results['checked']),'pairs of translations')

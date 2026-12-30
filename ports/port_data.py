"""Translate the same recipe, loot and world-generation data to each game's codecs."""
import json,re

RETIRED_RECIPES=('calling_bell','relay','deep_relay','star_chime')+tuple(
    layer+'_'+key for layer in ('rim','forest','fault','goblets','sea','city','vortex')
    for key in ('altar','arm','trophy','token_hunt','token_forage'))
# No meal or infusion recipe may refer to a plant absent from current terrain.
RETIRED_COOKERY=tuple(layer+'_'+k for layer in ('fault','sea','city','vortex')
                       for k in ('tea','skewer','ration','meal_furnace','meal_smoker','meal_fire'))+('vortex_nest',)
RETIRED_RECIPES+=RETIRED_COOKERY
RETIRED_BOSSES=('rim_chimes','forest_choir','fault_cyclone','goblets_bloomstorm','sea_undertow',
                'city_balance','vortex_orbit','abyss_emperor')

# The appended positions are saved in each explorer's bitset. Do not sort by name.
SITE_IDS=('forest_carrion','goblets_orbpiercer','sea_lurefin','city_weaver','city_cook',
          'city_turbinid','rim_crimsonjaw','city_mist',
          'rim_hammerbeak','rim_gankimasu','rim_gokouge','forest_rohana',
          'forest_ottobasu','forest_inbyo','fault_madokajack','fault_neritantan',
          'goblets_takeguma','goblets_onitsuchibashi','goblets_kuongatari','sea_kassyogashira',
          'sea_hamashirama','city_mizoujack','vortex_abductor','city_yadone',
          'city_daiokaburi','rim_sakawatari','fault_amakagame','sea_edusan','city_local',
          'vortex_tidebird','goblets_springfish')

def site_profiles(data):
    profiles=sorted(json.loads(data),key=lambda a:a['slot'])
    if [(a['slot'],a['id']) for a in profiles]!=list(enumerate(SITE_IDS,9)):
        raise ValueError('Unexpected species in saved journal slots 67–97')
    for a in profiles:
        if a['id']!=a['layer']+'_'+a['skill'] or not re.fullmatch('[0-9a-fA-F]{6}',a['tint']):
            raise ValueError('Invalid site species or tint: '+a['id'])
    return profiles

def ingredient(entry):
    if isinstance(entry,str): return entry
    if isinstance(entry,list): return [ingredient(v) for v in entry]
    if set(entry)=={'item'}:return entry['item']
    if set(entry)=={'tag'}:return '#'+entry['tag']
    raise ValueError('Unrecognized recipe ingredient '+repr(entry))

def item_predicate(node):
    if not isinstance(node,dict):return
    if isinstance(node.get('items'),list) and len(node['items'])==1:
        node['items']=node['items'][0]
    if 'enchantments' in node:
        old=node.pop('enchantments')
        for enchant in old:enchant['enchantments']=enchant.pop('enchantment')
        node.setdefault('predicates',{})['minecraft:enchantments']=old

def loot(node):
    if isinstance(node,dict):
        if node.get('condition')=='minecraft:match_tool':
            item_predicate(node['predicate'])
        for v in node.values():loot(v)
    elif isinstance(node,list):
        for v in node:loot(v)

def adapt(path,data,release,encode):
    if not path.startswith('data/') or not path.endswith('.json'):return path,data
    if '/recipes/' in path and '/advancements/' not in path:
        obj=json.loads(data)
        result=obj['result']
        if isinstance(result,str):result={'id':result}
        else:result['id']=result.pop('item')
        if 'count' in obj:result['count']=obj.pop('count')
        obj['result']=result
        if release>=(1,21,2):
            if 'ingredient' in obj:obj['ingredient']=ingredient(obj['ingredient'])
            if 'ingredients' in obj:obj['ingredients']=ingredient(obj['ingredients'])
            if 'key' in obj:obj['key']={k:ingredient(v) for k,v in obj['key'].items()}
        data=encode(obj)
    elif '/advancements/' in path:
        obj=json.loads(data)
        for trigger in obj.get('criteria',{}).values():
            for pred in trigger.get('conditions',{}).get('items',[]): item_predicate(pred)
        data=encode(obj)
    elif '/loot_tables/' in path and b'match_tool' in data:
        obj=json.loads(data)
        loot(obj)
        data=encode(obj)
    elif '/worldgen/biome/' in path and release>=(1,21,2):
        obj=json.loads(data)
        # Carver stages merged in 1.21.2. The abyss generator carves its own terrain.
        if obj.get('carvers')!={}:raise ValueError('Expected no vanilla carvers in '+path)
        obj['carvers']=[]
        data=encode(obj)
    elif '/dimension_type/' in path:
        obj=json.loads(data)
        spawn=obj['monster_spawn_light_level']
        if 'value' in spawn:spawn.update(spawn.pop('value'))
        data=encode(obj)
    if release>=(1,21,0):
        # Change the data-pack directory only. Nested identifiers (e.g.
        # advancement/recipes/*, or loot_table/blocks/*) keep their old paths.
        parts=path.split('/')
        i=3 if parts[2]=='tags' else 2
        parts[i]={'recipes':'recipe','advancements':'advancement','loot_tables':'loot_table',
                  'blocks':'block','items':'item','entity_types':'entity_type'}.get(parts[i],parts[i])
        path='/'.join(parts)
    return path,data


def equipment(base,release,encode):
    # Vanilla 1.21.2 split equipment assets from armor materials.
    bands=json.loads((base/'deepwell-depths.json').read_bytes())
    strata=(base.parent/'java/dev/deepwell/world/Stratum.java').read_text('utf8')
    colors={name:int(value,16) for name,value in re.findall(r'\("(\w+)", "[IV]+", 0x(\w+)\)',strata)}
    eggs={'leafear':(0xb5cc7c,0x6a513e),'spineback':(0x7c4957,0xffcfb2),'lantern_claw':(0x316b83,0xf2bb69)}
    for animal in site_profiles((base/'deepwell-site-fauna.json').read_bytes()):
        eggs[animal['id']]=(int(animal['tint'],16),colors[animal['layer']])
    for band in bands:
        layer=band['id']
        for animal in band['animals']:
            if animal['slot']!=8:eggs[animal['id']]=int(animal['tint'],16),colors[layer]
        yield f'data/deepwell/tags/item/repair/{layer}.json',encode({'values':['deepwell:'+layer+'_ingot']})
        parts=['humanoid','humanoid_leggings']
        path='equipment' if release>=(1,21,4) else 'models/equipment'
        yield f'assets/deepwell/{path}/{layer}.json',encode({'layers':{
            part:[{'texture':'deepwell:'+layer}] for part in parts}})
        for i,part in enumerate(parts,1):
            png=base/f'assets/deepwell/textures/models/armor/{layer}_layer_{i}.png'
            yield f'assets/deepwell/textures/entity/equipment/{part}/{layer}.png',png.read_bytes()
    # The lamp hat shares the rim repair tag, not its armor texture.
    extra='stone_lamp_hat'
    yield f'assets/deepwell/{path}/{extra}.json',encode({'layers':{'humanoid':[{'texture':'deepwell:'+extra}]}})
    yield f'assets/deepwell/textures/entity/equipment/humanoid/{extra}.png',(base/f'assets/deepwell/textures/models/armor/{extra}_layer_1.png').read_bytes()
    models=base/'assets/deepwell/models/item'
    expected={k+'_spawn_egg' for k in eggs}
    actual={f.stem for f in models.glob('*_spawn_egg.json')}
    if len(eggs)!=59+len(SITE_IDS) or expected!=actual:
        raise ValueError(f'Mismatched egg models or tints ({len(eggs)} species): {sorted(actual^expected)}')
    if release>=(1,21,4):
        # A model no longer registers an item definition. Egg colors moved to the client.
        for f in sorted(models.glob('*.json')):
            ident=f.stem
            model={'type':'minecraft:model','model':'deepwell:item/'+ident}
            if ident.endswith('_spawn_egg'):
                palette=eggs[ident.removesuffix('_spawn_egg')]
                model['tints']=[{'type':'minecraft:constant','value':n-0x1000000} for n in palette]
            yield f'assets/deepwell/items/{ident}.json',encode({'model':model})

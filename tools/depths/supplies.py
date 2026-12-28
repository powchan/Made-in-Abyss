"""Use the present expedition's ecological materials. Old item IDs remain readable."""
from makers import recipe
REGIONS=('rim','forest','fault','goblets','sea','city','vortex')
# An excavation/plant source and an alternate (not necessarily lethal) source.
FASTENINGS=(
    ('pottery_shard','minecraft:flint'),
    ('soft_fluff','rohana_tail'),
    ('cliff_silk','baracocha_root'),
    ('cup_dew','venom_spine'),
    ('sea_salt','venom_spine'),
    ('value_pearl','lantern_shell'),
    ('wellstar','cliff_silk'),
)
# Keep settled food and drink only where those crops really grow.
FARMS={0,1,3}
BAIT=('rim_fruit','forest_fruit','baracocha','goblets_fruit','minecraft:kelp','baracocha',None)
WEFT={2:'baracocha_root',4:'sea_salt',5:'hot_sinter',6:'whorl_tissue'}
SPINES={2:'minecraft:flint',4:'hanging_ice',5:'iron_slag',6:'whorl_rib'}

def add(i):
    layer=REGIONS[i]
    def key(s):return layer+'_'+s
    def craft(n,count,ingredients,pattern=None,suffix=''):
        recipe(key(n)+suffix,key(n),count,ingredients,pattern)
    from makers import data, dw
    # Seven ore blocks have both ore and raw metal smelting recipes. Only
    # the silk-touch branch can return the actual block to the inventory.
    raw={'type':'minecraft:item','name':dw(key('raw')),'functions':[{'function':'minecraft:explosion_decay'}]}
    silk={'type':'minecraft:item','name':dw(key('ore')),'conditions':[{
        'condition':'minecraft:match_tool','predicate':{
            'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}]}
    alternatives={'type':'minecraft:alternatives','children':[silk,raw]}
    data('loot_tables/blocks/'+key('ore'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[alternatives]}]})
    for suffix,part in zip(('_forage','_hunt'),FASTENINGS[i]):
        craft('binding',2,[key('ingot'),key('ingot'),key('fiber'),part],suffix=suffix)
    # Dress an oak log with local fibre. Timber is renewable even when
    # the expedition keeps an observatory or the village fully intact.
    craft('log',1,['minecraft:oak_log',key('fiber')],suffix='_clad')
    if i in FARMS:
        craft('fiber',3,[key('leaf'),key('mushroom')])
        craft('tea',1,[key('leaf'),key('fruit'),'minecraft:glass_bottle'])
        wind=key('leaf')
        spike=key('mushroom')
    else:
        craft('fiber',3,[WEFT[i],'minecraft:string'])
        wind=key('fiber')
        spike=SPINES[i]
    craft('jet',2,[key('ingot'),key('crag'),wind],[' B ','ACA',' B '])
    craft('thorn',2,[spike,key('rubble')],['A','B'])
    if BAIT[i]:
        craft('nest',1,[key('planks'),key('fiber'),BAIT[i]],['ABA','ACA','AAA'])

def retired():
    for i,prefix in enumerate(REGIONS):
        if i not in FARMS:
            for k in ('tea','skewer','ration','meal_furnace','meal_smoker','meal_fire'):
                yield prefix+'_'+k
    yield 'vortex_nest'

if __name__=='__main__':
    for i in range(7):add(i)

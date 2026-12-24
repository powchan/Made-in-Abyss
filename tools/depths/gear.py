"""Equipment, provisions and gathering options. All output under deepwell."""
from makers import *
bonus=B.parse("""
深渊套装 · 饱食度不低于 14 时，在地面赶路获得速度。|Abyss set · Walk faster on solid ground with 14 or more hunger points.
深渊套装 · 潜行令普通深渊猎手更难发现你。离得过近仍会被发现。|Abyss set · Sneak past common hunters unless very close.
深渊套装 · 下落时潜行张开滑翼，获得短暂缓降。|Abyss set · Sneak while falling to spread gliding vanes.
深渊套装 · 每秒清除中毒，仍会承受直接伤害。|Abyss set · Cleanse poison every second. Direct damage still applies.
深渊套装 · 头部没入水中时补氧，减轻冻结。|Abyss set · Refill air while submerged and resist freezing.
深渊套装 · 副手持有价值珠时获得急迫Ⅱ。|Abyss set · Gain Haste II while carrying a value pearl in your offhand.
深渊套装 · 潜行解除漂浮并压低坠速。仍会受上升负荷影响。|Abyss set · Crouch to cancel levitation and brake a fall. Does not cancel ascent strain.
""")
edge=B.parse("""
命中敌怪为它标上 6 秒发光轮廓。|A hit outlines a hostile for 6 s.
命中正在蓄力的普通深渊猎手可打断它，受打断抗性限制。|Interrupt a charging common hunter on hit. Respects stagger immunity.
腾空命中敌怪时将它额外击退。|Airborne hits knock hostiles farther back.
命中敌怪使其中毒 4 秒。|Poison a hostile for 4 s on hit.
命中敌怪积累冻结并使其短暂迟缓。|Chill a hostile and slow it briefly.
命中敌怪令它暂时虚弱，抢出换装备的时间。|Weaken a hostile on hit, buying time to switch equipment.
命中敌怪使其短暂漂浮。深渊首领免疫此效果。|Briefly lift a hostile on hit. Elders are immune.
""")
meals=B.parse("""
风铃果脯|Candied Bellberry|铃穗菇串|Bellberry Skewer|烟熏菇串|Smoked Bellberry Skewer|速度 45 秒|Speed for 45 s
倒蜜糖块|Pitcher Candy|蜜渍菌串|Honey Cap Skewer|炭烤蜜菌串|Glazed Honey Cap Skewer|夜视 90 秒|Night Vision for 90 s
崖枣干|Dried Cliff Date|伞菌枣串|Glider Date Skewer|风烤伞菌串|Roasted Glider Skewer|跳跃提升Ⅱ 45 秒|Jump Boost II for 45 s
蜜莲果饼|Lotus Cake|孔雀蜜串|Lotus Cap Skewer|炙莲菌串|Grilled Lotus Skewer|生命恢复Ⅱ 8 秒|Regeneration II for 8 s
盐梅饭团|Brine Plum Roll|冰伞梅串|Brine Cap Skewer|盐烤冰伞串|Salted Frost Skewer|海豚的恩惠 45 秒|Dolphin’s Grace for 45 s
琉璃麦饼|Amber Biscuit|金穗菌串|Golden Grain Skewer|焦糖金穗串|Caramel Grain Skewer|伤害吸收Ⅱ 90 秒|Absorption II for 90 s
归光果糖|Luminous Candy|星瞳菌串|Starberry Skewer|流星菌串|Meteor Skewer|抗性提升 45 秒|Resistance for 45 s
""")
# Mining tier, tool life, speed, damage bonus, enchanting, armor life factor, defense by slot, toughness, knockback
materials=[
(2,318,6.1,2,17,15,[2,5,4,2],0,0),
(2,442,6.9,2,20,18,[2,6,5,2],0,0),
(2,762,7.7,2.5,13,23,[2,6,5,3],.5,.03),
(3,1048,8.0,3,17,27,[3,7,5,3],1,0),
(3,1360,8.2,3,15,30,[3,7,6,3],1.5,.04),
(3,1250,9.5,3.5,24,28,[3,8,6,3],1.5,.05),
(4,1976,9.2,4,16,36,[3,8,6,3],3,.1)
]
def add(i,band):
    m=B.metal[i];g=meals[i];id=band['id']
    keys='tier uses speed attack enchant factor defense toughness knockback'.split()
    band['gear']=dict(zip(keys,materials[i]))
    def k(key):return id+'_'+key
    def item(n,kind,pair,hint=None,held=False):
        band['items'][n]=kind
        generated(k(n),*pair,hint,held)
    def make(out,n,source,pattern=None,suffix='',method='crafting'):
        recipe(k(out)+suffix,k(out),n,[a[1:] if a.startswith('@') else a if ':' in a else k(a) for a in source.split()],pattern,method)
    item('binding','base',lbl(m,'绑件','Fitting'))
    # Either channel produces two fittings. Every local fauna material also has a use in call seals.
    make('binding',2,'ingot ingot fiber wild_coat',suffix='_forage')
    make('binding',2,'ingot ingot fiber wild_fang',suffix='_hunt')
    for part,cn,en,pattern in [
        ('helmet','头盔','Helmet',['ABA','A A']),
        ('chestplate','胸甲','Chestplate',['A A','ABA','AAA']),
        ('leggings','护腿','Leggings',['ABA','A A','A A']),
        ('boots','靴子','Boots',['A A','B B'])]:
        item(part,'armor',lbl(m,cn,en),bonus[i])
        tag(k(part),'trimmable_armor',what='items')
        make(part,1,'ingot binding',pattern)
    for kind,cn,en,pattern in [
        ('sword','剑','Sword',['A','B','C']),
        ('pickaxe','镐','Pickaxe',['ABA',' C ',' C ']),
        ('axe','斧','Axe',['AB','AC',' C']),
        ('hoe','锄','Hoe',['AB',' C',' C']),
        ('shovel','锹','Shovel',['A','B','B'])]:
        item(kind,'tool',lbl(m,cn,en),edge[i] if kind=='sword' else None,True)
        tag(k(kind),kind+'s',what='items')
        if kind=='shovel':make(kind,1,'binding minecraft:stick',pattern)
        else:make(kind,1,'ingot binding minecraft:stick',pattern)
    item('ration','ration',g[0:2],('干粮 · 恢复 5 点饥饿值，进食较快。','Ration · Eat quickly and restore 5 hunger.'))
    item('skewer','tip',g[2:4],('用营火、烟熏炉或熔炉烤熟。','Cook on a campfire, in a smoker or furnace.'))
    item('meal','meal',g[4:6],('恢复 9 点饥饿值，'+g[6]+'。','Restore 9 hunger. '+g[7]+'.'))
    make('ration',2,'fruit fruit minecraft:wheat minecraft:sugar')
    make('skewer',1,'fruit mushroom leaf minecraft:stick')
    make('meal',1,'skewer',suffix='_furnace',method='smelting')
    make('meal',1,'skewer',suffix='_smoker',method='smoking')
    make('meal',1,'skewer',suffix='_fire',method='campfire_cooking')

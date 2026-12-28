"""Equipment, provisions and gathering options. All output under deepwell."""
from makers import *
bonus=[["穿齐四件，细丝绊不住脚。踩到触毛仍会惊动后光牙。","The full set prevents snare slowness. Stepping on a thread still alerts its owner."],["穿齐四件，潜行时猎手要靠近些才能发现你。","Wear all four pieces and sneak to stay out of a hunter’s sight a little longer."],["穿齐四件，踩进诱捕植物也能慢慢往外挪。别在里面逗留。","The full set makes it easier to escape a pitcher. It can still hurt you."],["穿齐四件，兽毒的持续时间减半。已经中的毒要另行处理。","The full set halves the duration of new venom attacks. It cannot cure existing poison."],["穿齐四件可减轻冻结。潜水前记得找好换气点。","The full set slows freezing. Plan a place to surface before diving."],["穿齐四件，铁雨伤害减半。先找屋檐。","The full set halves iron rain damage. Look for a roof."],["穿齐四件，踩中气孔后的眩晕时间减半。上升前仍要献上遗物。","The full set halves vertigo from a vent. You still need an offering before climbing."]]
edge=[["适合井口附近的短程探窟。损坏后用青萤铜锭修补。","A light blade for the rim. Repair it with matching ingots."],["抓住蓄力的空当出手，能打断部分猎手的攻击。","A well-timed strike can interrupt a hunter winding up an attack."],["腾空击中敌怪时能把它推得更远。先留好落脚处。","An airborne hit pushes a hostile farther back. Check your landing first."],["适合在狭窄杯沿防身。棘针兽出刺前记得变向。","For close quarters. Sidestep just before the spines launch."],["在冰面上动手前，先看看身后的浮冰有没有裂开。","Check for cracks in the floe before backing away."],["带进市场前收起来，伤到商贩会引发清算。","Sheathe it in the market. Injuring a trader starts balancing."],["留意头顶的掠影。剑可以修，回程用的遗物要留好。","Watch for movement overhead. Keep a rare relic for the return."]]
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
    import supplies
    supplies.add(i)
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
    item('meal','meal',g[4:6],('趁热吃，恢复 9 点饥饿值。','Best served warm. Restores 9 hunger.'))
    if i not in supplies.FARMS:return
    make('ration',2,'fruit fruit minecraft:wheat minecraft:sugar')
    make('skewer',1,'fruit mushroom leaf minecraft:stick')
    make('meal',1,'skewer',suffix='_furnace',method='smelting')
    make('meal',1,'skewer',suffix='_smoker',method='smoking')
    make('meal',1,'skewer',suffix='_fire',method='campfire_cooking')

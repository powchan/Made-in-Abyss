"""Original wild species. Each row specifies anatomy, signature behaviour and a forage or combat drop.
Rows 0–3 accept food, 4–7 hunt, 8 belongs to an optional shrine challenge.
"""
from makers import *

raw="""
绒铃兔|Chime Hare|hare|bloom|af8961|铃绒|Chime Floss|13|0|0|.72|催熟附近种植的深渊作物。又有哪丛果子熟了？
萤盏螟|Lamp Moth|moth|glow|518384|萤粉|Lantern Dust|9|0|0|.64|用亮粉标出附近的敌对生物。
刨土獾|Sifting Badger|badger|dig|7c6658|獾爪|Digging Claw|18|2|0|.88|刨出黏土和燧石，偶尔带出鸣纹碎片。
鸣角鹿|Chiming Hart|stag|ward|9d6b3e|空心角|Hollow Antler|28|3|4|1.18|给喂食者短暂的伤害吸收，遇袭会还击。
苔背猪|Moss Razorback|boar|charge|718258|苔背皮|Moss Pelt|23|2|4|1.04|低头后沿直线冲撞。让开它正前方的尘带。
锥喙隼|Auger Falcon|bird|dive|9a7448|锥羽|Drill Feather|15|0|3|.96|从空中扑向标记点。等圈出现再变向。
墓灯蛭|Graveglow Leech|slug|leech|7b4c6a|灯腺|Glow Gland|19|0|3|.86|伸出口器吸血。躲到石柱后让它吸空。
滚石甲|Cairn Weevil|beetle|curl|786e59|卷岩壳|Curl Shell|26|6|4|.95|缩壳时防御极高。等它展开外壳再靠近。
葬铃巨鹿|Knellhart|stag|chimes|c39043|葬铃王角|Knell Antler|100|5|6|1.68|听两次钟音，跳过地面音环，横移避开冲锋。
倒挂绒狐|Hanging Fox|fox|quiet|d77842|暖尾绒|Tail Down|18|1|0|.82|收敛喂食者的气息，短时间获得隐身。
灯蜜蜂|Honey Lantern|bee|honey|d2a046|灯蜜蜡|Wax Drop|10|1|0|.6|分出蜜糖并加速附近果丛成熟。
叶帆蜥|Leafsail Skink|gecko|feather|448556|叶帆膜|Sail Film|16|2|0|.92|赠予缓降，适合从树冠起跳前喂食。
树洞鸮|Hollow Owl|owl|reveal|74544a|静音翎|Hush Feather|24|2|5|.95|标出树林中模仿笛声的猎手，遇袭会还击。
拟笛鸟|Whistle Lure|bird|mimic|94585b|双鸣管|Split Pipe|22|1|4|1.17|发出类似探窟笛的假回声。假回声没有遗物坐标，会扰乱视线。
垂丝蛛|Drop Weaver|spider|snare|536346|垂丝囊|Silk Sac|22|2|4|1.17|向目标脚下喷丝。离开白色网圈，避免被拖慢。
裂叶螳|Shear Mantis|mantis|cleave|568949|镰臂|Sickle Arm|27|4|6|1.1|举镰横扫面前的扇区。绕到背后。
荫行兽|Canopy Prowler|cat|ambush|374653|隐斑皮|Shade Pelt|27|3|5|1.09|进入暗影后突然扑击。月笛的轮廓标记能追踪它。
万籁巢母|Choirmother|owl|choir|69476b|万籁喉晶|Choir Crystal|126|5|7|1.88|跟着真正的紫色预警离开落点。听到合唱时潜行避开声压。
绳尾鼠|Spooltail|mouse|twine|aa734b|韧尾筋|Sinew|12|1|0|.65|还会从尾端分出几节探窟绳。
风兜鹞|Wind Pouch Kite|bird|leap|c39369|风兜皮|Wind Leather|16|1|0|1.03|喂食后获得跳跃提升和缓降。
岩筒螺|Tunnel Snail|snail|find|8f594f|螺屑|Snail Grit|26|8|0|.83|用火花指向附近露出或埋藏的风蚀钢矿。
铜角羊|Copper Ram|ram|steadfast|ae8359|铜角片|Ram Plate|30|4|6|1.1|分给喂食者短暂抗性，遇袭会还击。
裂风蝠|Rift Bat|bat|gust|645273|风鸣耳|Echo Ear|24|1|4|1.1|扇翼推开扇区内的目标。背靠岩壁或潜行。
弹锤螯|Hammerclaw|crab|hammer|a65e43|锤螯|Mallet Claw|34|7|6|1.29|瞄准脚下锤击。离地或离开预警圈。
凿壁蜈蚣|Bore Crawler|centipede|spit|b56f3c|蚀牙|Etching Fang|28|4|5|1.23|沿窄线喷蚀液。中招后挖掘变慢，横向躲开。
食绳鸢|Cable Ripper|ray|tether|728899|刃鳍|Edge Fin|27|3|5|1.15|用长须把猎物拖向自己。躲到崖壁后断开视线。
断崖风鳐|Storm Sail|ray|cyclone|6589ab|风鳐脊梁|Sky Keel|150|7|7|2.05|交替使用牵引、击退和俯冲。风起时潜行，俯冲时横移。
露球蛙|Dewback Frog|frog|cleanse|87ab63|透明胶|Dew Jelly|16|1|0|.82|舐去中毒与凋零，在棘丛边尤其有用。
绯冠鹭|Scarlet Crane|heron|mend|c8727c|绯冠羽|Plume|23|2|0|1.03|以花蜜恢复喂食者的生命。
蜜杯蝶|Goblet Butterfly|moth|nectar|d987ac|蜜杯粉|Goblet Dust|14|0|0|.88|从附近的花杯里聚出巨杯露。
伞背牛|Canopy Ox|ox|aura|aa5d61|伞背革|Umbrella Hide|39|6|7|1.35|为周围的探窟者提供再生，遇袭会还击。
伏花蛇|Petal Viper|snake|venom|b34572|棘毒腺|Thorn Gland|27|2|5|1.07|锁定落点后喷出毒雾。看见绿色粒子就离开。
剪根蝎|Root Scorpion|scorpion|pin|964759|倒钩刺|Barb|35|6|7|1.25|提前瞄准脚下的根网，定身后紧跟一记近战。
伪蕾虫|Bud Mimic|bud|pollen|bd6a86|幻粉|Mirage Dust|32|4|5|1.09|绽放时散出花粉。躲远或找掩体，以免反胃和虚弱。
巡杯蜥|Vessel Drake|drake|siphon|7d7866|杯鳞|Cup Scale|42|6|7|1.37|汲取附近同类的活力为自己疗伤。先把它引出兽群。
千蕊花兽|Thousand Bloom|bud|bloomstorm|e0739c|千蕊花心|Thousand Pistils|172|8|8|2.05|散播花粉，喷吐剧毒，再蓄力自愈。把黑笛留给绿色的治疗光环。
浮袋獭|Bubble Otter|otter|air|9a8069|气囊皮|Airskin|20|2|0|.96|补满氧气，并给你水下呼吸。
银帆鱼|Silver Sailfish|fish|swim|529bbb|银帆鳞|Sail Scale|13|1|0|.82|在水里喂食，获得短暂游泳加速。
冰灯水母|Frost Lantern|jelly|night|598bb6|冷光胶|Cold Gel|17|0|0|.91|分出荧光，给予夜视。
盐盾龟|Brine Tortoise|turtle|warm|487e80|盐盾甲|Salt Scute|44|10|6|1.21|解除冻结，抵御寒意，遇袭会还击。
钩鳍鲛|Hookfin|shark|harpoon|3d6686|钩齿|Hook Tooth|34|4|7|1.24|朝标记点突刺，将水中猎物拉近。横游避开。
冰铳虾|Snap Shrimp|crab|ice|ae6d6f|铳钳|Snap Claw|36|7|6|1.04|向前发射会冻结目标的窄束。藏到冰柱后。
迷潮鳗|Haze Eel|eel|ink|395468|墨胆|Ink Bladder|31|3|6|1.14|吐出遮挡视线的墨团。预先标记上岸路线。
鼓浪兽|Breaker Seal|seal|surf|668593|潮骨|Surf Bone|48|6|8|1.32|击出向外扩散的水浪。上岸后起跳或躲进掩体。
霜潮鲸|Rimewhale|whale|undertow|5f8db7|霜潮鲸须|Tide Baleen|195|9|9|2.0|先吸向中心，再打出冰束和冲击波。绕柱跑，别站在一条线上。
市集貂|Barter Marten|otter|barter|ae7847|缎皮|Satin Pelt|22|3|0|.86|愿意用捡到的金粒交换食物。
琥珀萤|Amber Wisp|bee|lucky|b37531|琥珀珠|Amber Bead|14|1|0|.65|分享短暂的幸运效果。
秤尾鸟|Scale Tail|heron|value|d29e47|秤羽|Scale Feather|26|3|0|1.03|偶尔叼来价值珠，一般带回祈祷陶片。
陶甲守犬|Kiln Hound|hound|watch|b66347|陶甲|Kiln Plate|42|8|8|1.14|吸引附近猎手攻击自己，短时间保护喂食者。
逐金猿|Gilt Ape|ape|toll|995829|金齿|Gold Tooth|45|6|8|1.14|优先追逐手持金锭的玩家。被击中会暂时虚弱。
碎像偶|Broken Effigy|golem|mirror|9c734c|镜面瓷|Mirror Shard|50|9|8|1.3|蓄力时反伤近身攻击者。等金光熄灭后动手。
税刃蜂|Tithe Hornet|bee|tax|c4a83e|税针|Tithe Sting|30|4|6|.98|冲刺后让人饥饿。别让它从背后逼近。
墨金豹|Ink Leopard|cat|rend|705044|斑金骨|Gilt Bone|43|5|8|1.15|两次扑击之间只有短暂空隙，连续变向再还手。
黄金秤官|Keeper of Scales|golem|balance|bc7a37|秤官金印|Arbiter Seal|220|11|10|1.73|金色蓄力时停手，退到护壁后。黑笛能打断蓄力，让它暂时失衡。
星尘鼬|Stardust Weasel|fox|light|826d98|星绒|Star Down|22|2|0|.9|给背包添几枚火把，照亮脚下空隙。
紫环蛾|Ring Moth|moth|survey|8458bd|环翅|Orbit Wing|17|2|0|.87|标出最近的矿脉与周围猎手。
坠星兽|Fallen Star|armadillo|salvage|715586|星屑|Cosmic Grit|31|8|0|1.02|从背甲中抖出紫水晶碎片，偶尔掉出渊底星。
锚角兽|Anchor Horn|ram|anchor|755882|锚角|Anchor Horn|46|9|9|1.22|清除漂浮并给予缓降，遇袭会还击。
裂瞳蛛|Rift Eye|spider|mark|5a386c|复瞳|Compound Eye|42|6|8|1.31|用光束标记目标，令附近猎手一起追踪。
空悬魟|Hollow Ray|ray|lift|594582|悬鳍|Void Fin|41|4|7|1.34|引发短暂漂浮。避开星尘圈，谨防上升诅咒。
咬星虫|Star Biter|centipede|collapse|90539c|食星颚|Star Mandible|51|8|9|1.28|在目标脚下引爆重力。迈出紫圈再反击。
残响龙|Resonant Wyvern|drake|silence|674288|哑鸣鳞|Mute Scale|56|8|10|1.47|咆哮会短暂干扰测绘仪。听到预警就寻找掩体。
倒悬星主|Inverted Zenith|jelly|orbit|8655ae|极星核|Zenith Core|254|12|11|2.1|引力和斥力交替，半血后追加漂浮。看圈走位，保留笛声打断危险组合。
"""
rows=[tuple(r.split('|')) for r in raw.splitlines() if r]
assert len(rows)==63
lootkeys='coat nectar vane plate fang shell gland pearl heart'.split()
foods=['fruit','leaf','mushroom','fruit']
fly='moth bee bird owl bat ray jelly whale'.split()
swim='fish shark eel'.split()
bulk={
'hare':(.78,.98),'moth':(1.04,.65),'badger':(.92,.73),'stag':(1.02,1.74),'boar':(1.02,.98),'bird':(.84,.82),'slug':(.92,.57),'beetle':(1.05,.8),
'fox':(.89,.82),'bee':(.89,.66),'gecko':(.88,.5),'owl':(.96,1.12),'spider':(1.14,.67),'mantis':(.96,1.33),'cat':(.96,.92),
'mouse':(.8,.74),'snail':(.92,.91),'ram':(.98,1.13),'bat':(.86,.85),'crab':(1.16,.72),'centipede':(1.14,.59),
'ray':(1.42,.66),'frog':(.97,.78),'heron':(.88,1.66),'ox':(1.12,1.25),'snake':(.92,.93),'scorpion':(1.15,.85),'bud':(1.04,1.31),
'drake':(1.17,1.21),'otter':(.85,.72),'fish':(.77,.66),'jelly':(.95,1.23),'turtle':(1.08,.68),'shark':(1.2,.87),'eel':(1.07,.63),
'seal':(1.11,.87),'whale':(1.44,1.17),'hound':(.92,1.04),'ape':(1.18,1.34),'golem':(1.18,1.69),'armadillo':(.95,.75)}
# New predators are placed by Habitat in suitable loaded terrain. The biome
# list supplies ordinary animals and never recreates the old hostile pools.
background=set('''rim_bloom rim_glow rim_dig forest_quiet forest_honey forest_feather forest_reveal
    fault_twine fault_leap fault_find goblets_cleanse goblets_mend goblets_nectar
    sea_air sea_swim sea_night sea_warm city_lucky vortex_light vortex_survey'''.split())
def populate(i,band):
    k=B.keys[i]
    file=D/f'worldgen/biome/{k}.json'
    biome=j(file)
    groups=biome['spawners']
    groups['monster']=[]
    for group in groups.values():group[:]=[e for e in group if not e['type'].startswith(dw(k+'_'))]
    for ix,row in enumerate(rows[i*9:i*9+9]):
        cn,enname,rig,skill,tint,drop,endrop,hp,armor,dmg,scale,tell=row
        form=k+'_'+skill
        path='deepwell.'+form
        var='wild_'+lootkeys[ix]
        reward=k+'_'+var
        record('entity',form,cn,enname)
        generated(reward,drop,endrop)
        band['items'][var]='base'
        w,h=bulk[rig]
        s=float(scale)
        kind='flier' if rig in fly else 'swimmer' if rig in swim else 'ground'
        if kind=='swimmer' or rig in ['jelly','whale','otter','turtle','seal']:
            tag(form,'can_breathe_under_water',what='entity_types')
        spec=dict(id=form,slot=ix,rig=rig,skill=skill,motion=kind,health=int(hp),armor=int(armor),damage=int(dmg),
                  width=round(w*s,2),height=round(h*s,2),scale=s,tint=tint,reward=var,detail=tell,
                  food=foods[ix] if ix<4 else '')
        band['animals'].append(spec)
        if ix<8:
            egg=form+'_spawn_egg'
            record('item',egg,cn+'刷怪蛋',enname+' Spawn Egg')
            asset('models/item/'+egg,dict(parent='minecraft:item/template_spawn_egg'))
            group='water_creature' if kind=='swimmer' and ix<4 else 'creature' if ix<4 else 'monster'
            entry=dict(type=dw(form),weight=[35,26,18,12,34,26,22,16][ix],minCount=1,maxCount=2 if ix in [0,1,5] else 1)
            if form in background:groups.setdefault(group,[]).append(entry)
        pools=[]
        if ix>=4:
            item=dict(type='minecraft:item',name=dw(reward))
            if ix<8:item['functions']=[dict(function='minecraft:set_count',count=dict(type='minecraft:uniform',min=1,max=2))]
            pools.append(dict(rolls=1,entries=[item]))
            if ix==8:pools=[]  # Registered only to read old entity data.
        data('loot_tables/entities/'+form,dict(type='minecraft:entity',pools=pools))
    put(file,biome,True)

def text():
    for k,cn,en in [
    ('cool','还要等 %s 秒才能再喂它。','Can be fed again in %s s.'),
    ('prefers','它对%s感兴趣。','It is attracted to %s.'),
    ('nest','需要在原生层使用成熟果实。','Use a fruit in its home layer.'),
    ('rest','巢里安静了下来。稍后再来。','The nest has gone quiet. Come back later.'),
    ('crowded','附近太挤、没有合适的生境或生物生成已关闭。','Too crowded, habitat unavailable, or mob spawning disabled.'),
    ('gift','%s送来了%s。','%s brought you %s.'),
    ('lured','%s回应了呼唤。','%s answered your call.'),
    ('mute','尖啸干扰了测绘仪。','A shriek interferes with the field meter.'),
    ('empty','没有找到符合条件的目标。','No matching target nearby.'),
    ('echo','远处传来一声不完整的笛音……','A broken whistle echoes in the distance…'),
    ('boss','%s改变了攻击节奏！','%s changes rhythm!')]:
        lang('deepwell.wild.'+k,cn,en)

from makers import *
gifts=B.parse("""
潜行右键记下坐标，右键用火花指向它。首次使用自动记录。|Sneak-use to set a waypoint. Use again in the same dimension to follow sparks.
隐身 6 秒，让 18 格内追你的普通深渊猎手暂时失去目标。冷却 30 秒。|Vanish and shed pursuing common hunters within 18 blocks for 6 s. 30 s cooldown.
向面朝方向滑跃并短暂缓降。冷却 14 秒。|Leap forward and drift down. 14 s cooldown.
清除 8 格内所有玩家的中毒和反胃。冷却 9 秒。|Cure poison and nausea on players within 8 blocks. 9 s cooldown.
潜入水中沿视线冲刺，获得海豚的恩惠。冷却 8 秒。|Dive and dash along your gaze with Dolphin’s Grace. 8 s cooldown.
放在副手，在千价回廊的估价台每次多得一颗价值珠。|Hold in the offhand to earn an extra value pearl at an Appraisal Scale.
刹住下坠，解除漂浮并缓降 4 秒。冷却 11 秒。|Brake a fall, cancel levitation and drift down for 4 s. 11 s cooldown.
""")
arms=B.parse("""
击退 6 格内可见的敌怪并造成 5 点伤害。冷却 10 秒。|Repel visible hostiles within 6 blocks and deal 5 damage. 10 s cooldown.
令 14 格内的普通深渊猎手失去目标，打断可见首领的蓄力。冷却 22 秒。|Distract visible common hunters and interrupt charging elders within 14 blocks. 22 s cooldown.
主手右键深渊岩壁，开凿 3×3 的普通岩石。跳过矿石与基岩。冷却 4 秒。|Use on a rock face in the Abyss to cut a 3×3 plane of plain stone. Skips ores and bedrock. 4 s cooldown.
让 9 格内所有玩家获得 6.5 秒生命恢复Ⅱ。冷却 22 秒。|Grant Regeneration II to players within 9 blocks for 6.5 s. 22 s cooldown.
瞄准 18 格内的敌怪，造成 10 点伤害并冻结减速。冷却 12 秒。|Aim at a hostile within 18 blocks to freeze and slow it for 10 damage. 12 s cooldown.
使 8 格内可见敌怪迟缓、虚弱约 6 秒。冷却 18 秒。|Slow and weaken visible hostiles within 8 blocks for 6 s. 18 s cooldown.
击飞 10 格内可见敌怪，潜行改为吸引。造成 7 点伤害。冷却 13 秒。|Repel nearby visible hostiles within 10 blocks for 7 damage. Sneak to pull. 13 s cooldown.
""")
# Handles that can be moved are described separately from authored, coordinate-bound organs.
nodeNames=B.parse("""
祈风音钟|Chime Post
辨声花|Listening Bloom
驭风桩|Gale Marker
灌溉盘|Water Bowl
水下气阀|Dive Valve
均衡砝码|Balance Weight
星环轮盘|Orbit Wheel
""")
rules=B.parse("""
看入口碑上三处音钟的编号，依次空手敲响。敲错会从第一声重新开始。|Read the order on the entrance stele. Ring three chimes with an empty hand. A wrong note restarts the sequence.
潜行空手触碰辨声花。真花发出清音和绿光。只对真花用任意探窟笛，假花会惊动猎手。|Sneak and touch a bloom with an empty hand. Use any whistle on the one giving off green sparks and a high note. False calls attract hunters.
按任意顺序空手触碰三根驭风桩。第一根开始计时，90 秒内完成。可以提前架桥。|Touch all three posts with an empty hand in any order within 90 seconds. Prepare bridges before starting the clock.
按编号分别献上水桶、净棘兰叶和巨杯露。水桶会退回空桶，另外两样可以在庭里采。|Offer a water bucket, Antidote Orchid Leaf and Chalice Dew at I, II and III. You keep the bucket. Gather the rest in the garden.
头部没入水中，空手开启三道气阀。脚踩呼吸孔可以补氧。|Submerge your head and open three valves with an empty hand. Stand on a vent for air.
空手切换三枚砝码，重量分别是 2、3、5。让总重与碑文相等，再去开宝匣。|Switch the 2, 3 and 5 weights on or off with an empty hand. Match the target and open the vault.
空手转动星环。每次本环和右邻一同加一，第三环只动自己。四格一圈，潜行反转。从第一环开始对齐。|Turn a wheel with an empty hand. Its right neighbour turns too. Each wheel wraps at four. Sneak to reverse. Solve from the left.
""")
work=B.parse("""
空手敲钟，沿火花找 10 格内最近的一块本层矿。|Ring with an empty hand to find the nearest local ore within 10 blocks.
空手启动，让附近正在追你的普通猎手停下追踪，转向声源。|Use with an empty hand to distract nearby hunters that target you.
主手拿本层木板，副手拿探窟绳。每根绳最多铺八格桥，遇到障碍会停。|Hold local planks and an offhand cave rope. Lay up to eight bridge blocks per rope. Obstructions stop the bridge.
用三片净棘兰叶榨取一份巨杯露。|Press three Antidote Orchid Leaves into one Chalice Dew.
用一桶水和副手的一份骸海盐凝成两块浮冰，退回空桶。|Condense a water bucket with offhand Sea Salt into two packed ice. Keeps the bucket.
用本层兽材兑换价值珠。喂食产物单份一珠，猎手材料单份两珠。|Exchange local wildlife materials for value pearls. Feeding drops earn one, hunter drops earn two.
空手观测身旁四个方向相隔六格的力场，显示最弱处的坐标。|Use with an empty hand to sample the field six steps away in four directions and locate the weakest point.
""")
def add(i,band):
    ep=B.epithet[i];q=B.wonders[i]
    def key(k):return band['id']+'_'+k
    def special(form,txt,hint,drops,shape='device'):
        k=key(form)
        record('block',k,*txt);lang('block.deepwell.'+k+'.tip',*hint)
        band['blocks'][form]=shape
        tag(k,'mineable/pickaxe')
        if drops:loot(k)
        else:loot(k,key('crag'))
        if shape=='rune':
            variants(k,{f'mark={j}':apply(model(k+'_'+str(j),'cube_all',all=k+'_'+str(j))) for j in range(3)})
            asitem(k,k+'_0')
        elif shape=='switch':
            variants(k,{'lit='+str(v).lower():apply(model(k+('_lit' if v else ''),'cube_all',all=k+('_lit' if v else ''))) for v in (False,True)})
            asitem(k)
        else:simple(k)
    special('guide',lbl(ep,'路碑','Stele'),('在遗迹入口空手阅读玩法、坐标和进度。','Read the rules, coordinates and personal progress at the entrance.'),False)
    special('rune',nodeNames[i],('遗迹机关。先阅读入口路碑。','A mechanism of the ruins. Read the stele first.'),False,'rune')
    special('vault',lbl(ep,'宝匣','Vault'),('解开机关后空手领取。每人每座遗迹限一次。','Solve the puzzle. Claim once per explorer per ruin.'),False)
    special('altar',lbl(ep,'唤兽台','Summoning Dais'),('在对应层用当地唤兽印呼唤首领。','Offer the local call seal in its home layer to challenge an elder.'),True)
    special('cache',lbl(ep,'补给箱','Supply Cache'),('用空手拆封，内含当地补给。只能开启一次。','Open once with an empty hand for local supplies.'),False)
    special('workshop',q[4:6],work[i],True)
    special('trap',lbl(ep,'警戒石','Watch Stone'),('踩中会引出猎手。潜行绕过，用镐拆除。','Stepping here alerts a hunter. Sneak or mine it.'),False)
    special('trophy',lbl(ep,'战徽','Trophy'),('右键切换光照与红石输出。','Use to toggle illumination and redstone power.'),True,'switch')
    special('ward',lbl(ep,'警示灯','Watch Lamp'),('右键检测 16 格内的敌对生物。有威胁时短暂亮起并输出红石。','Use to scan for hostile creatures within 16 blocks. Emits light and power on detection.'),True,'switch')
    band['hall']=list(B.dungeon[i]);band['rules']=list(rules[i]);band['work']=list(work[i])
    lang('deepwell.hall.'+B.keys[i],*B.dungeon[i][:2])
    lang('deepwell.post.'+B.keys[i],*B.dungeon[i][2:])
    lang('deepwell.rule.'+B.keys[i],*rules[i])
    for k,what,hint in [
            ('prize',q[6:8],gifts[i]),
            ('arm',q[8:10],arms[i]),
            ('token',lbl(ep,'唤兽印','Call Seal'),('右键本层唤兽台。首次可从宝匣领取。','Use on the local summoning dais. First found in a vault.'))]:
        generated(key(k),*what,hint)
        band['items'][k]='treasure' if k!='token' else 'tip'
    def make(k,count,src,pt=None,tag=''):
        recipe(key(k)+tag,key(k),count,[v if v.startswith('minecraft:') else key(v) for v in src.split()],pt)
    make('arm',1,'wild_heart ingot fiber',[' A ',' B ',' C '])
    make('altar',1,'glyph ingot bricks',['ABA','CCC'])
    make('workshop',1,'planks ingot lamp bricks',['ABA','BCB','DDD'])
    make('ward',1,'lamp minecraft:redstone glyph',[' A ','BBB',' C '])
    make('trophy',1,'wild_heart metal glyph',[' A ','CBC'])
    make('token',1,'wild_coat wild_nectar wild_vane wild_plate ingot',tag='_forage')
    make('token',1,'wild_fang wild_shell wild_gland wild_pearl ingot',tag='_hunt')

def intro():
    generated('ruin_chart','探窟测线盘','Ruin Surveyor',('右键寻找本层大遗迹，潜行改找野外工坊。','Locate a grand ruin on this layer. Sneak to find a workshop.'))
    recipe('ruin_chart','ruin_chart',1,['echo_flake','minecraft:compass','pottery_shard','minecraft:paper'],[' D ','CBC',' A '])
    for k,cn,en in [
    ('remember','已记下归途坐标 %s。','Saved waypoint %s.'),
    ('world','标记位于 %s。','The waypoint is in %s.'),
    ('swim','先潜入水中。','Dive into water first.'),
    ('lost','机关离开了原本的遗迹。','This device has been moved from its ruin.'),
    ('need','请主手拿着%s。','Hold %s in your main hand.'),
    ('free','空出主手再试。','Use an empty main hand.'),
    ('chart','%s　%s　·　约 %s 格','%s  %s  ·  about %s blocks'),
    ('gap','此地是已生成的旧区块。去附近尚未探索的井口再测。','These chunks predate the ruins. Scan near an unexplored well.'),
    ('hint','测线盘按种子推算。旧区块不补建，抵达前请核对路碑。','Seed prediction. Check for a stele on arrival. Old terrain is not retrofitted.'),
    ('where','%s　Ⅰ %s　Ⅱ %s　Ⅲ %s','%s   I %s   II %s   III %s'),
    ('end','宝匣 %s　·　可选唤兽台 %s','Vault %s  ·  Optional dais %s'),
    ('order','敲钟顺序　%s → %s → %s','Ring in order  %s → %s → %s'),
    ('bad','声调不合。进度归零，下一声是 %s。','Wrong note. Start again from %s.'),
    ('count','已完成 %s / 3。','Completed %s / 3.'),
    ('real','清音。站直，对这朵花吹笛。','True note. Stand and use a whistle on this bloom.'),
    ('false','嘶声。这里潜伏着猎手。','Hiss. A predator waits here.'),
    ('decoy','假声惊动了猎手！','The false call alerted a hunter!'),
    ('whistle','请主手拿任意一支能回应你的探窟笛。','Hold a whistle that responds to you.'),
    ('time','驭风桩 %s / 3　·　剩余 %s 秒','Wind markers %s / 3  ·  %s s left'),
    ('late','时间到了。触碰任意驭风桩重新计时。','Out of time. Touch any marker to restart.'),
    ('dive','头部没入水中才能打开气阀。','Submerge your head before turning the valve.'),
    ('done','这处机关已完成。','This mechanism is complete.'),
    ('weigh','砝码 %s　·　当前 %s　/　目标 %s','Weights %s  ·  Now %s  /  Target %s'),
    ('orbit','当前 %s　·　目标 %s','Current %s  ·  Target %s'),
    ('ready','宝匣已解锁，空手前往 %s。','Vault unlocked. Go to %s with an empty hand.'),
    ('taken','你已领过这里的奖励。同伴仍可独立解谜领取。','Already claimed. Other explorers have their own progress.'),
    ('obtained','领到了%s和唤兽印。是否挑战首领由你决定。','Received %s and a Call Seal. Challenging the elder is optional.'),
    ('near','附近已有同种首领。','An elder of that kind is already nearby.'),
    ('room','检查唤兽台上方净空、层数和难度。','Check clearance, layer and difficulty.'),
    ('cold','找不到目标，材料未消耗。','No target. Materials kept.'),
    ('alarm','附近敌对生物　%s','Hostiles nearby  %s'),
    ('built','铺设了 %s 格桥面。','Laid %s bridge blocks.'),
    ('weak','最弱读数 %s　·　%s','Weakest field %s  ·  %s'),
    ('trap','脚下响起警报。','A watch stone rings underfoot.'),
    ('stock','找到了当地食物、金属锭和照明物。','Found local food, ingots and torches.'),
    ('hand','需要主手 %s，副手 %s。','Main hand %s, offhand %s.'),
    ('retry','尚未解开机关。空手右键入口路碑查看线索。','Not solved yet. Read the entrance stele with an empty hand.'),
    ('tired','工坊正在冷却。','Workshop cooling down.'),
    ('here','请在对应的地层使用。','Use in the matching layer.'),
    ('work','工坊　%s','Workshop  %s')]:
        lang('deepwell.hallmsg.'+k,cn,en)

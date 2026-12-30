"""Maintain bilingual names and the in-game expedition handbook."""
import json
from pathlib import Path
lang=Path(__file__).resolve().parents[1]/'src/main/resources/assets/deepwell/lang'
files=[lang/(code+'.json') for code in ('zh_cn','en_us')]
d=[json.loads(f.read_text('utf8')) for f in files]
def put(key,zh,en):
    assert zh.count('%s')==en.count('%s'), key
    d[0][key]=zh
    d[1][key]=en
def pairs(prefix,rows):
    for line in rows.strip().splitlines():
        key,zh,en=line.split('|')
        put(prefix+key,zh,en)
put('group.deepwell.tools','来自深渊','Made in Abyss')
put('deepwell.gate.compass_fail','这里找不到安全的出发点。换到主世界一块平坦、空旷的地面再用星之罗盘。','No safe starting point here. Try the Star Compass on open, level ground in the Overworld.')
put('deepwell.gate.no_origin','这是别人的罗盘返程点。请回到自己下潜时的锚门。','This return point belongs to another explorer. Use the gate where you arrived.')
put('deepwell.gate.emergency','原出发点受阻或已失联。腾空主手和副手，潜行右键这道锚门，尝试返回主世界出生点附近。','Starting point blocked or lost. Empty both hands, then sneak-use this gate to try returning near world spawn.')
# Existing inventories still store the old item ID.
for compass in ('star_compass','bedrock_drill'):
    put('item.deepwell.'+compass,'星之罗盘','Star Compass')
    put('item.deepwell.'+compass+'.tip','主世界右键下潜。深渊里右键找井心。在一层，对着水面潜行右键试试。','Use to descend or locate the shaft. In layer I, sneak-use on the surface of water to inspect.')
pairs('item.deepwell.',"""
pottery_shard|祈祷陶片|Prayer Shard
soft_fluff|软绒|Soft Fluff
cliff_silk|断崖丝|Cliff Silk
cup_dew|巨杯露|Goblet Dew
sea_salt|骸海盐|Sea Salt
value_pearl|价值珠|Value Pearl
venom_spine|含毒棘针|Venom Spine
lantern_shell|灯冠甲壳|Lantern Shell
primal_heart|渊鸣之心|Resonant Heart
primal_heart.tip|在鉴定台配合副手渊底星，制成深渊冠冕。|Appraise with a wellstar in your off hand to make a crown.
sealed_relic|未鉴定的遗物|Sealed Relic
sealed_relic.tip|主手持有，右键鉴定台。副手鸣纹碎片可反转纹路。|Use on a bench. An offhand echo flake flips its sign.
mail_balloon|传报船|Mail Balloon
mail_balloon.tip|在深渊开阔处放飞，运送副手物品。潜行使用可重设收件人。|Send offhand cargo from the Abyss. Sneak and use to reset.
lantern_berry|提灯果|Lantern Berry
herb_soup|永恒香露汤|Petal Broth
salt_stew|骸海盐炖肉|Salt Stew
shell_chowder|灯冠甲壳锅|Shell Chowder
red_whistle|赤笛|Red Whistle
red_whistle.tip|吹响探窟笛，寻找本层尚未发掘的遗物土。|Sound to find an unexcavated bed in this layer.
blue_whistle|苍笛|Blue Whistle
blue_whistle.tip|潜行吹笛，向附近同伴报告坐标。|Sneak and blow to signal coordinates to nearby allies.
moon_whistle|月笛|Moon Whistle
moon_whistle.tip|兼具苍笛功能，令附近原生生物短暂发光。|Also outlines nearby native creatures.
black_whistle|黑笛|Black Whistle
black_whistle.tip|继承低阶笛的能力。打断可见的近处甲兽蓄力。|Also interrupts a nearby beast you can see.
white_whistle|白笛|White Whistle
white_whistle.tip|仅回应刻名者。副手持有时，主动遗物冷却缩短 35%。|Bound to its maker. Off hand cuts relic cooldowns by 35%.
ember_lens|余烬透镜|Ember Lens
ember_lens.tip|瞄准 22 格内的岩壁，点亮一枚持续 90 秒的光孢。|Aim at a wall within 22 blocks to light a spore for 90s.
wind_mantle|风乘披肩|Wind Mantle
wind_mantle.tip|借风跃向前方并缓降 11 秒。|Leap forward and fall slowly for 11s.
silk_spindle|织崖纺锤|Silk Spindle
silk_spindle.tip|消耗背包里的一根线，编出 8 节探窟绳。|Turn one string from your pack into eight ropes.
cliff_hook|崖钩|Cliff Hook
cliff_hook.tip|向 2 至 24 格内的岩壁弹射。上升仍会积累负荷。|Pull toward a wall 2 to 24 blocks away. Ascent still counts.
sounding_pick|探矿锤|Dowsing Pick
sounding_pick.tip|寻找 8 格内最近的鸣纹、日轮或渊星矿。|Reveals nearby echo, prism or wellstar ore within 8 blocks.
thorn_salve|棘毒净膏|Thorn Salve
thorn_salve.tip|解除中毒和凋零，恢复 7 点生命并短暂再生。|Cures poison and wither. Heal 7 HP and regenerate briefly.
ward_shell|花杯护壳|Ward Shell
ward_shell.tip|击退并减速近处敌人，自身获得 6 秒抗性提升。|Repel and slow nearby enemies. Gain 6s of resistance.
tide_lung|潮汐之肺|Tide Lung
tide_lung.tip|水下呼吸和夜视 45 秒，前 15 秒游泳加速。|Breathe and see underwater for 45s. Swim faster for 15s.
frost_eye|冻海之眼|Frost Eye
frost_eye.tip|击中视线内 26 格的敌对生物，使其减速 6 秒。|Hit a hostile mob within 26 blocks and slow it for 6s.
fate_mirror|返照镜|Fate Mirror
fate_mirror.tip|解除成骸化与感官剥夺，清除负荷带来的减益。|Clears hollowing, sensory loss and curse debuffs.
life_stone|命响之石|Life Stone
life_stone.tip|为 8 格内同伴提供再生。在鉴定台配合副手黑笛刻名。|Heal allies nearby or appraise with an offhand black whistle.
sun_cannon|日轮炮|Sun Cannon
sun_cannon.tip|对 40 格内单个敌对生物射击。威力大，有后坐力且耗饥饿。|Fire at one hostile mob within 40 blocks. Recoil and hunger.
soul_lamp|留魂灯|Soul Lamp
soul_lamp.tip|在深渊手持时可抵挡一次致死伤害。绝界行与虚空除外。|Hold to avert death once here. Excludes void and Last Dive.
abyss_crown|深渊冠冕|Abyss Crown
abyss_crown.tip|祝福 12 格内的队伍，30 秒内新增负荷减少 75%。|Reduce new strain by 75% for 30s within 12 blocks.
leafear_spawn_egg|叶耳兽刷怪蛋|Leafear Spawn Egg
spineback_spawn_egg|棘背兽刷怪蛋|Spineback Spawn Egg
lantern_claw_spawn_egg|灯冠螯刷怪蛋|Lantern Claw Spawn Egg
""")
pairs('block.deepwell.',"""
prayer_stone|祈祷石|Prayer Stone
engraved_stone|铭文石|Inscribed Stone
sun_tile|日轮花砖|Sun Tile
gold_inlay|嵌金砖|Gold Inlay
shell_bricks|甲壳砖|Shell Bricks
beacon_lamp|引路灯|Waylight
salt_rock|骸海盐岩|Salt Rock
inverted_log|倒悬木原木|Inverted Log
inverted_planks|倒悬木板|Inverted Planks
eternal_flower|永恒香|Eternal Fortune
lantern_bush|提灯果丛|Lantern Bush
cup_bulb|巨杯花苞|Goblet Bulb
cave_rope|探窟绳|Cave Rope
glow_spore|余烬光孢|Glow Spore
expedition_pot|探窟锅|Expedition Pot
appraisal_bench|遗物鉴定台|Appraisal Bench
value_scale|价值天平|Value Scales
mail_box|收报匣|Post Box
calling_bell|唤钟台|Calling Bell
relic_stand|遗物展台|Relic Stand
""")
pairs('entity.deepwell.',"""
leafear|叶耳兽|Leafear
spineback|棘背兽|Spineback
lantern_claw|灯冠螯|Lantern Claw
abyss_emperor|鸣渊甲皇|Abyss Emperor
flying_spine|毒棘|Poison Quill
balloon|升空的传报船|Rising Mail Balloon
""")
pairs('effect.deepwell.',"""
deprivation|感官剥夺|Sensory Loss
hollowing|成骸化|Hollowing
blessing|深渊的祝福|Blessing of the Abyss
""")
put('biome.deepwell.city','不归之都','Capital of the Unreturned')
for i,k in enumerate('rim forest fault goblets sea city vortex'.split()):
    put('block.deepwell.relic_bed_'+k,'深界'+'一二三四五六七'[i]+'层遗物土','Relic Bed '+('I','II','III','IV','V','VI','VII')[i])
pairs('deepwell.',"""
note.fault|断崖 · 幻觉|Cliff / Visions
note.goblets|巨杯 · 剧痛|Cups / Pain
note.city|金都 · 成骸|Hollowing
curse.fault|上升负荷 · 幻听与失衡|Ascent strain · phantom cries and vertigo
curse.goblets|上升负荷 · 全身剧痛与出血|Ascent strain · severe pain and bleeding
curse.sea|上升负荷 · 感官剥夺，测绘仪失去读数|Sensory loss · field meter disabled
curse.city|上升负荷 · 成骸化正在加深|Ascent strain · hollowing intensifies
strict.warning|绝界行生效。六层成骸化期间再触发负荷，或七层触发一次负荷，即会死亡。|Last Dive active. A second pulse while hollowed in VI or a single pulse in VII is fatal.
strict.end|绝界行 · 上升负荷已无法承受。|Last Dive · the pressure has become fatal.
grade.4|四级遗物|Grade IV relic
grade.3|三级遗物|Grade III relic
grade.2|二级遗物|Grade II relic
grade.1|一级遗物|Grade I relic
grade.0|特级遗物|Special-grade relic
find.sun|日纹 · 正相|Sun sign
find.moon|月纹 · 反相|Moon sign
dig.hint|用原版刷子右键三次。挖碎只能得到陶片。|Use a brush three times. Mining only yields pottery.
dig.step|清理遗物土  %s / 3|Brushing  %s / 3
dig.finish|出土了来自%s的遗物。用鉴定台揭开它的来历。|Unearthed a relic from %s. Take it to a bench.
whistle.range|遗址回声范围 %s 格|Echo range of %s blocks
whistle.inscription|刻名  %s|Attuned to %s
whistle.blank|尚未刻名|Unattuned
whistle.stranger|这枚白笛没有回应你。|The white whistle does not answer you.
whistle.signal|%s 发出了探窟信号  X %s  Y %s  Z %s|%s signalled from X %s  Y %s  Z %s
whistle.silent|没有回声。向本层尚未探索的区域前进。|No echo. Try unexplored ground in this layer.
whistle.echo|回声相距 %s 格  X %s  Y %s  Z %s|Echo %s blocks away  X %s  Y %s  Z %s
power.saved|留魂灯熄灭了。你还活着。|The lamp faded. You survived.
power.cooldown|冷却 %s 秒|Cooldown of %s seconds
power.axis|井心  X %s  Z %s  ·  水平距离 %s 格|Shaft axis X %s  Z %s  ·  %s blocks away
power.wall|请瞄准范围内的岩壁。|Aim at a wall within reach.
power.thread|背包里需要一根线。|Keep a string in your pack.
power.no_ore|八格内没有深渊矿。|No abyssal ore within eight blocks.
power.ore|%s  ·  X %s  Y %s  Z %s|%s  ·  X %s  Y %s  Z %s
power.target|请瞄准视线内的敌对生物。|Aim at a visible hostile mob.
power.lamp|握住留魂灯，濒死时它会自行点燃。|Hold the lamp. It activates upon a fatal hit.
""")
pairs('deepwell.',"""
pot.cold|请把探窟锅放在点燃的营火上。|Place the pot on a lit campfire.
pot.ready|料理完成，用碗盛取。|Ready. Use an empty bowl.
pot.wait|正在炖煮。|Simmering…
pot.start|开始炖煮，约 8 秒后用碗取出。|Simmer for 8s, then serve with a bowl.
pot.recipe|主手和副手依次拿永恒香与巨杯露、盐与生牛肉、甲壳与提灯果。|Use flower and dew, salt and raw beef, or shell and berry in opposite hands.
station.black|副手持黑笛，再用命响之石为白笛刻名。|Hold a black whistle offhand to bind a life stone.
station.star|副手还需要一颗渊底星。|Hold a wellstar in your off hand.
station.bound|白笛回应了 %s 的呼吸。|The white whistle answers %s.
station.new|图鉴新增  %s|Recorded  %s
station.known|鉴定完成  %s|Appraised  %s
station.bench|主手放未鉴定的遗物。副手鸣纹碎片可反转日月。|Use a sealed relic. An offhand echo flake changes its sign.
station.city|天平只在深界六层回应。|The scales work only in layer VI.
station.empty|请先清空副手，再交出遗物换取价值珠。|Empty your off hand to exchange this relic for pearls.
station.sold|换得 %s 颗价值珠。|Received %s value pearls.
station.scale|主手持遗物出售，或持价值珠兑换。详见探窟手册。|Offer a relic or pearls. See the handbook for prices.
station.prices|副手用线、玻璃瓶、骨头或日轮棱晶指定货物。|Select with string, a bottle, bone or a prism.
station.cost|需要 %s 颗价值珠。|You need %s value pearls.
station.bought|获得%s，花费 %s 颗价值珠。|Received %s for %s pearls.
station.surface|传报船只飞往主世界。|Mail lands in the Overworld.
station.free|用空手打开收报匣。|Open the post box with an empty hand.
station.none|没有待领取的货物。|No mail is waiting.
station.wait|最近的传报船还有 %s 秒到达。|Next balloon arrives in %s seconds.
station.full|请在背包里腾出一个空位。|Free one slot in your pack.
station.received|收到 %s × %s，余下 %s 件。|Received %s × %s, %s left.
station.stand|持图鉴遗物放入，空手取回。比较器可读取品级。|Place a relic or remove it empty-handed. Comparators read its grade.
mail.consent|请让收件人潜行，再对其使用传报船。|Use on a crouching recipient to address the balloon.
mail.address|收件人  %s|Addressed to %s
mail.accepted|%s 将一组传报船的收件人设为了你。|%s addressed a stack of balloons to you.
mail.self|收件人已改为自己。|Mail will now go to you.
mail.abyss|请在深渊内放飞传报船。|Launch from inside the Abyss.
mail.payload|把货物放在副手。容器、传报船和过大的物品数据无法寄出。|Place cargo in your off hand. No containers, balloons or oversized data.
mail.roof|请在头顶留出六格净空。|Clear six blocks overhead.
mail.busy|收件人已有 8 件待收货物，物品已保留。|Inbox full. Your cargo is still with you.
mail.posted|已寄出 %s × %s，约 %s 秒后在主世界收报匣领取。|Sent %s × %s. Collect in the Overworld after %s seconds.
leafear.wait|叶耳兽的绒毛还有 %s 秒长好。|Its coat regrows in %s seconds.
bell.depth|唤钟台只在尽头之漩共鸣。|The bell answers only in the Final Maelstrom.
bell.peace|和平难度下，鸣渊甲皇不会苏醒。|The emperor sleeps on Peaceful.
bell.star|手持渊底星敲响唤钟台，唤醒鸣渊甲皇。|Use a wellstar to wake the Abyss Emperor.
bell.alive|附近已经有一只鸣渊甲皇。|An emperor is already nearby.
bell.room|请在钟台上方留出 3 × 3 × 3 的空间。|Leave a 3 × 3 × 3 space above the bell.
bell.volley|甲皇瞄准了落点，横移躲开毒棘！|A volley is locked on. Sidestep the quills!
bell.quake|震地蓄力中，起跳或吹响黑笛！|Quake incoming. Jump or interrupt with a black whistle!
""")
pairs('deepwell.book.',"""
5|考古  /  听声辨路|Excavation  /  Follow the echo
6|探窟家  /  五阶笛|Explorers  /  Five whistles
7|传报船  /  寄回地面|Mail  /  Back to the surface
8|扎营  /  绳索与料理|Camp  /  Rope and meals
9|观察  /  原生生物|Field notes  /  Wildlife
10|不归之都  /  价值与收藏|The city  /  Value and display
11|诅咒  /  绝界行|Ascent  /  The Last Dive
12|尽头之漩  /  钟声|Final Maelstrom  /  The bell
13|个人图鉴  /  第 I 至 IV 层|Collection  /  I to IV
14|个人图鉴  /  第 V 至 VII 层|Collection  /  V to VII
dig|在深渊右键吹笛，跟着粒子找遗物土。用刷子轻刷三次，带回鉴定台。日纹对应图鉴左栏，月纹对应右栏。副手放一枚鸣纹碎片可反转结果。直接挖碎只能拿到陶片。|Blow a whistle and follow the sparks. Brush a bed three times. Use the find on a bench. Sun gives the left entry, moon the right. An offhand echo flake flips the sign. Mining gives only pottery.
rank0|赤笛能听到本层 48 格内未挖遗物的回声。|Red finds unexcavated beds within 48 blocks.
rank1|赤笛加软绒、鸣纹碎片制苍笛。潜行吹笛发信号。|Blue needs red, fluff and echo. Sneak to signal.
rank2|苍笛加断崖丝、紫水晶碎片制月笛。标记原生生物。|Moon needs blue, silk and amethyst. Marks fauna.
rank3|月笛加日轮棱晶、骸海盐制黑笛。打断近处甲兽。|Black needs moon, prism and salt. Stuns beasts.
rank4|鉴定台上主手命响之石，副手黑笛。刻名白笛只认主人。|Appraise a life stone with black offhand for a bound white whistle.
mail|深渊内头顶留六格空气。主手放飞传报船，副手寄出最多 16 件同类物品。默认寄给自己，也可先对潜行的队友使用。主世界空手点收报匣领取。待收 %s / 8。|Allow 6 air blocks overhead. Launch in the Abyss with up to 16 items offhand. Use on a crouching ally first to address it. Collect empty-handed in the Overworld. Pending %s / 8.
cook|绳挂在方块底部，持绳点已有绳段向下延长。锅置于点燃的营火上。主手与副手分别拿永恒香和巨杯露、骸海盐和生牛肉、灯冠甲壳和提灯果。炖 8 秒后用碗盛。|Hang rope under a block. Use more on it to extend. Set the pot on a lit campfire. Hold flower and dew, salt and raw beef, or shell and berry in opposite hands. Serve with a bowl after 8s.
forest|倒悬林里采提灯果有机会引来叶耳兽。拿果子喂它，每分钟可换一次绒毛。|Harvest ripe berries in II to attract a leafear. Feed it berries for fluff once a minute.
spines|三、四层的棘背兽会预判移动。潜行接近，看见紫色落点后横移。|Spinebacks in III and IV predict movement. Sneak past or sidestep after purple sparks appear.
shell|灯冠螯举钳时准备震地。起跳躲避，用黑笛或白笛使它露出软壳。|Lantern claws raise their pincers before a quake. Jump or stun with a black or white whistle.
scale|第六层天平可回收多余的图鉴遗物。副手留空，四级到特级换 1 至 5 颗价值珠。|In VI, offer spare relics with an empty off hand. Grades IV to special pay 1 to 5 pearls.
price|主手持珠。副手空、线、玻璃瓶、骨头、棱晶依次换碎片、丝、露、甲壳、命响之石，花 1、1、1、2、8 珠。|Hold pearls. Select with nothing, string, bottle, bone or prism for echo, silk, dew, shell or life stone. Costs 1, 1, 1, 2 or 8.
display|手持遗物点展台，空手取回。比较器从四级到特级依次输出 3、6、9、12、15。|Use a relic on a stand. Take it back empty-handed. Comparator strength rises by grade from 3 to 15.
ascent|第三层开始出现幻听，第四层会剧痛，第五层短暂失感，测绘仪也会失效。第六层成骸化持续 30 秒，叠层减速。每次上升前先看清排放区。|III brings phantom sounds, IV pain, V sensory loss and meter failure. Hollowing in VI slows you for 30s and stacks. Check outlets before climbing.
strict|本服开启绝界行。六层成骸化时再中诅咒，或七层中一次，立即死亡。留魂灯无效。|Last Dive ON. A second pulse while hollowed in VI or one pulse in VII kills even with a soul lamp.
normal|本服关闭绝界行。六、七层仍可修建回程，但反复触发负荷会致死。|Last Dive OFF. You can build a return route from VI and VII. Repeated pulses can still kill.
cleanse|返照镜可清除成骸化。停步只清空负荷。|A fate mirror clears hollowing. Rest resets strain.
summon|第七层的唤钟台，拿渊底星敲响。上方留足三格空间。和平难度不会唤醒甲皇。|Use a wellstar on the bell in VII. Leave three blocks of headroom. Disabled on Peaceful.
combat|地面火圈亮起后，看准时机起跳。远程毒棘向侧面躲。黑笛或白笛只在甲皇蓄力时生效。|Jump over the quake and dodge volleys sideways. Black or white whistles interrupt only during wind-up.
reward|主手渊鸣之心，副手渊底星，在鉴定台制成深渊冠冕。祝福能减轻一队人的上升负荷。|Appraise the heart with a wellstar offhand. The crown reduces strain for everyone close by.
index|已鉴定 %s / 15    足迹 %s / 7    绿色为已收录|Appraised %s / 15    Visited %s / 7    Green means known
hover|悬停查看能力。末页星号代表钟台遗物。|Hover for powers. The star marks the bell reward.
""")
for f,content in zip(files,d):
    f.write_text(json.dumps(content,indent=2,ensure_ascii=False)+'\n',encoding='utf8')
print(len(d[0]),'localized keys per language')

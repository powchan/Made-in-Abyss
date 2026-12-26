from makers import *
from animals import rows
tips="""
Ripens nearby Abyss crops. Check your orchard after feeding.
Marks nearby hostiles with luminous dust.
Digs up clay or flint, sometimes an Echo Flake.
Grants Absorption. It fights back if attacked.
Ducks its head and charges. Leave the line of dust.
Dives at the marked point. Dodge after the ring appears.
Drains life. Break line of sight behind stone.
Its shell blocks most damage. Wait for it to uncurl.
Listen for two chimes. Jump the wave and dodge the charge.
Gives its feeder a brief spell of invisibility.
Shares sugar and helps nearby crops mature.
Grants Slow Falling. Feed before leaving the canopy.
Reveals false callers. Defends itself if attacked.
Copies whistles. No coordinates means a false call. Avoid its blinding burst.
Casts silk at your feet. Leave the marked area to avoid a snare.
Swings its scythes in a cone. Circle behind it.
Pounces from the shadows. Track it with a Moon Whistle.
Dodge marked landings. Crouch when the chorus starts.
Shares a few lengths of Cave Rope.
Grants Jump Boost and Slow Falling together.
Points to nearby ore with a trail of sparks.
Shares Resistance. Defends itself if attacked.
Fans a gust in a cone. Crouch or put a wall behind you.
Targets your feet. Jump or move outside the circle.
Spits a line of acid that slows mining. Sidestep it.
Pulls prey closer. Use a cliff to break line of sight.
Pulls, pushes and dives. Crouch in wind, sidestep a dive.
Cures poison and withering near the thorns.
Restores health with nectar.
Condenses Chalice Dew.
Regenerates nearby explorers. Defends itself.
Spits poison at a fixed point. Leave the green cloud.
Roots prey in place before a melee attack.
Sheds pollen. Seek cover to avoid nausea and weakness.
Drains nearby hunters to heal. Separate it from its pack.
Sheds pollen and venom. Interrupt the healing aura with a Black Whistle.
Restores your air and grants Water Breathing.
Feed in water for a burst of speed.
Shares its glow to grant Night Vision.
Warms you up. Defends itself if attacked.
Lunges and reels prey closer. Swim sideways.
Freezes targets in a narrow beam. Hide behind ice.
Spits blinding ink. Mark a route to shore first.
Sends out a wave. Jump on land or take cover.
Draws you in before an ice beam and a wave. Use the pillars.
Trades gold nuggets for food.
Shares a brief spell of Luck.
Brings pottery shards or an occasional Value Pearl.
Draws nearby hunters away from its feeder.
Follows hands carrying gold. Inflicts weakness.
Reflects melee hits while glowing gold. Wait it out.
Dashes and causes hunger. Keep it in front of you.
Two pounces in quick succession. Dodge twice, then attack.
Stop attacking during the gold windup. Take cover or interrupt with a Black Whistle.
Shares torches for your expedition.
Marks nearby hunters and points to ore.
Sheds amethyst shards, rarely a Wellstar.
Cancels levitation and grants Slow Falling. Defends itself.
Marks prey with a ray, calling other hunters.
Causes levitation. Move off the circle to avoid ascent strain.
Detonates gravity underfoot. Step out of the circle.
Its cry disrupts the meter. Seek cover at the warning.
Alternates push and pull. Below half health watch for levitation. Save a whistle charge.
""".strip().splitlines()
def intro():
    assert len(tips)==len(rows)
    generated('field_journal','探窟生物志','Field Journal',('右键查阅。潜行瞄准生物右键，能在 32 格内记录它。','Use to browse. Sneak-use while aiming at a creature within 32 blocks to record it.'))
    recipe('field_journal','field_journal',1,['minecraft:book','minecraft:feather','echo_flake'])
    for ix,(row,tip) in enumerate(zip(rows,tips)):
        lang('deepwell.journal.note.'+B.keys[ix//9]+'_'+row[3],row[-1],tip)
    for k,zh,en in [
        ('note.leafear','出没于一、二、四层。采摘二层灯笼莓也可能引来。喂食可得软绒。','Layers I, II and IV. Harvest Lantern Berries in II to attract one. Feed for fluff.'),
        ('note.spineback','在三、四层伏击。看到毒刺摆动就横移，借石柱挡下飞刺。','Layers III and IV. Sidestep the volley and use a pillar as cover.'),
        ('note.lantern_claw','在五至七层出没。避开近身震波，蓄力时可以用黑笛打断。','Layers V to VII. Avoid its shock wave. Interrupt a windup with a Black Whistle.'),
        ('note.abyss_emperor','第七层用渊底星启动唤兽钟。近身震地，远处齐射，半血后攻击加快。','Use a Wellstar at the bell in VII. Shock waves up close, volleys at range. Faster at half health.'),
        ('title','探窟生物志','Field Journal'),
        ('old','跨层与深处','Other depths'),
        ('progress','观察 %s / 67   互动 %s / 67','Seen %s / 67   Studied %s / 67'),
        ('friend','可喂食','Forager'),('neutral','会反击','Defender'),('hostile','猎手','Hunter'),('boss','首领','Elder'),
        ('health','生命 %s','Health %s'),('armor','护甲 %s','Armor %s'),('attack','攻击 %s','Power %s'),
        ('food','喂食','Feed'),('drop','产物','Yield'),('stamp','已观察','Seen'),('fed','已喂食','Fed'),('won','已击败','Defeated'),
        ('blank','未记录','Unseen'),
        ('seen','已记录 %s。打开生物志查看。','Recorded %s. Open the journal to read.'),
        ('known','已记录过 %s。','Previously recorded %s.'),
        ('none','潜行瞄准 32 格内看得见的深渊生物。','Sneak and aim at an Abyss creature within 32 blocks.'),
        ('hint','潜行瞄准生物右键观察　·　左右切层，上下选生物','Sneak-use to observe. Left / right for layers, up / down for entries.'),
        ('chapter','第 %s 层','Layer %s'),
        ('altar','召唤','Call'),
        ('void','栖息','Lair'),
        ('flier','空中','Air'),('swimmer','水中','Water'),('ground','陆地','Land')]:
        lang('deepwell.journal.'+k,zh,en)
    # The original meter is available at the entrance. Make new systems
    # discoverable even for people playing without the external wiki.
    for k,zh,en in [
        ('start','在主世界找块平地，手持星之罗盘右键直达第一层。\n脚下不会留门。记下深渊这一侧的锚门坐标。\n深渊里用罗盘查井心，用测绘仪找返程锚门。\n右键来时的门，各自回到自己的出发点。\n原处堵住了？主副手都空着，潜行右键原门，\n尝试回世界出生点。深渊里床和重生锚会爆炸！\n按 1 至 5 切换章节。','Use the Star Compass on safe Overworld ground.\nYou reach Layer I. No gate is left at home.\nHere the compass points to the shaft center.\nA meter shows your gate. Use it to return.\nEach explorer goes back to their own start.\nBlocked? Empty both hands and sneak-use the gate\nfor world spawn. Beds and anchors explode here!'),
        ('15','开拓新路线  /  测线盘与生物志','New trails  /  Chart and journal'),
        ('16','开拓新路线  /  采集与锻造','New trails  /  Harvest and smithing'),
        ('17','开拓新路线  /  宝匣与唤兽台','New trails  /  Vault and altar'),
        ('18','七层索引  /  指向图标看用途','Landmarks  /  Hover over icons'),
        ('instruments','用刷子从第一层遗物土取得陶片，开采鸣纹矿取碎片。\n测线盘右键找本层大遗迹，潜行改找野外工坊。\n生物志配方无序。右键查阅食性、招式和掉落。\n潜行瞄准 32 格内的生物右键，记入个人观察簿。\n旧区块不补遗迹。请在未探索的井区再测。','Brush a layer I deposit for shards. Mine echo ore.\nUse the chart for a hall, sneak for a workshop.\nJournal recipe is shapeless. Use to browse.\nSneak and aim within 32 blocks to record wildlife.\nLook for a new shaft if the terrain predates 2.0.'),
        ('farm','成熟果丛、草药和菌株可以右键反复采收。叶和菌片做纤维。果实可以引来同层兽巢的动物。','Use ripe crops to harvest them. Leaves and caps make fibre. Use fruit on a local nest to attract wildlife.'),
        ('tame','空手右键当地小兽问它想吃什么。喂食可获得材料和帮助。两枚当地锭和纤维，配喂食或狩猎所得兽材，制成绑件。','Use an empty hand to learn its diet. Feed for gifts. Join two local ingots and fibre with fur or a fang to make bindings.'),
        ('suit','用本地锭和绑件做工具与防具。深渊内穿齐同材质四件，按物品提示触发专属效果。铁砧用本层锭修理。','Craft tools and armour with ingots and bindings. Match all four pieces in the Abyss. Repair with local ingots at an anvil.'),
        ('runestone','空手点门口路碑，查看本层玩法、三个机关及宝匣坐标。每人的机关进度独立。遇到陷阱试试潜行。','Use the entrance tablet with an empty hand for three rune positions and a vault. Progress is personal. Sneak past traps.'),
        ('chest','解开机关后空手开宝匣，领一件珍宝和一枚唤兽印。每人每座能领一次。工坊补给箱由队伍共用。','Solve the puzzle and open the vault barehanded. Each explorer gets one treasure and seal per hall. Supply crates are shared.'),
        ('call','用印右键同层的唤兽台，主动挑战首领。核心可做武器或战徽。集齐本层四种喂食材料或四种猎手材料，加一锭可再制印。','Use the seal at a local altar. An elder core makes a weapon or trophy. Four local gifts or four hunter drops plus an ingot make another seal.')]:
        lang('deepwell.book.'+k,zh,en)

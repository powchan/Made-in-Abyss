"""Player-facing chapters for the seven layers. Derive stats from the active game files."""
from atlasdata import *
guide='field_journal'
chart='ruin_chart'
dangers=['擦伤踩到它的生物。','使踩中的生物迟缓。','尖刺会直接造成伤害。','造成中毒，附近有解毒用的植物。','累积冻结并减速。','附加虚弱效果。','使人迟缓，视野变暗。']
fruits=['从铃穗丛摘下的甜果','蜜壶藤里积下的倒蜜果','从崖枣树丛摘下的枣','露珠莲结出的莲子','盐晶丛结出的梅子','琉璃穗成熟后的谷粒','星环藤结出的星环果']
wooduse={
'log':'能随放置方向转轴。直接锯成木板，或用斧头右键去皮。',
'wood':'六面覆盖树皮，适合铺树洞外墙。也能用斧头去皮。',
'stripped_log':'用斧头刮过的树干。两端保留年轮，能制成木板。',
'stripped_wood':'没有裸露年轮的去皮木，六面纹理一致。',
'planks':'本层木作的基础。加入原版木板标签，可以用来合成工作台。',
'wood_slab':'半格高，可以上下叠成整块木板台阶。',
'wood_stairs':'可组合内角、外角和倒放阶梯，适合给井壁铺斜路。',
'fence':'与邻接的栅栏、栅栏门连接，可在悬台外围用作护栏。',
'fence_gate':'用手或红石信号开关。安在栅栏出口，守住畜栏。',
'door':'木门占两格高，用手或红石开启。一次合成三扇。',
'trapdoor':'可以横放盖住竖井。留意开合时脚下的空隙。',
'button':'按下后发出短暂的红石信号，箭也能触发。',
'pressure_plate':'实体踩上或掉落物落上时会触发红石。',
'ladder':'贴在结实的墙上攀爬。上升仍会积累负荷，长梯应布置休息平台。',
'leaves':'用剪刀或精准采集保留叶块。普通破坏有 12% 的树苗掉落机会。',
'sapling':'放在上表面完整的方块上，留出树冠空间，等待成长或撒骨粉。'}
stoneuse={'crag':'当地的原岩。切石机能把它直接加工成多种纹理和形状。',
          'ashlar':'规整的磨制石材，可以继续砌成石砖。',
          'bricks':'整砖适合砌墙，也用于制作当地工坊和唤兽台。',
          'tiles':'拼接地砖。两块竖着排列可以加工出浮雕。',
          'rubble':'带裂纹的碎石。配合本层菌片可以做危险地面。',
          'mosaic':'带本层花纹的拼花砖。可用来标记回程路或区分楼层。',
          'pillar':'按放置方向转轴，适合拱门与支柱。',
          'glyph':'本层浮雕。制作灯具、战徽与召唤设施时用得到。',
          'lamp':'持续发出 15 级亮光，也是工坊和警示灯的零件。',
          'glass':'半透明的当地玻璃。可铺观景台，也可加工成玻璃板。',
          'pane':'窄玻璃板，可以与侧面的墙和相邻玻璃板连接。',
          'grate':'用当地金属锭制成的镂空隔栅。',
          'weave':'带当地纹样的织物，可做棚顶或织成地毯。',
          'carpet':'薄铺地毯，适合给支路或平台做颜色标记。',
          'metal':'用九枚同种金属锭压制，工作台可无损拆回。'}
devices={
 'guide':'在大遗迹入口，用空手阅读说明、三座机关的位置，以及宝匣和唤兽台的坐标。',
 'rune':'表面的罗马数字表示机关编号。解法跟随本层遗迹，进度归使用它的玩家。',
 'vault':'机关解开后空手领取两件奖励。每人每座一次，其他玩家仍能独立领取。',
 'altar':'主手持有同层唤兽印，右键发起一场可选的首领战。生存模式下召唤成功才会消耗印。',
 'cache':'一人空手打开后变成浮雕，内有三份本地果实、一枚金属锭和六根火把。全队共用一份。',
 'workshop':'每层的工坊都装有一台独特的设备。可以带回家，也能照配方另做一台。',
 'trap':'踩中可能引出一只当地猎手，成功后机关变为地砖。潜行绕过，或先用镐拆除。',
 'ward':'右键检测 16 格内的敌怪。有威胁时点亮，输出强度 15 的红石信号，约五秒后熄灭。',
 'trophy':'本层首领的纪念物。右键切换明暗，同时开关强度 15 的红石信号。'}
def path_item(key,i,k,category):
    b=bands[i]
    L=lambda name:local(i,name)
    nm=lambda name:titles[bandkey(i,name)]
    loc=level(i)
    label=labels[category]
    hall=link(halls[i])
    home=link(layer_ids[i])
    # Each page includes the actual recipes which create and consume the item.
    more=[layer_ids[i]]
    how=''
    origin='用下方配方制作。'+loc+'可以找到主要原料。'
    use=tip(key)
    args=[('地层',loc)]
    if k.endswith('_spawn_egg'):
        entity=mobpage(bandkey(i,k[:-10]))
        origin='在创造模式的地层物品栏取用。'
        use='生成'+link(entity)+'，便于观察外形和行为。'
        how='正常生存时可到'+loc+'寻找。水生动物需要水域，敌怪不能在和平难度存活。'
        more+=[entity,'bestiary']
    elif k in wooduse:
        use=wooduse[k];more+=['habitat']
        if k in ('log','leaves'):origin='在'+loc+'的树木上采集。'+('倒悬林中也能看到从顶上往下生长的树。' if i==1 else '')
        if k=='sapling':origin='普通破坏'+L('leaves')+'时有 12% 的机会获得一株。'
        if k.startswith('stripped'):origin='持斧右键'+L(k[9:])+'，再采下去皮后的木材。'
        if k in ('log','wood'):more+=[bandkey(i,'stripped_'+k)]
        if k=='leaves':more+=[bandkey(i,'sapling')]
        if k=='ladder':more+=['divert','relay']
        if k=='sapling':how='让上方至少留出 7 格高度、周围各留 2 格，以免树冠与建筑相撞。株高与形状因树种而异。'
    elif category=='stone':
        if k=='ore':
            use=nm('ingot')+'的来源。矿石表面有微光。'
            origin='到'+loc+'的岩壁或洞内寻找。推荐用'+('石镐' if i<2 else '铁镐')+'或更好的镐。'
            how='敲碎后获得'+L('raw')+'，直接熔炼矿石方块也能得到金属锭。'
            more+=[bandkey(i,'raw'),bandkey(i,'ingot')]
        elif k in stoneuse:
            use=stoneuse[k]
            if k=='crag':origin='用镐在'+loc+'采集。'
            more+=[bandkey(i,'ore'),'habitat']
        else:
            base,shape=k.rsplit('_',1)
            use='由'+L(base)+'加工的'+{'slab':'半格台阶，可上下叠放。','stairs':'楼梯，可倒放或自动转角。','wall':'矮墙，能与两侧的墙相连。'}[shape]
            how='带一台切石机到基地，可以按需逐块加工。'+('一块原料能切成两片台阶。' if shape=='slab' else '')
            more+=[bandkey(i,base)]
    elif k in devices:
        use=devices[k];more+=[halls[i],chart]
        origin='在'+loc+'的'+hall+'里寻找。'
        if k in ('cache','ward'):origin+='在野外工坊也有。' if k=='cache' else '野外工坊里也有，可以拆走。'
        if k=='workshop':
            origin='在'+loc+'潜行使用[[ruin_chart]]寻找'+b['hall'][2]+'，或者自行合成。'
            how=b['work'][0]
        if k=='rune':how='**这一层的规则**　'+b['rules'][0]
        if k in ('guide','rune','vault','trap','cache'):
            how+=(' ' if how else '')+'这些方块依附于遗迹，直接挖掘只掉'+L('crag')+'。'
        if k=='altar':
            how='只在对应层生效。确保顶部空旷，避开和平难度。附近已有同种首领时不能重复召唤。'
            more+=[b['animals'][8]['id'],bandkey(i,'token')]
        if k=='trophy':
            origin='击败'+link(b['animals'][8]['id'])+'，用得到的'+L('wild_heart')+'制作。'
            how='同一件材料也能制造'+L('arm')+'。做战徽前可以先决定想要武器还是陈列品。'
        if k=='ward':origin='可从'+b['hall'][2]+'带走，也能合成。';how='需要手动触发。潜伏的敌人离开后，可以再点一次检查。'
    elif k in ('token','prize','arm'):
        more+=[halls[i],b['animals'][8]['id'],'rewards']
        use=tip(key)
        if k=='token':
            origin='首次解开'+hall+'后，从'+L('vault')+'领取。还可以集齐本层四种喂食产物或四种猎手材料，再加一锭本地金属制作。'
            how='在'+loc+'用它右键'+L('altar')+'。召唤首领是可选挑战，不影响下层探索。'
        elif k=='prize':origin='解开'+hall+'的机关，从'+L('vault')+'取出。';how='同一座遗迹每名玩家只能领一次。去另一座同层遗迹可以再取一件。'
        else:origin='用'+link(b['animals'][8]['id'])+'掉落的'+L('wild_heart')+'合成。';how='除特别说明外，右键使用。攻击类效果只对可见敌怪生效。'
    elif k in ('jet','thorn','nest'):
        origin='可在'+loc+'寻找，也能合成。'
        if k=='thorn':how=dangers[i]
        if k=='nest':
            use='在'+loc+'用'+L('fruit')+'右键。有合适位置时消耗一个果实，引来一只本层可喂食的生物。'
            how='原生物种需要落脚面或水域。12 格内聚集了 5 只可喂食的当地动物时先腾出空间。召唤成功后，同类兽巢约 22 秒后能再用。'
            more+=['bestiary',guide]
        if k=='jet':how='潜行时不会触发。浮空和弹射仍可能带来上升负荷。'
    elif k.startswith('wild_'):
        animal=wild[key];s=species[animal][1];more+=[animal,bandkey(i,'token')]
        if s['slot']<4:
            use='喂食'+link(animal)+'获得的材料。'
            origin='在'+loc+'找到它，用'+L(s['food'])+'右键喂食。'
            how='喂食成功即可获得一份。同一只动物约一分钟后才会再次进食。'
        elif s['slot']<8:
            use=link(animal)+'掉落的战利品。'
            origin='在'+loc+'击败它，通常得到 1 至 2 份。'
            how='带上本层其他三种猎手材料，就能合成'+L('token')+'。'
        else:
            use=link(animal)+'的首领素材。'
            origin='在'+loc+'主动召唤并击败首领，通常掉落 1 份和 4 枚'+L('ingot')+'。'
            how='一份材料可以制作'+L('arm')+'或'+L('trophy')+'，两种都想要时需要再次挑战。'
            more+=[halls[i]]
        if i==5 and s['slot']!=8:how+='也能交给'+L('workshop')+'换取价值珠。'
    elif category=='gear':
        g=b['gear']
        more+=['equipment',bandkey(i,'ingot')]
        if k=='binding':
            use='制作一套本层装备时用到的连接件。每次产出两个。'
            origin='两枚'+L('ingot')+'、一份'+L('fiber')+'，加上'+L('wild_coat')+'或'+L('wild_fang')+'。'
            how='前者能从喂食取得，后者由猎手掉落。做全套防具要五个绑件。'
        elif k in ('helmet','chestplate','leggings','boots'):
            n=('helmet','chestplate','leggings','boots').index(k)
            args+=[('护甲',str(g['defense'][n])+' 点'),('韧性',str(g['toughness'])),('耐久',str([11,16,15,13][n]*g['factor']))]
            how='需要穿齐四件同材质防具才能在深渊获得套装效果。铁砧上用'+L('ingot')+'修理，支持原版盔甲纹饰。'
            more+=[bandkey(i,'binding')]
        else:
            use=use or dict(pickaxe='开采岩石和矿物，支持本层矿。',axe='砍树工具，右键可以给本层木材去皮。',hoe='耕地工具，也适合快速清理树叶。',shovel='开挖泥土、沙砾和雪层的工具。').get(k,'')
            args+=[('耐久',str(g['uses'])),('附魔能力',str(g['enchant']))]
            if k=='pickaxe':args+=[('挖掘等级',['木','石','铁','钻石','下界合金'][g['tier']]),('挖掘速度',str(g['speed']))]
            if k=='sword':args+=[('基础攻击伤害',f"{g['attack']+4:g} 点")]
            how='铁砧上用'+L('ingot')+'修复。'+('特殊命中效果只对敌对生物生效。' if k=='sword' else '')
            more+=[bandkey(i,'binding')]
    elif k in ('berry','herb','cap'):
        harvest={'berry':'fruit','herb':'leaf','cap':'mushroom'}[k]
        use='能重复采收的植株。成熟时右键一次得到'+('两份' if k=='berry' else '一份')+L(harvest)+'。'
        origin='在'+loc+'的岩台上采集。破坏后可以带走植株。'
        how='放在顶面平整的实心方块上，自然成熟或用骨粉催熟。收获后根株保留。'
        more+=[bandkey(i,harvest),'habitat']
    elif k in ('fruit','leaf','mushroom'):
        plant={'fruit':'berry','leaf':'herb','mushroom':'cap'}[k]
        use={'fruit':fruits[i]+'，直接吃恢复 3 点饥饿值。','leaf':'本层草叶，用于制药和提取纤维。','mushroom':'本层菌片，直接吃恢复 2 点饥饿值。'}[k]
        origin='到'+loc+'右键采收成熟的'+L(plant)+'。'
        how='可以喂给'+'、'.join(link(s['id']) for s in b['animals'][:4] if s['food']==k)+'。'
        if k=='fruit':how+='也能用来启动'+L('nest')+'。'
        more+=[bandkey(i,plant),'bestiary']
    elif k=='fiber':
        use='把叶片与菌片加工成的纤维，能织锦缎或加固金属绑件。'
        how='在基地种下'+L('herb')+'和'+L('cap')+'，成熟后能反复获取原料。'
        more+=[bandkey(i,'binding'),'habitat']
    elif k=='ingot':
        use='本层的装备金属。铁砧修理、红石警示设备和武器都能用到。'
        origin='熔炼'+L('raw')+'或'+L('ore')+'。大遗迹补给箱中也有一枚。'
        how='需要更快加工时用高炉，九锭可做成金属块储存。'
        more+=[bandkey(i,'binding'),'equipment']
    elif k=='raw':
        use='烧炼后得到一枚'+L('ingot')+'。'
        origin='在'+loc+'开采'+L('ore')+'。'
        how='用熔炉或高炉炼成锭。';more+=[bandkey(i,'ingot'),'equipment']
    elif k in ('tea','ration','skewer','meal'):
        more+=['equipment','camp']
        if k=='tea':
            use=['立即恢复 4 点生命。','获得 25 秒隐身。','获得 20 秒缓降。','解除中毒与凋零。','获得 40 秒水下呼吸。','获得 60 秒幸运。','获得 60 秒夜视。'][i]
            how='在饱食状态下也可以喝。恢复 2 点饥饿值，喝完退回玻璃瓶。最多叠放 16 瓶。'
        elif k=='meal':
            origin='烤熟'+L('skewer')+'即可。'
            how='满饱食度时也能食用。营火约需 30 秒，熔炉 10 秒，烟熏炉 5 秒。'
        elif k=='skewer':how='生串不能直接食用，先烤成'+L('meal')+'。'
        else:how='适合在战斗间隙进食。与'+L('meal')+'搭配可节省带肉的空间。'
    else:raise ValueError('Unclassified item '+key)
    assert use,(key,'intro')
    entry(key,label,use,origin,how,' '.join(dict.fromkeys(v for v in more if v!=key)),args,nm('ingot')+' '+roman[i]+' 第'+han[i]+'层 '+label)
def basic():
    entry(chart,'定位工具','手持右键，显示当前层附近大遗迹的路碑坐标。潜行右键改找野外工坊。','工作台合成。祈祷陶片来自刷掘遗物土，鸣纹碎片来自鸣纹矿。','只在深渊使用。火花指向目标，聊天栏给出完整坐标。优先确认 Y 值，直线距离不会绕开岩壁。按种子推算的位置在旧区块中可能落空，抵达后再测会排除已加载但缺少目标的地点。','ruins red_whistle hall-rim start',words='导航 找路 大遗迹 坐标 工坊')
    entry(guide,'观察工具','右键查阅全部 67 种生物。潜行瞄准 32 格内的深渊生物右键，记录一次观察。','工作台合成。用一本书、一根羽毛和一片鸣纹碎片。',photo('journal-0','图鉴中的模型会跟着鼠标转动。')+p('在书里单击左侧名字或滚动选择生物，用左右方向键切换地层。最后一组是跨层种类和鸣渊甲皇。','看到生物可以隔着距离记录，但岩壁会挡住视线。成功喂食或亲手击败敌怪，会额外留下互动记录。每名玩家各有记录，换一本书也不会丢失。')+note('两本读物','测绘仪的手记记录上升负荷、旧遗物和探窟工具。生物志可以直接查阅动物习性和产物。'),'bestiary field_meter equipment',words='图鉴 手记 学习 观察')
stops=[
[(-14,0,13),(14,0,13),(0,-4,23)],[(-14,5,12),(14,-4,13),(0,8,24)],[(-14,2,12),(14,4,17),(0,7,26)],
[(-14,2,12),(14,2,12),(0,4,24)],[(-14,-6,12),(14,-6,12),(0,-7,23)], [(-14,0,12),(14,0,12),(0,3,24)],[(-14,3,12),(14,6,12),(0,9,24)]]
hplan=[
('听钟入墓','穿过拱门，左右两排祈祷石各守着一口钟。第三口藏在中间下沉的墓室。','先在聊天栏记下三个编号。每座葬堂的起音和方向可能不同。','敲错后可以原地读聊天提示，回到第一声对应的钟再试。','中央阶梯通向下沉墓室。','越过音浪前，注意别踩到弹跳苔。'),
('辨出真声','抬头看右上方的树台，再看左下方的低巢。两条木桥在更高处交会。','把两只手都腾空，潜行触碰三朵花。看绿色粒子也能分辨真花。','站直后主手持笛右键真花。假声会招来猎手，白笛还要认主。','树巢悬在高低不同的木桥之间。','躲在树干后等俯冲落地，合唱时潜行。'),
('踩风过断桥','从栈道入口向左、右两座哨塔望去。风眼按你的朝向送出一段距离。失足后可从下方蓄水池找绳爬回。','先空走一遍，带木板、绳子和水桶。填好断口后再触碰第一根桩。','不限制触碰顺序。计时按游戏刻，超过 90 秒就从下一次触碰重新开始。','三个塔顶要靠气流和自建桥梁连接。','背靠矮墙，风起时潜行，不要站在突进线上。'),
('为三只花杯灌溉','走入水庭，两侧花杯各有一处祭盘，中央水道通向第三处。','第一处带一桶水。第二处需要净棘兰叶，第三处需要巨杯露。','看准编号再献上。材料错了不会扣，献过的位置也不会重复扣。按任意顺序都可以。','亭内开花的粉色植株可以采露。','有些花床能恢复生命，另一些长满毒棘。先认清地面。'),
('潜入冰下','从玻璃顶没封住的位置潜水。透明圆筒包围着三枚气阀，贴着底部寻找入口。','做一瓶本层药饮，先找发光的呼吸孔。采集补给后，重新把主手腾空。','上半身露在水面触不到有效开关。每次都让头部完全没入水中，再按气阀。','玻璃、冰柱和水下通道围绕观测站。','冰面上转身较慢。用冰柱挡住直射，震波到来前起跳。'),
('把价格配平','回廊两边是停用的摊位，第三枚砝码在后方的高台。','三枚砝码按编号分别重 2、3、5。读入口碑确认这一座的目标。','目标 5 可用单枚 5，也可以用 2 加 3。目标 7 选 2 和 5，目标 8 选 3 和 5。','在回廊的柱廊间寻找三枚砝码。','首领蓄力发出金光会反伤近战。等它收招再攻击。'),
('校准三条星轨','外圈阶梯通向高低错开的三座轮盘。不要急着站上发光的浮星阀。','读出当前数字和目标数字。每圈只有 0、1、2、3 四格。','先调第一环到位，再调第二环，最后单独调第三环。调过头就腾空双手，潜行右键反转。','在交错的星轨和阶梯之间找到轮盘。','留意脚下的重力陷阱。被挑起时的垂直位移仍会触发上升负荷。')]
worktips=[
'朝亮起的火花看，聊天栏还会报出坐标。大范围找遗物土请换用笛子。',
'把它放在撤退路旁。它只会引走当前正追你的普通深渊猎手，不影响首领。成功后冷却 15 秒。',
'桥面与机器等高，沿使用者的水平朝向延伸。若一格也铺不下，不会扣绳子。断桥前方有落脚台，先对准它。',
'苗圃可采到炼露所需的叶子，三份压成一份。也能直接右键成熟的巨杯花蕾采露。',
'一侧的水池能装水。留一格背包空位接回桶，再把浮冰铺到岸边。',
'只收本层喂食产物或猎手材料。副手放讨价砝码会多得一颗珠。把珠子拿去价值天平购买材料。',
'比较的是设备四周同一高度的四个点。到目标处再用测绘仪复核，看出口是否把力场导到了邻近基地。']
def practice(i):
    if i==5:
        return h('试一试砝码')+'<div id="scale-lab" class="puzzle"><div class="pickrow"><span>碑文目标</span><select id="weight-goal" aria-label="目标重量"><option>7</option><option>5</option><option>8</option></select></div><div class="pickrow">'+''.join(f'<button data-weight="{n}" aria-pressed="false">{roman[j]}　{n}</button>' for j,n in enumerate((2,3,5)))+'</div><output aria-live="polite" id="weight-result"></output></div>'
    if i!=6:return ''
    return h('试一试星环')+p('在上排输入自己碑文上的三个目标，下面一排是轮盘。点击加或减，观察相邻的环怎样联动。')+'<div id="ring-lab" class="puzzle"><div class="ring-columns">'+''.join(f'<div><label for="ring-{j}">目标 {roman[j]}</label><select id="ring-{j}">'+''.join(f'<option {"selected" if n==default else ""}>{n}</option>' for n in (1,2,3))+f'</select><strong id="digit-{j}">0</strong><div><button data-spin="{j}" data-step="-1" aria-label="反转第{han[j]}环">−</button><button data-spin="{j}" data-step="1" aria-label="正转第{han[j]}环">+</button></div></div>' for j,default in enumerate([2,3,1]))+'</div><div class="pickrow"><button id="restart-rings">归零</button><button id="next-ring">提示下一步</button><output id="orbit-result" aria-live="polite"></output></div></div>'
def hallmap(i):
    # Local axes use the entrance tablet as the origin. Only horizontal coordinates are projected.
    x0=169
    nodes=[('入口',0,2),('Ⅰ',*stops[i][0][::2]),('Ⅱ',*stops[i][1][::2]),('Ⅲ',*stops[i][2][::2]),('宝匣',0,34),('唤兽台',0,41)]
    def xy(a,d):return (x0-6*a,277-5.7*d)
    s='<svg viewBox="0 0 338 296" role="img" class="hallmap" aria-label="遗迹平面相对位置，入口在下，唤兽台在上">'
    for v in range(9,278,26):
        s+=f'<path d="M12 {v}H326" stroke="#16423d" opacity=".08"/>'
    for v in range(13,330,26):
        s+=f'<path d="M{v} 8V280" stroke="#16423d" opacity=".08"/>'
    for a,b in [(0,1),(0,2),(1,3),(2,3),(3,4),(4,5)]:
        x1,y1=xy(*nodes[a][1:]);x2,y2=xy(*nodes[b][1:])
        s+=f'<path d="M{x1} {y1}L{x2} {y2}" stroke="#56857c" stroke-dasharray="5 4" stroke-width="2"/>'
    for j,(name,x,v) in enumerate(nodes):
        u,y=xy(x,v);r=21 if 0<j<4 else 35
        c='#ac5939' if 0<j<4 else '#205c58'
        s+=f'<rect x="{u-r}" y="{y-14}" width="{r*2}" height="28" fill="{c}" rx="5"/><text x="{u}" y="{y+5}" font-size="14" font-weight="700" text-anchor="middle" fill="#fff4dd">{name}</text>'
    return s+'</svg>'
def hallpages():
    idx=photo('hall-2','倒悬听音塔的高台。所有大遗迹都在同一个深渊维度里。')
    idx+=h('带上两种定位工具')+p('想找遗物土，先吹[[red_whistle]]。想解机关，右键[[ruin_chart]]找入口路碑。潜行使用测线盘会改找工坊。')
    idx+=cookcards([chart])+note('井口由你决定','一片井区在每层都有一座主遗迹和一处工坊。地点取决于种子，层与层之间的朝向会变化。旧区块不会补生成。')
    idx+=h('选择一座遗迹')+table('地层/大遗迹/做什么/工坊',[(level(i),link(halls[i]),hplan[i][0],local(i,'workshop')) for i in range(7)])
    idx+=h('解锁与领取')+p('找到路碑后空手右键，聊天栏会显示三个机关、一个宝匣和一个可选唤兽台的坐标。每名玩家各解一次，宝匣按人发放。补给箱里的食物、火把和锭由全队共用。','宝匣给一件遗迹珍宝和一枚唤兽印。想回家就直接走，想挑战就在附近清出空地。唤兽台能带走，但只有原生层能用。')
    chapter('ruins','七种大遗迹各有一套机关，七处小工坊可以单独找到。所有路线都能自行搭桥、挖隧道或绕开。',idx,chart,'rewards equipment bestiary divert','地牢 解谜 遗迹图 首领 狩猎 路碑 坐标 导航 工坊')
    for i,b in enumerate(bands):
        prefix,hint,prep,answer,caption,arena=hplan[i]
        s=b['animals'];name=b['hall'][0]
        w=b['hall'][2]
        body=photo('hall-'+str(i+1),caption)
        body+=facts(('地层',level(i)),('位置',ys(i)),('入口工具',link(chart)),('机关',local(i,'rune')))
        body+=h('站在入口，背向井心')+p('下图标出相对位置。进门后往前为正，左右按身体朝向判断。虚线只表示位置关系，有时需要自己搭桥。')
        rows=[(roman[j],('右 '+str(-u) if u<0 else '左 '+str(u) if u>0 else '中央')+'，向前 '+str(v-2),('上 '+str(ht) if ht>0 else '下 '+str(-ht) if ht<0 else '同高')) for j,(u,ht,v) in enumerate(stops[i])]
        body+='<div class="maprow">'+hallmap(i)+'<div>'+table('编号/距路碑/高度',rows)+p('以路碑的方块高度为 0。宝匣向前 32 格，唤兽台向前 39 格，均与路碑同高。聊天栏里能查绝对坐标。')+'</div></div>'
        body+=h(prefix)+p(b['rules'][0],prep)+photo('node-'+str(i+1),'机关 Ⅰ 所在的平台。数字刻在机关表面。')
        body+=collapsible('展开解法和操作提醒',answer)
        body+=practice(i)
        body+=h('开宝匣之后')+cards([(bandkey(i,'prize'),bandkey(i,'prize'),tip(bandkey(i,'prize'))),(bandkey(i,'token'),bandkey(i,'token'),'用它挑战'+titles[s[8]['id']])])
        body+=p('挑战'+link(s[8]['id'])+'前，先看一遍场地。'+arena,s[8]['detail'])+h('野外工坊　'+w)+photo('post-'+str(i+1),w+'的工作区。')+p('在'+level(i)+'潜行使用[[ruin_chart]]即可定位。核心方块是'+local(i,'workshop')+'。',b['work'][0],worktips[i])
        body+=cookcards([bandkey(i,'workshop')])
        chapter(halls[i],hint,body,bandkey(i,'rune'),' '.join([layer_ids[i],s[8]['id'],bandkey(i,'arm'),'ruins']),prefix+' '+w+' '+titles[bandkey(i,'workshop')]+' 解法 大遗迹',parent='ruins',label=page_layer(i)+'　/　大遗迹')
def beast_rows(i,small=False):
    animals=bands[i]['animals']
    if small:
        return table('类别/种类',[(name,'、'.join(link(a['id']) for a in group)) for name,group in [('可喂食',animals[:4]),('猎手',animals[4:8]),('首领',animals[8:])]])
    return table('生物/类型/生命/喂食或召唤/产物',[(link(s['id']),groupname(s['slot']),str(s['health']),local(i,s['food']) if s['food'] else local(i,'token') if s['slot']==8 else '—',local(i,s['reward'])) for s in animals])
def groupname(slot):return '可喂食' if slot<4 else '猎手' if slot<8 else '首领'
def natural():
    begin=photo('journal-62','在生物志中可以转动模型、查材料和作战提示。即使还没遇见也能查阅。')
    begin+=h('如何观察')+p('把[[field_journal]]拿在手里。普通右键查阅，潜行瞄准生物右键记录。空手点一下本层的可喂食动物，它会告诉你想吃什么。','每层有四种可喂食动物、四种猎手和一位能主动召唤的首领。它们的素材可以制成当地装备或用来再次召唤。图鉴最后四种另有自己的出没范围和用途。')
    begin+=note('图中的生物','为方便比对外形，生物合影使用了展示台。自然探索时它们会分散在不同岩台和水域。表中 2 点生命值等于一颗心。')
    for i,b in enumerate(bands):
        begin+=h(page_layer(i))+beast_rows(i)
    begin+=h('跨层生物与鸣渊甲皇')
    intercept('bestiary','67 种原生生物中有 29 种可以喂食，30 种敌对，另有 8 位可选首领。按层查找名字，点开条目看图、材料和应对方法。',before=begin,icon=guide,keywords=' 观察 生物志 野生动物 首领 召唤')
    motion={'flier':'空中','ground':'地面','swimmer':'水中'}
    for key,(i,s) in species.items():
        animals=bands[i]['animals'];slot=s['slot'];group=slot//4
        same=animals[group*4:group*4+4]
        trait=motion[s['motion']]
        label=groupname(slot)
        product=bandkey(i,s['reward'])
        cap=('展示台上的'+titles[key]+'。' if slot==8 else '展示台从左到右依次是'+'、'.join(titles[o['id']] for o in same)+'。')
        body=photo(f'fauna-{i+1}-{1+group}',cap)
        body+=facts(('地层',level(i)),('活动',trait),('生命',str(s['health'])+' 点'),('护甲',str(s['armor'])+' 点'),('基础攻击',str(s['damage'])+' 点' if s['damage'] else '—'),('产物',link(product)))
        where='在水中寻找，兽巢附近留一片足够深的水池。' if trait=='水中' else '寻找能从地面起飞的开阔岩台，注意头顶。' if trait=='空中' else '沿着有落脚地的岩台走，看看植被和立柱后方。'
        if slot<4:
            food=bandkey(i,s['food'])
            body+=h('在哪里遇见')+p(where,'也可以手持'+local(i,'fruit')+'右键同层的'+local(i,'nest')+'，尝试引来一种当地动物。')
            body+=h('如何喂食')+p('手持'+link(food)+'对它右键。每次可收一份'+link(product)+'。两次投喂同一只动物，间隔约 60 秒。材料可以用来合成'+local(i,'token')+'。',s['detail'])
            more=[food,product,bandkey(i,'nest'),guide]
            summary=label+'的'+trait+'生物。'+s['detail']
        elif slot<8:
            body+=h('遇敌时')+p('在'+level(i)+'较暗的地方活动。'+where.replace('，兽巢附近留一片足够深的水池','，游到岸边可以避开部分追击'),s['detail'])
            body+=note('避开追踪','接近前先潜行。普通深渊猎手主动发现潜行者的距离会缩短到约 7 格，穿齐第二层套装后还可缩到约 3 格。已经被追击时可以试用'+local(1,'workshop')+'。')
            body+=h('战利品')+p('击败后通常得到 1 至 2 份'+link(product)+'。集齐本层四种猎手材料，加一枚'+local(i,'ingot')+'便可制作'+local(i,'token')+'。')
            more=[product,bandkey(i,'token'),bandkey(i,'ward'),guide]
            summary='第'+han[i]+'层的'+trait+'猎手。'+s['detail']
        else:
            summary='在'+link(halls[i])+'可以主动挑战的首领。'+s['detail']
            body+=h('怎样开始战斗')+p('解开'+link(halls[i])+'的机关，从'+local(i,'vault')+'领取'+local(i,'token')+'。回到同一地层，用这枚印右键'+local(i,'altar')+'。也能按下方配方再次挑战。')
            body+=cookcards([bandkey(i,'token_forage'),bandkey(i,'token_hunt')])
            body+=h('预警和走位')+p(s['detail'],hplan[i][5])
            body+=h('战利品')+p('击败后通常得到一枚'+link(product)+'和四枚'+local(i,'ingot')+'。首领材料既能做武器，也能做一枚可开关的发光战徽。')
            body+=cookcards([bandkey(i,'arm'),bandkey(i,'trophy')])
            more=[halls[i],product,bandkey(i,'arm'),'rewards']
        body+='<div class="reg">实体注册名 <code>deepwell:'+s['name_id']+'</code></div>'
        chapter(key,summary,body,product,' '.join(more),'deepwell:'+s['name_id']+' '+page_layer(i)+' '+label+' '+titles[product]+(' 首领 BOSS 召唤 打法' if slot==8 else ''),parent='bestiary',label=label+'　/　'+page_layer(i))
def listequip(i,keys):
    return '、'.join(local(i,k) for k in keys.split())
def habitat_page():
    body=photo('post-4','巨杯花圃的工坊。保留根株，能多次采叶。')
    body+=h('准备一个可以复种的营地')+steps(
        ('收集树苗','采树叶时用普通工具有 12% 的机会掉树苗。种在顶面平整的方块上，留出树冠空间。用骨粉可以催长。'),
        ('分别种果丛、草药和菌株','右键成熟植株，果丛收两枚，草药和菌株收一份。想把根株带走就直接挖下。'),
        ('找到材料的用途','果实可以引来本层动物。草叶和菌片加工成纤维，再配合本地金属、兽材制作装备。'))
    body+=h('七层采集表')+table('地层/树种/果丛与药草/矿石',[(level(i),local(i,'sapling'),listequip(i,'berry herb cap'),local(i,'ore')) for i in range(7)])
    body+=h('冶炼和石作')+p('第一、二层带石镐，第三层起建议至少带铁镐。矿石开采后，粗矿可用熔炉或高炉加工。在井口建一台切石机，可以直接把原岩切成台阶、楼梯或墙。','想搭一座跨层基地，可以把不同层的木梯接在一起。用当地木板做门和栅栏，用浮雕配上灯照亮井道。在长梯旁隔一段留一处落脚台，方便查看负荷。')
    body+=cookcards(['rim_ingot_smelting_raw','rim_crag_slab_cut'])
    body+=h('能踩的和不能踩的')+p('地面上带有鲜明图案的特殊方块会改变移动或施加效果。潜行可以避开本地气流类方块。')+table('地层/特殊地面/触发时/危险地面',[(level(i),local(i,'jet'),tip(bandkey(i,'jet')),local(i,'thorn')) for i in range(7)])
    body+=note('想在家里养动物','在原生层把兽巢放在有足够空间的地面上，拿当地果实右键。水生动物需要水。和平难度也能喂养，关闭生物生成则无法使用兽巢。')
    chapter('habitat','每层都有可以移植的树、三种作物和一种装备金属。大多数作物留在地上就能反复收获。',body,'goblets_sapling','bestiary equipment recipes inventory','矿脉 种植 种树 果实 移栽 木材 采集 冶炼 采矿 地面')
def tailor():
    ids='helmet chestplate leggings boots sword pickaxe axe shovel hoe'.split()
    for i in range(7):
        for key in ids:
            row=recipes[bandkey(i,key)]
            assert row['count']==1 and set(row['cost'])<=set([bandkey(i,'ingot'),bandkey(i,'binding'),'stick'])
        for q in ['forage','hunt']:
            assert set(recipes[bandkey(i,'binding_'+q)]['cost'])=={bandkey(i,k) for k in ('ingot','fiber','wild_coat' if q=='forage' else 'wild_fang')}
        assert set(recipes[bandkey(i,'fiber')]['cost'])=={bandkey(i,k) for k in ('leaf','mushroom')}
    options=''.join(f'<option value="{k}">{page_layer(i)}</option>' for i,k in enumerate(layer_ids))
    howmany=''.join(f'<option value="{i}">{i} 人</option>' for i in range(1,5))
    controls='<div class="selectors"><label>地层<select id="plan-layer">'+options+'</select></label><label>兽材来源<select id="plan-source"><option value="forage">喂食</option><option value="hunt">狩猎</option></select></label><label>份数<select id="plan-count">'+howmany+'</select></label></div>'
    toggles='<div class="choose-items">'+''.join(f'<button data-gear="{k}" aria-pressed="{str(i<4).lower()}"></button>' for i,k in enumerate(ids))+'</div>'
    presets='<div class="pickrow"><button data-outfit="armor">只做护甲</button><button data-outfit="tools">剑和工具</button><button data-outfit="all">全选</button><button data-outfit="none">清空</button></div>'
    return h('装备备料单')+p('选好地层、兽材来源和装备，再看整队从零开始要采多少材料。每人每种装备做一件。绑件和纤维按全队用量一起做，余量会留给下一次。')+'<div id="tailor" class="puzzle">'+controls+toggles+presets+'<div id="requirements" aria-live="polite"></div></div>'
def outfit_page():
    body=photo('seven-sets','盔甲架展示，从左到右是第一层到第七层。背后的木板、浮雕和灯来自同一地层。')
    body+=tailor()
    body+=h('第一套怎么做')+steps(
        ('先找金属和纤维','开采[[rim_ore]]，把粗矿炼成锭。种下[[rim_herb]]和[[rim_cap]]，用收来的叶片和菌片做[[rim_fiber]]。'),
        ('选一条兽材路线','用'+local(0,bands[0]['animals'][0]['food'])+'喂'+link(bands[0]['animals'][0]['id'])+'，或在暗处击败本层猎手。下面两种绑件配方选一种即可。'),
        ('给背包留一点余量','四件防具直接消耗 19 锭与 5 个绑件。从零开始需要 25 锭、3 份纤维和 3 份对应兽材，做完还会剩 1 个绑件，正好再做一把剑。'))
    body+=cookcards(['rim_binding_forage','rim_binding_hunt'])
    body+=h('七套防具')+p('头盔、胸甲、护腿和靴子必须同一材质。套装效果只在深渊内生效。混穿仍保留每件防具自身的护甲值。铁砧修理用对应金属锭。')
    body+=table('地层/四件套/护甲合计/触发条件与效果',[(level(i),listequip(i,'helmet chestplate leggings boots'),sum(b['gear']['defense']),tip(bandkey(i,'helmet')).split(' · ')[-1]) for i,b in enumerate(bands)])
    body+=h('工具与剑')+table('地层/挖掘工具/剑/命中敌怪时',[(level(i),listequip(i,'pickaxe axe shovel hoe'),local(i,'sword'),tip(bandkey(i,'sword'))) for i in range(7)])
    body+=h('打包一份热食')+p('带肉的生串要煮熟。在营火上烤 30 秒，熔炉 10 秒，烟熏炉 5 秒。熟串恢复 9 点饥饿值，干粮补 5 点，茶饮补 2 点。满饱食度时也能吃熟串或喝药饮。')
    body+=table('地层/干粮和茶/热食/效果',[(level(i),listequip(i,'ration tea'),local(i,'meal'),tip(bandkey(i,'meal')).split('，')[-1]) for i in range(7)])
    body+=cookcards(['rim_skewer','rim_meal_fire'])
    chapter('equipment','想要走得更快、潜水更久或躲过猎手，先按目的选套装。七层的配方共用一套做法，材料要取自同一层。',body,'sea_chestplate','habitat rewards recipes camp','防具 武器 盔甲 合成 套装 料理 食谱 工具 剑 镐 计算器 备料单 队伍')
def reward_page():
    body=photo('hall-6','千价回廊。配平三座砝码后，存放珍宝的宝匣会为你解锁。')
    body+=h('先解机关，再决定要不要打')+p('空手右键路碑，确认三个机关、宝匣和唤兽台的位置。每座遗迹都有一件可以直接用的珍宝，附送一枚唤兽印。战斗前可以先拿走珍宝回家。','首领战需要在对应地层主动触发。同一地点也能用新制的印再次挑战。击败它拿到核心，一份材料可以做一件首领武器或一面战徽。')
    body+=h('宝匣中的七件珍宝')+table('遗迹/珍宝/用途',[(link(halls[i]),local(i,'prize'),tip(bandkey(i,'prize'))) for i in range(7)])
    body+=h('首领材料做什么')+table('首领/材料/武器/效果',[(link(b['animals'][8]['id']),local(i,'wild_heart'),local(i,'arm'),tip(bandkey(i,'arm')))for i,b in enumerate(bands)])
    body+=h('准备第二次挑战')+p('不想去另一片井区找新遗迹，可以集齐四种喂食产物，或收集四种本地猎手材料。两种方式都需要加一枚金属锭。右键战徽可以开关灯光和红石信号。')
    body+=cookcards(['rim_token_forage','rim_token_hunt'])
    body+=note('还有一类遗物','这里列出的珍宝和武器与日月遗物分开收集。想看刷掘得到的十四件遗物，查[[relics]]。想挑战第七层的另一位首领，查[[abyss_emperor]]。')
    chapter('rewards','七件机关珍宝可以直接使用。七件首领武器需要击败对应首领，再用核心制作。',body,'vortex_arm','ruins bestiary relics abyss_emperor','掉落 宝物 唤兽印 战徽 珍宝 遗物 BOSS 首领 武器')
def link_pages():
    for i,b in enumerate(bands):
        key=layer_ids[i]
        new=h('遗迹和工坊')+cards([(halls[i],bandkey(i,'rune'),hplan[i][0]+'，可取得'+titles[bandkey(i,'prize')]),(bandkey(i,'workshop'),bandkey(i,'workshop'),b['hall'][2]+'　·　'+b['work'][0])])
        new+=h('本层采集')+related([bandkey(i,k) for k in ('log','berry','herb','cap','ore','binding','jet','nest')])
        new+=h('生物和首领')+beast_rows(i,True)
        pg=pages[key]
        pg['body']=pg['body'].replace('<h2>回程前留意',new+'<h2>回程前留意')
        intercept(key,keywords=' '+b['hall'][0]+' '+b['hall'][2])
    first=h('再带两件小工具')+cards([(chart,chart,'普通右键找大遗迹，潜行右键找工坊。'),(guide,guide,'查阅生物习性，记下已经找到的种类。')])
    intercept('start',after=first)
    intercept('camp',after=note('更多野炊选择','原料就地取材。每层都能准备一份干粮、一份热食和一瓶药饮。查看[[equipment|七层食谱]]。'))
    intercept('home',after=h('想从哪里开始？')+cards([('habitat','forest_sapling','把每一层的树和植物带回井口。'),('rewards','city_arm','查七件珍宝和七件首领武器。'),('hall-city','city_rune','试着配出回廊的目标重量。'),('hall-vortex','vortex_rune','在三个星环之间练习联动。')]))
def install(inv,cat):
    basic()
    for key,(i,k) in by_id.items():path_item(key,i,k,cat[key])
    hallpages()
    natural()
    habitat_page()
    outfit_page()
    reward_page()
    link_pages()
    for key in ('ruins','habitat','equipment','rewards'):pages[key]['label']='深入七层'
    for key,r in recipes.items():
        if r['out'] in newids:
            pages[r['out']]['tags']+=' '+' '.join(names[t] for t in r['cost'])+' 配方'

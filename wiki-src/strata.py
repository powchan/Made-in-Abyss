from lib import *

places=['祈祷墓地','倒悬林哨所','悬崖支架','巨杯花圃','盐晶码头','黄金市集遗址','唤钟台遗址']
effects=['反胃 5 秒','反胃 6.25 秒、虚弱 4.5 秒','幻听声、反胃 6.5 秒、缓慢 3.5 秒、黑暗 5 秒',
         '虚弱Ⅱ 5.5 秒、挖掘疲劳 4.5 秒','黑暗 5.5 秒、缓慢 5 秒、失明 4 秒、感官剥夺 7 秒',
         '成骸化 30 秒、虚弱Ⅲ 7.5 秒、缓慢Ⅱ 6 秒、黑暗 5.25 秒','失明 3.5 秒、虚弱Ⅳ 8 秒、缓慢Ⅱ 6 秒']
damage=[0,0,1,2,2,4,6]
landscapes=[
 ('苔崖围着开阔的井口，附近有许多缓坡。第一件值得做的事，是找到从崖边回到门口的路。',
  '找带蓝色纹路的石柱。柱下长有白色的[[eternal_flower]]，周围的地砖间嵌着两块遗物土。先刷日纹，[[star_compass]]能帮你找井心。喜欢挖隧道也可以先选月纹。',
  '用石镐开采[[echo_ore]]。先花两枚碎片做三枚导流锚，等回程梯修好，再考虑用碎片反转鉴定结果。',
  '普通锚通常就能覆盖这里的原场。先用测绘仪确认喷向废洞的方向，再检查旁边是否有同伴的梯井。','eternal_flower prayer_stone relay'),
 ('树木和藤蔓从岩棚下垂，回声可能来自头顶。找遗址时先看 Y 值，再决定向哪座树冠搭桥。',
  '倒悬木柱支起木板屋顶，侧面垂着绳子，哨所里还有一座[[appraisal_bench]]。采摘[[lantern_bush]]后，留意附近的[[leafear]]。',
  '一块遗物土给两份绒毛。留一份做[[blue_whistle]]，另一份配纸、线和箱子做两艘[[mail_balloon]]。带着[[silk_spindle]]时，一根线就能临时织八节绳。',
  '眼前的树冠可能挡住上方落脚处。选实心支撑挂绳，在绳子旁预留一格平台，攀爬几格就能停下来。','lantern_bush inverted_log blue_whistle mail_balloon'),
 ('岩针之间横着天然石桥。想去另一侧时可以先沿桥平移，再找适合攀升的岩壁。',
  '在有两道深板岩拱门的支架下找织布机、蛛网和悬绳。拱门附近的地面有日月两块土。潜行接近，看到紫色预警粒子就立刻侧移。',
  '[[cliff_silk]]可以做月笛，也能一次织十二节绳。优先找[[cliff_hook]]方便横移，缺矿时换[[sounding_pick]]。断崖丝还能代替羽毛补做一把刷子。',
  '崖钩给的是牵引力。朝上拉时照样积累负荷，尽量瞄准同一高度的墙面，给自己留出落脚位置。','cliff_hook moon_whistle spineback'),
 ('层层叠起的花杯中盛着水。粉白色岩壁能帮你定位，崖边则开始出现能改良导流锚的矿石。',
  '寻找浅水槽、粉色支柱和发光的[[cup_bulb]]。花圃中间有一口锅，使用前先检查下面是否有燃烧的营火。',
  '背包里如果还有第一层的永恒香，可以用巨杯露煮汤。在岩壁上找到[[prism_ore]]，用铁镐采下棱晶，就能把一枚普通锚升级成[[deep_relay]]。',
  '同一片崖壁上的力场有高有低。比较脚下、头顶六格与十二格的数据。遇到棘背兽时，[[thorn_salve]]能解毒并恢复生命。','cup_bulb herb_soup deep_relay'),
 ('冰湖和白色肋骨横穿井壁。在冰面上先标好离开水域的位置，给上岸后找路留点余地。',
  '甲壳砖拱门、海晶灯和蓝冰路通向码头。用镐敲下两侧的[[salt_rock]]，每块能取得 2 至 4 份骸海盐。',
  '用月笛、日轮棱晶和骸海盐制作[[black_whistle]]。下水前启动[[tide_lung]]，遇到灯冠螯举钳就起跳或吹笛打断。',
  '感官剥夺会让测绘仪暂时失灵。先等七秒，或使用第六层的返照镜。爬梯前做一段用火把或异色方块标出的退路。','salt_rock black_whistle lantern_claw'),
 ('穹顶和断柱把岩壁分成许多平台。这里能用重复的遗物换东西，也能做出只回应自己的白笛。',
  '沿着地上的嵌金砖寻找拱门和[[value_scale]]。天平可以搬走，交易时请站在第六层。',
  '先鉴定月纹的[[life_stone]]。想留一枚用于恢复，可以再攒八颗价值珠，用日轮棱晶指定换购第二枚，拿它和黑笛去鉴定台刻名。',
  '触发一次诅咒会进入成骸化。歇脚只清掉负荷，状态要等 30 秒或用[[fate_mirror]]解除。严格绝界行开启时，状态未消失就再触发会死亡。','exchange white_whistle hollowing'),
 ('螺旋状的岩台围着紫色渊底。渊底星能用来制作星落铃，也可以留到挑战甲皇。',
  '四根哭泣的黑曜石柱围着十字形金纹，正中是[[calling_bell]]。只想采集时可以直接刷两块土，不必敲钟。',
  '每块土都给一颗[[wellstar]]。挑战前至少留两颗，一颗用于唤醒[[abyss_emperor]]，另一颗在获胜后与渊鸣之心制作[[abyss_crown]]。',
  '有些薄层的原场超过 4.00。重叠两枚深压锚或绕开这一段，别忘了复测。严格绝界行开启时，第一次触发诅咒就会死亡，留魂灯也无法挡住。','star_chime abyss_emperor abyss_crown')]

def cutaway(compact=False):
    # The drawing is interpretive. Each hit area maps to a distinct real 96-block stratum.
    caption='七层示意图 · 选择地层查看详情'
    lessons=['听懂石碑的钟声','辨认倒悬的真花','修复断桥','备好水庭的祭品','打开冰下的气阀','配平黄金秤','复位三个星环']
    body=f'<section class="cutaway{" smallmap" if compact else ""}" aria-label="{caption}">'
    edges=(0,7,18,33,48,60,76,100)
    for i,k in enumerate(layer_ids):
        span=edges[i+1]-edges[i]
        body+=f'<div class="cut-band"><a href="#{k}" class="cut-strip" aria-label="地图上的{titles[k]}" data-zone="{i}" tabindex="-1"><img data-art="descent" style="height:{10000/span:.5f}%;top:{-100*edges[i]/span:.5f}%" alt="" loading="lazy"></a>'
        extra='' if compact else f'<a class="cut-lesson" href="#guide-{k}">{lessons[i]} {el("arrow",15)}</a>'
        loot=img(relic_ids[i*2],29)+img(relic_ids[i*2+1],29) if compact else f'<span>{places[i]}</span>'
        body+=f'<div class="cut-row" data-depth="{i}"><a class="cut-layer" href="#{k}"><span class="num">{roman[i]}</span><span><b>{titles[k]}</b><small>{ys(i)}</small></span><span class="cut-find">{loot}</span>{el("right",15)}</a>{extra}</div></div>'
    return body+'</section>'

def atlas():
    body='<div class="locate"><div><b>我在哪一层？</b><small>输入脚下方块的 Y 坐标</small></div><label>Y <input id="height" type="number" value="248" min="-384" max="287" step="1" inputmode="text"></label><output id="at-height" aria-live="polite"></output><a class="wiki" id="walk-at-height" href="#trip-rim">本层怎么走 →</a></div>'
    body+=cutaway()+p('插画是探窟路线示意。点击图中的地层查看物产与回程风险，点机关名称打开实战教程。实际入口由你在主世界的基岩上选定。')+h('七层实机风景')+'<div class="plates">'
    for i,k in enumerate(layer_ids):
        body+=f'<a href="#{k}"><img data-shot="layer-{i+1}" alt="" loading="lazy"><div><span class="num">{roman[i]}</span><h3>{names[k]}</h3><span>{ys(i)}　·　{places[i]}</span></div>'+el('arrow',19)+'</a>'
    body+='</div>'+note('这些照片怎样拍的','七张图来自同一份 2.1.0 测试存档。角色曾在生存模式下连续穿过六道层界，拍摄全景时另行调整了相机。你的井口和遗址位置会随种子变化。')
    body+=h('选一条自己的路线')+cards([('whistles','white_whistle','带着材料走一遍五阶笛的升级路线'),('dig','sealed_relic','每层一对日纹与月纹，凑齐十四件'),('divert','deep_relay','修一条能反复走的回程梯'),('bestiary','venom_spine','寻找原生生物，了解战利品')])
    chapter('atlas','深渊是独立维度，从 Y 287 延伸至 Y −384，共 672 格。每隔 96 格换一层。步行、攀爬、挖掘或搭桥都能直接跨界，建筑可以贯穿七层。',body,'star_compass',keywords='地图 高度 坐标 地形 层界 深界 维度 深度 分布')
    for i,k in enumerate(layer_ids):
        intro,find,loot,back,more=landscapes[i]
        body=photo('layer-'+str(i+1),'深界'+han[i]+'层　·　'+titles[k]+'　/　'+ys(i),'panorama')
        body+=facts(('高度',ys(i)),('遗址',places[i]),('单次基础伤害',str(damage[i])+' 点'),('传报船耗时','约 '+str((i+1)*10)+' 秒'))
        body+=h('怎么认出'+places[i])+p(find)
        body+=h('能带回什么')+'<div class="pairloot">'
        for m in [0,1]:
            r=relics[i*2+m]
            body+=f'<a class="find" href="#{r["key"]}"><div>'+img(k+('_moon2' if m else '_sun2'),31)+('月纹' if m else '日纹')+el('arrow',16)+img(r['key'],39)+'<b>'+titles[r['key']]+'</b></div><p>'+r['use']+'</p></a>'
        body+='</div>'+p('每块土刷三下，得到一件[[sealed_relic]]，另得 '+link(supplies[i],ic=True)+' × '+('1' if i==6 else '2')+'。'+link('dig','查看日月反转方法')+'。',loot)
        ordered=[link(m) for m in creatures if i in habitats[m]]
        mobs='、'.join(ordered)+('。这里也可以主动唤醒[[abyss_emperor]]' if i==6 else '')
        body+=h('回程前留意')+p('这一层还能遇见'+mobs+'。',back)
        body+=note('上升负荷每满 6 点','默认造成 '+str(damage[i])+' 点基础伤害，并附带'+effects[i]+'。[[field|查看完整规则]]。','warn' if i>=4 else 'tip')
        body+='<nav class="adjacent">'+(link(layer_ids[i-1],'↑　'+titles[layer_ids[i-1]]) if i else link('gate','↑　主世界锚门'))+link('atlas','全层地图')+(link(layer_ids[i+1],titles[layer_ids[i+1]]+'　↓') if i<6 else link('divert','规划返程　→'))+'</nav>'
        chapter(k,intro,body,'relic_bed_'+k,more,'第'+han[i]+'层 第'+str(i+1)+'层 '+str(i+1)+'层 深界'+han[i]+'层 '+places[i]+' '+ys(i),parent='atlas',label='深界'+han[i]+'层　·　'+roman[i])

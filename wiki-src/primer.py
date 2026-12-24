"""Illustrated starter book printed locally with Chromium. All data and images are local."""
from atlasdata import *
from strata import places,damage,effects
from expansion import hplan

OUTDIR=ROOT/'tmp'/'pdfs'
PDF=ROOT/'output'/'pdf'
OUTDIR.mkdir(exist_ok=True,parents=True)
PDF.mkdir(exist_ok=True,parents=True)
expand(allids+special+['brush','spectral_arrow'],{},{})
photo_update()
shots['rim-painting']=inline((SRC/'art/rim.jpg').read_bytes(),'jpeg')
pages_out=[]
WIKI='https://powchan.github.io/made-in-abyss/wiki/'
chapters=[
    ('guides','全部教程'),('guide-gate','第一次开井'),('guide-dig','发掘与鉴定'),
    ('divert','试算导流'),('atlas','按高度查层'),('bestiary','生物图鉴'),
    ('equipment','计算备料'),('ruins','遗迹平面图'),('guide-map','定位遗迹'),('guide-mail','传报船寄货')
]
def online(key,label):
    return f'<a href="{WIKI}#{key}">{escape(label)}</a>'
def chapter_link(num):
    key,label=chapters[num-1]
    return online(key,'在线查阅　·　'+label)

def picture(k,desc='',cls=''):
    return f'<figure class="{cls}"><img src="{shots[k]}" alt="{escape(desc)}">'+(f'<figcaption>{desc}</figcaption>' if desc else '')+'</figure>'
def icon(k,size=38):
    if k=='relay':k='deepwell:block/relay_dial'
    return f'<img class="icon" alt="" style="width:{size}px;height:{size}px" src="{icons[k]}">'
def pad(s):
    return ''.join('<p>'+q+'</p>' for q in s.split('|'))
def block(label,desc,ico=''):
    return '<div class="info">'+(icon(ico,38) if ico else '')+'<div><h3>'+label+'</h3>'+pad(desc)+'</div></div>'
def note(label,s):
    return f'<aside><b>{label}</b>　{s}</aside>'
def page(top,title,sub,body,theme='jade'):
    num=len(pages_out)+1
    top=top.split('　')[0]+'　/　'+f'{num:02d}'
    pages_out.append(f'<section class="{theme}"><header><div><i></i>来自深渊　/　探窟入门</div><b>{top}</b></header><main><h1>{title}</h1><p class="sub">{sub}</p>{body}</main><footer><span>JAVA 版　 ·　FORGE + FABRIC　 /　 2.1.0</span>{chapter_link(num)}<span>探窟手记　　<b>{num:02d}</b></span></footer></section>')
def shortname(k):return titles[k].replace('红石粉','红石').replace('鸣纹碎片','鸣纹').replace('祈祷陶片','陶片')
def grid(key):
    cells=''.join('<span>'+shortname(k)+'</span>' if k else '<span class="empty"></span>' for k in recipes[key]['slots'])
    return '<div class="matrix"><div class="itname">'+icon(key,34)+titles[key]+'</div><div class="work">'+cells+'</div></div>'
def box(cls,body):return '<div class="'+cls+'">'+body+'</div>'
def head(text):return '<h2>'+text+'</h2>'
def letter(txt,col):return f'<b class="token" style="--color:#{col}">{txt}</b>'
css="""
@page{size:A4;margin:0}
*{box-sizing:border-box;-webkit-print-color-adjust:exact;print-color-adjust:exact}
html,body{margin:0;padding:0}body{color:#203b37;font:10.6pt/1.64 'Microsoft YaHei','Microsoft JhengHei',sans-serif}
section{--tone:#0b655a;position:relative;width:210mm;height:296.7mm;background:#fcfbf5;padding:12mm 15mm 13mm;break-after:page}
section:last-child{break-after:auto}
section.ochre{--tone:#955229}section.indigo{--tone:#485183}section.blue{--tone:#246176}
header,footer,.itname,.legend,.trip,.ribbon,.num{display:flex;align-items:center;justify-content:space-between}
header{border-bottom:1px solid #b2bfb3;padding:0 0 3mm;margin-bottom:6mm;font-size:9pt;letter-spacing:.5pt;color:var(--tone);font-weight:bold}
header i{display:inline-block;width:8px;height:8px;transform:rotate(45deg);background:#af7031;margin:0 10px 0 2px}
footer{position:absolute;bottom:9mm;left:15mm;right:15mm;color:#66736a;border-top:1px solid #b8c3b7;padding-top:2.5mm;font:8pt/1.2 'Microsoft YaHei',sans-serif;letter-spacing:.7pt}
a{color:inherit;text-decoration:underline;text-underline-offset:1mm;text-decoration-color:#9b8656}
footer a{color:#1f574b;letter-spacing:.3pt}
.front footer a,.ending a{color:#ffdd9e;text-decoration-color:#f2cc82}
footer b{font:700 13pt/1 Consolas;color:var(--tone)}
main{position:relative}h1,h2,h3,p,figure{margin:0}
h1{font:700 25pt/1.32 'SimSun','STSong',serif;color:#183c37;letter-spacing:.9pt;margin-bottom:2.5mm}
h2{font:bold 14pt/1.4 'Microsoft YaHei';margin:5mm 0 3mm;color:var(--tone)}
h3{font:bold 11pt/1.52 'Microsoft YaHei';margin-bottom:1mm;color:var(--tone)}
p{line-height:1.72;text-align:justify}.sub{font-size:11pt;line-height:1.7;margin-bottom:5mm;color:#4d645c}
figure img{display:block;width:100%;height:auto;object-fit:cover;border-radius:1.7mm}
figcaption{font-size:9pt;color:#687369;margin-top:1.6mm}
aside{margin:4.5mm 0;padding:3.1mm 4mm;border-left:3px solid #ad6c2c;color:#4d4532;background:#f4eddb;font-size:10pt;line-height:1.65}
aside b{color:#8a4c1c}
.icon{image-rendering:pixelated;flex:none}
.info{display:flex;gap:3.6mm;align-items:flex-start;min-width:0;margin-bottom:3mm}.info .icon{margin-top:1.4mm}
.twins,.grids,.bands{display:grid;grid-template-columns:1fr 1fr;gap:5mm}.twins>*,.grids>*{min-width:0}
.grids{grid-template-columns:repeat(3,minmax(0,1fr));gap:3.5mm}
.matrix{border:1px solid #c3cabc;padding:2.8mm;border-radius:2mm;background:#fffefa}
.itname{justify-content:flex-start;gap:2mm;color:var(--tone);font-weight:600;font-size:10.5pt}
.work{display:grid;grid-template-columns:repeat(3,1fr);gap:2px;background:#ccc9ba;padding:2px;margin-top:2mm}
.work span{background:#f2f5e9;display:grid;align-items:center;text-align:center;color:#183f35;height:8.4mm;font-size:8.6pt;letter-spacing:-.3pt;font-weight:bold}
.work span.empty{background:#ebe6d9}
.redirect img{height:52mm;object-position:center 51%}
.row{display:grid;grid-template-columns:41mm 1fr;align-items:center;gap:5mm;padding:1.9mm 0;border-bottom:1px solid #ccd4c7}
.row img{width:41mm;height:22.6mm;object-fit:cover;border-radius:1.2mm}
.row h3{display:flex;justify-content:space-between;font-size:11pt;align-items:center;margin-bottom:1mm}
.row span{font-size:9pt;font-weight:400;letter-spacing:0}.row p,.legend{font-size:9.6pt}
.token{display:inline-flex;align-items:center;justify-content:center;min-width:29px;background:var(--color);color:#f7f8ed;margin-right:2mm;font-size:10pt;line-height:22px;border-radius:3px}
.full img{height:76mm}
.wide img{height:65mm}
.strip{display:flex;gap:3.4mm;justify-content:space-between;margin:3mm 0}
.strip>div{display:flex;align-items:center;gap:1.8mm;font-size:9.2pt;font-weight:bold;color:var(--tone)}
.strip .icon{width:8mm;height:8mm}
.coat{display:flex;gap:3mm;margin-top:1.9mm;align-items:center;border-bottom:1px solid #d2dacd;padding-bottom:1.3mm}
.coat b{width:36mm;color:var(--tone);font-size:10pt}.coat span{flex:1;font-size:10pt}
.vault{margin:1.5mm 0 4.5mm;display:grid;grid-template-columns:81mm 1fr;gap:4mm;align-items:center}
.vault h3{font-size:13pt;margin-bottom:1mm}.vault p{font-size:10pt;line-height:1.66}
.vault .meta{font-size:9.4pt;color:#7c4f27;margin-bottom:1.6mm;font-weight:bold}
.vault img{height:43.5mm}section:nth-child(10) .info{margin-bottom:1.8mm}section:nth-child(10) h2{margin-block:3mm 2mm}section:nth-child(10) .ending h2{margin-top:0}
.ending{padding:5mm 6mm;background:#144039;color:#eaf2e3;border-radius:2mm}.ending h2{color:#ffdd9e;margin-top:0}
.front{padding:0;color:#f9f3db;background:#102f2a}
.front .hero{margin:0;display:block}
.front .hero img{height:170mm;object-fit:cover;object-position:100% 50%;border-radius:0}
.front .ribbon{position:absolute;top:0;width:100%;padding:6mm 15mm;font-weight:bold;background:#123831;color:#f2e6be;letter-spacing:1pt;font-size:9pt}
.front .piece{position:relative;margin:-15mm 15mm 0;padding:8.3mm 9mm 8.5mm;z-index:1;background:#f6f1e1;color:#1c433b;border-top:4px solid #c79050}
.front .piece small{font-size:9pt;font-weight:bold;letter-spacing:2pt;color:#93602a}
.front h1{font:700 36pt/1.4 'SimSun',serif;letter-spacing:4pt;margin:2mm 0;color:#124338}
.front .piece p{font-size:11pt}
.front .num{margin:10mm 17mm 0;gap:5mm}.front .num div{flex:1}
.front .num b{font:700 23pt/1.5 Consolas;color:#efc68a;display:block}
.front .num span{font-size:9pt;letter-spacing:.4pt}
.front footer{color:#d2e0d1;border-color:#41756c}.front footer b{color:#f8d390}
"""
pages_out.append('<section class="front">'+picture('rim-painting','','hero')+'<div class="ribbon"><span>深 界 探 窟 手 记</span><span>MADE IN ABYSS</span></div><div class="piece"><small>JAVA 版模组　 /　 探窟入门</small><h1>来自深渊</h1><p>从你选定的基岩井口出发，带一件遗物回家。等第一条回程梯修好，再去找倒悬树冠间的真声、冰下的气阀和最深处的星轨。</p></div><div class="num">'+''.join('<div><b>'+n+'</b><span>'+v+'</span></div>' for n,v in [('07','连续地层'),('67','原生生物'),('14','大遗迹与工坊'),('08','可选首领')])+'</div><footer><span>MINECRAFT JAVA　 /　 FORGE + FABRIC　 /　 2.1.0</span>'+chapter_link(1)+'<span>井口插画　　<b>01</b></span></footer></section>')
body=box('grids',''.join(grid(k) for k in ('bedrock_drill','field_meter','red_whistle')))
body+=note('出发清单','上面三件工具合计消耗 1 颗钻石、6 个铜锭、1 个铁锭、3 份红石粉、1 块玻璃、1 个成品指南针和 1 根线。另带刷子、水桶、梯子、镐、火把、食物和方块。刷子用羽毛、铜锭、木棍竖排合成，1.19 系列称探窟刷。')
body+=box('twins',picture('00-bedrock','主世界的基岩钻开后会变成实心锚门。')+picture('01-arrival','第一层的返程门。先照亮门口，记下坐标。'))
body+=head('先试一次短途往返')
body+=block('01　开门','在主世界矿道里留两格高的净空。拿基岩钻右键基岩，脚下会变成实心锚门。再右键一次进入深渊。基岩不会掉落。','bedrock_drill')
body+=block('02　看方向','测绘仪放副手看金箭头，找返程门。换到主手，潜行右键空气打开手记。按 1 至 5 跳转章节，按 5 查新工具。','field_meter')
body+=block('03　找到祈祷墓地','站直，朝空气右键吹赤笛。沿白色粒子找带日纹或月纹的土。先用方块连通门口和遗址，把沿途的洞照亮。','red_whistle')
page('出发　 /　 01','钻开自己的井口','主世界照常生存。拿到钻石后就能决定从哪里下潜。全程可以自由挖掘、搭桥、建屋，没有必须完成的任务。',body)
body=box('twins',picture('02-brush','刷两次时，土表的纹样已经显露。')+picture('03-appraisal','回到基地，空副手鉴定第一件遗物。'))
body+=head('日纹和月纹，一层各一件')
body+=block('保留遗物土，用刷子右键三次','每次间隔约 0.35 秒。第一层的一块土能出一件未鉴定的遗物和两枚祈祷陶片。直接开镐会错过发掘机会。','sealed_relic')
body+=block('鉴定前先看副手','主手拿未鉴定的遗物，副手留空，右键遗物鉴定台。第一层日纹出星引罗盘，月纹出余烬透镜。副手加一枚鸣纹碎片可反转日月。','star_compass')
body+=head('用带回来的材料制作新工具')
body+=box('grids',''.join(grid(k) for k in ('ruin_chart','field_journal','relay')))
body+=note('工作台读法','鸣纹指鸣纹碎片，陶片指祈祷陶片。生物志是无序配方，导流锚一次做出三枚。做这三组配方需要四枚鸣纹碎片。')
body+=block('要找的是土、遗迹还是工坊？','赤笛在当前层寻找能发掘的遗物土。测线盘普通右键指向本层大遗迹，潜行右键改找工坊。看坐标时别忽略高度差。','ruin_chart')
page('发掘　 /　 02','把第一件遗物带回家','第一次去祈祷墓地只需一把刷子。回程顺路找鸣纹矿，给下一次远行留出材料。',body,'ochre')
body=picture('10-redirect','用测绘仪右键查看范围。左边青圈保护梯井，右边红圈接收移走的力场。','redirect')
body+=head('让一条梯井能反复使用')
body+=block('一　先测量','主手拿测绘仪右键空气看快照。向下或停留不会新增负荷。默认连续上升超过 3.5 格后开始累积，满 6 点触发本层惩罚。没带锚时，每爬三格在平台上歇两秒。')
body+=block('二　让排放区远离人','在梯子旁的墙龛放普通锚。主手空着右键可顺时针旋转 90°。选一条没人走的废洞，确保它在箭头方向 12 格处。锚移出的力场会加在那边原有的力场上。')
body+=block('三　沿梯井接力','普通锚水平半径 4 格，上下各 10 格，最多移出 1.55。深压锚水平半径相同，上下各 15 格，最多移出 4.00。需要更多容量就让保护区重叠。红石信号会停用锚。')
body+=head('照着搭一个例子')
body+='<div class="trip" style="gap:3mm;margin:2mm 0 4mm">'+''.join('<div style="flex:1;text-align:center;background:'+color+';border-radius:5px;padding:4mm 1mm"><b>'+word+'</b><br><span style="font:11pt Consolas">'+coords+'</span></div>' for word,coords,color in [('回程梯','X 10　Z 20','#d0e9dc'),('锚朝东　→','X 12　Z 20','#e4e7d8'),('排放的废洞','X 22　Z 20','#f1d7c3')])+'</div>'
body+=pad('普通锚放在 Y 220 时，梯子在 Y 210 至 230 之间受保护。沿同一列再放一枚到 Y 240，拿测绘仪逐段确认，尤其要复测两枚锚的交界。')
body+=note('队友也会经过','用醒目的方块封住排放通道并立标识。锚只能移走当地的原场，第二枚锚无法把第一枚送来的负荷再转走。')
page('回程　 /　 03','把诅咒引向废洞','下降时先给自己留条上来的路。探得越深，临时搭一条长梯直冲井口的风险越大。',body,'blue')
colours=['367564','367255','536c82','93556b','28687d','936025','675385']
tips=['从祈祷墓地带走陶片，第一组锚就放在回门的梯子旁。','认清倒悬的树冠。把绳子从落脚台往下铺，先找到回声的来处。','在跨度大的风口留护栏和水桶。带上本层木板和探窟绳。','采净棘兰叶，收集巨杯露。给有毒的地面留一条绕行线。','在冰下先找呼吸孔，用药饮或整套寒潮钴装备延长潜水时间。','把当地兽材换成价值珠。先留出做装备和再战需要的那几份。','用测绘仪复核薄弱区。先搭好回程平台，再挑战上升中的强流。']
body=''.join('<div class="row"><img src="'+shots['layer-'+str(i+1)]+'"><div><h3><div>'+letter(roman[i],colours[i])+online(k,titles[k])+'</div><span>'+ys(i)+'</span></h3><p>'+tips[i]+'</p></div></div>' for i,k in enumerate(layer_ids))
body+=note('量力而行','在主世界设置重生点。深渊内使用床或重生锚会爆炸。服务器开启严格绝界行时，第七层第一次触发诅咒就会死亡。')
page('地形　 /　 04','从井口望向七层','从 Y 287 到 Y −384，共 672 格。每隔 96 格是一条自然层界，走过去就能到下一层。地图不切换，建筑可以跨层。',body)
body=picture('journal-62','生物志会显示首领的基础数据、产物和攻击提示。用鼠标转动模型。','full')
body+=head('沿着一条食物链找材料')
body+=block('远远地先看一眼','右键打开探窟生物志，左右切层，上下选中生物。潜行瞄准 32 格内能直接看见的生物右键，记下本次观察。即使没有遇到过，也可以查它的习性。','field_journal')
body+=block('空手问食性','用空手点一下本层的小动物。按提示喂食，取得一份材料和它提供的帮助。同一只约一分钟后再喂。草药和菌株可以挖回营地种。','rim_wild_coat')
body+=box('twins',picture('fauna-1-1','绒铃兔、萤盏螟、刨土獾、鸣角鹿。')+picture('fauna-2-2','拟笛鸟、垂丝蛛、裂叶螳、荫行兽。'))
body+=note('关于合影','图中是实机展示台。每层新增的四种可喂食生物和四种猎手会在不同地点出现。首领需要主动召唤。生物志最后一组还有叶耳兽、棘背兽、灯冠螯和鸣渊甲皇。')
page('生物　 /　 05','第一次遇见，先别拔剑','有些小动物会帮忙找矿、催熟作物或标记敌人。喂食与猎取材料都能做装备，适合不同的探窟方式。',body,'indigo')
body=picture('seven-sets','实机盔甲架，从左到右是第一至第七层的整套防具。','wide')
body+=head('同一材质四件套，在深渊内触发')
body+=''.join('<div class="coat">'+icon(bandkey(i,'helmet'),32)+'<b>'+roman[i]+'　'+titles[bandkey(i,'helmet')].removesuffix('头盔')+'</b><span>'+tip(bandkey(i,'helmet')).split(' · ')[-1]+'</span></div>' for i in range(7))
body+=head('做第一套装备要备多少料？')
body+=pad('用本地两枚金属锭、一份纤维和一份对应兽材做两个绑件。第一层可选铃绒，也可用对应猎手材料。四件防具共需 19 锭和 5 个绑件。计入制作绑件的消耗，备 25 锭、3 份纤维和 3 份兽材即可，还剩一个绑件。')
body+=note('修理与野炊','铁砧修理用对应金属锭。驻扎时顺手把生串放上营火，30 秒后拾取。熟串恢复 9 点饥饿值，干粮可快速补 5 点。')
page('装备　 /　 06','穿什么，取决于回程怎么走','搭桥、下水、采集各有合适的装备。混穿仍有护甲值，凑齐四件可获额外效果。',body,'blue')
routes=[
'读入口碑，记下本座葬堂的三个音。两口钟分别在左右，最后一处在下沉墓室。按提示顺序敲响，出错可以重来。',
'空手潜行接触三朵花，找绿色粒子辨别真声。站直后主手持笛点真花。假声可能招来猎手。',
'先搭桥再计时。三座塔的高度不同，第一根桩触发后 90 秒内点完三根，顺序不限。脚下的蓄水池留作退路。',
'编号Ⅰ准备水桶，Ⅱ准备净棘兰叶，Ⅲ准备巨杯露。用对应材料右键。缺露时，可以到育露苗圃把三片叶压出一份露。',
'备好水下呼吸，记住补气点。头部完全没入水中，空手依次开启三枚气阀。别把最后一口气用在找出口上。',
'三枚砝码按编号分别重 2、3、5。点一次放上，再点一次撤下。读碑确认目标，重量合适即可去开宝匣。',
'每环在 0 到 3 之间循环，转动前一环会带动后一环。依次对准Ⅰ、Ⅱ、Ⅲ，调过头就潜行反转。']
def vault(i):
    b=bands[i]
    return box('vault',picture('hall-'+str(i+1))+'<div><h3>'+letter(roman[i],colours[i])+' '+online('guide-'+layer_ids[i],b['hall'][0])+'</h3><div class="meta">'+titles[bandkey(i,'prize')]+'　/　'+titles[b['animals'][8]['id']]+'</div>'+pad(routes[i])+'</div>')
body=''.join(vault(i) for i in range(4))
body+=note('关于宝匣','每人每座有独立进度和一份奖励。你可以先回家，也能取出唤兽印直接挑战。工坊的补给箱由同伴共用。')
page('遗迹　 /　 07','敲钟、辨声、过桥与献礼','右键测线盘找大遗迹，空手阅读门口路碑。机关、宝匣和唤兽台的位置都能在聊天栏查到。想自己解谜，可以先跳到最后一页。',body,'ochre')
body=''.join(vault(i) for i in range(4,7))
body+=head('带回一件首领武器')
body+=pad('用唤兽印右键原生层的唤兽台。清开头顶空间，留好撤退路线。每一层的首领材料都能做一件武器，或做一枚会发光、能控制红石的战徽。')
body+=note('还想再战','把本层四种喂食产物或四种普通猎手材料集齐，加一枚本层金属锭，就能做一枚新印。想先练习配重或星环操作，在离线 Wiki 搜索「千价回廊」或「环星仪殿」。')
page('遗迹　 /　 08','潜入冰下，穿过黄金回廊','先在当地工坊收集补给，再处理最后三座大遗迹。开宝匣只需解机关，挑战首领由你决定。',body,'indigo')
body=box('twins',picture('02-together','共用井口测试。第二名玩家使用模拟连接。')+picture('08-mail','传报船送来的物资，在主世界收报匣领取。'))
body+=head('把最想留下的东西先寄走')
body+=block('放飞传报船','主手拿船，副手放货，找头顶连续六格都是空气的地方。站直后右键空气寄给自己。寄给同伴要先用船右键对方。潜行右键空气可改回自己。','mail_balloon')
body+=block('回到主世界收件','每艘最多运送 16 件同类物品。第一层约需 10 秒，每深一层再加 10 秒。主世界运行时才计时。空手右键收报匣，每次领取一份。')
body+=head('一起探窟的三种分工')
body+=block('探路者','拿测线盘找工坊，持苍笛或更高阶的笛子潜行吹奏，向附近的同伴报告坐标。','blue_whistle')
body+=block('守梯者','每次加深竖井，先测梯井和排放区。用颜色鲜明的木板标出休息台，把排放洞与生活区隔开。','field_meter')
body+=block('采集者','携带种苗、药饮和绑件。随身留一把刷子，经过遗址就能顺手带走日纹或月纹遗物。','pottery_shard')
body+=box('ending',head('安装与查阅')+pad('在'+online('settings','安装页')+'选好游戏版本和加载器，将对应的 JAR 放入 mods。Fabric 还要装 Fabric API。1.19 至 1.20.4 使用 Java 17，1.20.5 起使用 Java 21。联机时双方版本一致，升级前备份存档。|查配方、层界和七座机关图，或练习导流，请访问 <a href="'+WIKI+'">powchan.github.io/made-in-abyss/wiki/</a>。'))
page('同行　 /　 09','带回来的，才是旅途的收获','先寄回贵重物品，再沿修好的梯井回家。传报船只运货物，人物仍需自己通过原来的锚门。',body)
assert len(pages_out)==10
html='<!doctype html><html lang="zh-CN"><meta charset="utf-8"><title>来自深渊 · 探窟入门</title><style>'+css+'</style><body>'+''.join(pages_out)+'</body></html>'
(OUTDIR/'primer-2.1.0.html').write_text(html,encoding='utf8')
print(len(pages_out),'pages',len(html),'characters')

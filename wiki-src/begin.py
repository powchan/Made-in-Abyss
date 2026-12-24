from lib import *

def home():
    homecover=f"""
    <section class="cover">
      <img id="cover-photo" data-shot="layer-2" alt="第二层倒悬树林的游戏画面">
      <div class="intro"><div class="eyebrow"><i></i> MINECRAFT JAVA 1.20.4　/　FABRIC</div>
        <h1>来自深渊</h1>
        <p>钻开脚下的基岩，沿着同一口巨井探索七层深渊。下行时寻找遗物，回程时把诅咒引向另一条路。</p>
        <div class="actions"><a class="solid" href="#start">第一次下潜 {el('arrow',18)}</a><a href="#atlas">看七层地图</a></div>
      </div>
      <div class="photo-switch"><a href="#forest" id="slide-link">Ⅱ　诱惑之森</a>
        <button data-slide="-1" aria-label="上一层风景">{el('left',17)}</button><button data-slide="1" aria-label="下一层风景">{el('right',17)}</button></div>
    </section>"""
    start='<section class="quick">'+''.join(f'<a href="#{key}">'+img(ico,46)+f'<span><b>{big}</b><small>{sub}</small></span></a>' for key,ico,big,sub in [
         ('ruins','ruin_chart','大遗迹','七座遗迹与工坊'),('bestiary','field_journal','生物图鉴','67 种生物'),('equipment','fault_helmet','探窟装备','七套装备与武器'),('recipes','appraisal_bench','合成与加工','869 条配方')])+'</section>'
    route='<section><div class="titleline">'+h('深界七层')+'<a href="#atlas">按高度查询 '+el('arrow',15)+'</a></div><div class="terrain-list">'
    for i,(key,loc) in enumerate(zip(layer_ids,['祈祷墓地','倒悬林哨所','悬崖支架','巨杯花圃','盐晶码头','黄金市集遗址','唤钟台遗址'])):
        route+=f'<a href="#{key}"><img data-shot="layer-{i+1}" alt="" loading="lazy"><span class="num">{roman[i]}</span><span><b>{titles[key]}</b><small>{loc}</small></span><span class="coords">{ys(i)}</span><span class="pairs">'+img(relic_ids[i*2],28)+img(relic_ids[i*2+1],28)+'</span>'+el('right',17)+'</a>'
    route+='</div></section>'
    aside='<section><div class="titleline">'+h('先读这三篇')+'</div><div class="entry-rail">'+group('start','第一次带什么下去？','用一颗钻石开井，带回第一件遗物。')+group('field','往上爬为什么会掉血？','学会看负荷条，给梯子留一块歇脚地。')+group('mail','背包满了，离地面还很远？','在深渊放飞传报船，回到地面再收货。')+'</div>'
    aside+='<a class="spotlight" href="#bestiary"><img data-shot="04-fauna" alt="叶耳兽、棘背兽和灯冠螯"><div><small>生物图鉴</small><b>谁能喂，谁会放毒棘？</b>'+el('arrow',18)+'</div></a></section>'
    body=homecover+start+'<div class="homegrid">'+route+aside+'</div>'
    body+=h('你可以怎样玩')+p('想当探窟家，就循着笛声刷出两种纹路，把成套遗物摆上展台。喜欢建造，可以沿井壁修一座跨层基地，再用红石控制回程梯。多人下潜时，一人探路、一人在地面收货也行。','七层全部相连。层界没有传送门，建筑可以跨过去。没有必做任务、补给镇或笛阶门槛。首领挑战和严格绝界行都由你选择。')+cards([('whistles','white_whistle','从赤笛到刻有自己名字的白笛'),('exchange','value_scale','把重复的藏品换成命响之石'),('camp','expedition_pot','采果、挂绳，在营火上做饭'),('faq','field_meter','查找锚门、遗址和收件问题')])
    chapter('home','《我的世界》Java 版非官方同人模组，版本 2.0.0。',body,'badge',keywords='首页 游戏玩法 模组介绍 wiki 非官方')
def start():
    rows=[('bedrock_drill','基岩钻','在主世界基岩上开门。'),('field_meter','力场测绘仪','副手读表，记住返程方向。'),
          ('red_whistle','赤笛','寻找同层的未发掘遗物土。'),('brush','原版刷子','羽毛、铜锭、木棍从上往下排成一列。'),
          ('appraisal_bench','遗物鉴定台','可以留在家中，回来以后再鉴定。'),('cave_rope','探窟绳或梯子','确保有路爬回井口。'),
          ('echo_ore','石镐或更好的镐','至少采两枚鸣纹碎片，留给第一组导流锚。'),
          ('relay','工作台、两枚铜锭和一份红石粉','配合两枚鸣纹碎片，就地做出三枚普通锚。'),
          ('camp','水桶、方块、火把和食物','先修落脚台，再往下探。')]
    body=note('第一次的目标','从第一层带回一件遗物，再通过原来的锚门回家。走完这一趟，就知道怎样判断自己还能不能继续往下。')
    body+=h('出发前的背包','可勾选')+'<div class="taskhead"><span data-progress="pack"></span><button data-clear="pack">清空行囊勾选</button></div><div class="tasks">'
    for key,title,why in rows:
        body+=f'<div><label><input type="checkbox" data-list="pack" value="{key}">'+img(key,32)+'<span><b>'+title+'</b><small>'+why+'</small></span></label><a href="#'+key+'" aria-label="查看'+title+'">'+el('right')+'</a></div>'
    body+='</div>'+p('先做前三件工具。它们合计需要 **1 颗钻石、6 个铜锭、1 个铁锭、3 份红石粉、1 块玻璃、1 个指南针和 1 根线**。这里把指南针当成成品。')
    body+=cookcards(['bedrock_drill','field_meter','red_whistle'])
    body+=h('开井时别急着往下跳')+steps(('挑一块自己容易找回的基岩','在主世界矿道里留两格高的净空，用[[bedrock_drill]]右键基岩。脚下会出现一块实心的[[gate]]。它不会掉落基岩，也不会让你坠入虚空。'),('再右键一次锚门','抵达第一层后看看四周。副手拿测绘仪，左上角的金色箭头指向深渊端的返程门。先把门边照亮，记下它的 Y 值。'))
    body+=duo(photo('00-bedrock','主世界的基岩已变成锚门。'),photo('01-arrival','抵达第一层，先认清井口与返程方向。'))
    body+=h('把第一件遗物带回家')+steps(('听回声，找纹路','朝空气右键吹[[red_whistle]]。跟着白色粒子走，留意坐标里的高度。第一层的祈祷墓地有石柱和白花，日纹、月纹遗物土就在地面上。'),('刷三次，别直接挖','用刷子每隔约 0.35 秒右键一次。每块土会给你一件[[sealed_relic]]和两枚[[pottery_shard]]。沿路如果找到鸣纹矿，顺手挖些碎片。'),('分段上梯','先在梯子旁放一枚[[relay]]，让箭头朝向空洞。用测绘仪检查青色保护区和红色排放区。没带锚时，可以每爬三格就停在平台上歇两秒。'),('回家开箱','沿金箭头找到门，右键回主世界。主手拿未鉴定的遗物，副手留空，右键[[appraisal_bench]]。第一层的日纹是[[star_compass]]，月纹是[[ember_lens]]。'))
    body+=duo(photo('02-brush','刷子使用两次后，土面的图案已经显露。'),photo('03-appraisal','鉴定台提示星引罗盘已登记到图鉴。'))
    body+=note('下一趟带上空位','第二层可以找到[[soft_fluff]]。一份能升级苍笛，另一份能做两艘传报船。别把第一次刷到的绒毛全部拿去合成同一样东西。')
    body+=note('先在主世界设重生点','深渊里的床和充能重生锚可能爆炸。下行不会引发诅咒，摔落、溺水和怪物仍然会造成伤害。','warn')
    chapter('start','拿到钻石以后就可以出发。入口开在哪里、探索多深、何时回家，都由你决定。',body,'bedrock_drill','dig field divert forest','入门 新手 起步 第一次怎么玩 开井 主世界 入口 背包 清单 准备')

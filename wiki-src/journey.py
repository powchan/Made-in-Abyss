"""Long-form field guide. The checkpoint IDs are independent of the old lessons."""
from lib import *
from atlasdata import intercept
from journey_data import TRIPS

# Questions jump straight to a relevant page without marking anything complete.
ARRIVALS = (
    ('我刚挖到第一颗钻石', 'trip-start', '留一颗钻石做钻。搭好主世界井口，亲自走一遍来回。'),
    ('已经进井，找不到第一件遗物', 'trip-rim', '站在一层岩棚上吹赤笛，找两块土。前两枚陶片要留给测线盘。'),
    ('刷到土了，没找到大遗迹', 'guide-map', '收好陶片。用测线盘找路碑，照碑上的坐标去碰机关。'),
    ('想往下走，怕爬不回来', 'guide-shaft', '贴着岩壁留短梯和侧台。先在浅层学一次测场和转锚。'),
    ('开了第一座宝匣，下一步呢', 'trip-forest', '把线轴记在门边。过 Y 191，去垂绳的哨所找叶耳绒。'),
    ('有了苍笛，前面是断崖', 'trip-fault', '找悬崖支架，给月笛留一份断崖丝。修完桥再启动计时。'),
    ('有了月笛，锚压不住力场', 'trip-goblets', '带铁镐和一枚金锭，找两颗日轮棱晶，一颗升锚，一颗留给黑笛。'),
    ('到了冰湖，下水后一直缺氧', 'trip-sea', '在码头鉴定日纹，备好潮汐之肺。别急着一次拧完三只阀。'),
    ('已经有黑笛，想刻白笛', 'trip-city', '在六层找月纹。主手拿鉴定出来的石头，副手拿黑笛，再点鉴定台。'),
    ('到了七层，不知道去哪儿', 'trip-vortex', '笛声能帮你找到渊底星。要拿惯性轮，就改用测线盘找环星仪殿。'),
    ('我只有极星核，想做冠冕', 'trip-crown', '把极星核留给双极仪。用渊底星点唤钟台，打甲皇拿渊鸣之心。'),
    ('我只想带东西回家', 'trip-home', '站稳清负荷，寄走多余物品。沿有标记的路短程上行，回到原门。'),
    ('返程门堵了，或者和队友走散了', 'guide-rescue', '先在安全的平台停下。谁在门的哪一端，决定了先清路还是用应急返回。'),
)
journey = {'trip-'+t.key:dict(checks=t.checked,name=t.name) for t in TRIPS}
hints = [dict(go=key,text=why) for _,key,why in ARRIVALS]
SECONDARY = {
    'install':'start', 'pack':'start', 'gate':'start', 'dig':'rim', 'climb':'rim',
    'shaft':'rim', 'map':'rim', 'gear':'rim', 'camp':'goblets', 'mail':'forest',
    'whistle':'city', 'trade':'city', 'boss':'crown', 'crown':'crown', 'rescue':'home'
}


def banner():
    return ('<section class="jr-banner"><a href="#journey">'+img('ruin_chart',39)+
            '<span><b>七层全程攻略</b><small>开第一口井，刻出白笛，带冠冕回家</small></span></a>'
            '<a class="jr-btn" data-continue href="#trip-start">从开井读起</a></section>')


def directory():
    pick = ('<section class="jr-where"><div><label for="jr-where">你现在走到哪儿了？</label>'
            '<select id="jr-where">'+''.join(f'<option value="{i}">{title}</option>'
                for i,(title,_,_) in enumerate(ARRIVALS))+'</select></div>'
            '<div class="jr-answer" aria-live="polite"><p id="jr-advice"></p>'
            '<a class="wiki" id="jr-go" href="#trip-start">去看怎么做</a></div></section>')
    body = ('<div class="jr-launch">'+img('bedrock_drill',45)
            +'<div><b>第一次出发</b><span data-jr-total></span></div>'
            +'<a data-continue class="jr-btn" href="#trip-start">从开井读起</a></div>'+pick)
    body += '<p class="jr-hands-hint">材料都齐了，右键却没反应？ '+link('hands','查主手、副手和潜行操作')+'</p>'
    body += h('从哪儿下，怎么回来')+p('七层上下连在一起。试试从一层的 Y 192 平台往下挖一格，脚下到了 Y 191 就是二层。遇到实心岩壁，挖折返梯。脚下是空的，就靠墙搭平台挂绳。每修完一段，先试着爬回来。机关和首领都可以绕过。')
    body += '<ol class="jr-path">'
    for i,t in enumerate(TRIPS):
        key='trip-'+t.key
        band=ys(i-1) if 0<i<8 else {'start':'出发前','crown':'第七层','home':'七层到地面'}[t.key]
        body += (f'<li><a href="#{key}" data-trip="{key}"><span class="jr-num">{i+1:02}</span>'
                 +img(t.icon,37)+f'<span class="jr-dest"><small>{t.name}　{band}</small>'
                 f'<b>{t.title}</b></span><span class="jr-count" data-jr-count="{key}"></span>'+el('right',16)+'</a></li>')
    body += ('</ol><p class="gd-local">每章有三个可勾选的路标。浏览器记住你勾过的地方，进度可以在'
             +link('saved')+'中导出。网页不会读取存档。<span data-volatile></span></p>')
    body += h('也可以换个玩法')+p('不想打首领就把自己的白笛带回家。爱收集的，照着七层日月纹把展台摆满。喜欢造东西的，约同伴试走一趟回程梯，让他带一船材料回去，看看哪一段还得改。')
    body += related(['guide-install','atlas','guides','guide-rescue','relics','rewards'])
    chapter('journey','把第一颗钻石做成基岩钻，在第六层刻一支写着自己名字的白笛，去第七层做出深渊冠冕，再带着它们回家。这是这本手记选的路线，你随时可以换个目标。',
            body,'ruin_chart',keywords='全程攻略 新手怎么玩 开始玩 怎么一直玩下去 新手教程 新手攻略 通关路线 完整攻略 玩什么 玩下去 目标是什么 下一步 先做什么 怎么玩 生存攻略 从零开始 入门 玩法流程 主线')


def recipes_fold(t):
    if not t.recipes:return ''
    out=''.join(feather_brush() if k=='brush' else cook(k) for k in t.recipes.split())
    caption={'start':'开井四件工具怎么摆','rim':'鉴定台、盘、锚和绳怎么合成',
             'forest':'苍笛、传报船和收报匣的配方','fault':'月笛和桥料的配方',
             'goblets':'深压锚和探窟锅的配方','sea':'黑笛和水下药饮的配方',
             'city':'找不到现成的天平时，怎么做一台','vortex':'补一座钟台，或把极星核做成武器',
             'home':'回家做个展台，或试试铃冠风笛'}[t.key]
    return ('<details class="jr-recipes"'+(' open' if t.key=='start' else '')+'><summary>'
            +caption+el('down',16)+'</summary><div class="recipes">'+out+'</div></details>')


def trail_page(i,t):
    key='trip-'+t.key
    def neighbor(j,caption):
        dest='trip-'+TRIPS[j].key if j in range(len(TRIPS)) else 'journey'
        return f'<a href="#{dest}"><small>{caption if dest!="journey" else "回到目录"}</small><b>{titles[dest]}</b></a>'
    area=t.name+('　·　'+titles[t.key]+'　'+ys(i-1) if 0<i<8 else '')
    body='<div class="jr-body"><div class="jr-story">'
    body+='<div class="jr-bag">'+img(t.icon,32)+'<div><b>'+t.luggage[0]+'</b>'+p(t.luggage[1])+'</div></div>'
    for j,(title,paragraphs) in enumerate(t.stops):
        body+=h(title)+p(*paragraphs)
        if j=={'rim':1,'city':2,'home':3,'vortex':2}.get(t.key,0):body+=recipes_fold(t)
    body += collapsible(*t.snag)+note('临走前',t.keep,'warn' if t.key in ('sea','city') else 'tip')
    body += '</div><aside class="jr-side">'+photo(t.photo,t.caption)
    body += '<div class="jr-tasks"><div><b>走到哪了</b><span data-jr-count="'+key+'"></span></div>'
    for n,item in enumerate(t.checked):
        body+=f'<label><input type="checkbox" data-list="trail" value="{key}.{n}"><span>{item}</span></label>'
    body+='</div><div class="jr-links">'+''.join(link(k) for k in t.links.split())+link('hands','主副手速查')+'</div><small data-volatile></small></aside></div>'
    body += ('<div class="jr-next">'+p(t.arrow)+'<a class="wiki" href="#journey">全部十章</a></div>'
             '<nav class="gd-adj jr-adj" aria-label="全程攻略翻页">'+neighbor(i-1,'上一章')+neighbor(i+1,'下一章')+'</nav>')
    chapter(key,t.summary,body,t.icon,keywords='全程攻略 '+t.queries+' '+area,parent='journey',
            label=f'{i+1:02}　/　'+area)


def install():
    titles['journey']='七层全程攻略'
    sections[0][1].insert(1,('journey','route'))
    assert set(journey)=={'trip-'+k for k in ['start',*layer_ids,'crown','home']}
    assert len(journey)==len(TRIPS)==10 and all(len(t.checked)==3 for t in TRIPS)
    titles.update({'trip-'+t.key:t.title for t in TRIPS})
    directory()
    for i,t in enumerate(TRIPS):
        trail_page(i,t)
    for hint in hints:assert hint['go'] in pages
    intercept('guides',before=banner()+'<p class="jr-hands-hint">只想知道两只手怎么拿？ '+link('hands','查 55 种操作')+'</p>')
    intercept('start',before=banner())
    intercept('saved',before=h('我的七层路线')+'<div id="jr-review"></div>')
    for k in layer_ids:
        intercept(k,before='<a class="jr-related" href="#trip-'+k+'">'+el('route',18)+
                  '全程攻略　<b>'+titles['trip-'+k]+'</b>'+el('right',16)+'</a>')
    for k,target in {**SECONDARY, **{k:k for k in layer_ids}}.items():
        dest='trip-'+target
        intercept('guide-'+k,after='<a class="jr-related" href="#'+dest+'">'+el('route',18)+
                  '跟着路线走　<b>'+titles[dest]+'</b>'+el('right',16)+'</a>')

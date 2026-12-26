"""Walkthroughs for new explorers. Keep the original encyclopedia entries addressable."""
from lib import *
from tutorial_start import introductions, shopping
from tutorial_layers import crossings
from tutorial_projects import projects

GROUPS = ('初次探窟', '七层实战', '专项技巧')
lessons = {}
course = {}

# Common questions from the installation, route and recovery sections are searchable verbatim.
QUERIES = {
    'install':'怎么下载 哪里下载 怎么安装 安装教程 模组放哪里 下载最新版 怎么装模组',
    'pack':'开局带什么 第一次带什么 需要多少钻石 基岩钻怎么做 准备什么东西',
    'gate':'怎么进深渊 怎么去深渊 如何进入深渊 入口在哪里 传送门怎么开 怎么开井',
    'dig':'遗物怎么刷 遗物怎么鉴定 怎么挖遗物 遗物土怎么找 刷子怎么用',
    'climb':'上升为什么掉血 怎么解除诅咒 如何消除负荷 爬梯子掉血 诅咒怎么躲',
    'shaft':'导流锚怎么用 回程梯怎么搭 怎么导流 锚怎么摆 安全上升',
    'map':'怎么找遗迹 遗迹在哪 工坊在哪 怎么开宝箱 怎么开宝匣',
    'rim':'敲钟顺序 第一层怎么过 钟怎么敲',
    'forest':'哪朵是真花 怎么找真花 第二层怎么过',
    'fault':'如何架桥 断桥怎么过 第三层怎么过',
    'goblets':'祭品是什么 水庭材料 第四层怎么过 巨杯露怎么得',
    'sea':'水下怎么呼吸 阀门打不开 第五层怎么过 气阀怎么开',
    'city':'砝码怎么放 怎么配平 第六层怎么过',
    'vortex':'星环怎么转 星环解法 第七层怎么过 轮盘怎么解',
    'gear':'怎么喂动物 怎么做装备 如何做护甲 绑件怎么做',
    'camp':'怎么做饭 锅怎么用 怎么种植 深渊怎么扎营',
    'mail':'传报船怎么用 怎么寄东西 怎么寄货 如何寄给队友 收不到包裹',
    'whistle':'怎么升级笛子 白笛怎么做 怎么做白笛 如何获得白笛 怎么刻名',
    'trade':'价值珠怎么得 怎么交易 怎么换命响之石 天平怎么用',
    'boss':'首领怎么打 boss怎么召唤 如何召唤boss 怎么打首领 唤兽印怎么用',
    'crown':'怎么召唤甲皇 深渊冠冕怎么做 最终boss 怎么获得祝福',
    'rescue':'怎么回家 怎么回主世界 找不到门 怎么出去 怎么回去 如何返回主世界 被困深渊',
}


def lesson(key, title, icon, aim, pack, steps, problems, links, *, demo='', extra='',
           photo_pair=None, tags='', check=''):
    tags += ' ' + QUERIES[key]
    key = 'guide-' + key
    assert key not in lessons and key not in pages
    assert 3 <= len(steps) <= 7 and len(problems) >= 2 and check
    titles[key] = title
    lessons[key] = dict(title=title, icon=icon, aim=aim, pack=pack, steps=steps,
                        problems=problems, links=links, demo=demo, extra=extra,
                        photo=photo_pair, tags=tags, check=check)
    course[key] = dict(group=GROUPS[current], steps=[name for name, _ in steps])


def progress(key):
    return f'<span class="gd-counter" data-course="{key}"></span>'


def tile(key):
    item = lessons[key]
    return (f'<a class="gd-tile" href="#{key}" data-unit="{key}">'
            + img(item['icon'], 39) + '<div><strong>' + item['title'] + '</strong><small>'
            + escape(item['aim']) + '</small>' + progress(key) + '</div>' + el('right', 15) + '</a>')


def shortcut():
    return ('<section class="gd-shortcut"><a href="#guides">' + img('field_journal', 41)
            + '<span><b>分项教程</b><small>查配方、看机关解法，或找一条回家的路</small></span>'
            + f'<em>全部 {len(course)} 篇</em>' + el('right', 15)
            + '</a><a class="gd-next" data-resume href="#guide-install">开始第一篇</a></section>')


def introduction():
    body = ('<section class="gd-dashboard"><div><b>分项教程</b><span data-total></span></div>'
            '<progress max="100" value="0" aria-label="全部教程完成进度"></progress>'
            '<a class="gd-next" data-resume href="#guide-install">开始第一篇</a></section>'
            '<p class="gd-local">勾选做过的步骤，回来后从上次的进度继续。记录只保存在当前浏览器，可在'
            + link('saved') + '中导出。<span data-volatile></span></p>')
    body += '<div class="choices gd-filters" aria-label="按目标查看教程">' + ''.join(
        f'<button data-course-filter="{name}" aria-pressed="{str(i==0).lower()}">{name}</button>'
        for i, name in enumerate(('全部', *GROUPS, '未完成'))) + '</div>'
    for label in GROUPS:
        keys = [k for k, item in course.items() if item['group']==label]
        body += (f'<section data-course-group="{label}">' + h(label, f'{len(keys)} 篇')
                 + '<div class="gd-cards">' + ''.join(tile(k) for k in keys) + '</div></section>')
    body += '<p hidden id="course-done">已经完成全部教程。选择“全部”可以回看步骤。</p>'
    chapter('guides', '想从头玩到井底，打开全程攻略。只差一个操作，往下选一篇就好。安装、摆锚、解谜、寄货和回家，都可以单独查。',
            body, 'field_journal', keywords='攻略 教程 教学 路线 新手 入门 指南 通关 怎么玩')


# Each lesson answers a particular situation. Do not reshuffle the old progress IDs.
ACTIONS = {
    'install':'先试一份新存档', 'pack':'在工作台前', 'gate':'从基岩到锚门',
    'dig':'从挖到土到开出遗物', 'climb':'在短梯上试两趟', 'shaft':'从下往上接两枚锚',
    'map':'三件工具分别找什么', 'rim':'先看碑上的顺序','forest':'试听时把笛子收起来',
    'fault':'从哪根桩开跑','goblets':'水、叶、露分别放哪里','sea':'先拧一只，再回去换气',
    'city':'读数不对，先关掉多出来的','vortex':'从最左边那一位开始',
    'gear':'四锭铜怎么分','camp':'先种，再煮','mail':'给自己寄一小包',
    'whistle':'每层留一份材料','trade':'谁收兽材，谁卖石头','boss':'从入口路碑找到唤兽台',
    'crown':'先收好第二颗星','rescue':'先找到门，再想办法出去'
}


RESULTS = {
    'install':'回到启动器前', 'pack':'关上箱子前', 'gate':'再试一次', 'dig':'带回井下试试',
    'climb':'什么时候再爬', 'shaft':'怎样看出锚在工作', 'map':'打开宝匣看看',
    'gear':'背包里还剩什么', 'camp':'开饭了', 'mail':'到地面收件',
    'whistle':'试吹一次', 'trade':'买完再看副手', 'boss':'捡起掉落物',
    'crown':'等队友靠近再用', 'rescue':'清点同行的人'
}


def article(key, item, order):
    block = course[key]
    body = ('<div class="gd-pack">' + el('box', 20) + '<div>'
            + p(item['pack']) + '</div></div>')
    if item['photo']:
        body += photo(*item['photo'], cls='gd-picture')
    body += item['demo']
    body += ('<div class="gd-head">' + h(ACTIONS[key[6:]]) + progress(key) + '</div>'
             '<p class="gd-local">勾过的步骤会保存在这台设备上。<span data-volatile></span></p>')
    body += '<ol class="gd-steps">'
    for i, (title, detail) in enumerate(item['steps']):
        value = f'{key}.{i}'
        body += (f'<li><label><span>{i+1:02d}</span><b>{escape(title)}</b>'
                 f'<input type="checkbox" data-list="study" value="{value}" aria-label="完成第{i+1}步，{escape(title)}"></label>'
                 + p(detail) + '</li>')
    body += '</ol>' + note('开完匣子以后' if block['group']=='七层实战' else RESULTS[key[6:]],item['check']) + item['extra']
    body += h('常见问题') + ''.join(collapsible(q, a) for q, a in item['problems'])
    body += h('相关词条') + '<div class="gd-links">' + ''.join(
        link(k) for k in item['links'].split()) + '</div>'
    i = order.index(key)
    body += '<nav class="gd-adj" aria-label="教程翻页">'
    for j, caption in ((i-1,'上一篇'), (i+1,'下一篇')):
        dest = order[j] if 0 <= j < len(order) else 'guides'
        body += f'<a href="#{dest}"><small>{caption if dest!="guides" else "回到目录"}</small><b>{titles[dest]}</b></a>'
    body += '</nav>'
    chapter(key, item['aim'], body, item['icon'], keywords='教程 攻略 实操 '+item['tags'],
            parent='guides', label=block['group'] + '　/　' + f'{i+1:02d}')


def connect():
    from atlasdata import intercept
    pages['home']['body'] = pages['home']['body'].replace('<section class="quick">', shortcut()+'<section class="quick">', 1)
    intercept('home', keywords=' 探窟教程')
    intercept('saved', before=h('我的教程进度')+'<div id="gd-review"></div>')
    jumps = {
        'install':'settings', 'pack':'start bedrock_drill field_meter', 'gate':'gate',
        'dig':'dig sealed_relic appraisal_bench', 'climb':'field deprivation hollowing',
        'shaft':'divert relay deep_relay cave_rope', 'map':'ruins ruin_chart',
        'gear':'habitat equipment field_journal', 'camp':'camp expedition_pot',
        'mail':'mail mail_balloon mail_box', 'whistle':'whistles black_whistle white_whistle',
        'trade':'exchange value_scale value_pearl', 'boss':'rewards bestiary',
        'crown':'calling_bell primal_heart', 'rescue':'faq'}
    jumps.update({k:f'{k} hall-{k} {k}_workshop' for k in layer_ids})
    for dest, sources in jumps.items():
        key = 'guide-'+dest
        for src in sources.split():
            assert src in pages and key in lessons, (src,key)
            card = ('<a class="gd-jump" href="#'+key+'">'+el('route')+'<span>实操教程</span><b>'
                    + escape(titles[key])+'</b>'+el('right', 15)+'</a>')
            intercept(src, before=card)


def install():
    global current
    titles['guides']='分项教程'
    sections[0][1].insert(1, ('guides','book'))
    for current, build in enumerate((introductions,crossings,projects)):
        build(lesson)
    assert len(course)==22 and set(course)=={'guide-'+k for k in QUERIES}
    introduction()
    for k, item in lessons.items():
        article(k, item, list(lessons))
    connect()
    print(f'Tutorials: {len(course)} guides, {sum(len(v["steps"]) for v in course.values())} steps')

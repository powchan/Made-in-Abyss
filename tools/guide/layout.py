"""Semantic navigation and article furniture for the full Wiki and the short manual."""
from html import escape
from .routes import BOOK, LAYERS, NAMES, ROMAN, ICONS
from .reference import LANDMARKS, SIDE
from .names import RELICS

GROUPS = (
    ("导航", ("home", "install", "changelog", "tutorial", "kit", "progress")),
    ("深渊", (*LAYERS, "atlas", "cutaway")),
    ("游戏内容", ("blocks", "items", "life", "finds", "recipes", "food")),
    ("人物与村庄", ("stations", "market", "vow", "successor")),
    ("游戏机制", ("climb", "excavation", "whistles", "post", "trade")),
)
OTHER = {
    "kit": ("progress", "atlas", "climb"), "progress": ("kit", "climb", "atlas"),
    "rim": ("kit", "forest", "excavation"), "forest": ("rim", "fault", "life"),
    "fault": ("forest", "goblets", "climb/rope"), "goblets": ("fault", "sea", "climb/offerings"),
    "sea": ("goblets", "city", "climb/protection"), "city": ("sea", "vortex", "market"),
    "vortex": ("city", "climb", "atlas/map"), "cutaway": ("atlas", "progress"),
    "climb": ("finds", "progress", "post"), "post": ("whistles", "climb"),
    "finds": ("excavation", "climb/offerings", "trade/scale"), "life": ("forest/lens", "food", "trade"),
    "recipes": ("items", "blocks", "excavation"), "install": ("kit", "changelog"),
    "changelog": ("install", "tutorial"), "tutorial": ("install", "progress", "kit"),
    "atlas": ("progress", "cutaway", "items"), "whistles": ("excavation", "sea/dive", "post"),
    "excavation": ("whistles", "finds", "kit"), "food": ("rim/kitchen", "sea/fish", "trade"),
    "trade": ("market", "city", "food"), "items": ("blocks", "recipes", "finds"),
    "blocks": ("items", "recipes", "atlas"),
    "stations": ("forest", "sea", "excavation"), "market": ("city", "trade", "vow"),
    "vow": ("market", "successor", "climb"), "successor": ("vow", "market", "progress"),
}
LABELS = {
    "climb/rope":"使用探窟绳", "climb/offerings":"返程遗物", "climb/protection":"第六、七层的上升",
    "atlas/map":"七层立体地图", "trade/scale":"价值天平", "forest/lens":"调节镜片",
    "sea/dive":"下潜舱", "rim/kitchen":"莉可汤", "sea/fish":"悬湖冰钓",
}

def label(key):
    return LABELS[key] if "/" in key else BOOK[key][0]


def link(book, target, title=None):
    return f'<a href="{book.url(target)}">{escape(title or label(target))}</a>'


def sidebar(book):
    assert set(BOOK) | {"home"} == {k for _, group in GROUPS for k in group}
    out = []
    for group, keys in GROUPS:
        if book.short and group in ("深渊", "游戏机制", "人物与村庄"):
            continue
        if book.short and group == "导航":
            keys = ("home", "kit", "rim", "climb", "install", "changelog")
        if book.short and group == "游戏内容":
            group, keys = "完整 Wiki", ("tutorial", "progress", "items", "life", "recipes")
        out.append(f'<h2>{group}</h2>')
        for key in keys:
            title = "首页" if key == "home" else label(key)
            if key in LAYERS:
                title = f'<i>{ROMAN[LAYERS.index(key)]}</i>{title}<b data-done="{key}"></b>'
            attr = f' data-nav="{key}"' if key == "home" or key in book.sections else ""
            out.append(f'<a href="{book.url(key)}"{attr}>{title}</a>')
    out.append(f'<h2>更多资料</h2><a href="{book.canon}">设定对照</a>'
               f'<a href="{book.url("handbook")}">{"完整 Wiki" if book.short else "入门手册"}</a>'
               f'<a href="{book.printable}">图解手册（PDF）</a>')
    return "".join(out)


def contents(stops):
    if not stops:
        return ""
    links = "".join(f'<li><a href="#{dest}">{escape(title)}</a></li>' for dest, title in stops)
    return f'<details class="detours" open><summary>目录</summary><nav aria-label="本页目录"><ol>{links}</ol></nav></details>'


def chapter(book, key, title, body, stops, lang):
    group = next(name for name, keys in GROUPS if key in keys)
    if key in ("kit", "progress"):
        group = "教程"
    if key == "life":
        stops.append(("life/entries", "生物列表"))
    infobox = ""
    if key in LAYERS:
        i = LAYERS.index(key)
        outgoing = ("无" if i == 0 else link(book, LAYERS[i-1]))
        below = ("无" if i == 6 else link(book, LAYERS[i+1]))
        links = "、".join(link(book, "finds/"+x, lang["item.deepwell."+x]) for x in RELICS[2*i:2*i+2])
        facts = (
            ("高度", f"Y={192-96*i} 至 {287-96*i}"),
            ("主地标", link(book, LANDMARKS[i], lang["deepwell.land."+key])),
            ("另一定位点", link(book, SIDE[i], lang["deepwell.route."+key])),
            ("拓印方块", link(book, "atlas/rubbing", lang[f"block.deepwell.{key}_landmark"])),
            ("拓片", lang[f"item.deepwell.{key}_imprint"]),
            ("出土遗物", links),
            ("上升负荷", link(book, "climb/strain", lang["deepwell.curse."+key].split(" · ")[-1])),
            ("上层", outgoing), ("下层", below),
        )
        rows = "".join(f'<tr><th scope="row">{k}</th><td>{v}</td></tr>' for k,v in facts)
        infobox = (f'<aside class="infobox"><table><caption>{book.icon(ICONS[i])}深界{"一二三四五六七"[i]}层'
                   f'　{NAMES[i]}</caption><tbody>{rows}</tbody></table></aside>')
    # The table of contents comes after the lead, even if that has several paragraphs.
    above = 0
    while above < len(body) and body[above].startswith("<p>"):
        above += 1
    body.insert(above, contents(stops))
    related = "、".join(link(book, target) for target in OTHER[key])
    return f"""<article class="leaf" id="{key}" data-page="{key}" data-group="{group}" tabindex="-1">
<h2>{escape(title)}</h2>{infobox}{''.join(body)}
<nav class="pager" aria-label="相关条目"><span>参见　{related}</span>
<a href="#{key}">返回页首 ↑</a></nav></article>"""


def release_notes(book, rows):
    headings, updates = [], []
    for i, row in enumerate(rows):
        version, title = row.version, escape(row.title)
        key = "changelog/" + version
        number = version.partition("-beta.")[2]
        short = "Beta " + number if number else version
        terms = escape(f"v{version} {short} {short.replace(' ', '')} {row.topic} {row.title} 更新日志")
        date = f'<time datetime="{row.day}">{row.day}</time>'
        headings.append(f'<tr><th scope="row"><a href="#{key}">{short}</a></th><td>{date}</td>'
                        f'<td><a href="#{key}">{title}</a></td><td>{escape(row.topic)}</td></tr>')
        parts = []
        for section in row.details:
            items = "".join(f"<li>{book.inline(item)}</li>" for item in section.lines)
            parts.append(f'<h4>{escape(section.title)}</h4><ul>{items}</ul>')
        tag = '<small class="latestNote">当前版本</small>' if not i else ""
        updates.append(f"""<h3 class="revision" id="{key}" data-release="{version}" data-terms="{terms}" tabindex="-1">
<a href="#{key}"><span class="issue">v{version}</span> {title}</a>{tag}{date}</h3>
<div class="changes"><p>{book.inline(row.opening)}</p>{''.join(parts)}
<h4>存档兼容性</h4><p class="migration">{book.inline(row.upgrade)}</p>
<a class="backList" href="#changelog">返回版本列表 ↑</a></div>""")
    return ('<div class="revisionMap tableWrap" tabindex="0" role="region" aria-label="按版本查看更新">'
            '<table class="wikitable"><caption>2.2.0 测试版</caption><thead><tr><th>版本</th>'
            '<th>发布日期</th><th>名称</th><th>主要内容</th></tr></thead><tbody>' + "".join(headings) +
            "</tbody></table></div>" + "".join(updates))


def register(key):
    noun = label(key)
    options = "".join(f'<option value="{i+1}">{ROMAN[i]}　{name}</option>' for i, name in enumerate(NAMES))
    common = (("star_compass","星之罗盘"), ("white_whistle","白笛"), ("field_meter","力场测绘仪"), ("value_pearl","价值珠")) if key == "items" else (
        ("gate", "深渊锚门"), ("appraisal_bench","遗物鉴定台"), ("cave_rope","探窟绳"), ("vortex_atlas","七层立体地图"))
    quick = "　".join(f'<a href="#{key}/{id}">{name}</a>' for id,name in common)
    return f"""<div class="register" data-register="{key}">
<div class="tools lookup"><div class="line">
<label>{noun}名称或ID<input type="search" autocomplete="off" data-term placeholder="中文、英文或 deepwell:…"></label>
<label>相关层<select data-inlayer><option value="">全部</option>{options}</select></label>
<button type="button" data-reset>重置</button></div>
<p class="common">{quick}</p></div>
<section class="focusItem" tabindex="-1" hidden></section>
<p class="tally" aria-live="polite"></p>
<div class="registerList"></div>
<button type="button" data-nextset>再显示48项</button></div>"""


PORTALS = (
    ("blocks", "block", "方块"), ("items","stone_lamp_hat","物品"),
    ("life","field_journal","生物"), ("finds","sun_sphere","遗物"),
    ("recipes","prism","合成与烧炼"), ("food","riko_soup","食物与烹饪"),
    ("atlas","ruin_chart","地标与结构"), ("climb","field_meter","上升负荷"),
    ("whistles","white_whistle","探窟笛"), ("excavation","sealed_relic","发掘与鉴定"),
    ("trade","value_pearl","普通交易"), ("post","mail_balloon","传报船"),
    ("cutaway","vortex_imprint","大穴剖面"), ("tutorial","star_compass","教程"),
    ("stations","moon_whistle","教官与主任"), ("market","village_map","生骸村市集"),
    ("successor","recollection","探窟者交接"), ("canon","ghost_seek","设定对照"),
)


def portal_icon(book, icon):
    if icon == "block":
        return '<i class="cube" aria-hidden="true"><i></i></i>'
    return book.icon(icon)


def portals(book):
    entries = PORTALS if not book.short else (
        ("kit/prepare","rim_ingot","准备工具"), ("kit/enter","star_compass","进入深渊"),
        ("kit/first","sealed_relic","发掘遗物"), ("climb/meter","field_meter","返回主世界"),
        ("kit/identify","sun_sphere","鉴定太阳玉"), ("kit/continue","ruin_chart","前往第二层"),
    )
    return "".join(f'<a href="{book.url(step)}">{portal_icon(book, icon)}<span>{name}</span></a>'
                   for step, icon, name in entries)


def feature(book, folder):
    topics = (
        ("kit","basket","教程：首次探窟","在奥斯的木桥尽头，沿绳下到吊篮。入口左侧的遗物土能刷出制作测线盘需要的祈祷陶片。"),
        ("rim/wind", "quay-windmill", "星见之丘", "星见之丘位于奥斯井口。沿嵌铜的栈道走到风车下方，可以乘缆车前往瀑布休息所。"),
    ) if book.short else (
        ("rim/wind", "quay-windmill", "星见之丘", "奥斯井口的风车下有一座缆车站，连接星见之丘与下方的瀑布休息所。"),
        ("successor", "08-reunion", "探窟者交接", "把这一生留在生骸村，下一代就能从主世界出发。回村后翻开名册，还能找到曾经的自己。"),
    )
    return "".join(f'<article><a href="{book.url(key)}"><img src="{book.asset(folder/(photo+".jpg"))}" '
                   f'alt="" width="1280" height="720">{title}</a><p>{words}</p></article>'
                   for key, photo, title, words in topics)


def front(book, rows, folder, depth, tag):
    full = not book.short
    latest = rows[0]
    section = "游戏内容" if full else "首次探窟"
    name = "来自深渊 Wiki" if full else "来自深渊入门手册"
    blurb = ('<b>来自深渊</b>（<span lang="en">Made in Abyss</span>）是 Minecraft Java 版的非官方同人模组。'
             '玩家可以使用<a href="#finds/star_compass">星之罗盘</a>进入深渊。七层之间的地形连续，玩家可以沿岩壁修路、发掘遗物，或收集七处地标的拓片。'
             if full else '本手册介绍如何从主世界进入深渊、在第一层取得太阳玉，再沿原路回家。'
             '下井前需要1颗钻石，用于合成<a href="#kit/prepare">星之罗盘</a>。')
    simple = (
        ("kit","首次探窟"), ("progress","七层探窟路线"), ("climb","上升与返程"), ("install","安装与升级")
    ) if full else (
        ("kit","图文教程"), ("rim","第一层地图与地点"), ("climb","上升与返程"), ("install","安装与升级")
    )
    shortcuts = "".join(link(book, k, n) for k,n in simple)
    notes = "".join(f'<li><time datetime="{row.day}">{row.day[5:]}</time><a href="#changelog/{row.version}">'
                    f'<b>Beta {row.version.split(".")[-1]}</b>　{escape(row.title)}</a></li>' for row in rows)
    fresh = f'<a href="#changelog/{latest.version}">v{latest.version}</a>'
    links = (("kit/prepare","制作星之罗盘"), ("climb/rope","在井壁上接绳"),
             ("sea/whistle","刻制白笛"), ("rim/kitchen","烹饪莉可汤"),
             ("city/map","取得生骸村手绘图"), ("climb/protection","从第七层返回"),
             ("atlas/map","合成七层立体地图"), ("vortex/care","救助同伴"),
             ("market/first","用一本书换眼镜"), ("vow","献身与村中生活"),
             ("stations/camp","在森林里住十天"), ("successor/pack","交接前要收好什么"))
    if not full:
        links = (("rim/grove","寻找备用发掘点"), ("rim/lamp","制作石灯探窟帽"),
                 ("rim/nest","寻找锤嘴鸟巢"), ("rim/kitchen","烹饪莉可汤"),
                 ("rim/water","钓岸木鳟"), ("rim/grave","取得第一张拓片"))
    lessons = "".join(f"<li>{link(book, key, item)}</li>" for key, item in links)
    rows = "".join(f'<a class="depth" data-layer="{i}" href="{book.url(key)}"><i>{ROMAN[i]}</i>'
                   f'<strong>{NAMES[i]}</strong><span>{192-96*i} 至 {287-96*i}</span></a>'
                   for i,key in enumerate(LAYERS))
    by_layer = (f"""<section class="portal heights"><h2>{book.icon("ruin_chart")}深渊各层</h2>
<div class="coordinates"><span>层名</span><span>高度（Y）</span></div>{rows}
{depth}</section>""" if full else
                f"""<section class="portal"><h2>{book.icon("ruin_chart")}后续探索</h2><div class="brief">
<p>取得太阳玉后，用祈祷陶片、鸣纹碎片、纸和指南针制作探窟测线盘。站立使用可找到各层主地标。</p>
<p>{link(book,"progress","从井口到观测崖")}　{link(book,"atlas","七处拓印位置")}</p></div></section>""")
    download = (f'<a class="action" href="{tag}">下载最新版</a>' if book.web else
                '<a class="action" href="#install">选择安装包</a>')
    count = (f'<a href="#install">{len(book.matrix)} 个游戏版本</a>' if book.matrix else '<a href="#install">安装说明</a>')
    return f"""<header class="welcome">
<h1>{name}</h1><p>{blurb}</p><nav class="shortcuts" aria-label="常用教程">{shortcuts}</nav></header>
<div class="columns"><div class="major">
<section class="portal"><h2>{book.icon("field_journal")}{section}</h2>
<nav class="icons" aria-label="{section}">{portals(book)}</nav></section>
<section class="portal"><h2>{book.icon("star_compass")}精选条目</h2><div class="features">{feature(book,folder)}</div></section>
<section class="portal"><h2>{book.icon("red_whistle")}教程<a href="{book.url("tutorial")}">全部教程</a></h2>
<ul class="lessons">{lessons}</ul></section></div>
<div class="secondary">
<section class="portal edition"><h2>{book.icon("stone_lamp_hat")}当前版本</h2>
<div class="brief"><p>{fresh}　{latest.title}</p><p>Fabric 和 Forge　{count}</p>
<div class="dual">{download}<a href="#install/mods">安装说明</a></div></div></section>
{by_layer}
<section class="portal"><h2>{book.icon("recollection")}更新日志<a href="#changelog">全部版本</a></h2>
<ul class="notices">{notes}</ul></section>
</div></div>"""

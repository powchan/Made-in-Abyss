"""Tables for the reader. Links use the same notation as guide.routes."""

from collections import Counter
from html import escape
from pathlib import Path
import re

from .routes import LAYERS, NAMES, ROMAN
from .names import RELICS
from .relic_sources import BEDS
from .village import TABLES

LANDMARKS = ("rim/grave", "forest/base", "fault/wreck", "goblets/hut", "sea/dive", "city/workshop", "vortex/cliff")
SIDE = ("rim/dig", "forest/skyfall", "fault/trail", "goblets/garden", "sea/fish", "city/spring", "vortex/spiral")
DROPS = ("祈祷陶片", "软绒", "断崖丝", "巨杯露", "骸海盐", "价值珠", "渊底星")
WHISTLES = ("red_whistle", "blue_whistle", "moon_whistle", "black_whistle", "white_whistle")

EFFECTS = {
    "star_compass": "在主世界对空使用可[[kit/enter|进入深渊]]。在深渊中使用会显示井心的坐标和距离。在第一层瞄准4.5格内的水源，主手潜行使用，可观察[[rim/water|罗盘浸水后的内部结构]]。",
    "sun_sphere": "在深渊中使用，获得22秒夜视。夜视只影响使用者的视野。要照亮一间屋子，可以把太阳玉放在[[finds/display|遗物展台]]上。",
    "scale_umbrella": "任意一手持伞，在地面潜行时能抵挡[[city/dragon|龙鬃螺鸩]]的毒鳞和铁雨。游泳时无效。",
    "frost_weave": "在相同高度向四周各探测4格，每隔2格取样一次。白色粒子指向可站入且力场最弱的取样点。不保证该处脚下有实心方块。",
    "gold_shaker": "主手持壶，副手放砂砾。每处理1块砂砾，得到1个金粒（5%）、铁粒（20%）、燧石（30%）或沙子（45%）。",
    "weather_vane": "显示距下一场铁雨还有多少秒。正在下铁雨时，显示降雨剩余时间。[[city/spring|旧都热泉的避雨处]]",
    "ghost_seek": "测量脚下、正上方6格和12格处的力场强度。受到[[climb/strain|感官剥夺]]时无法读数。",
    "iron_shears": "主手持剪，副手放铁制品。1个铁锭可剪出9个铁粒，1条锁链剪出7个，1个铁栏杆剪出3个。",
    "water_cup": "主手持杯，副手持玻璃瓶或空桶，使用后得到水瓶或水桶。无需靠近水源。在旧都可用来避免误取[[city/water|拟水]]。",
    "life_stone": "与鉴定者绑定。主手持石，副手持黑笛，在遗物鉴定台上刻制[[sea/whistle|白笛]]。无法在价值天平上出售。",
    "thousand_wedge": "主手使用后获得16秒力量Ⅱ与急迫Ⅱ，饥饿消耗度增加5点。",
    "blaze_reap": "副手放火药，主手瞄准5.5格内的敌对生物使用。命中时消耗1份火药，造成22点基础伤害并击退目标。不能攻击队友。",
    "star_thread": "对准2至24格外有碰撞体积的方块使用，会将使用者拉向命中点。发动瞬间清空此前的摔落距离，之后仍可能摔伤。",
    "unheard_bell": "使12格内视线可达、受效果影响的深渊生物停滞3秒。不会暂停玩家、服务器计时或上升负荷。",
}

TUTORIALS = {
    "basics": (
        ("install", "安装与升级", "确认游戏版本、Java版本和加载器，选择对应的模组文件。"),
        ("kit", "首次探窟", "从1颗钻石开始，进入奥斯，刷出月纹遗物，返回主世界鉴定。"),
        ("rim/dig", "寻找发掘点", "从木桥下到吊篮，辨认日纹与月纹。附近已经挖完时，改去[[rim/grove|树居化石群]]。"),
        ("climb/rope", "铺设探窟绳", "从崖顶向下接绳，绕过挡住绳路的石梁。"),
        ("climb/meter", "返回主世界", "用测绘仪找星纹门，途中分段消除上升负荷。"),
    ),
    "crafts": (
        ("excavation", "发掘与鉴定", "查找遗物土、反转纹样和补登记。"),
        ("whistles", "从赤笛到白笛", "各级笛子的材料和范围。刻制白笛还需要自己鉴定的命响之石。"),
        ("atlas/rubbing", "拓印七处地标", "用纸拓印原址的指定方块，集齐后合成七层立体地图。"),
        ("rim/lamp", "制作石灯探窟帽", "采集青萤铜，制作头灯。"),
        ("rim/kitchen", "制作莉可汤", "在瀑布休息所钓岸木鳟，制作棒味噌，给锅里的鱼汤调味。"),
        ("sea/fish", "悬湖冰钓", "用海带饵钓取泥草鲳，制作能在水下呼吸的鱼汤。"),
        ("food", "烹饪", "对照两手持有的材料，查找炊具、火候和食用效果。"),
        ("life/journal", "记录生物", "用望远镜和调节镜片观察生物，查看探窟生物志。"),
        ("city/map", "绘制生骸村手绘图", "交给村民一张纸，再按图寻找市集、工房和眼底。"),
        ("trade", "在生骸村交易", "交换货物、使用价值天平以及偿还债务。"),
    ),
    "villagers": (
        ("stations/camp", "和栈铃拆三招", "看准横扫、收网和直刺。训练中接水、盛汤、扎营。"),
        ("stations/ido", "取得检查资格", "在前线基地交样品、挑战装具，或带纸去两处观察窗。"),
        ("market/first", "用一本书换眼镜", "看半页的价钱，查私藏的去向，翻阅村里收下的书。"),
        ("market/history", "给旧镐刻记", "把工具交给同伴，再到村里看转手和修补记录。"),
        ("market/debt", "讨回剪刀的赔款", "借剪刀给绕线，等村子裁定损失，再去眼底收钱。"),
        ("vow", "成为村里的生骸", "五种代价和六副身体，逐项看过再做决定。"),
        ("successor", "留下前代", "选住处和手艺，交接探窟者，在同一存档里回来见他。"),
    ),
    "players": (
        ("vow/errands", "托同伴带货", "一人留在村里挂单，另一人从外面带回想要的东西。"),
        ("whistles/signal", "向附近的同伴报位", "使用苍笛或更高级的笛子发送坐标。"),
        ("post/send", "寄送物品", "整备传报船，选择收件人并确认头顶净空。"),
        ("sea/dive", "乘坐下潜舱", "用白笛启动下潜舱，检查同伴的乘坐位置。"),
        ("vortex/care", "救助伤员", "从鸟群的位置判断附近是否有伤员，用探窟敷料包扎。"),
        ("climb/protection", "结伴返回", "每人单独准备返程遗物。两人从第七层返回第五层，共需4件。"),
    ),
}

PLACES = (
    "[[rim/wind|星见之丘]]、[[rim/grove|树居化石群]]、[[rim/water|石之方舟]]、[[rim/kitchen|瀑布休息所]]",
    "[[forest/base|吊笼]]、[[forest/skyfall|倒悬林与破飞船]]",
    "[[fault/trail|岩窗]]、[[fault/roots|根下绳井]]",
    "[[goblets/spring|小屋温泉]]、[[goblets/garden|平蔓]]",
    "[[sea/crystal|旧祭祀场]]、[[sea/dive|下潜舱]]",
    "[[city/village|蜂巢旅舍]]、[[city/towers|两座钟塔与尽头大草原]]、[[city/recorder|探窟队营地]]",
    "[[vortex/current|光之潮流]]、[[vortex/care|救助岩棚]]",
)

STATIC = {
    **TABLES,
    "survey": ("测线盘的定位目标", ("副手", "站立使用", "潜行使用"), (
        ("空", "本层主地标", "本层另一处地点"),
        ("纸", "本层主地标", "本层主地标"),
        ("某层的拓片", "拓片所在层的主地标", "拓片所在层的主地标"),
    )),
    "pots": ("探窟锅的料理", ("主手", "副手", "成品", "食用效果"), (
        ("永恒香", "巨杯露", "永恒香露汤", "生命恢复8秒"),
        ("骸海盐", "生牛肉", "骸海盐炖肉", "急迫90秒"),
        ("灯冠甲壳", "提灯果", "灯冠甲壳锅", "抗性提升60秒"),
        ("岸木鳟", "永恒香果", "[[rim/kitchen|莉可汤]]（另需调味）", "生命恢复14秒"),
    )),
    "skull": ("锤嘴鸟头骨的用法", ("营火", "主手", "副手", "用时", "成品"), (
        ("点燃", "岸木鳟", "小麦", "8秒", "炸岸木鳟"),
        ("点燃", "生锤嘴鸟肉", "空", "8秒", "烤锤嘴鸟肉"),
        ("熄灭", "泥草鲳", "骸海盐", "4秒", "泥草鲳刺身 ×2"),
    )),
    "trade": ("生骸村交易表（每次交易）", ("交易对象", "交付", "得到"), (
        ("织匠", "软绒 ×4", "价值珠 ×1"),
        ("织匠", "落花黾的尾光 ×2", "价值珠 ×1"),
        ("织匠", "含毒棘针 ×1", "价值珠 ×2"),
        ("织匠", "价值珠 ×1", "断崖丝 ×2"),
        ("织匠", "断崖丝 ×4", "畏怖盖布罗的毛束 ×1"),
        ("汤贩", "骸海盐 ×2", "价值珠 ×1"),
        ("汤贩", "蔷子果 ×3", "价值珠 ×1"),
        ("汤贩", "煮烤空前蜥蛋 ×1", "价值珠 ×1"),
        ("汤贩", "鬼锤嘴鸟的蛋 ×1", "价值珠 ×2"),
        ("汤贩", "盐渍泥草鲳 ×1", "价值珠 ×2"),
        ("汤贩", "价值珠 ×1", "永恒香露汤 ×1"),
        ("汤贩", "价值珠 ×1，副手持玻璃瓶", "蔷子果 ×2、水瓶 ×1"),
        ("普通居民", "价值珠 ×1", "煮烤空前蜥蛋 ×1"),
    )),
    "scale": ("在价值天平上购买物品", ("主手", "副手", "得到"), (
        ("价值珠 ×1", "空", "鸣纹碎片 ×1"),
        ("价值珠 ×1", "线", "断崖丝 ×1"),
        ("价值珠 ×1", "玻璃瓶", "巨杯露 ×1"),
        ("价值珠 ×2", "骨头", "灯冠甲壳 ×1"),
    )),
}

STRAIN = (
    ("0", "反胃5秒"),
    ("0", "反胃6.25秒，虚弱、挖掘疲劳各4.5秒"),
    ("1", "反胃6.5秒、黑暗5秒、缓慢3.5秒，伴随幻觉和声音"),
    ("2", "虚弱Ⅱ持续5.5秒，挖掘疲劳4.5秒，出现出血粒子"),
    ("2", "感官剥夺7秒、黑暗5.5秒、缓慢5秒、失明4秒"),
    ("—", "[[climb/hollow|成骸]]，首次成骸时还会获得5.25秒黑暗和7.5秒虚弱Ⅲ"),
    ("致死", "死亡"),
)


def formula(cells):
    return "、".join(x + (" ×" + str(n) if n > 1 else "") for x, n in Counter(cells).items() if x)


def table(book, caption, headers, rows):
    """Keep wide comparison tables scrollable without moving the rest of the page."""
    head = "".join(f'<th scope="col">{escape(c)}</th>' for c in headers)
    content = []
    for row in rows:
        assert len(row) == len(headers), (caption, row)
        cells = "".join("<td>" + book.inline(c) + "</td>" for c in row[1:])
        content.append(f'<tr><th scope="row">{book.inline(row[0])}</th>{cells}</tr>')
    return (f'<div class="tableWrap" tabindex="0" role="region" aria-label="{escape(caption)}">'
            f'<table class="wikitable"><caption>{escape(caption)}</caption><thead><tr>{head}</tr></thead>'
            f'<tbody>{"".join(content)}</tbody></table></div>')


def depths(layers):
    """Read the two coordinate schemes from their sources. Metres are lore, Y levels are game data."""
    root = Path(__file__).resolve().parents[2] / "src"
    java = (root / "main/java/dev/deepwell/world/Stratum.java").read_text("utf8")
    trial = (root / "probe/java/dev/deepwell/world/DepthTrial.java").read_text("utf8")
    low = int(re.search(r"MIN_Y\s*=\s*(-?\d+)", java)[1])
    span = int(re.search(r"SPAN\s*=\s*(\d+)", java)[1])
    edges = [int(n) for n in re.search(r"EDGES\s*=\s*\{([^}]+)\}", trial)[1].split(",")]
    if (low, span, edges[0], edges[-1], len(edges)) != (-384, 96, 288, -864, 8):
        raise ValueError("Refresh the depth comparison with the cutaway")
    metres = [0, 1350, 2600, 7000, 12000, 13000, 15500]
    for i, layer in enumerate(layers):
        bottom = low + (6-i)*span
        depth = f"{metres[i]:,}～{metres[i+1]:,}" if i<6 else "15,500起，深度未知"
        yield (layer, depth, f"{bottom}～{bottom+span-1}".replace("-", "−"), str(span), str(edges[i]-edges[i+1]))


def render(book, word, lang, grades):
    def link(key, label):
        return f'[[{key}|{label}]]'

    def grid(title, headers, rows):
        return table(book, title, headers, rows)

    def relic(i):
        key = RELICS[i]
        return link("finds/" + key, lang["item.deepwell." + key])

    layers = [link(k, ROMAN[i] + " " + NAMES[i]) for i, k in enumerate(LAYERS)]
    sites = [link(LANDMARKS[i], lang["deepwell.land." + k]) for i, k in enumerate(LAYERS)]
    other = [link(SIDE[i], lang["deepwell.route." + k]) for i, k in enumerate(LAYERS)]
    if word in STATIC:
        return grid(*STATIC[word])
    if word in TUTORIALS:
        return grid({"basics":"生存入门", "crafts":"制作与收集", "players":"多人游戏", "villagers":"人物与村庄"}[word] + "教程",
                    ("教程", "内容"), [(link(url, label), what) for url, label, what in TUTORIALS[word]])
    if word == "depths":
        result = grid("原作深度与模组高度", ("层", "原作深度（米）", "游戏坐标 Y", "层高（格）", "试验层高（格）"),
                      depths(layers))
        return result + '<p class="depthSource">原作数据见<a href="https://www.takeshobo.co.jp/sp/made-in-abyss/abyss_guide/index.html">竹书房《奈落指南》</a>。深度自井口向下计，游戏里的Y值向下递减。</p>'
    if word == "itinerary":
        return grid("各层的主要地点", ("层", "主地标", "另一处定位点", "其他地点"),
                    zip(layers, sites, other, PLACES))
    if word == "places":
        return grid("副手留空时潜行使用测线盘", ("层", "测线盘指向", "沿途地点"),
                    zip(layers, other, PLACES))
    if word == "imprints":
        return grid("各层拓片的来源", ("层", "主地标", "拓印方块", "所得拓片"),
                    [(layers[i], sites[i], lang[f"block.deepwell.{k}_landmark"], lang[f"item.deepwell.{k}_imprint"])
                     for i, k in enumerate(LAYERS)])
    if word == "symptoms":
        return grid("默认设置下单次发作的效果（未使用返程遗物）", ("层", "基础伤害（点）", "其他效果"),
                    [(layers[i], *strain) for i, strain in enumerate(STRAIN)])
    if word == "flight":
        return grid("传报船的放飞条件与载量", ("出发层", "上方所需净空", "最多寄出", "飞行时间"),
                    [(layers[i], f"{h}格", f"{c}件", f"约{10*(i+1)}秒")
                     for i, (h, c) in enumerate(zip((6,6,9,12,15,24,24), (16,16,8,4,2,1,1)))])
    if word == "drops":
        return grid("原生矿层的鉴定结果与各层通用副产物", ("出土层", "日纹", "月纹", "发掘副产物"),
                    [(layers[i], relic(2*i), relic(2*i+1), drop + (" ×2" if i < 6 else " ×1"))
                     for i, drop in enumerate(DROPS)])
    if word == "deposits":
        def sides(row, i):
            a,b = row[2*i:2*i+2]
            return " ／ ".join(link("finds/" + t, lang["item.deepwell." + t]) for t in (a,b))
        return grid("同一层的四种出土地点（每格先日纹、后月纹）",
                    ("深界", "原生矿层", "残墙下", "盘根间", "旧营火旁"),
                    [(ROMAN[i], *(sides(row, i) for row in BEDS)) for i in range(7)])
    if word == "offerings":
        return grid("可用于返程的遗物（列出原生矿层的出处）", ("出土层", "纹样", "遗物", "品级"),
                    [(layers[i//2], ("日纹", "月纹")[i%2], relic(i), lang[f"deepwell.grade.{grade}"])
                     for i, grade in enumerate(grades) if grade <= 1])
    if word == "whistles":
        return grid("探窟笛的材料与搜索半径", ("笛子", "材料", "范围", "可以报位"),
                    [(lang["item.deepwell." + k],
                      formula(book.recipes[k][3]) if i < 4 else "[[sea/whistle|命响之石与黑笛]]（保留黑笛）",
                      f"{48+16*i}格", "是" if i else "否") for i, k in enumerate(WHISTLES)])
    if word == "meals":
        return grid("无序合成的料理", ("成品", "材料", "食用效果"),
                    [(book.recipes[k][0], formula(book.recipes[k][3]), effect) for k, effect in
                     (("abyss_stew","生命恢复9秒"), ("ottobasu_pot","抗性提升45秒"), ("hamashirama_soup","水下呼吸55秒"))])
    raise KeyError(word)

"""Rebuild the UTF-8 resource ledger from the checked-out project, without the network.

python -X utf8 tools/registry_audit.py [--check]
Rows use the 1.20.4 development data. Version-specific additions have their own
categories. This inventories resource files and source declarations, not a running
registry. A reference concerns the subject only, never the game's numeric tuning.
"""
import argparse
import csv
import io
import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
JAVA = ROOT / "src/main/java/dev/deepwell"
ASSET = RES / "assets/deepwell"
DATA = RES / "data/deepwell"
DEST = ROOT / "docs/registry-audit.tsv"
DOC = ROOT / "docs/canon-review.md"


def read(path):
    return path.read_text(encoding="utf-8-sig")


def load(path):
    return json.loads(read(path))


def require(test, message):
    if not test:
        raise ValueError(message)


def same(a, b, label):
    require(set(a) == set(b), f"{label} missing={sorted(set(b)-set(a))} extra={sorted(set(a)-set(b))}")


def files(folder):
    return {f.stem: f for f in sorted(folder.glob("*.json"))}


def values(tree, key):
    if isinstance(tree, dict):
        if key in tree:
            yield tree[key]
        for child in tree.values():
            yield from values(child, key)
    elif isinstance(tree, list):
        for child in tree:
            yield from values(child, key)


def ids(text, pattern):
    return set(re.findall(pattern, text))


def names(table, prefix):
    head = prefix + ".deepwell."
    return {k[len(head):]: v for k, v in table.items() if k.startswith(head) and k.count(".") == 2}


zh, en = [load(ASSET / "lang" / f"{lang}.json") for lang in ("zh_cn", "en_us")]
same(zh, en, "language keys")
strata = {d["id"]: d for d in load(RES / "deepwell-depths.json")}
order = tuple(strata)
layers = dict(zip(order, ("一", "二", "三", "四", "五", "六", "七")))
require(len(order) == 7, "expected seven layers")
places = {k: v + "层" + names(zh, "biome")[k] for k, v in layers.items()}
blocks = files(ASSET / "blockstates")
items = files(ASSET / "models/item")
recipes = files(DATA / "recipes")
unlocks = files(DATA / "advancements/recipes")
biomes = files(DATA / "worldgen/biome")
loots = {cat: files(DATA / "loot_tables" / cat) for cat in ("blocks", "entities")}
types = {f"{k}_{s}": (k, s, kind) for k, d in strata.items()
         for group in ("blocks", "items") for s, kind in d[group].items()}
animals = {a["id"]: (layer, a) for layer, band in strata.items() for a in band["animals"]}
specials = {a["id"]: a for a in load(RES / "deepwell-site-fauna.json")}
fauna = read(JAVA / "fauna/Fauna.java")
objects = {"flying_spine", "balloon"}
extras = ids(fauna, r'EntityType<\w+>\s+\w+\s*=\s*(?:register|beast)\("(\w+)"')
living = (extras - objects) | animals.keys() | specials.keys()
bosses = {"abyss_emperor"} | {k for k, (_, a) in animals.items() if a["slot"] == 8}
legacy = read(JAVA / "explore/LegacyRituals.java")
legacy_items = ids(re.search(r"Set\.of\(([^)]+)\)", legacy)[1], r'"(\w+)"')
legacy_suffix = ids(re.search(r"new String\[\]\{([^}]+)\}", legacy)[1], r'"(\w+)"')
retired = legacy_items | {a+"_"+b for a in strata for b in legacy_suffix}
cat = read(JAVA / "explore/Catalog.java")
content = read(JAVA / "Content.java")
relics = {r.lower(): (int(i), int(g), int(s)) for r, i, g, s in
          re.findall(r"([A-Z_]+)\((\d+),\s*(\d+),\s*(\d+)\)", read(JAVA / "explore/Relic.java"))}
effects = ids(cat, r'=\s*effect\("(\w+)"')
no_item = {"gate", "glow_spore"} | {"relic_bed_"+s for s in strata}
base = cat + content
block_ids = ids(base, r'(?:block|plant|stone|ore)\("(\w+)"') | no_item
item_ids = ids(base, r'(?:material|item|stew)\("(\w+)"') | relics.keys()
item_ids |= ids(read(JAVA / "depth/Band.java") + read(JAVA / "wild/FieldJournal.java"), r'Catalog\.item\("(\w+)"')
item_ids |= {name + "_whistle" for name in ids(re.search(r"color : List\.of\(([^)]+)\)", cat)[1], r'"(\w+)"')}
for layer, band in strata.items():
    block_ids.update(layer + "_" + k for k in band["blocks"])
    item_ids.update(layer + "_" + k for k in band["items"])
item_ids |= (block_ids - no_item) | {k + "_spawn_egg" for k in living - bosses}
same(blocks, block_ids, "block states vs declarations")
same(items, item_ids, "item models vs declarations")
same(blocks, names(zh, "block"), "block labels")
same(item_ids - block_ids, names(zh, "item"), "item labels")
same(living | objects, names(zh, "entity"), "entity types")
same(effects, names(zh, "effect"), "effects")
same(biomes, order, "biomes")
same(loots["blocks"], block_ids - {"gate", "glow_spore"}, "block loot")
same(loots["entities"], living, "entity loot")
same(unlocks, recipes, "recipe unlocks")
require(len(retired) == 40 and retired <= item_ids and len(bosses) == 8, "legacy set changed")
require(sorted(a["slot"] for a in specials.values()) == list(range(9,17)), "site fauna indices")
require(all(sorted(a["slot"] for a in b["animals"]) == list(range(9)) for b in strata.values()), "fauna indices")
require(all(not load(loots["entities"][k]).get("pools") for k in bosses), "retired boss still drops items")
require([x.split(":")[1] for x in load(DATA / "dimension/abyss.json")["generator"]["biome_source"]["strata"]]
        == list(order), "dimension layer order")
spawns = {k: {s.split(":")[1] for s in values(load(f)["spawners"], "type") if s.startswith("deepwell:")}
          for k, f in biomes.items()}
require(all(v <= living - bosses for v in spawns.values()), "unknown or retired biome spawns")
native = set().union(*spawns.values())
docs = read(DOC)
vol = {int(i): url for i, url in re.findall(r"\[第 (\d+) 卷\]\((https://www\.takeshobo\.co\.jp/book/[^)]+)\)", docs)}
guide = re.search(r"https://www\.takeshobo\.co\.jp/sp/made-in-abyss/abyss_guide/[^)]+", docs)[0]


def episode(n, season=1):
    url = f"https://miabyss.com/{'story/' if season == 2 else ''}story{n:02}.html"
    require(url in docs, "missing reference " + url)
    return url


# References support places, roles or incidents. They are deliberately not
# attached to the recipes or loot tables for items sharing the same name.
origin = {
    "star_compass": (episode(1, 2), "指引探险有依据，进入维度与定位井心是改编"),
    "life_stone": (vol[6], "白笛来历与绝界行相关，采掘、购买、群体再生均为改编"),
    "mail_balloon": (episode(2, 2), "传讯有依据，固定时长、深层稳定寄货是简化"),
    "balloon": (episode(2, 2), "升空表现和服务端投递队列是两件事"),
    "city_turbinid": (episode(5, 2), "有持续追击情节，毒鳞碰撞与数值待核"),
    "city_mist": (episode(6, 2), "有大霞袭村情节，当前庇护判定阻止袭村，火焰破膜为改编"),
    "rim_crimsonjaw": (episode(1), "有大蛇袭击的事件，出现位置、概率、追击距离属调校"),
    "forest_carrion": (episode(5), "仿声诱敌有依据，仇恨半径和攻击间隔是改编"),
    "goblets_orbpiercer": (vol[4], "毒与救治有依据，预判、毒性数值和解毒步骤是改编"),
    "city_weaver": (vol[7], "村民交换价值有依据，织匠身份与定额兑换是模组设计"),
    "city_cook": (vol[7], "村民交换价值有依据，汤贩身份与定额兑换是模组设计"),
    "value_scale": (vol[7], "固定价值珠汇率不能涵盖村中的价值观"),
    "value_pearl": (vol[7], "可堆叠货币是简化，不能代表完整价值体系"),
    "forest_landmark": (vol[3], "监视基地有依据，敌怪发光范围是改编"),
    "goblets_landmark": (vol[4], "藏身处照护有依据，药台和安全范围是改编"),
    "sea_landmark": (vol[6], "前线基地与绝界行相关，笛子增益和导航是改编"),
    "city_landmark": (vol[8], "村落有依据，工房刻名与赔付是改编"),
    "hollowing": (guide, "失去人性有依据，减速与可复原是简化"),
    "deprivation": (guide, "失感有依据，遮蔽仪表是简化"),
}
for k in ("red_whistle","blue_whistle","moon_whistle","black_whistle","white_whistle"):
    origin[k] = (guide if k != "white_whistle" else vol[6], "笛阶有题材依据，升级、范围、增益和刻名步骤为改编")

custom = {
    "sea_lurefin": "模组水生猎手，核对前线基地附近的水域生态",
    "rim_landmark": "墓坡布局与骨头换花为改编，地点细节待核",
    "fault_landmark": "断层是原作环境，船骸位置和绞盘制绳是改编",
    "vortex_landmark": "观测崖为模组地标，勿据此断定渊底位置",
    "gate": "按人存储返程位置是联机设计",
    "field_meter": "读数是对力场的近似，不能等同原作感知",
    "blessing": "工房打磨与减负倍率属于模组",
    "spineback": "图鉴已标明旧档与刷怪蛋，不再自然生成",
    "lantern_claw": "图鉴已标明旧档与刷怪蛋，甲壳可改用价值天平获取",
    "vortex_atlas": "七种拓片与立体地图是模组收藏路线",
}
tips = {
    "gate": "记录深渊侧落点，按人返回主世界",
    "bedrock_drill": "旧 ID 继续当星之罗盘使用，已无钻孔能力",
    "mail_box": "主世界空手领取自己的到货",
    "appraisal_bench": "鉴定日月纹，命响之石配副手黑笛刻名",
    "value_scale": "六层交易，回收遗物或用价值珠换货",
    "relic_stand": "放置遗物，比较器读取品级强度",
    "expedition_pot": "营火上方炖煮，空碗盛取",
    "mail_balloon": "深渊放飞，副手寄货，主世界取件",
    "cave_rope": "从支撑底面逐段向下延伸，可攀爬",
    "glow_spore": "余烬透镜产生的临时光源",
    "ruin_chart": "副手纸或拓片找地标，空手找遗迹或工坊",
    "sealed_relic": "遗物土刷取，副手鸣纹碎片反转鉴定结果",
    "flying_spine": "甲兽远程攻击的飞刺，非生物",
    "balloon": "寄货升空时的表现实体",
    "deprivation": "五层诅咒暂时干扰测绘读数",
    "hollowing": "六层无保护上升触发后持续减速",
    "blessing": "村中打磨白笛，暂时减少上升负荷",
}


areas = {
    "leafear":"一、二、四层", "spineback":"旧档或刷怪蛋", "lantern_claw":"旧档或刷怪蛋",
    "abyss_emperor":"原七层", "flying_spine":"旧甲兽攻击", "balloon":"深渊至主世界",
    "mail_balloon":"深渊至主世界", "mail_box":"主世界", "gate":"一层与主世界",
    "star_compass":"主世界及七层", "bedrock_drill":"主世界及七层",
    "rim_crimsonjaw":"三层为主，一层下部偶见", "relay":"旧档", "deep_relay":"旧档",
    "calling_bell":"原七层", "primal_heart":"原七层", "abyss_crown":"原七层",
    "deprivation":"五层等", "hollowing":"六层触发，跨维度保留", "blessing":"六层取得",
    "echo_ore":"浅层", "echo_flake":"浅层等", "prism_ore":"四至七层", "prism":"四层起",
    "wellstar":"七层", "star_ore":"七层", "lantern_berry":"二层", "lantern_bush":"二层",
    "eternal_flower":"一层等", "cup_bulb":"四层", "inverted_log":"二层", "inverted_planks":"二层",
    "value_scale":"六层", "venom_spine":"四、六层等", "lantern_shell":"六层交易等",
    "white_whistle":"六层材料，深渊通用", "blue_whistle":"二层材料，深渊通用",
    "moon_whistle":"三层材料，深渊通用", "black_whistle":"五层材料，深渊通用",
    "star_chime":"七层材料，深渊通用", "salt_rock":"五层等", "relic_stand":"通用",
    "appraisal_bench":"通用", "field_meter":"深渊七层", "ruin_chart":"深渊七层",
}
side = ("pottery_shard", "soft_fluff", "cliff_silk", "cup_dew", "sea_salt", "value_pearl", "wellstar")
for i, layer in enumerate(order):
    areas[side[i]] = places[layer] + "等"
    tips[side[i]] = "刷完本层遗物土随遗物取得，用于合成或交换"
    areas["relic_bed_"+layer] = places[layer]
    tips["relic_bed_"+layer] = "刷三次取得未鉴定遗物与" + zh["item.deepwell."+side[i]]
for k, (i, g, cooldown) in relics.items():
    if k in retired:
        continue
    areas.setdefault(k, places[order[i//2]] + "出土，深渊使用")
    tips[k] = ("月纹" if i % 2 else "日纹") + f" · {zh['deepwell.grade.'+str(g)]}。" + zh["item.deepwell."+k+".tip"]
    if g <= 1:
        tips[k] += "可消耗换取单层上升保护或在主世界复原。"
    if cooldown:
        tips[k] += f" 基础冷却{cooldown}秒。"
    custom.setdefault(k, "日月纹、品级和主动能力按游戏设计，具体原型待核")
for key, (layer, _, _) in types.items():
    areas[key] = places[layer]
for key, (layer, _) in animals.items():
    areas[key] = places[layer]
for key, record in specials.items():
    areas.setdefault(key, places[record["layer"]])
for key in living - bosses:
    areas[key+"_spawn_egg"] = areas[key]

actions = {
    "guide": "查本厅规则、机关与宝匣坐标",
    "rune": "依路碑提示操作三处机关",
    "vault": "解谜后每人每处领一次珍宝",
    "cache": "全队共用的一次性物资",
    "ward": "探测敌怪并短暂输出红石",
    "workshop": "本层野外工坊，使用指定材料或空手操作",
    "jet": "踩踏获得地形辅助效果",
    "thorn": "踩踏触发地形危险，潜行绕开",
    "trap": "惊动对应层的猎手，潜行绕开",
    "landmark": "原址空手查询，拿纸拓印",
    "atlas": "摆放后查询七层地标",
    "imprint": "副手配合测线盘定位，也能合成立体地图",
    "prize": "解谜后从当地宝匣领取",
    "raw": "冶炼为本层金属锭", "ingot": "合成、打造与修理装备",
    "binding": "制作本层装备，喂食和猎取配方择一",
    "skewer": "营火、烟熏炉或熔炉烹调", "sapling": "种植本层树木",
    "log": "伐木、去皮或加工", "leaves": "采集、取得树苗", "nest": "用本层果实吸引小动物",
}
forms = {
    "fruit": "采收果实，可食用或引来动物", "mushroom":"可食用的本地菌类",
    "crop":"成熟后右键采收，可继续生长", "ore":"开采本层矿石", "metal":"金属储存与装饰",
    "armor":"可穿戴防具，整套在深渊内提供额外效果", "tool":"采集或战斗，使用同层金属修理",
    "meal":"烹饪后食用", "tea":"饮用获得短暂效果", "ration":"旅途补给",
    "base":"本层材料，用于合成、喂食或交换", "stairs":"楼梯", "wall":"墙体",
    "slab":"台阶", "ladder":"攀爬", "button":"短暂输出红石", "pressure_plate":"踩踏输出红石",
    "lamp":"建筑照明", "door":"门", "trapdoor":"活板门", "fence":"围栏", "fence_gate":"栅栏门",
}
tips.update({"rim_trap":"一次性警报，潜行绕开，不生成猎手",
             "forest_trap":"只惊动十格内可见的一只现有泣尸鸟，不额外召怪",
             "rim_jet":"轻微垂直弹跳，不主动横推", "rim_thorn":"短暂缓慢，不重复扣血"})
restricted = {k for k, (layer, a) in animals.items()
              if layer in ("rim","forest","sea") and 4 <= a["slot"] <= 7}
limited_material = {layer+"_"+a["reward"] for k,(layer,a) in animals.items() if k in restricted}
material_source = {layer+"_"+a["reward"]: k for k,(layer,a) in animals.items() if a["slot"] < 8}
rows = []
columns = ["分类","ID","中文名","英文名","适用层或来源层","是否停用","机制与取得条件","来源类别",
           "原作对应置信度","原作依据或核对范围","原作差距与后续建议","项目证据","版本范围"]


def add(group, key, labels, area, status, action, file, ref=None, diff=None, version="基础数据"):
    url, gap = origin.get(ref, ("", custom.get(ref, "")))
    if url:
        source, confidence = "题材对应，机制改编", "题材高，数值不适用"
    elif status == "是":
        source, confidence = "旧版兼容", "不作原作认定"
    else:
        source, confidence = "模组设计", "无直接依据"
    reference = url or "docs/canon-review.md（范围说明）"
    gap = diff or gap or "未核实同名同规则的原作依据，保留沙盒用途"
    row = [group, key if ":" in key else "deepwell:"+key, *labels, area, status, action, source,
           confidence, reference, gap, file.relative_to(ROOT).as_posix(), version]
    require(len(row) == len(columns) and all(row), "incomplete row " + str(row))
    rows.append([" ".join(v.split()) for v in row])


def label(key, kind=None):
    kind = kind or ("block" if key in blocks else "item")
    return tuple(table[f"{kind}.deepwell.{key}"] for table in (zh,en))


def item_label(name):
    if name == "minecraft:brush":
        return "刷子","Brush"
    if name == "minecraft:spectral_arrow":
        return "光灵箭","Spectral Arrow"
    return label(name.split(":")[-1])


def area(key):
    return areas.get(key, "通用或多层")


def state(key):
    if key in retired or key in bosses:
        return "是"
    if key == "bedrock_drill":
        return "旧用途停用"
    if key in restricted | limited_material | {"spineback","lantern_claw"}:
        return "限制取得"
    return "否"


def item_info(key):
    if key in retired:
        return "保留旧档登记，原召唤、装备或导流用途已停用", "检查旧世界读取，不恢复旧流程"
    if key in tips:
        return tips[key], None
    if key.endswith("_spawn_egg"):
        return "创造模式放出生物，不能据此判定自然分布", "刷怪蛋是测试与创造工具"
    if key in material_source:
        animal = material_source[key]
        how = "喂食回赠" if animals[animal][1]["slot"] < 4 else "猎手掉落"
        return how + " · " + label(animal, "entity")[0], "核对生存来源，避免把历史掉落当现有生态"
    layer, suffix, kind = types.get(key, ("", key, ""))
    tip = zh.get(("block" if key in blocks else "item")+".deepwell."+key+".tip")
    if suffix in ("rune", "guide"):
        return zh["deepwell.rule."+layer], "七座机关大厅为模组扩展，不作为必经关卡"
    if suffix == "landmark":
        return zh["deepwell.hallmsg.site."+layer], None
    if suffix == "binding" and layer+"_wild_fang" in limited_material:
        return "用同层作物、金属与喂食材料制作装备绑件", "猎取路线依赖旧版掉落，优先核查喂食路线"
    if tip:
        return tip, None
    if kind in forms or suffix in actions:
        return actions.get(suffix, forms.get(kind)), "核对层内用途与材料来源，具体产量由游戏设定"
    return "建造、加工与装饰", "分层材质为建筑扩展，勿按数量计算原作建筑"


def catalog_rows():
    for group, entries in (("方块",blocks),("物品",items)):
        for key, file in entries.items():
            data = load(file)
            for model in [*values(data,"model"), *values(data,"parent")]:
                if model.startswith("deepwell:"):
                    require((ASSET / "models" / (model[9:]+".json")).is_file(), "missing model "+model)
            action,gap = item_info(key)
            if group=="物品" and key in blocks:
                action = "方块物品 · " + action
            add(group,key,label(key),area(key),state(key),action,file,key,gap)
    for key in sorted(living | objects):
        note = zh.get("deepwell.journal.note."+key, "")
        src = JAVA/"fauna/Fauna.java"
        gap = None
        if key in animals or key in specials:
            src = RES/("deepwell-depths.json" if key in animals else "deepwell-site-fauna.json")
            record = animals[key][1] if key in animals else specials[key]
            note = note or record["detail"]
        if key in bosses:
            method = "保留旧存档和图鉴位，正常流程不再召唤或掉落核心"
            gap = "保留历史身份，不作为当前挑战或原作生物"
        elif key in objects:
            method = tips[key]
        else:
            if key in specials:
                route = "地标商贩" if key in ("city_weaver","city_cook") else "专用栖息地调度"
            elif key in native:
                route = "群系表登记"
            elif key in restricted or key in ("spineback","lantern_claw"):
                route = "旧档或刷怪蛋，未列入自然刷新表"
                if key in ("spineback","lantern_claw"):
                    note = "图鉴兼容项。" + note
            elif animals[key][1]["slot"] < 4:
                route = "本层兽巢引来"
            else:
                route = "机关触发，未列入自然刷新表"
            method = route + " · " + note
        add("生物" if key in living else "其他实体",key,label(key,"entity"),area(key),state(key),method,src,key,gap)


tips.update({
    "eternal_flower":"成熟后采花，墓坡献骨也可获得，用于煮汤",
    "cup_bulb":"成熟后采巨杯露", "lantern_bush":"成熟后采果，倒悬林中可能吸引叶耳兽",
    "lantern_berry":"食用或喂给叶耳兽换叶耳绒", "venom_spine":"猎手掉落，可加工光灵箭",
    "lantern_shell":"六层价值天平购买，亦有旧甲兽掉落表，可用于炖煮",
    "salt_stew":"骸海盐与生牛肉炖煮，获得急迫",
    "herb_soup":"永恒香和巨杯露炖煮，获得再生",
    "shell_chowder":"灯冠甲壳与提灯果炖煮，获得抗性提升",
    "prism_ore":"铁镐及以上开采，产日轮棱晶",
    "echo_ore":"石镐及以上开采，产鸣纹碎片",
    "star_ore":"钻石镐及以上开采，产渊底星",
    "inverted_log":"可加工倒悬木板", "beacon_lamp":"照明和建筑装饰",
})
craft = {"crafting_shaped":"有序合成","crafting_shapeless":"无序合成","stonecutting":"切石",
         "blasting":"高炉","smelting":"熔炉","smoking":"烟熏炉","campfire_cooking":"营火"}


def ingredient(part):
    if isinstance(part,list):
        return "/".join(ingredient(x) for x in part)
    return part["item"] if "item" in part else "#"+part["tag"]


def recipes_rows():
    for key, file in recipes.items():
        recipe = load(file)
        out = recipe["result"]
        name, count = (out,1) if isinstance(out,str) else (out["item"],out.get("count",1))
        result = name.split(":")[1]
        args = craft[recipe["type"].split(":")[1]]
        if "pattern" in recipe:
            pattern = "/".join(r.replace(" ","·") for r in recipe["pattern"])
            parts = pattern + " " + " ".join(s+"="+ingredient(v) for s,v in recipe["key"].items())
        elif "ingredients" in recipe:
            parts = "、".join(ingredient(v) for v in recipe["ingredients"])
        else:
            parts = ingredient(recipe["ingredient"])
        ingredients = ids(parts, r"deepwell:(\w+)")
        require(ingredients <= item_ids and not (ingredients & retired) and result not in retired, "recipe references "+key)
        action = f"{args} · {parts} → {name} ×{count}"
        if key == "brush_kit":
            action += "。1.19 系列产物为 deepwell:brush"
        where = area(result) if result in item_ids else ("四、六层材料" if key=="spine_arrows" else "三层材料")
        risk = ingredients & limited_material
        status = "限制取得" if risk else "否"
        gap = ("旧猎手材料来源受限，改用同层喂食配方，复核旧档依赖" if risk
               else "合成方式与数量为游戏规则，核对解锁与产出")
        add("配方",key,item_label(name),where,status,action,file,diff=gap)
        award = load(unlocks[key])
        require(award["rewards"]["recipes"]==["deepwell:"+key],"wrong recipe reward "+key)
        triggers = sorted(set(values(award["criteria"],"trigger")))
        add("配方解锁",key,item_label(name),where,status,"、".join(triggers)+" → deepwell:"+key,
            unlocks[key],diff=gap)


def loot_rows():
    for folder, index in loots.items():
        for key, file in index.items():
            kind = "entity" if folder=="entities" else "block"
            data = load(file)
            require(data["type"]=="minecraft:"+kind, "loot type "+key)
            outputs = sorted(set(values(data,"name")))
            require(all(k.split(":")[1] in item_ids for k in outputs if k.startswith("deepwell:")), "loot target "+key)
            flags = sorted(set(v.split(":")[-1] for flag in ("condition","function")
                               for v in values(data,flag)))
            info = ("可能产出 "+"、".join(outputs)) if outputs else "空表，无表内掉落"
            if flags:
                info += " · " + "、".join(flags)
            if key in retired:
                info += "。仅涉及既存或手动放置的兼容方块"
            if key in restricted or key in ("spineback","lantern_claw"):
                info += "。需有旧档生物或刷怪蛋"
            gap = "掉落与条件为游戏规则，交互回赠另计" if key not in bosses else "停用旧首领奖励，保持空表"
            add("战利品",folder+"/"+key,label(key,kind),area(key),state(key),info,file,diff=gap)


def system_rows():
    for key,file in biomes.items():
        origin[key] = (guide,"地层主题有依据，96 格高度与具体刷新权重为游戏设计")
        pool = "、".join(label(i,"entity")[0] for i in sorted(spawns[key]))
        add("群系",key,label(key,"biome"),area(key),"否","群系表中的模组生物 · "+pool+"。栖息地调度另计",file,key)
    for k in sorted(effects):
        add("药效",k,label(k,"effect"),area(k),"否",tips[k],JAVA/"explore/Catalog.java",k)
    for category,folder,note in [("维度","dimension","七层使用同一坐标系，按高度连续生成"),
                                  ("维度类型","dimension_type","深渊高度、光照及重生规则")]:
        f = DATA / folder / "abyss.json"
        load(f)
        origin["abyss"] = (vol[1],"一口大穴有依据，独立维度与工程高度为改编")
        add(category,"abyss",("深渊","Abyss"),"深渊七层","否",note,f,"abyss")
    for key in ("gate","relay","relic_stand"):
        add("方块实体",key,label(key),area(key),state(key),
            "读取并保存对应方块状态，旧版导流数据仅兼容读取" if key=="relay" else "保存对应方块的交互数据",
            JAVA/("explore/Catalog.java" if key=="relic_stand" else "Content.java"))
    for k in ["group.deepwell.tools",*["itemGroup.deepwell."+x for x in strata]]:
        suffix = k.split(".")[-1]
        group_id = suffix if suffix=="tools" else suffix+"_supplies"
        add("创造组",group_id,(zh[k],en[k]),places.get(suffix,"通用或多层"),"否","创造栏分类，隐藏停用内容",
            JAVA/("Content.java" if suffix=="tools" else "depth/Band.java"))
    for file in sorted((RES / "data/minecraft/tags").rglob("*.json")):
        path = file.relative_to(RES / "data/minecraft/tags").with_suffix("").as_posix()
        members = load(file)["values"]
        links = [v.split(":")[1] for v in members if isinstance(v,str) and v.startswith("deepwell:")]
        target = path.split("/")[0]
        registry = {"blocks":block_ids,"items":item_ids,"entity_types":living|objects}[target]
        require(set(links)<=registry,"unknown member in "+path)
        category = {"items":"物品","blocks":"方块","entity_types":"实体"}[target]
        add("标签扩展","minecraft:"+path,(category+"标签 · "+path.split("/")[-1],path),
            "通用或多层","否",f"原版标签收录 {len(members)} 个成员，含 "+"、".join(links[:3]),file,
            diff="采集、呼吸与制造等标签属于 Minecraft 实现，注意跨版本差异")
    bundle = read(ROOT/"ports/bundle.py")
    require(all(name in bundle for name in ("models/item/brush.json","recipes/field_brush.json",
                                              "advancements/recipes/field_brush.json")), "1.19 port changed")
    for category,key in [("旧版附加物品","brush"),("旧版附加配方","field_brush"),("旧版附加解锁","field_brush")]:
        add(category,key,("探窟刷","Field Brush"),"深渊七层","否",
            "羽毛、铜锭、木棍竖排制作，用于刷取遗物土",ROOT/"ports/bundle.py",
            diff="为缺少原版刷子的版本提供同类工具",version="仅 1.19 系列")


def build():
    rows.clear()
    catalog_rows()
    recipes_rows()
    loot_rows()
    system_rows()
    counts = Counter(r[0] for r in rows)
    require(len({tuple(r[:2]) for r in rows})==len(rows), "duplicate resource key")
    for k,n in {"方块":496,"物品":828,"生物":75,"其他实体":2,"配方":832,"配方解锁":832,
                "战利品":569,"群系":7,"药效":3,"标签扩展":48}.items():
        require(counts[k]==n,f"{k}: {counts[k]} != {n}")
    output = io.StringIO()
    writer = csv.writer(output,delimiter="\t",lineterminator="\n")
    writer.writerow(columns)
    writer.writerows(rows)
    print(len(rows),dict(counts))
    print("需复核的狩猎材料配方", [r[1] for r in rows if r[0]=="配方" and r[5]=="限制取得"])
    return output.getvalue()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check",action="store_true",help="check the committed ledger without writing")
    result = build()
    if parser.parse_args().check:
        require(read(DEST)==result,"registry-audit.tsv is out of date")
    else:
        DEST.write_bytes(result.encode("utf-8-sig"))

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

from guide.names import PUBLISHED, SURVEYS, TERMS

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
objects = {"remnant", "flying_spine", "balloon", "seeker_gondola", "diving_bell"}
extras = ids(fauna, r'EntityType<\w+>\s+\w+\s*=\s*(?:register|beast)\("(\w+)"')
living = (extras - objects) | animals.keys() | specials.keys()
bosses = {"abyss_emperor"} | {k for k, (_, a) in animals.items() if a["slot"] == 8}
legacy = read(JAVA / "explore/LegacyRituals.java")
legacy_items = ids(re.search(r"new HashSet<>\(Set\.of\(([^)]+)\)", legacy)[1], r'"(\w+)"')
legacy_items.update(ids(legacy, r'names\.add\("(\w+)"\)'))
suffixes=[ids(group,r'"(\w+)"') for group in re.findall(r"new String\[\]\s*\{([^}]+)\}", legacy)]
require(len(suffixes)==3,"Review legacy group membership")
retired = legacy_items | {a+"_"+b for a in strata for b in suffixes[0]|suffixes[1]}
retired.update({a+"_"+b for a in ("fault","sea","city","vortex") for b in suffixes[2]})
current = ids(re.search(r"CURRENT_ANIMALS=Set\.of\(([^)]+)\)",legacy)[1],r'"(\w+)"')
require(current == set(specials)-{"sea_lurefin"} and len(current)==30,"field roster differs from habitat roster")
restricted=living-current
retired.update(k+"_spawn_egg" for k in restricted-bosses)
cat = read(JAVA / "explore/Catalog.java")
content = read(JAVA / "Content.java")
relics = {r.lower(): (int(i), int(g), int(s)) for r, i, g, s in
          re.findall(r"([A-Z_]+)\((\d+),\s*(\d+),\s*(\d+)\)", read(JAVA / "explore/Relic.java"))}
relic_source=read(JAVA/"explore/Relic.java")
journal=[k.lower() for k in re.findall(r"[A-Z_]+",re.search(r"JOURNAL=List\.of\(([^)]+)\)",relic_source)[1])]
require(len(set(journal))==len(journal)==14 and set(journal)<=relics.keys(), "active finds")
retired.update(set(relics)-set(journal))
require(len({bit for bit,g,s in relics.values()})==len(relics)==27, "reused relic save bit")
effects = ids(cat, r'=\s*effect\("(\w+)"')
no_item = {"gate", "glow_spore"} | {"relic_bed_"+s for s in strata}
base = cat + content
block_ids = ids(base, r'(?:block|plant|stone|ore)\("(\w+)"') | no_item
item_ids = ids(base, r'(?:material|item|stew|food)\("(\w+)"') | relics.keys()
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
require(len(retired) == 245 and retired <= item_ids and len(bosses) == 8, "legacy set changed")
require(sorted(a["slot"] for a in specials.values()) == list(range(9,40)), "site fauna indices")
require(all(sorted(a["slot"] for a in b["animals"]) == list(range(9)) for b in strata.values()), "fauna indices")
require(all(not load(loots["entities"][k]).get("pools") for k in bosses), "retired boss still drops items")
require([x.split(":")[1] for x in load(DATA / "dimension/abyss.json")["generator"]["biome_source"]["strata"]]
        == list(order), "dimension layer order")
spawns = {k: {s.split(":")[1] for s in values(load(f)["spawners"], "type") if s.startswith("deepwell:")}
          for k, f in biomes.items()}
require(all(v <= current for v in spawns.values()), "unknown or retired biome spawns")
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
    "star_compass": ("https://miabyss.com/2nd_chara05.html", "曾指引探窟队来到大穴。主世界直达、精确定位井心和返程规则是改编"),
    "recollection": ("https://bookwalker.jp/de0afa75a4-0391-4db4-815f-c054f89c7b2f/", "第七十二话标出三级至二级，能听到声音、闻到气味。游戏可从行囊、前线基地或磨镜匠取得，只存一幅近景和位置，不能用来抵消六、七层的上升代价。"),
    "diving_bell": (vol[6], "白笛、同行下潜及祭坛有依据。形状、人数、动画和速度均为改编"),
    "bell_hatch": (vol[6], "通往下一层的祭坛有依据，登舱规则与开闭判定由模组实现"),
    "life_stone": ("https://miabyss.com/movie_part1/chara.html", "与白笛的诞生有关。五层鉴定和持有者绑定是改编，个人用石不可售卖"),
    "mail_balloon": (episode(2, 2), "传讯有依据。层数限制、白笛整备与固定送达时间是游戏规则"),
    "balloon": (episode(2, 2), "升空表现和服务端投递队列是两件事"),
    "city_turbinid": (episode(5, 2), "台版动画简介作「龍娑彩」。持续追击见动画官网。同类争斗与鳞片飞散另见核对表的二手资料。出现场地、频率、攻防数值均为改编"),
    "city_mist": (episode(6, 2), "台版动画简介作「大雲霞」。有袭村情节。空手吹号迎猎后能穿过村口，火焰破膜和冷却为改编"),
    "rim_crimsonjaw": (episode(1), "有大蛇袭击的事件，出现位置、概率、追击距离属调校"),
    "forest_carrion": (episode(5), "官网写到求救声和巨鸟。鸟名和仿声细节参考生物整理，仇恨半径和攻击间隔是改编"),
    "goblets_orbpiercer": (vol[4], "毒与救治有依据，预判、毒性数值和解毒步骤是改编"),
    "city_weaver": (vol[7], "村民交换价值有依据，织匠身份与定额兑换是模组设计"),
    "city_cook": (vol[7], "村民交换价值有依据，汤贩身份与定额兑换是模组设计"),
    "value_scale": (vol[7], "固定价值珠汇率不能涵盖村中的价值观"),
    "value_pearl": (vol[7], "可堆叠货币是简化，不能代表完整价值体系"),
    "forest_landmark": (vol[3], "监视基地有依据，树洞构造与乘降方式为游戏实现"),
    "goblets_landmark": (vol[4], "藏身处照护有依据，药台和安全范围是改编"),
    "sea_landmark": (vol[6], "前线基地与绝界行相关，祭坛尺寸和引导方式是改编"),
    "city_landmark": (vol[8], "村落有依据，工房刻名与赔付是改编"),
    "hollowing": (guide, "失去人性有依据。三种外形、减速与可复原均为改编"),
    "praying_skeleton": ("https://mouhitotunosekai77.blog.fc2.com/blog-entry-1444.html", "一层合掌遗骸与墓地下更早的遗迹见二手资料，年代和成因待核。塔的形制、石阶和清扫交互为改编"),
    "curse_vessel": (episode(7), "监视基地的白箱与名称有官方依据。外形、搬运、生肉种类及数量为改编，遗物等级待核"),
    "remnant": ("https://animedeeply.com/ushirou/miabyss/6984/", "二手复述记载肉块活动并朝中心去。持续时间、距离和消失方式为改编"),
    "camp_telescope": ("https://miabyss.com/images/special/001/qa01.pdf#page=2", "作者确认监视基地的望远镜和调节镜片。镜身外观、视距、图鉴联动及可搬走是改编"),
    "geburo_tuft": ("https://miabyss.com/images/special/001/qa01.pdf#page=2", "作者确认体液能干扰猎物在力场中的纹，沾在脱落的毛发上也能影响本体。织匠供货和剪刀操作属改编，外形与分布待核"),
    "masked_trail": ("https://miabyss.com/images/special/001/qa01.pdf#page=2","作者说明了力场中的纹和对追踪的干扰。物种名单、六格距离与三分钟是玩法参数"),
    "water_imitation": ("https://miabyss.com/story/story08.html", "官网确认拟水侵害探险队。误饮经过参照第二季第七、八话和二手梳理，池塘位置、材质和取样方法为改编"),
    "still_sample": ("https://asianboogie.com/2022/01/25/mia22/", "误饮风险有二手资料。游戏只给短时异常，石灯识别与回收玻璃瓶都是改编"),
    "water_cyst": ("https://miabyss.com/story/story08.html", "拟水为原作生物，照灯出现的凝珠是模组标本"),
    "fault_vision": (guide, "三层的幻视与幻听有据。方向反常的传报船是表现手法，原作未指定幻象的内容"),
    "deprivation": (guide, "失感有依据，遮蔽仪表是简化"),
}
for k in ("red_whistle","blue_whistle","moon_whistle","black_whistle","white_whistle"):
    origin[k] = (guide if k != "white_whistle" else vol[6], "笛阶有题材依据。配方、探测距离、组队报点和刻名是改编")

# Cross-checked compilations. Names and attributed uses are distinct from
# official material. Never promote an inferred grade to a confirmed fact.
list_2017 = "https://www.time12345678.com/entry/2017/10/09/221023"
list_2022 = "https://zundad.com/made-in-abyss-ibutsu-all/"
list_fabric = "https://anime-drama.jp/8933/2"
secondhand = {
    "sun_sphere":(list_2017,"太阳玉见遗物整理。展台发光、手持夜视为模组用途"),
    "scale_umbrella":(list_2017,"鳞伞有同名记载。潜行挡铁雨与毒鳞仅是游戏用途"),
    "frost_weave":(list_fabric,"二手资料多写作霧織り，暂译雾织。薄布用于比喻力场，指出薄处是模组功能"),
    "gold_shaker":(list_2022,"集尘为题材依据。用砂砾摇出沙、燧石或金粒是改编"),
    "weather_vane":(list_2022,"能预报天气有记载。可预报六层铁雨及倒计时是改编"),
    "ghost_seek":(list_2022,"能看到不可见的光。直接量出上方力场读数是改编"),
    "iron_shears":(list_2022,"能剪断铁。拆解目标、铁粒数量与操作方式为改编"),
    "water_cup":(list_2022,"杯能生水。用玻璃瓶、桶承接和冷却时间为改编"),
    "thousand_wedge":(list_fabric,"怪力与楔有关。手持触发、限时增强臂力和饥饿为改编"),
    "blaze_reap":(list_fabric,"爆破武器。消耗副手火药、作用距离及击退为模组规则"),
    "star_thread":(list_2022,"有难以切断的线。用线钩住岩壁移动为改编"),
    "unheard_bell":(list_fabric,"止时之名见遗物整理。仅停住附近可见猎手，范围及时间为改编")
}
require(set(secondhand)==set(journal)-{"life_stone","star_compass"}, "missing relic provenance")
for k,(source,note) in secondhand.items():
    origin[k]=(source,note+"。原作等级待核，鉴定地点与日月纹属改编。")
secondary_keys=set(secondhand)|{"remnant","still_sample"}

custom = {
    "sea_lurefin": "历史水生猎手，不再自然出现",
    "vortex_landmark": "观测崖为模组地标，勿据此断定渊底位置",
    "gate": "按人存储返程位置是联机设计",
    "field_meter": "手持读力场。副手拿钟，站直右键比较本次探窟的地表时间与体感。比例为改编",
    "blessing": "历史减负效果不再获得",
    "spineback": "图鉴已标明旧档与刷怪蛋，不再自然生成",
    "lantern_claw": "图鉴已标明旧档与刷怪蛋，甲壳可改用价值天平获取",
    "vortex_atlas": "七种拓片与立体地图是模组收藏路线",
}
tips = {
    "gate": "记录深渊侧落点，按人返回主世界",
    "bedrock_drill": "旧 ID 继续当星之罗盘使用，已无钻孔能力",
    "mail_box": "主世界空手领取自己的到货",
    "appraisal_bench": "查看出土地点后鉴定日月纹。命响之石配副手黑笛刻名。拿普通工具站着点台面可留下转赠和修补记录",
    "value_scale": "六层交易，回收遗物或用价值珠换货",
    "relic_stand": "放置遗物，比较器读取品级强度",
    "expedition_pot": "置于热石板或燃着的营火上方，放入材料后用空碗盛取",
    "mail_balloon": "浅层可少量寄货。六七层需先用自己的白笛整备，只寄书信、地图或拓片",
    "cave_rope": "从支撑底面逐段向下延伸，可攀爬",
    "glow_spore": "临时光源，供遗物照明",
    "ruin_chart": "主手使用定位本层地标，副手空着潜行使用可指向野外路线",
    "sealed_relic": "刷遗物土取得。出土地点影响结果，用水、热和声音试验，鉴定时可在副手拿鸣纹碎片",
    "flying_spine": "甲兽远程攻击的飞刺，非生物",
    "balloon": "寄信时的升空表现",
    "diving_bell":"在五层绝界行祭坛正中用自己的白笛。六秒内，同行者站在周围的舱盖上空手点脚下，自愿登舱。全舱最多四人",
    "recollection":"在六层温泉对侧的探窟队营地旁空手翻行囊，每人一次。也可请磨镜匠制作，或在前线基地取得。交给窗砂会公开影像和坐标",
    "praying_skeleton":"一层墓坡和埋葬塔。刷开浮土后，其他人也能空手查看。没有掉落",
    "curse_vessel":"二层监视基地上层里屋。箱顶留空，拿一块生肉点箱子。没有免咒效果",
    "remnant":"从除咒之笼爬向大穴中心，几秒后停下消失。不可回收",
    "camp_telescope":"二层监视基地吊笼上层栏杆。空手观察，持图鉴登记。用镐拆走可朝新方向安放",
    "seeker_gondola":"在二层监视基地空手点绞盘，上下相隔二十格。乘坐时升高照常积累负荷",
    "diving":"本人在五层祭坛上持白笛获得，限时穿过踏板垂直下降",
    "fault_vision": "三层上升负荷。受影响的人会看见传报船似的光点下沉，转头能避开。不会生成实体、落物或邮件",
    "deprivation": "五层诅咒暂时干扰测绘读数",
    "village_oath": "在眼底主动献身时决定身体，村里用卧茧改行。走出边界会被带回，交接后前代成为村里的居民。",
    "honey_cot": "入住蜂巢旅舍。献身后在这里开工、换住处、委托同伴或交接给下一代。交接不可撤销。",
    "balancing_eye": "空手查账、领赔款。结清村债后可换掉身体的一部分，或许愿永久留村。最后一步须右键确认。",
    "village_map": "用纸请摊主绘制。选地名查看路线，带下街的村图按 Tab 换层。",
    "hollowing": "六层无保护上升触发后持续减速，第三人称可见。回主世界主动献一件一级或特级遗物可复原",
    "geburo_tuft":"生骸村织匠收四份断崖丝。副手放原版剪刀，主手用毛束",
    "masked_trail":"降低穿弹兽与龙鬃螺鸩从远处发现你的机会。攻击它们、靠近或走进别人的受击范围依然危险",
    "blessing": "保留旧状态登记，磨笛不再减免上升负荷",
}


areas = {
    "leafear":"旧档或刷怪蛋", "spineback":"旧档或刷怪蛋", "lantern_claw":"旧档或刷怪蛋",
    "abyss_emperor":"原七层", "flying_spine":"旧甲兽攻击", "balloon":"深渊至主世界",
    "mail_balloon":"深渊至主世界", "mail_box":"主世界", "gate":"一层与主世界",
    "star_compass":"主世界及七层", "bedrock_drill":"主世界及七层",
    "rim_crimsonjaw":"三层为主，一层偶见", "relay":"旧档", "deep_relay":"旧档",
    "calling_bell":"原七层", "primal_heart":"原七层", "abyss_crown":"原七层",
    "geburo_tuft":"六层生骸村", "masked_trail":"四层、六层", "deprivation":"五层等", "water_imitation":"六层温泉旁", "water_cyst":"六层取样", "still_sample":"六层温泉旁", "fault_vision":"三层", "hollowing":"六层触发，跨维度保留", "blessing":"六层取得",
    "echo_ore":"浅层", "echo_flake":"浅层等", "prism_ore":"四至七层", "prism":"四层起",
    "wellstar":"七层", "star_ore":"七层", "lantern_berry":"二层", "lantern_bush":"二层",
    "eternal_flower":"一层等", "cup_bulb":"四层", "inverted_log":"二层", "inverted_planks":"二层",
    "value_scale":"六层", "venom_spine":"四、六层等", "lantern_shell":"六层交易等",
    "white_whistle":"五层起，深渊通用", "blue_whistle":"二层材料，深渊通用",
    "moon_whistle":"三层材料，深渊通用", "black_whistle":"五层材料，深渊通用",
    "praying_skeleton":"一层墓坡与埋葬塔",
    "star_chime":"旧档", "diving_bell":"五层至六层", "bell_hatch":"五层前线基地", "recollection":"六层营地", "seeker_gondola":"二层监视基地", "camp_telescope":"二层监视基地","remnant":"深渊","curse_vessel":"二层监视基地","diving":"五层至六层", "salt_rock":"五层等", "relic_stand":"通用",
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
    i=journal.index(k)
    areas.setdefault(k, places[order[i//2]] + "出土，深渊使用")
    tips[k] = ("原生矿层月纹" if i % 2 else "原生矿层日纹") + f" · {zh['deepwell.grade.'+str(g)]}。" + zh["item.deepwell."+k+".tip"]
    if g <= 1:
        tips[k] += "可换取单层上升保护，或在主世界治好六层上升所致的成骸。"
    if cooldown:
        tips[k] += f" 基础冷却{cooldown}秒。"
    custom.setdefault(k, "日月纹、品级和主动能力按游戏设计，具体原型待核")
for key, (layer, _, _) in types.items():
    areas[key] = places[layer]
for key, (layer, _) in animals.items():
    areas[key] = places[layer]
for key, record in specials.items():
    areas.setdefault(key, places[record["layer"]])

tips.update({"hamashirama_soup":"用碗、盐渍泥草鲳和海带合成。喝下后能在水下呼吸 55 秒。",
             "abyss_stew":"用碗、岸木鳟、黑蛋和水菇合成。吃完后会有 9 秒生命恢复。"})
# Each group describes the limited observation supported by its source.
# The defaults deliberately treat fan surveys as leads, never as official text.
def evidence(keys, url, region, limits, *, primary=False):
    for name in keys.split():
        require(name in living | objects | item_ids | block_ids | effects, "unknown reference target " + name)
        require(name not in origin, "duplicate reference " + name)
        origin[name] = (url, limits)
        areas[name] = region
        if not primary:
            secondary_keys.add(name)


bestiary = "https://nika100th.com/miabyss-seibutsu/"
fishing = "https://miabyss.com/images/special/001/qa01.pdf#page=2"
forest_notes = "https://asianboogie.com/2021/08/30/mia06/"
fault_notes = "https://asianboogie.com/2021/09/03/mia10/"
village_notes = "https://asianboogie.com/2022/01/25/mia22/"
letter_notes = "https://nico25eigo.com/abyss-06/"
secondary_keys.add("praying_skeleton")
evidence("fossil_wood", "https://asianboogie.com/2021/08/26/mia03/", "一层树居化石群",
         "第一卷第二话标题可核。形态和分布参考二手整理，树洞、化石木纹、石阶和两处遗物土为改编")
evidence("rim_landmark prayer_stone", origin["praying_skeleton"][0], "一层墓坡",
         "祈祷遗骸和地下遗迹见二手整理。石料、献花与塔的层高由模组设计，年代和成因待核")
first = "https://www.ching-win.com.tw/reader/main.html?cid=P10245901"
second = "https://bookwalker.jp/deb0a73b2f-3bc8-4990-a669-e82452d1f4e4/"
seventh = "https://bookwalker.jp/dea73feaf6-9f21-4c46-ac85-991153a0b71b/"
thirteenth = "https://bookwalker.jp/de572f27cc-b54a-4730-9e37-fae528a03ae5/"
fourteenth = "https://bookwalker.jp/de53c98f3b-87c5-4954-bbc3-12a460ce74b5/"
altar = "https://tsubuchan.blog.jp/archives/29667211.html"
evidence("mill_axle", first, "一层星见之丘", "首卷第二话可见风车、休息处和大升降机。风车传动、制动和栈道布局为改编。", primary=True)
evidence("stone_lamp_hat", first, "探窟装备", "首卷石灯图解可见帽上的灯具。走动续光、笛声和本地照明距离为改编。", primary=True)
evidence("rim_hammerbeak hammerbeak_nest", first, "一至四层", "锤嘴鸟收集亮物有据。玩家主动交金粒、鸣纹碎片和空手收取是改编。", primary=True)
evidence("hammerbeak_skull hammerbeak_meat roast_hammerbeak", first, "一至四层", "首卷图鉴有食用、器皿与取火的记载。放在营火上做菜和加热时间为改编。", primary=True)
evidence("adjustment_lens", fishing, "二层监视基地", "作者提到调节镜片。材料、合成、手持用法、观察距离和图鉴记录属改编。", primary=True)
evidence("eternal_fruit sainona miso_stick riko_soup", second, "一层瀑布休息所", "第二卷第九话有岸木鳟、永恒香果、棒味噌和赛诺娜的下锅次序。双手用法、计时和制作味噌的配方为改编。", primary=True)
evidence("gankimasu_liver smoked_gankimasu_liver miso_gankimasu_liver", second, "一层鱼汤", "第二卷第九话将鱼肝熏过再抹味噌。游戏在盛汤时分出鱼肝，另用烟熏炉和合成栏。", primary=True)
evidence("fried_gankimasu hamashirama_sashimi", fishing, "探窟料理", "作者问答提及油炸岸木鳟与泥草鲳刺身，英文栏也提到盐搓鱼片。头骨、用小麦、盐的用量和份数为游戏规则。", primary=True)
evidence("goblets_springfish", fault_notes, "四层小屋后方", "温泉小鱼见二手整理。物种和外形待核，恢复生命和停留时间为改编。")
evidence("old_paving ritual_crystal", altar, "五层前线基地", "作者解说转载涉及旧祭祀场再生、台阶结晶及清扫。游戏位置、比较器读数和镜片配方为改编。")
evidence("village_map", seventh, "六层生骸村", "第七卷第四十三话可见手记中的街路图和市场。图形取自本模组生成的村路，问路、图标和定位为改编。", primary=True)
evidence("tide_rock light_filament", fourteenth, "七层光之潮流", "第十四卷第七十话明确是暂称。岩石、丝状亮纹和缓降小径是为七层所作的场景设计。", primary=True)
evidence("vortex_tidebird", fourteenth, "七层光之潮流", "第七十话提到血味会招来鸟兽。物种待核，形态、盘旋、喂食和避让规则由模组设计。", primary=True)
evidence("field_dressing", fourteenth, "深渊内的救护用品", "第七十话提到伤者、会合和找水处置伤口。敷料配方、用水量和回复效果为游戏规则。", primary=True)
custom.update({"kelp_bait":"海带饵、咬钩时机和物种白名单是本模组为取材设计的机制。",
               "hammerbeak_quill":"喂食取得干绒羽、用羽毛引火都是本模组的交互。"})
areas.update({"kelp_bait":"一、四、五层","hammerbeak_quill":"一至四层"})
tips.update({
    "mill_axle":"在风车里沿梯子上楼。空手点转轴可以刹车，再点一次松开。",
    "ritual_crystal":"祭祀场残片结满时空手采下。配铜锭和玻璃板可以做调节镜片。",
    "old_paving":"放在五层的贝霜岩瓦上，等晶簇长满后空手采收。",
    "gankimasu_liver":"盛出莉可汤时一并收下。放进烟熏炉。",
    "smoked_gankimasu_liver":"和棒味噌合成味噌熏鱼肝。",
    "eternal_fruit":"成熟的永恒香会结果。副手持果，主手持岸木鳟，右键热锅。",
    "sainona":"到瀑布边找抽白穗的香草。鱼汤熄火后再下锅。",
    "light_filament":"在光之潮流一带标出岩脊边缘。",
    "tide_rock":"七层缓降路上的浅色岩石。",
    "hammerbeak_nest":"空手取回鸟送进巢的金粒。野巢第一次还可取出碎片。",
    "hammerbeak_skull":"瀑布旁休息所已有一只。用干绒羽点营火，再将食物放进头骨。",
    "hammerbeak_meat":"烤熟再吃。休息所的营火上放着可以烤肉的头骨。",
    "roast_hammerbeak":"用头骨、熔炉、烟熏炉或营火烤熟生锤嘴鸟肉。",
    "fried_gankimasu":"往热头骨放岸木鳟，副手拿小麦。做好后空手取出。",
    "hamashirama_sashimi":"向冷的头骨中放泥草鲳，副手拿骸海盐。",
    "miso_gankimasu_liver":"鱼肝先熏再抹味噌，带着路上吃。",
    "riko_soup":"先把岸木鳟和永恒香果煮开，放棒味噌，熄火后再加赛诺娜香草，拿碗盛。",
})
evidence("rim_sakawatari", letter_notes, "一层、六层", "井口目击另见生物整理，书信整理提到它猎食寄宿兽。体型按井径缩小，营地盘旋、捕食距离和引鸟方法为改编")
evidence("rim_gankimasu gankimasu roast_gankimasu", fishing, "一层、四层",
         "作者谈过煎炸岸木鳟的做法。具体栖息层待核。游戏里可在一、四层打到，能用营火直接烤，也能配黑蛋和水菇炖煮。", primary=True)
evidence("rim_gokouge dew_thread", bestiary, "一层", "领地性见生物整理。触丝、潜行通过和追赶半径是玩法设计")
evidence("skyfall inverted_log inverted_planks", guide, "二层",
         "出版方明确提到倒悬森林、暴风与向上的瀑布。木材、浮力与潜行规则为改编", primary=True)
evidence("seeker_winch seeker_gondola", guide, "二层监视基地",
         "指南确认监视基地。绞盘踏板、吊笼路线与速度为游戏设计，原作机械细节待核", primary=True)
evidence("forest_inbyo", forest_notes, "二层逆林", "领地与投石见读者整理。《Fami通》座谈能佐证另一款游戏里的称呼和行为。目标选择、距离和伤害为本模组设计。")
evidence("forest_rohana rohana_tail", forest_notes, "二层水源",
         "读者笔记记载落花黾会在清水边发光，发光部位待核。喂糖得到尾光、做绑件和找织匠换珠都是改编。尾光不能照明。")
evidence("forest_ottobasu ottobasu_meat ottobasu_roast ottobasu_pot", forest_notes, "二层水边",
         "二手资料提及外来种与危险性。水线、冲刺预警、烹饪步骤与产量为改编")
evidence("amagiri_bud", "https://anicobin.ldblog.jp/archives/51826675.html", "二层",
         "动画台词整理记有花苞的朝向。模组用方块朝向简化辨路，中文名称待核")
evidence("fault_landmark", guide, "三层旧船",
         "指南记载飞行船在二层暴风区毁坏。三层停靠点、船舱布局和绞盘产绳是改编", primary=True)
evidence("fault_madokajack", fault_notes, "三层岩窗", "断层飞行猎手捕食毯毯鼠见二手资料。扑击轨迹和伤害为改编")
evidence("fault_neritantan", "https://miabyss.com/event09.html?id=goods", "三层横穴",
         "动画官网确认名字与登场。横穴、食果和天敌的细节见二手资料，仍待核实。食材和烹调为游戏设计", primary=True)
evidence("neritantan_meat neritantan_roast baracocha_root baracocha_vine baracocha",
         fault_notes, "三层横穴", "横穴生活和食用果实见二手整理。藤蔓布局、采收和烹调是游戏规则")
evidence("fault_amakagame sweet_pitcher", fault_notes, "三层横穴",
         "幼体活动、长大后模仿果香诱捕猎物见二手资料。定植时间、判断范围和挣脱方式为改编")
evidence("dairakazura cup_pore cup_bulb cup_dew", "https://miabyss.com/story10.html", "四层巨杯",
         "官网确认巨杯和蒸汽。杯壁方块、采露与喷口周期由游戏设定", primary=True)
evidence("goblets_takeguma water_mushroom water_cap", fault_notes, "四层巨杯",
         "背部长菌见二手资料。喂食后取得、补给次数和恢复量由游戏设定")
evidence("goblets_onitsuchibashi black_egg_nest dark_egg", bestiary, "四层高枝",
         "黑蛋与鸟类关系见二手整理。四层巢址、补蛋时间与烹饪效果为改编，原作分布待核")
evidence("goblets_kuongatari false_bloom eternal_flower", "https://bookwalker.jp/de49b54759-ac42-4223-bdc4-fe48adc3c54a/", "四层花园、六层尽头大草原",
         "第六十一话明示永伪虫栖息在六层，四层另见剧场版花园。踩到拟态花、虫群数量和献花是游戏规则。", primary=True)
evidence("sea_kassyogashira scoured_sand", letter_notes, "五层砂岩滩",
         "气味和变色砂岩见书信整理，警示范围与螫刺惩罚是改编")
evidence("sea_hamashirama hamashirama salt_hamashirama hamashirama_soup", fishing, "五层水中",
         "作者答问的英文版提及盐揉鱼片。五层的出没水域仍待核。加海带做汤和水下呼吸效果是游戏设计。", primary=True)
evidence("sea_edusan", "https://tsubuchan.blog.jp/archives/29667211.html", "五层冰下（模组位置）",
         "2022 年 7 月 6 日的作者解说转载提到俗称「イードゥーサン」，当时尚未正式定名和分类。冰下宽鳍是模组演绎。")
evidence("hanging_ice", guide, "五层骸海", "出版方确认悬空的地下湖。冰带支撑、水深和边界密封为游戏实现", primary=True)
evidence("last_dive", vol[6], "五层前线基地", "白笛与绝界行有依据。对准祭坛启动与返回办法为游戏规则", primary=True)
evidence("city_mizoujack mizoujack_egg spring_egg baked_spring_egg hot_egg_nest hot_sinter", village_notes, "六层温泉",
         "地热和先煮再烤的蛋见读者笔记，具体做法仍待核。蛋巢、泉眼与补充时间为改编。")
evidence("city_yadone", letter_notes, "六层营地", "寄宿习性、渡界鸟捕食它有二手依据。送碗换窝、庇护规则与营地坐标为改编")
evidence("city_daiokaburi iron_slag", letter_notes, "六层温泉等",
         "卵壳中继续长大、有攻击性与耐铁雨见书信整理。大王卵蜥为暂译，生长上限、避雨、喂食及铁渣为改编")
evidence("city_local", vol[7], "六层生骸村，二、五层驻站", "同一注册名复用于多种角色。六位摊主、下街四人、教官和观测主任是模组原创人物。前代探窟者由此实体承载。", primary=True)
evidence("village_oath", episode(6, 2), "六层生骸村", "身体作为代价有情节依据。六副身体、住民手艺和永久交接均属游戏改编。", primary=True)
evidence("honey_cot", village_notes, "六层旅舍", "村内旅舍见二手资料。卧茧造型、休息、开工、委托及交接为游戏规则")
evidence("village_lap", village_notes, "六层工房", "将生命回响石加工成乐器见二手资料。磨轮、支付价值珠和刻名是改编")
evidence("balancing_eye", "https://bookwalker.jp/de6c543330-4953-4cab-81ae-3b02efcdf58f/", "六层生骸村", "原作的眼底是关押人的地方。把清算、身体交易和主动留村放在这里是模组设计。", primary=True)
evidence("village_lure", episode(6, 2), "六层村口", "狩猎与大霞入村有依据。吹号、等待范围和冷却为游戏规则", primary=True)
evidence("vortex_abductor", "https://miabyss.com/comics.html", "七层涡道",
         "官网第十四卷介绍提到超巨大生物袭击。种名、外形及与感觉反相的关系待核，抓取、遮蔽和脱身方式为改编", primary=True)
evidence("whorl_rib whorl_tissue spiracle", guide, "七层涡道",
         "指南只确认景观具有生物结构。骨脊、组织和气孔为视觉转译，深渊是否有生命待核", primary=True)
require(current <= origin.keys(), "missing active species references " + str(sorted(current-origin.keys())))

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
    "binding": "制作本层装备，查看对应配方",
    "skewer": "营火、烟熏炉或熔炉烹调", "sapling": "种植本层树木",
    "log": "伐木、去皮或加工", "leaves": "采集、取得树苗", "nest": "投放诱饵，靠近的野生动物可能被吸引。不凭空生成生物",
}
forms = {
    "fruit": "采收果实，可食用或引来动物", "mushroom":"可食用的本地菌类",
    "crop":"成熟后右键采收，可继续生长", "ore":"开采本层矿石", "metal":"金属储存与装饰",
    "armor":"分层防具。四至七层整套可减轻各层的特定环境负担", "tool":"采集或战斗，使用同层金属修理",
    "meal":"烹饪后食用", "tea":"饮用获得短暂效果", "ration":"旅途补给",
    "base":"本层材料，用于合成、喂食或交换", "stairs":"楼梯", "wall":"墙体",
    "slab":"台阶", "ladder":"攀爬", "button":"短暂输出红石", "pressure_plate":"踩踏输出红石",
    "lamp":"建筑照明", "door":"门", "trapdoor":"活板门", "fence":"围栏", "fence_gate":"栅栏门",
}
tips.update({"rim_trap":"一次性警报，潜行绕开，不生成猎手",
             "forest_trap":"只惊动十格内可见的一只现有泣尸鸟，不额外召怪",
             "rim_jet":"轻微垂直弹跳，不主动横推", "rim_thorn":"短暂缓慢，不重复扣血"})
limited_material = {layer+"_"+a["reward"] for k,(layer,a) in animals.items() if k in restricted}
material_source = {layer+"_"+a["reward"]: k for k,(layer,a) in animals.items() if a["slot"] < 8}
rows = []
columns = ["分类","ID","中文名","英文名","适用层或来源层","是否停用","机制与取得条件","来源类别",
           "原作对应置信度","原作依据或核对范围","原作差距与后续建议","项目证据","版本范围"]


# Additional URLs only cover the corresponding word or translation. Keep
# a species name separate from the evidence for its behaviour and loot.
regional = "https://hamivideo.hinet.net/product/194403.do"
name_sources = {
    "city_turbinid": regional, "city_mist": regional,
    "forest_inbyo": "https://www.famitsu.com/news/202210/21279986.html",
    "city_mizoujack": "https://event.amnibus.com/miabyss-0101/",
    "fault_neritantan": fault_notes, "forest_carrion": bestiary,
    "goblets_orbpiercer": "https://www.myvideo.net.tw/details/0/313265",
    "rim_sakawatari": bestiary, "rim_gankimasu": bestiary, "sea_hamashirama": bestiary,
    **{key:list_2017 for key in secondhand},
}
require(TERMS.keys() <= current | set(journal) | ({"recollection"} & item_ids & origin.keys()), "unrecognized guide search term")
require(not (PUBLISHED.keys() & SURVEYS.keys()), "duplicate name sources")
require(all(url in docs for url in name_sources.values()), "missing name source")


def add(group, key, labels, area, status, action, file, ref=None, diff=None, version="基础数据"):
    url, gap = origin.get(ref, ("", custom.get(ref, "")))
    if ref == "sea_edusan":
        source, confidence = "作者解说转载，俗称有据", "日文俗称见作者解说转载。中文名、外形和分布待核。"
    elif ref in ("rim_gankimasu","gankimasu","roast_gankimasu","sea_hamashirama","hamashirama","salt_hamashirama","hamashirama_soup"):
        source, confidence = "名称和吃法有据，分布待核", "作者谈过名字和吃法。出没水域参考读者整理，仍待核实。"
    elif ref == "fault_neritantan":
        source, confidence = "名字有据，习性待核", "动画官网能确认名字和登场，栖息地和行为另列"
    elif ref == "vortex_tidebird":
        source, confidence = "习性有线索，种名待核", "试阅未给出确切种名。仅能确认血味招来鸟兽。"
    elif ref == "vortex_abductor":
        source, confidence = "情节有出处，物种待核", "仅确认袭击情节，名称与形态待核"
    elif url and ref in secondary_keys:
        source, confidence = "二手资料，机制改编", "待核，不作为官方定论"
    elif url:
        source, confidence = "题材对应，机制改编", "题材高，数值不适用"
    elif status == "是":
        source, confidence = "旧版兼容", "不作原作认定"
    else:
        source, confidence = "模组设计", "无直接依据"
    reference = url or "docs/canon-review.md（范围说明）"
    gap = diff or gap or "未核实同名同规则的原作依据，保留沙盒用途"
    if (group,key) in {("物品","star_compass"),("物品","mail_balloon"),("其他实体","balloon"),
                       ("维度","abyss"),("维度类型","abyss"),("生物","rim_hammerbeak"),
                       ("生物","rim_sakawatari"),("方块","skyfall"),("物品","red_whistle"),
                       ("生物","goblets_orbpiercer"),("生物","rim_crimsonjaw"),
                       ("物品","star_thread"),("物品","unheard_bell"),("物品","scale_umbrella"),("物品","sun_sphere"),
                       ("方块","vibration_stone"),("物品","vibration_stone"),
                       ("方块","fossil_wood"),("物品","fossil_wood"),
                       ("方块","praying_skeleton"),("物品","praying_skeleton")}:
        preview = "https://www.ching-win.com.tw/reader/main.html?cid=P10245901"
        require(preview in docs, "missing volume-one preview")
        if preview not in reference.split():reference += " " + preview
        if key=="star_compass":
            reference += " " + second + " " + thirteenth
            gap = "指向最深处是人物的解释。第九话有人质疑角度未变，十三卷有水中观察。转动和浸水界面为改编。" + gap
        elif key=="vibration_stone":
            source,confidence="题材对应，机制改编","首卷石灯图解可核实振动发光和受压危险。装配与用途另列。"
            reference=preview
            gap=("章间图解把机械灯装在探窟帽上。这里是可放置的灯，用手敲、笛声点亮或让铁砧压上去。"
                 "照出拟水属于游戏规则。繁体检索名「石燈」。")
        elif key in ("sun_sphere","scale_umbrella"):
            label="太陽玉" if key=="sun_sphere" else "鱗片傘"
            source,confidence="名字有据，等级待核","见青文首卷第一话。发掘地点、品级与使用条件另列。"
            gap=f"第一话中与星之罗盘一同被提到的「{label}」。"+gap
        elif key in ("star_thread","unheard_bell"):
            label="無斷之線（Star Thread）" if key=="star_thread" else "時間靜止之鐘（Unheard Bell）"
            source,confidence="名字有据，等级待核","首卷第一话有图注。游戏效果不能据此反推原作。"
            gap=f"青文首卷图注「{label}」。"+gap
        elif key in ("rim_crimsonjaw","goblets_orbpiercer"):
            label="紅蛇" if key=="rim_crimsonjaw" else "穿珠"
            gap=f"青文首卷第一话图注「{label}」。"+gap
        elif key=="red_whistle":
            gap="第一话领队说的 450 米是当次作业深度。游戏不按笛阶封锁去路，48 格是找土距离。" + gap
        elif key=="rim_hammerbeak":
            source,confidence="题材对应，机制改编","第二话和章后图鉴确认名称、分布、争斗和头骨的用途。第一话围攻大鸟的小鸟没有同时标名。"
            gap=("第二话提到它把亮物带回巢，清晨没听见鸟声令人起疑。章后图鉴记载活动范围从地表到四层，雄鸟争斗能撞出火花。"
                 "游戏里的一至四层都能见到。雄鸟碰喙偶尔迸出火花，喂麦种可取绒羽，玩家也能递金粒跟它回巢。")
        elif key=="fossil_wood":
            source,confidence="题材对应，机制改编","第二话标注树木化石群在深约 100 至 220 米处"
            gap="原作里还能在此找到祈祷姿态的遗骸。游戏里遗骸集中在墓坡和埋葬塔，树洞有矿和遗物土。"
        elif key=="praying_skeleton":
            source,confidence="姿态有依据，年代待核","第二话中莉可认出约两千年前的祈祷遗骸。更早分期仍待核。"
            gap="游戏里在墓坡和埋葬塔揭开浮土。三段平台、朝向和刷子交互都是改编。"
        elif key=="rim_sakawatari":
            gap="第一话能见到大鸟捕食，但这几页没有确认它的身份。" + gap
        elif key=="skyfall":
            gap="青文第一话另有水雾上飘的描述。" + gap
        elif key=="abyss":
            gap = "第一话写到井口直径约一千米，深度未知。" + gap
        else:
            gap = "青文第一话画出从深处送出消息的报船。" + gap
    if group=="物品" and key in ("life_stone","white_whistle"):
        interview = "https://newsdig.tbs.co.jp/articles/-/456599?page=6"
        require(interview in docs, "missing author interview")
        reference += " " + interview
    if group=="物品" and key in ("red_whistle","white_whistle"):
        reference += " https://www.ching-win.com.tw/baike-aohuminews-detail/2/35/100"
        gap = "青文导读标明赤笛为见习，白笛为最高等级。" + gap
    if ref in TERMS and group in ("物品","生物") and ref == key:
        extra = name_sources.get(ref)
        if extra and extra not in reference.split():
            reference += " " + extra
        if ref == "city_mizoujack":
            gap = "联名菜单也用这个日文名。" + gap
        where = "日文名" if ref in PUBLISHED else "日文检索词来自二手资料"
        gap = f"{where}「{TERMS[ref][0]}」。" + gap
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
    if key in retired or key in bosses or key=="blessing":
        return "是"
    if key == "bedrock_drill":
        return "旧用途停用"
    if key in restricted | limited_material | {"spineback","lantern_claw"}:
        return "限制取得"
    return "否"


def item_info(key):
    if key in retired:
        return "保留旧 ID 和存档读取，已退出正常采集与制作路线", "旧档中可能仍有实物。查看旧图鉴时请留意标识"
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
    if suffix == "binding":
        return "查看绑件配方，用本层资源制作", "不再依赖旧档生物掉落"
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
                route = "旧世界、指令或历史刷怪蛋" if key in restricted else (
                    "住民与驻站人物共用一个登记项" if key=="city_local" else
                    "市集摊主" if key in ("city_weaver","city_cook") else "按栖息地出现")
            else:
                route="旧存档生物，已退出自然刷新"
            if key in restricted:
                note="在图鉴的旧档页查看。游戏中不再按旧版规则自然出现。"
                gap="该条仅供旧存档查询，不能计入当前生态"
            if key=="city_local":
                note="上街拿纸问路，空手看委托和村民名册。下街有共锅和藏品。二层教官可切磋，五层主任可检查样品。"
            method = route + " · " + note
        add("生物" if key in living else "其他实体",key,label(key,"entity"),area(key),state(key),method,src,key,gap)


tips.update({
    "eternal_flower":"成熟后采花也可收果。花能煮汤或在墓坡献花，果用来煮莉可汤",
    "cup_bulb":"成熟后采巨杯露", "lantern_bush":"成熟后采果，用于进食或煮汤",
    "lantern_berry":"可食用，也可与灯冠甲壳煮汤", "venom_spine":"猎手掉落，可加工光灵箭",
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
        add("群系",key,label(key,"biome"),area(key),"否",("群系表中的模组生物 · "+pool if pool else "群系表不直接刷怪。动物按地形与玩家距离出现"),file,key)
    for k in sorted(effects):
        add("药效",k,label(k,"effect"),area(k),"否",tips[k],JAVA/"explore/Catalog.java",k)
    for category,folder,note in [("维度","dimension","七层使用同一坐标系，按高度连续生成"),
                                  ("维度类型","dimension_type","深渊高度、光照及重生规则")]:
        f = DATA / folder / "abyss.json"
        load(f)
        origin["abyss"] = (vol[1],"一口大穴有依据，独立维度与工程高度为改编")
        add(category,"abyss",("深渊","Abyss"),"深渊七层","否",note,f,"abyss")
    for key in ("gate","relay","relic_stand","mill_axle"):
        add("方块实体",key,label(key),area(key),state(key),
            "读取转轴的刹车和朝向，交由客户端绘制叶片" if key=="mill_axle" else
            "读取并保存对应方块状态，旧版导流数据仅兼容读取" if key=="relay" else "保存对应方块的交互数据",
            JAVA/("explore/Catalog.java" if key in ("relic_stand","mill_axle") else "Content.java"),key if key=="mill_axle" else None)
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
    for k,n in {"方块":539,"物品":944,"生物":98,"其他实体":5,"配方":845,"配方解锁":845,
                "方块实体":4,"战利品":635,"群系":7,"药效":7,"标签扩展":48}.items():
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

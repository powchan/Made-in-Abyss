"""Article links for the item/block lists. Derive IDs, names and drops from game data."""

import json
from collections import defaultdict
from pathlib import Path

from .routes import LAYERS
from .reference import LANDMARKS, WHISTLES
from .names import RELICS
from .sightings import LOOKOUTS

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources"
DETAILS = {
    "gate": "奥斯地面带青色星纹的返程门。空手右键自己来时的门，可返回主世界。",
    "seeker_winch": "站在铜环中央，松开潜行键，空手右键脚下的踏板。上行会积累上升负荷。",
    "vibration_stone": "空手右键可以切换亮灭。在附近吹响探窟笛也能点亮石灯。",
    "skyfall": "水流会把玩家卷向上方。潜行可以下降，被水流抬升仍会积累上升负荷。",
    "ritual_crystal": "祭祀场残片上的结晶成熟后可空手采下。可用于合成调节镜片。",
    "rim_workshop": "空手敲击后，火花指向10格内最近的第一层矿石。",
    "forest_workshop": "空手开启可使附近正在追击玩家的部分生物转向声源。",
    "fault_workshop": "主手持本层木板，副手持探窟绳。每根绳最多铺8格桥，遇到障碍物停止。",
    "goblets_workshop": "每3片净棘兰叶可榨取1份巨杯露。",
    "sea_workshop": "主手持水桶，副手持骸海盐，可制成2块浮冰并收回空桶。",
    "city_workshop": "用货物向生骸村的织匠和汤贩询价。",
    "vortex_workshop": "空手使用可比较四个方向各6格处的力场，显示最弱位置的坐标。",
    "sea_landmark": "伊多前线的主地标。在原址使用纸可取得吊舱拓片。同名的下潜舱祭坛用于启动下潜舱。",
    "last_dive": "在下潜舱使用本人的白笛启动。拓印吊舱拓片要找伊多前线的主地标。",
    "brush": "仅供Minecraft 1.19系列使用。其他版本使用原版刷子。",
    "vortex_atlas": "放在深渊中，空手右键可查看七处地标。副手持拓片时只显示对应层。",
    "sealed_relic": "用刷子连续刷同一块遗物土3次后获得。出土层、地点和纹样共同决定结果。用水、火和回声试出两种可能。",
    "ruin_chart": "副手留空时，站立使用定位本层主地标，潜行使用定位另一处地点。",
    "field_meter": "在深渊中可测定力场强度，置于副手时显示返程门的方向。",
    "stone_lamp_hat": "佩戴在头部的照明工具。第一层即可取得制作材料。",
    "appraisal_bench": "主手持未鉴定的遗物，副手留空或放置鸣纹碎片，右键进行鉴定。",
    "echo_flake": "在鉴定时放置于副手可将日纹与月纹互换。也可用于制作探窟测线盘和苍笛。",
    "white_whistle": "由命响之石刻制，绑定鉴定者。可用于启动下潜舱和整备传报船。",
    "value_pearl": "生骸村通用的货币。在第六层刷完一块遗物土可得到2颗。",
    "village_map": "向村里的生骸交付1张纸取得。可以用于村内导航，不能替代价值拓片。",
    "recollection": "在第六层探窟队营地取得。潜行使用可记录一幅附近地形和坐标，站立使用可回看。",
    "mail_balloon": "从深渊向上寄送一组物品。层数越深，单次能寄出的数量越少。",
    "field_journal": "在游戏内观察并记录生物。网页上的勾选记录与存档互相独立。",
    "cave_rope": "用于沿岩壁攀爬。可以从上端接长，碰到下方的实心方块时停止。",
    "prism": "开采日轮晶矿取得。用于从月笛升级到黑笛。",
    "geburo_tuft": "可用4份断崖丝向织匠换取。主手持毛束，副手持剪刀使用，效果持续3分钟。",
    "rim_ward": "取得途径受限。右键检测16格内的敌对生物，有威胁时暂时点亮并输出红石信号。",
}

# These are contextual links, separate from the crafting and loot relationships.
GROUPS = {
    "kit/enter": "star_compass gate survey_seal",
    "climb/meter": "gate field_meter ghost_seek",
    "climb/rope": "cave_rope fault_workshop cliff_silk",
    "climb/offerings": "ghost_seek iron_shears water_cup thousand_wedge blaze_reap star_thread unheard_bell",
    "excavation/bench": "appraisal_bench sealed_relic echo_flake",
    "excavation/brush": "brush sealed_relic",
    "excavation/table": "pottery_shard soft_fluff cliff_silk cup_dew sea_salt value_pearl wellstar",
    "whistles/grade": "soft_fluff cliff_silk echo_flake prism sea_salt",
    "atlas/survey": "ruin_chart",
    "atlas/map": "vortex_atlas",
    "finds/display": "relic_stand sun_sphere",
    "life/journal": "field_journal adjustment_lens camp_telescope",
    "rim/dig": "echo_ore echo_flake rim_ore",
    "rim/grove": "fossil_wood",
    "rim/grave": "praying_skeleton prayer_stone",
    "rim/wind": "seeker_winch mill_axle",
    "rim/water": "gankimasu kelp_bait star_compass",
    "rim/lamp": "stone_lamp_hat vibration_stone rim_ingot rim_raw",
    "rim/nest": "hammerbeak_quill hammerbeak_nest",
    "rim/kitchen": "riko_soup gankimasu gankimasu_liver miso_gankimasu_liver smoked_gankimasu_liver eternal_fruit miso_stick sainona expedition_pot",
    "food/pot": "expedition_pot hearth_plate salt_stew shell_chowder herb_soup lantern_berry lantern_shell eternal_flower riko_soup",
    "food/skull": "hammerbeak_skull fried_gankimasu roast_hammerbeak hammerbeak_meat hamashirama_sashimi",
    "food/craft": "abyss_stew hamashirama_soup ottobasu_pot dark_egg water_mushroom ottobasu_meat",
    "forest/lens": "camp_telescope adjustment_lens field_journal",
    "forest/base": "curse_vessel seeker_winch",
    "forest/skyfall": "inverted_log inverted_planks skyfall amagiri_bud",
    "fault/wreck": "cliff_silk cave_rope",
    "fault/roots": "baracocha_root baracocha_vine baracocha",
    "fault/trail": "sweet_pitcher",
    "goblets/hut": "goblets_herb goblets_leaf",
    "goblets/garden": "dairakazura cup_bulb cup_pore false_bloom black_egg_nest water_cap dark_egg water_mushroom",
    "goblets/return": "prism prism_ore ghost_seek iron_shears",
    "sea/fish": "hanging_ice hamashirama hamashirama_soup kelp_bait salt_hamashirama",
    "sea/whistle": "black_whistle white_whistle life_stone appraisal_bench",
    "sea/dive": "last_dive bell_hatch white_whistle",
    "sea/crystal": "old_paving ritual_crystal adjustment_lens",
    "city/spring": "weather_vane scale_umbrella iron_slag hot_sinter hot_egg_nest",
    "city/water": "water_imitation still_sample water_cyst mizoujack_egg spring_egg baked_spring_egg water_cup vibration_stone",
    "city/dragon": "scale_umbrella water_mushroom",
    "city/village": "honey_cot village_lure",
    "city/workshop": "village_lap white_whistle life_stone",
    "city/market": "geburo_tuft",
    "city/map": "village_map",
    "city/recorder": "recollection expedition_cache",
    "trade/buy": "city_workshop geburo_tuft value_pearl soft_fluff rohana_tail venom_spine cliff_silk sea_salt baracocha baked_spring_egg dark_egg salt_hamashirama herb_soup",
    "trade/debt": "balancing_eye value_pearl",
    "trade/scale": "value_scale value_pearl",
    "vortex/current": "light_filament tide_rock",
    "vortex/spiral": "whorl_rib whorl_tissue spiracle",
    "vortex/care": "field_dressing",
    "post/send": "mail_balloon mail_box",
    "post/limits": "white_whistle mail_balloon",
}


def loot_items(tree):
    if isinstance(tree, list):
        for value in tree:
            yield from loot_items(value)
    elif isinstance(tree, dict):
        if tree.get("type") == "minecraft:item":
            yield tree["name"].removeprefix("deepwell:")
        for key in ("pools", "entries", "children"):
            yield from loot_items(tree.get(key, []))


def sources(known, blocks):
    by_item = defaultdict(set)
    for folder, page, allowed in (("blocks","blocks",blocks), ("entities","life",LOOKOUTS)):
        for file in (ROOT / "data/deepwell/loot_tables" / folder).glob("*.json"):
            if file.stem not in allowed:
                continue
            for drop in loot_items(json.loads(file.read_bytes())):
                if drop != file.stem and drop in known:
                    by_item[drop].add(page + "/" + file.stem)
    return {key:sorted(value) for key, value in by_item.items()}


def catalogue(rows, asset):
    """List a placed block and its item only once. Keep legacy rows in the concordance."""
    blocks = {r[1][9:] for r in rows if r[0] == "方块" and r[5] in ("否", "限制取得")}
    links = defaultdict(list)
    for path, keys in GROUPS.items():
        for key in keys.split():
            links[key].append(path)
    for k in RELICS:
        links[k].insert(0, "finds/" + k)
    for k in WHISTLES:
        links[k].append("whistles/grade")
    for i, layer in enumerate(LAYERS):
        links[layer + "_landmark"].extend((LANDMARKS[i], "atlas/rubbing"))
        links[layer + "_imprint"].extend(("atlas/rubbing", LANDMARKS[i], "atlas/map"))
        links["relic_bed_" + layer].extend(("excavation/brush", "excavation/table", layer))
    for key in LOOKOUTS:
        links[key + "_spawn_egg"].append("life/" + key)

    records = {}
    for kind, full, name, english, area, state, *rest in rows:
        if state not in ("否", "限制取得") or kind not in ("物品", "方块", "旧版附加物品"):
            continue
        key = full.removeprefix("deepwell:")
        if kind == "物品" and key in blocks:
            continue
        assert key not in records and full.startswith("deepwell:"), full
        page = "blocks" if kind == "方块" else "items"
        special = "仅1.19系列" if kind == "旧版附加物品" else "" if state == "否" else state
        png = ROOT / "assets/deepwell/textures" / ("block" if key in blocks else "item") / (key + ".png")
        texture = ""
        if png.exists():
            data = png.read_bytes()
            if data[16:20] == data[20:24]:
                texture = asset(png)
        note = DETAILS.get(key, "")
        if key.endswith("_imprint"):
            note = "在主地标原址用纸拓印。放在副手时可让测线盘指向该地标。"
        if key.startswith("relic_bed_"):
            note = "用刷子发掘3次后变成砂砾。直接开采无法获得未鉴定的遗物。"
        if key.endswith("_cache") and key != "expedition_cache":
            note = "空手开启取得当地补给。每个箱子只能开启一次。"
        records[key] = [page, name, english, area, rest[-2], special, links[key], note, texture]
    missing = (set(links) | set(DETAILS)) - records.keys()
    if missing:
        raise ValueError(f"Unknown guide references: {sorted(missing)}")
    return records, sources(records, blocks)

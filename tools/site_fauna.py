"""Regenerate expedition species and their original UV panels.

Existing journal indices stay in deepwell-depths.json. The order of SPECIES is
the saved journal order for entries 67..74. By default, generate translations
as patches under .cache; pass --merge-lang to install the patches as well.
"""
import argparse
import json
from pathlib import Path
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/deepwell"

# The eight panels are coat, belly, shadow, ornament, bone, iris rim, highlight
# and mantle. Each model uses local material coordinates, never imported art.
SPECIES = [
    ("forest_carrion", "泣尸鸟", "Corpse-Weeper", "flier", 36, 3, 6, 1.47, 1.45, 1.23,
     "feather", "a64938 c68962 472c39 d76142 fce6ad 21172b ffc756 88394c",
     "二层。树上有人喊救命？先抬头看。叫声会引来同类，脚边冒羽灰就往旁边躲。",
     "II. A cry for help can draw other birds. Check the canopy and sidestep the cloud of down."),
    ("goblets_orbpiercer", "穿弹兽", "Orb Piercer", "ground", 58, 6, 9, 1.72, 1.78, 1.27,
     "venom_spine", "b89d8c ffe0bc 573742 f1997e fff1cf 492543 77dfcf 865373",
     "四层。它会预判你往哪儿跑。等地上的毒刺圈定住，马上变向，或者躲到岩壁后面。",
     "IV. It anticipates your path. Once the ring settles, change direction or hide behind rock."),
    ("sea_lurefin", "诱灯鳍", "Lurefin", "swimmer", 26, 2, 5, 1.13, .86, .96,
     "sea_salt", "30526c a5dcd4 1b2845 697bbe d4fee3 161f3a 59ffdc 246a83",
     "五层。冰下游动的冷光是它的诱饵。白线亮起就侧游，挨咬后视野会短暂变暗。",
     "V. A moving light under the ice is bait. Swim across the white line to avoid its darkening snap."),
    ("city_weaver", "生骸织匠", "Hollow Weaver", "ground", 36, 2, 0, .88, 1.62, 1.0,
     "cliff_silk", "905b64 ebc197 55354d 487e8d fbeac9 221b30 83eedc c98058",
     "六层生骸村。递四份叶耳绒来，换你一颗价值珠。拿一颗珠，也能挑走两份断崖丝。",
     "VI. I buy four tufts of soft fluff for one value pearl. A pearl buys two bundles of cliff silk."),
    ("city_cook", "生骸汤贩", "Hollow Cook", "ground", 42, 3, 0, .96, 1.49, 1.0,
     "herb_soup", "377c75 f5d39a 294556 d37848 fff5cd 2d1f29 ffdb67 704958",
     "六层生骸村。两份骸海盐换一颗价值珠。一颗珠换碗永恒香露汤。空手点我就能问价。",
     "VI. Two portions of sea salt earn a pearl. One pearl buys a bowl of soup. Ask with an empty hand."),
    ("city_turbinid", "龙鬃螺鸩", "Turbinid-Dragon", "flier", 132, 12, 13, 2.5, 2.75, 1.68,
     "venom_spine", "77b9b0 c3decb 25454d 86d4bc ffe9bd 332035 ffd661 4c8278",
     "六层。看见焰线就侧闪，别让口钳夹住。猛击或同类碰撞会震碎毒鳞，快退到岩石后面。",
     "VI. Sidestep the flame line and keep clear of the jaws. A heavy blow or clash can burst venom scales. Take cover!"),
    ("rim_crimsonjaw", "赤红裂口蛇", "Crimson Splitjaw", "flier", 46, 4, 7, 1.45, 1.5, 1.42,
     "rabbit", "c93235 eb7955 511f30 f64b37 f7d998 290f25 ffc667 992637",
     "三层井壁为主，偶尔游到一层。红线定住后，侧闪或换个高度躲开裂口。",
     "Usually on the walls of III, rarely in I. When the red line stops moving, sidestep or change height."),
    ("city_mist", "大霞", "Oogasumi", "flier", 68, 2, 8, 2.65, 2.4, 1.5,
     "cliff_silk", "8ba7cf b7d5e1 425080 e3a1bd fae3c7 4a305f fff7ac 8093cc",
     "六层。薄膜下藏着一群小生物。火焰能暂时破膜。淡色的圈一出现，赶紧跑到圈外，别让它缠住。",
     "VI. A floating colony. Fire briefly breaks its membrane. Get outside the pale ring before it closes."),
]


def put(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf8", newline="\n")


def material(id_, colors):
    rng = random.Random(id_)
    data = bytearray()
    for y in range(128):
        data.append(0)
        for x in range(128):
            u, v = x % 64, y % 32
            panel = 2 * (y // 32) + x // 64
            base = bytes.fromhex(colors[panel])
            light = rng.choice([-5, -3, -1, 0, 1, 4, 6])
            alpha = 255
            if id_ == "city_turbinid":
                # Curved nacre growth ridges and thin, dark overlap lines.
                if panel in (0, 1, 7):
                    ridge = (v + abs((u + 3 * (v // 7)) % 8 - 4) // 2) % 7
                    light += (-23, 18, 10, 4, 0, -5, -12)[ridge]
                    if (u * 19 + v * 5) % 47 == 0:
                        base = bytes.fromhex("d8ebbb")
                elif panel in (3, 4):
                    light += 12 if (u + v // 5) % 4 < 2 else -16
                elif panel == 6:
                    light -= 38 if (u + v) % 4 == 0 else 0
            elif id_ == "rim_crimsonjaw":
                if panel in (0, 7):
                    # Slanted, offset rows of scarlet scales.
                    edge = (u + 2 * (v // 3)) % 5
                    light += -25 if (v + abs(edge - 2) // 2) % 3 == 0 else 12
                elif panel == 1:
                    light += 12 if v % 3 else -20
                elif panel == 3:
                    light -= 32 if (u + v) % 5 == 0 else 0
            elif id_ == "city_mist":
                # Keep the colony, feeding beads and eyes solid. The outer bell
                # and floating ribbons are painted in full alpha, not cutouts.
                if panel in (0, 1, 3, 7):
                    vein = (v * 2 + abs(u % 9 - 4)) % 13
                    alpha = (87, 68, 0, 139, 0, 0, 0, 113)[panel]
                    alpha += 66 if vein == 0 else 15 if vein == 1 else 0
                    light += 43 if vein < 2 else (v % 10) - 5
                    if (v * 5 + u * 7) % 53 == 0:
                        base = bytes.fromhex("fff9d9")
                        alpha = 218
            elif panel in (0, 1, 7):
                if id_ == "forest_carrion":  # Scalloped pinions
                    yoke = (v + abs(u % 6 - 3)) % 7
                    light += -24 if yoke == 0 else 17 if yoke == 1 else 0
                elif id_ == "goblets_orbpiercer":  # Brindled fur beneath a fan of spines
                    light += 13 if (u + v // 4) % 4 == 0 else -7
                elif id_ == "sea_lurefin":  # Lateral lines under the eyes
                    if (u + 2 * v) % 7 <= 1:
                        light += 19
                    if (v % 7, u % 4) == (3, 1):
                        base = bytes.fromhex(colors[6])
                elif id_ == "city_weaver":
                    light += 12 if (u + v) % 4 < 2 else -9
                else:
                    light += 16 if ((u - 1) ** 2 + (v - 1) ** 2) % 7 < 2 else -6
            if panel == 3 and id_ not in ("city_turbinid", "rim_crimsonjaw", "city_mist"):  # Woven trim
                light += 19 if (u + v) % 6 == 0 or (u - v) % 6 == 0 else -6
            if panel == 4 and id_ == "goblets_orbpiercer":
                light -= (v // 2) * 4
            data.extend(max(0, min(255, c + light)) for c in base)
            data.append(alpha)

    def chunk(kind, payload):
        return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload))

    header = struct.pack(">2I5B", 128, 128, 8, 6, 0, 0, 0)
    image = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(data, 9)) + chunk(b"IEND", b"")
    path = ASSETS / f"textures/entity/{id_}.png"
    path.parent.mkdir(exist_ok=True, parents=True)
    path.write_bytes(image)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--merge-lang", action="store_true")
    options = parser.parse_args()
    patches = {"zh_cn": {}, "en_us": {}}
    table = []

    def lang(key, cn, en):
        patches["zh_cn"][key] = cn
        patches["en_us"][key] = en

    for slot, fields in enumerate(SPECIES, 9):
        id_, cn, en, motion, hp, armor, damage, width, height, scale, reward, palette, note, tip = fields
        layer, skill = id_.split("_", 1)
        colors = palette.split()
        assert len(colors) == 8
        friendly = damage == 0
        product = ("minecraft:" if reward in ("feather", "rabbit") else "deepwell:") + reward
        table.append(dict(id=id_, slot=slot, rig=skill, skill=skill, motion=motion, layer=layer,
                          health=hp, armor=armor, damage=damage, width=width, height=height,
                          scale=scale, tint=colors[0], reward=product,
                          food="deepwell:value_pearl" if friendly else "", detail=note))
        material(id_, colors)
        put(ASSETS / f"models/item/{id_}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        pools = [] if friendly else [dict(rolls=1, entries=[dict(type="minecraft:item", name=product)])]
        put(RES / f"data/deepwell/loot_tables/entities/{id_}.json", dict(type="minecraft:entity", pools=pools))
        lang(f"entity.deepwell.{id_}", cn, en)
        lang(f"item.deepwell.{id_}_spawn_egg", cn + "刷怪蛋", en + " Spawn Egg")
        lang(f"deepwell.journal.note.{id_}", note, tip)
    put(RES / "deepwell-site-fauna.json", table)
    tag = RES / "data/minecraft/tags/entity_types/can_breathe_under_water.json"
    data = json.loads(tag.read_text("utf8"))
    if "deepwell:sea_lurefin" not in data["values"]:
        data["values"].append("deepwell:sea_lurefin")
        put(tag, data)

    count = 67 + len(SPECIES)
    lang("deepwell.journal.progress", f"观察 %s / {count}   互动 %s / {count}", f"Seen %s / {count}   Studied %s / {count}")
    lang("deepwell.journal.old", "异兽与村民", "Beasts & Villagers")
    lang("deepwell.journal.legacy", "旧版存档记录", "Legacy record")
    lang("deepwell.journal.legacy_note", "这页保留了旧存档中的外观与记录。当前版本已停用该生物，无需寻找或召唤。",
         "This page preserves older saves. This creature is retired. No encounter is required.")
    lang("deepwell.journal.sky", "空中猎手", "Sky Hunters")
    lang("deepwell.journal.trader", "生骸商贩", "Hollow Trader")
    lang("deepwell.journal.traded", "已交易", "Traded")
    lang("deepwell.journal.price", "付", "Pay")
    lang("deepwell.journal.goods", "得", "Get")
    lang("deepwell.wild.carrion", "林冠里有人在喊救命……", "A cry for help from the canopy…")
    lang("deepwell.wild.weaver", "四份叶耳绒换一颗价值珠。一颗珠换两份断崖丝。", "Four soft fluff for a pearl. A pearl buys two cliff silk.")
    lang("deepwell.wild.cook", "两份骸海盐换一颗价值珠。一颗珠换一碗永恒香露汤。", "Two sea salt for a pearl. A pearl buys a bowl of soup.")
    lang("deepwell.wild.deal", "交出 %s × %s，拿到 %s × %s。", "Paid %s × %s. Received %s × %s.")
    lang("deepwell.wild.restock", "我得再理理货，等 %s 秒就好。", "Give me %s s to sort my stock.")
    for locale, patch in patches.items():
        put(ROOT / ".cache/site_fauna" / (locale + ".json"), patch)
        if options.merge_lang:
            file = ASSETS / f"lang/{locale}.json"
            put(file, {**json.loads(file.read_text("utf8")), **patch})
    print(f"{len(table)} species, egg models, loot tables, atlases and language patches generated.")


if __name__ == "__main__":
    main()

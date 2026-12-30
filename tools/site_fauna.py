"""Regenerate expedition species and their original UV panels.

Existing journal indices stay in deepwell-depths.json. The order of SPECIES is
the saved journal order for entries 67..95. By default, generate translations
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

FOODS = {
    "city_weaver": "deepwell:value_pearl",
    "city_cook": "deepwell:value_pearl",
    "rim_hammerbeak": "minecraft:wheat_seeds",
    "rim_gankimasu": "minecraft:kelp",
    "forest_rohana": "minecraft:sugar",
    "forest_inbyo": "deepwell:baracocha",
    "fault_neritantan": "deepwell:baracocha",
    "goblets_takeguma": "minecraft:bamboo",
    "goblets_onitsuchibashi": "minecraft:wheat_seeds",
    "sea_hamashirama": "minecraft:kelp",
    "city_mizoujack": "deepwell:baracocha",
    "city_yadone": "minecraft:bowl",
    "city_daiokaburi": "deepwell:water_mushroom",
    "rim_sakawatari": "deepwell:gankimasu",
    "fault_amakagame": "deepwell:neritantan_meat",
    "sea_edusan": "minecraft:kelp",
    "vortex_tidebird": "deepwell:gankimasu",
    "goblets_springfish": "minecraft:kelp",
    "city_local": "deepwell:value_pearl",
}

# The eight panels are coat, belly, shadow, ornament, bone, iris rim, highlight
# and mantle. Each model uses local material coordinates, never imported art.
SPECIES = [
    ("forest_carrion", "泣尸鸟", "Corpse-Weeper", "flier", 18, 1, 3, 1.47, 1.45, 1.23,
     "feather", "a64938 c68962 472c39 d76142 fce6ad 21172b ffc756 88394c",
     "二层。树上有人喊救命？先抬头看。叫声会引来同类，脚边冒羽灰就往旁边躲。",
     "II. A cry for help can draw other birds. Check the canopy and sidestep the cloud of down."),
    ("goblets_orbpiercer", "穿弹兽", "Orb Piercer", "ground", 58, 6, 9, 1.72, 1.78, 1.27,
     "venom_spine", "b89d8c ffe0bc 573742 f1997e fff1cf 492543 77dfcf 865373",
     "四层。水盆边的白刺会动。它会预判你的去向，等毒刺圈定住再变向，退到杯群外。",
     "IV. White quills guard the water. It leads your steps. Turn when the ring settles and back away from the cup."),
    ("sea_lurefin", "诱灯鳍", "Lurefin", "swimmer", 26, 2, 5, 1.13, .86, .96,
     "sea_salt", "30526c a5dcd4 1b2845 697bbe d4fee3 161f3a 59ffdc 246a83",
     "五层。冰下游动的冷光是它的诱饵。白线亮起就侧游，挨咬后视野会短暂变暗。",
     "V. A moving light under the ice is bait. Swim across the white line to avoid its darkening snap."),
    ("city_weaver", "生骸织匠", "Hollow Weaver", "ground", 36, 2, 0, .88, 1.62, 1.0,
     "cliff_silk", "905b64 ebc197 55354d 487e8d fbeac9 221b30 83eedc c98058",
     "一珠换两份断崖丝。拿四份丝找织匠换盖布罗毛。副手带上剪刀。",
     "A pearl buys two silks. Bring four silks for a Geburo tuft. Use it with shears off hand."),
    ("city_cook", "生骸汤贩", "Hollow Cook", "ground", 42, 3, 0, .96, 1.49, 1.0,
     "herb_soup", "377c75 f5d39a 294556 d37848 fff5cd 2d1f29 ffdb67 704958",
     "六层生骸村。果子、盐、蛋和盐渍泥草鲳都收。一颗珠买热汤，副手带空玻璃瓶就换成两颗果子和一瓶水。",
     "VI. Buys fruit, salt, eggs and cured fish. Pay a pearl for soup. Hold a bottle off hand for two fruits and water instead."),
    ("city_turbinid", "龙鬃螺鸩", "Turbinid-Dragon", "flier", 132, 12, 13, 2.5, 2.75, 1.68,
     "venom_spine", "77b9b0 c3decb 25454d 86d4bc ffe9bd 332035 ffd661 4c8278",
     "六层。焰线亮起就往侧面闪。两只在半空对峙时，快躲到石檐下。猛击和撞击都会震落毒鳞。",
     "VI. Sidestep the flame line. If two face off, get under a ledge. Heavy blows and clashes burst their venom scales."),
    ("rim_crimsonjaw", "赤红裂口蛇", "Crimson Splitjaw", "flier", 46, 4, 7, 1.45, 1.5, 1.42,
     "rabbit", "c93235 eb7955 511f30 f64b37 f7d998 290f25 ffc667 992637",
     "三层井壁为主，偶尔游到一层。红线定住后，侧闪或换个高度躲开裂口。",
     "Usually on the walls of III, rarely in I. When the red line stops moving, sidestep or change height."),
    ("city_mist", "大霞", "Oogasumi", "flier", 68, 2, 8, 2.65, 2.4, 1.5,
     "cliff_silk", "8ba7cf b7d5e1 425080 e3a1bd fae3c7 4a305f fff7ac 8093cc",
     "六层。薄膜下藏着一群小生物。火焰能暂时破膜。淡色的圈一出现，赶紧跑到圈外，别让它缠住。",
     "VI. A floating colony. Fire briefly breaks its membrane. Get outside the pale ring before it closes."),
    ("rim_hammerbeak", "锤嘴鸟", "Hammerbeak", "flier", 9, 1, 0, 0.67, 0.86, 0.81,
     "hammerbeak_quill", "97553a f5dea2 4d3031 8cb59c f6bd61 261931 fcdf92 b35b48",
     "一至四层都能见到。喂小麦种子拾绒羽。把金粒递给它，跟着它找到巢，再空手取回。",
     "Layers I to IV. Offer wheat seeds for down. Give it a gold nugget, follow it to the nest and take the nugget back with an empty hand."),
    ("rim_gankimasu", "岸木鳟", "Gankimasu", "swimmer", 6, 0, 0, 0.73, 0.43, 0.7,
     "gankimasu", "376779 f0d594 18354d ba6543 d6af73 18243a f6dfa8 5aa19b",
     "一层泉水和四层的巨杯里都能见到。找几只，配黑蛋和水菇煮炖菜。",
     "I and IV. Look in springs and deep cups. Combine the fish with a dark egg and a water mushroom."),
    ("rim_gokouge", "后光牙", "Gokouge", "ground", 12, 2, 2, 1.36, 0.87, 0.93,
     "cliff_silk", "694445 d3ab69 3e2233 ad6843 ebd580 221727 94dcc5 76454a",
     "一层的亮丝是它的触毛。潜行就不会惊动它，踩中也别慌，离开巢边它就不追了。",
     "I. Sneak to avoid the snare hairs. Retreat from the web to end pursuit."),
    ("forest_rohana", "落花黾", "Rohana", "flier", 5, 0, 0, 0.45, 0.36, 0.5,
     "rohana_tail", "3d8b79 a1dad2 194f52 c4d354 f8d46c 133842 fcfc83 86b78a",
     "尾巴的光在洁净水面晃荡。水没问题，可里面也许藏着驱行兽。",
     "II. Tail lights signal clean water. Watch below the surface for Ottobasu."),
    ("forest_ottobasu", "驱行兽", "Ottobasu", "swimmer", 32, 3, 4, 1.78, 1.3, 1.22,
     "ottobasu_meat", "4a6c69 b8b88a 2e3a48 a3a258 e7d592 302336 ffa853 425862",
     "二层的外来种。水下先冒泡，接着它就冲过来了。回到干地，离开水线。",
     "II. An introduced species. Watch for bubbles before its rush and retreat to dry ground."),
    ("forest_inbyo", "捕风猴", "Inbyo", "ground", 11, 0, 0, 0.68, 1.16, 0.93,
     "stick", "34384d 928f7b 1f1b2f ba8657 edcc90 15121f f5a945 51455a",
     "倒生的枝头有石子落下来。它在投树枝，举着果子就能引开注意。",
     "II. Drops twigs and pebbles from the branches. Offer fruit to distract it."),
    ("fault_madokajack", "圆雀", "Madokajack", "flier", 31, 4, 6, 1.83, 1.43, 1.29,
     "feather", "60475b f3b578 392f42 b94a37 e5b57a 261e35 ffc833 975450",
     "三层岩窗外。圆雀扑向毯毯鼠时，从侧面绕过去。别站在它俩中间。",
     "III. Slip past when it dives for a Neritantan. Keep out of the line between them."),
    ("fault_neritantan", "毯毯鼠", "Neritantan", "ground", 8, 0, 0, 0.81, 0.47, 0.73,
     "neritantan_meat", "dfa362 fde7af 8e5041 e97b50 f6cd8f 452a37 fee3a1 b9774f",
     "看着胖，能挤进低矮的树根洞。举着蔷子果，常能引出一整窝。",
     "III. Fits under low roots. A single Baracocha may draw a whole family out."),
    ("goblets_takeguma", "竹熊", "Takeguma", "ground", 27, 2, 0, 1.26, 1.18, 1.09,
     "water_mushroom", "674939 ce9f6a 382f35 5ba590 e4d697 261927 95e5c2 855639",
     "四层。水菇会在竹熊虚弱时供给养分。喂饱健康的竹熊，能分到一株。",
     "IV. Its symbiotic fungus restores health. Feed a healthy bear to collect a mushroom."),
    ("goblets_onitsuchibashi", "鬼锤嘴鸟", "Onitsuchibashi", "flier", 21, 3, 0, 1.18, 1.36, 1.14,
     "flint", "423449 d09f7e 221d32 b4413b e2bc6a 211832 f9622e 753a49",
     "四层花园边的高枝上有黑蛋。别把巢拆了，等鸟飞回来，还会下蛋。",
     "IV. Black eggs on a high bough near the garden. Leave the nest intact for the bird to return."),
    ("goblets_kuongatari", "永伪虫", "Kuongatari", "flier", 8, 0, 2, 0.46, 0.43, 0.48,
     "cliff_silk", "bcc78b e5dbad 526853 8a945b f9eacc 3a2236 fe8a33 74975c",
     "六层大草原和四层花园。听到尖鸣，就退回石路，别在花丛里硬扛。",
     "VI grassland and IV garden. A high whine in the flowers means a swarm. Fall back to stone."),
    ("sea_kassyogashira", "蝎掌头", "Seven-tailed Scorpion", "ground", 76, 11, 11, 2.58, 1.76, 1.6,
     "venom_spine", "664255 b77754 342538 b7453b e9ac60 2c1b2d e8bb44 854349",
     "五层砂岩滩。有股怪味，七条尾巴就藏在附近。等尾刺扎下再靠近。",
     "V. An acrid scent gives away the den. Wait until all seven tails strike before moving in."),
    ("sea_hamashirama", "泥草鲳", "Hamashirama", "swimmer", 11, 1, 0, 1.14, 0.58, 0.93,
     "hamashirama", "4e3658 c78b7b 2c2741 bf5649 f6c273 2c1738 e5a588 6b5677",
     "在薄冰下游动，受惊会喷出黏液。拿海盐搓过就能入口，也可以用来煮汤。",
     "V. When hurt it expels a sticky screen. Rub sea salt into the fish before cooking."),
    ("city_mizoujack", "空前蜥", "Mizoujack", "ground", 18, 2, 0, 1.14, 0.91, 1.03,
     "mizoujack_egg", "7d9147 e4bd67 385150 c45232 f2c689 313045 fcef95 5e8049",
     "六层热泉边。拾蛋后对着水下冒气的地方用一下，再用炉子烤香。",
     "VI. Check nests near the spring. Cook an egg at a submerged vent and roast it to finish."),
    ("vortex_abductor", "不明巨影", "Unidentified Leviathan", "flier", 156, 8, 12, 4.7, 3.43, 2.55,
     "cliff_silk", "3b2339 996361 1b162c 824450 f1b88a 23142a f4995b 56314a",
     "七层。名字待核。长肢张开时找实顶遮挡。被扯住就向侧面躲，切断视线。",
     "VII. Identity unconfirmed. Move under cover as it opens its grasp. Break sight to escape."),
    ("city_yadone", "寄宿兽", "Yadone", "ground", 11, 1, 0, 0.63, 0.75, 0.76,
     "soft_fluff", "af6c51 e8c68d 633a38 76a793 f3de9c 3e2633 f1ce84 995244",
     "六层营地。听见头顶掠过翅声，拿碗护住身边的小家伙。把碗送给它，它会背在身上当新家。",
     "VI. Hold a bowl to protect nearby lodgers from swooping birds. Offer it as a new home."),
    ("city_daiokaburi", "大王卵蜥", "Daiokaburi", "ground", 34, 10, 4, 1.52, 1.38, 1.16,
     "lantern_shell", "604354 d6aa75 372139 a04f42 ffe5b2 211827 f49534 a56c4b",
     "六层。带着卵壳长大。见它仰头就往后退，拿水菇喂它也能脱身。头脚全缩回壳里时，留心铁雨。",
     "VI. It grows inside the egg. If it rears up, back away or feed it a Water Mushroom. When it folds up, look for cover."),
    ("rim_sakawatari", "渡界鸟", "Sakawatari", "flier", 70, 4, 0, 3.6, 2.7, 2.16,
     "feather", "597686 e1d3aa 29384b aa6d51 edc27f 1d2939 ffc572 889c9e",
     "一层观测台偶尔能看见它飞过。六层的寄宿兽听见翅声可就危险了。拿岸木鳟把鸟引开。",
     "I and VI. Scan the sky from the overlook. At the deep camp it hunts Yadone. Lure it away with Gankimasu."),
    ("fault_amakagame", "甘瓶兽", "Amakagame", "ground", 16, 1, 0, .84, .74, .96,
     "baracocha", "947856 f7c487 482d36 e0645b fde0ae 4d2330 ffa04e 798965",
     "三层。会爬的是幼兽。扎根后，它能用果香把毯毯鼠骗到嘴边。看到人往里走的脚印，却没看到出来的，就绕开。",
     "III. Only the young crawl. Once rooted, they lure mice with a fruity smell. Skirt the sticky floor."),
    ("sea_edusan", "伊杜桑", "Edusan", "swimmer", 38, 2, 0, 2.25, 2.08, 1.69,
     "sea_salt", "66869a b9c9b8 2c394b f69570 dfddbe 213447 a0efdc 3e6774",
     "五层冰缝。有道宽鳍的影子贴着冰底游过去。在岸边等就能看见。名称与原作分布待核。",
     "V. Look through a gap to spot the broad fins. The name and range in the source are unconfirmed."),
    ("city_local", "村里的生骸", "Village Hollow", "ground", 29, 1, 0, .82, 1.38, 1.0,
     "baked_spring_egg", "557174 ead1a2 322733 b56549 f3e2bb 211f36 f6bf74 763d42",
     "六层。常在村里的街巷、食堂和工房间来往。空手问路，拿纸请他画张图。一颗价值珠换烤蛋。别随便动手。",
     "VI. Goes between homes, workshops and the kitchen. Ask directions empty-handed. Bring paper for a sketch or a pearl for a baked egg."),
    ("vortex_tidebird", "光流中的鸟影", "Bird in the light current", "flier", 15, 1, 0, 1.15, .92, 1.05,
     "feather", "283746 8ca7a5 243046 b54b36 f1e1b6 1b1b28 f9a857 5b7a8b",
     "七层。循血味盘旋。和同伴走散了就抬头看看。进棚包扎，或喂一条岸木鳟让它散开。种名待核。",
     "VII. Watch for circles over a wounded companion. Dress the wound under cover or offer a trout. Species unconfirmed."),
    ("goblets_springfish", "温泉里的小鱼", "Hot spring fish", "swimmer", 5, 0, 0, .46, .31, .44,
     "bone_meal", "397c88 f8f1bc 204055 c6512f fffdef 10233f c6ece0 67b8b6",
     "四层。穿过小屋的药圃，沿木桥下两级台阶。站在浅水里别动，让小鱼游过来。正式种名待核。",
     "IV. Beyond the herb racks, take two steps down to the spring. Stand still in the shallows. Species name unconfirmed."),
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
            if id_ in ("rim_hammerbeak", "goblets_onitsuchibashi", "rim_sakawatari", "fault_madokajack", "vortex_tidebird") and panel in (0, 1, 7):
                tuft = (u + 3 * (v // 5)) % 7
                light += 18 if tuft == 3 else -21 if v % 5 == 4 - abs(tuft-3) // 2 else -4
                if panel == 7 and v % 16 > 11:
                    base = bytes.fromhex(colors[3])
            elif id_ in ("rim_gankimasu", "sea_hamashirama", "city_mizoujack", "goblets_springfish") and panel in (0, 1, 7):
                light += (14, -3, -15)[(v + ((u+v//3) % 4) // 2) % 3]
                if panel == 0 and (u+v*5) % 31 == 0:
                    base = bytes.fromhex(colors[3])
            elif id_ in ("forest_rohana", "goblets_kuongatari") and panel == 7:
                light += 24 if (v-u) % 6 == 0 else -7
                alpha = 154 if (v-u) % 6 else 221
            elif id_ == "city_daiokaburi" and panel in (1, 7):
                # A sun-bleached shell with irregular little freckles.
                angle = (v * 13 + u * 19 + (u//4)*v) % 79
                light += [-9, 3, 10, 8, -1, 4, -6][(v+u//5) % 7]
                if angle in (3, 4, 14, 17, 22, 31):
                    base = bytes.fromhex(colors[7 if panel==1 else 3])
                elif angle in (8, 34, 48, 63):
                    light += 22
            elif id_ in ("rim_gokouge", "sea_kassyogashira", "city_daiokaburi") and panel in (0, 3, 7):
                light += [-33, 17, 12, 7, 2, -8][(v+abs(u % 5 - 2)) % 6]
            elif id_ == "vortex_abductor" and panel in (0, 3, 7):
                vein = (u - 2*v - abs(v % 8 - 4)) % 11
                light += 38 if vein == 3 else -25 if vein == 2 else 0
                if panel == 3 and v % 4 == 3:
                    base = bytes.fromhex(colors[4])
            elif id_ in ("forest_ottobasu","forest_inbyo","fault_neritantan","goblets_takeguma","city_yadone") and panel in (0, 7):
                light += 16 if (u + v//4) % 4 < 2 else -11
                if ((u % 12) - 5)**2 + ((v % 11) - 5)**2 < 7:
                    base = bytes.fromhex(colors[7])
            elif id_ == "city_turbinid":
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
            elif id_ == "fault_amakagame" and panel in (0, 1, 3, 7):
                grain = (u + (v // 4) % 2 - u // 8) % 6
                light += -30 if grain == 0 else 20 if grain == 1 else 3
                if panel == 3 and (u + 5 * v) % 29 == 0:
                    base = bytes.fromhex(colors[4])
            elif id_ == "sea_edusan" and panel in (0, 1, 3, 7):
                d = (u % 12 - 4) ** 2 + ((v + (u // 12) * 5) % 13 - 6) ** 2
                if d < 7:
                    base = bytes.fromhex(colors[1 if panel == 0 else 6])
                light += -22 if d in (7, 8, 9) else 12 if (u + v // 7) % 6 == 0 else 0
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
        friendly = id_ in ("city_weaver", "city_cook", "city_local")
        assert (id_ in FOODS) == (damage == 0 or id_ == "city_daiokaburi")
        product = ("minecraft:" if reward in ("feather", "rabbit", "flint", "stick", "bone_meal") else "deepwell:") + reward
        table.append(dict(id=id_, slot=slot, rig=skill, skill=skill, motion=motion, layer=layer,
                          health=hp, armor=armor, damage=damage, width=width, height=height,
                          scale=scale, tint=colors[0], reward=product,
                          food=FOODS.get(id_,""), detail=note))
        material(id_, colors)
        put(ASSETS / f"models/item/{id_}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        pools = [] if friendly else [dict(rolls=1, entries=[dict(type="minecraft:item", name=product)])]
        if id_ == 'rim_hammerbeak':
            pools.append(dict(rolls=1, entries=[dict(type='minecraft:item', name='deepwell:hammerbeak_meat')]))
            pools.append(dict(rolls=1, entries=[dict(type='minecraft:item', name='deepwell:hammerbeak_skull')]))
        put(RES / f"data/deepwell/loot_tables/entities/{id_}.json", dict(type="minecraft:entity", pools=pools))
        lang(f"entity.deepwell.{id_}", cn, en)
        lang(f"item.deepwell.{id_}_spawn_egg", cn + "刷怪蛋", en + " Spawn Egg")
        lang(f"deepwell.journal.note.{id_}", note, tip)
    put(RES / "deepwell-site-fauna.json", table)
    tag = RES / "data/minecraft/tags/entity_types/can_breathe_under_water.json"
    data = json.loads(tag.read_text("utf8"))
    for entry in table:
        id_ = "deepwell:" + entry["id"]
        if entry["motion"] == "swimmer" and id_ not in data["values"]:
            data["values"].append(id_)
    put(tag, data)

    count = len(SPECIES) - 1  # the old lurefin does not appear in new worlds
    lang("deepwell.journal.progress", f"观察 %s / {count}   互动 %s / {count}", f"Seen %s / {count}   Studied %s / {count}")
    lang("deepwell.journal.active", "回本册", "Field notes")
    lang("deepwell.journal.appendix", "旧档 %s / %s", "Past %s / %s")
    lang("deepwell.journal.old", "旧档附录", "Archive")
    lang("deepwell.journal.legacy", "旧版存档记录", "Legacy record")
    lang("deepwell.journal.legacy_note", "这页保留了旧存档中的外观与记录。当前版本已停用该生物，无需寻找或召唤。",
         "This page preserves older saves. This creature is retired. No encounter is required.")
    lang("deepwell.journal.interacted", "接触过", "Studied")
    lang("deepwell.journal.sky", "空中猎手", "Sky Hunters")
    lang("deepwell.journal.trader", "生骸商贩", "Hollow Trader")
    lang("deepwell.journal.traded", "已交易", "Traded")
    lang("deepwell.journal.price", "付", "Pay")
    lang("deepwell.journal.goods", "得", "Get")
    for key, cn, en in [("gokouge","触毛收网","Snare"),("ottobasu","水下冲撞","Breach"),
                        ("madokajack","掠崖","Sweep"),("kuongatari","群袭","Swarm"),
                        ("kassyogashira","七尾毒刺","Seven stings"),("abductor","掳掠","Seize")]:
        lang("deepwell.wild.move."+key,cn,en)
    lang("deepwell.wild.carrion", "林冠里有人在喊救命……", "A cry for help from the canopy…")
    lang("deepwell.wild.weaver", "四份绒或两束尾光换一颗珠，棘针换两颗。给我一颗珠，我给你两份断崖丝。拿四份丝来，换一束盖布罗毛。", "Four fluffs or two tails for a pearl. A spine earns two. One pearl buys two silks. Four silks buy one Geburo tuft.")
    lang("deepwell.wild.cook", "两份盐、三颗蔷子果或一枚煮烤空前蜥蛋，各值一颗珠。鬼锤嘴鸟蛋和盐渍泥草鲳各值两颗。一颗买汤，副手带个空玻璃瓶，我就换成果子和水。", "One pearl for two sea salt, three fruits or a baked spring egg. Two for a dark egg or cured fish. One buys soup, or fruit and water with a glass bottle off hand.")
    lang("deepwell.wild.fed","%s 把食物吃光了。","%s finished the food.")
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

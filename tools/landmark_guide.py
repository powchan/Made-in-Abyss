"""Build the standalone Chinese landmark guide with the mod's own textures.
Run python -X utf8 tools/landmark_guide.py again after adding in-game PNGs.
Pass --packages to require every matching X.Y.Z loader build in 安装包.
Pass --check-packages to inspect build/ports without writing any page.
"""
import base64
import json
from html import escape
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "review" / "大穴"
ART = ROOT / "src/main/resources/assets/deepwell"
LANG = json.loads((ART / "lang/zh_cn.json").read_text(encoding="utf8"))
VERSION = "2.2.0-beta.4"
IDS = ("rim", "forest", "fault", "goblets", "sea", "city", "vortex")
NUM = ("Ⅰ", "Ⅱ", "Ⅲ", "Ⅳ", "Ⅴ", "Ⅵ", "Ⅶ")
HEIGHT = (224, 131, 51, -53, -153, -241, -333)


def uri(path):
    mime = "jpeg" if path.suffix == ".jpg" else "png"
    content = path.read_bytes()
    if mime == "png" and not content.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError(f"Not a PNG: {path}")
    return f"data:image/{mime};base64," + base64.b64encode(content).decode("ascii")


def sprite(key, block=False):
    folder = "block" if block else "item"
    src = uri(ART / "textures" / folder / (key + ".png"))
    return f'<img class="icon" alt="" width="38" height="38" src="{src}">'


def name(key):
    return escape(LANG["deepwell.land." + key])


def rubbing(key):
    return escape(LANG["item.deepwell." + key + "_imprint"])


def station(key):
    return escape(LANG["block.deepwell." + key + "_landmark"])


def link(url, label):
    return f'<a href="{escape(url)}" target="_blank" rel="noopener noreferrer">{label} ↗</a>'


def animal(key, advice, origin="模组原创"):
    title = escape(LANG["entity.deepwell." + key])
    return f'<aside class="animal"><h4>{title}<small>{origin}</small></h4><p>{advice}</p></aside>'


def note(title, sentence):
    return f'<aside class="note"><h4>{title}</h4><p>{sentence}</p></aside>'


def move(item, outcome):
    return f'<div class="move"><b>{item}</b><span aria-hidden="true">→</span><span>{outcome}</span></div>'


def diagram(key):
    """A schematic in the player's frame. Looking into the entrance, local +u is left."""
    center = {
        "goblets": ("树屋诊疗台", "汤锅露台", "药草园", "树冠与老树根", "弯桥", "留神穿弹兽"),
        "sea": ("绝界行祭坛", "观测池", "观测池", "玻璃底吊舱", "灯带", "干廊入口"),
        "city": ("白笛工房", "汤贩", "织匠", "上街与观景台", "骨拱", "民居"),
    }
    altar, left, right, back, entry, edge = center[key]
    fill = {"goblets": "#ccd8b0", "sea": "#b8d8e6", "city": "#ebcfab"}[key]
    lines = {
        "goblets": '<path d="M210 260 V222 H242 V165 H210 V120 M117 120 H303 M242 202 H344"/><path d="M141 110 Q106 25 213 30 T292 114" stroke-dasharray="6 6" opacity=".45"/>',
        "sea": '<path d="M210 260 V40 M117 120 H303 M210 190 H82 V140 M210 190 H338 V140"/><circle cx="210" cy="135" r="118" stroke-width="5" opacity=".6"/>',
        "city": '<path d="M210 260 V35 M117 120 H303 M80 201 H340 M80 60 H340"/><path d="M179 217 Q210 184 241 217 M179 231 Q210 198 241 231" stroke-width="5"/>',
    }
    mirror = key != "goblets"
    return f"""<figure class="plan"><svg viewBox="0 0 420 290" role="img" aria-label="从下往上读，左侧{left}，中间{altar}，右侧{right}">
    <defs><pattern id="grid-{key}" width="20" height="20" patternUnits="userSpaceOnUse"><path d="M20 0 H0 V20" fill="none" stroke="#d8d8c7"/></pattern></defs>
    <rect width="420" height="290" fill="url(#grid-{key})"/>
    <g stroke="#a28a65" stroke-width="11" fill="none" stroke-linejoin="round" stroke-linecap="round">{lines[key]}</g>
    <g fill="{fill}" stroke="#705935" stroke-width="1.2">
    <rect x="132" y="18" width="156" height="38" rx="19"/>
    <rect x="21" y="94" width="104" height="52" rx="14"/><rect x="295" y="94" width="104" height="52" rx="14"/>
    <rect x="146" y="88" width="128" height="64" rx="4" fill="#29485d"/>
    <rect x="290" y="177" width="108" height="40" rx="8" fill="#fff9e8"/>
    {'<rect x="22" y="177" width="108" height="40" rx="8" fill="#fff9e8"/>' if mirror else ''}
    </g>
    <g fill="#20394b" text-anchor="middle" font-size="17" font-weight="600">
    <text x="210" y="43">{back}</text><text x="73" y="126">{left}</text><text x="347" y="126">{right}</text>
    <text x="210" y="126" fill="#fffdf4">{altar}</text>
    <text x="344" y="203">{edge}</text>{f'<text x="76" y="203">{edge}</text>' if mirror else ''}
    <path d="M210 228l-14 21 14-5 14 5z" fill="#993c2c"/><rect x="144" y="250" width="132" height="32" rx="3" fill="#fff8e8"/>
    <text x="210" y="272" fill="#933c2d">{entry}入口</text>
    </g></svg><figcaption>站在入口朝里看，图下方是来路。方位示意，省略高差。</figcaption></figure>"""


CREATURE_PHOTOS = {"carrion": "forest_carrion", "orbpiercer": "goblets_orbpiercer", "lurefin": "sea_lurefin",
                   "turbinid":"city_turbinid", "crimsonjaw":"rim_crimsonjaw", "mist":"city_mist"}


def photos(*keys, primary=False):
    titles = {"forest-bridge": "监视基地的栈桥", "goblets-interior": "树屋里的诊疗台",
              "goblets-garden": "药圃里的净棘兰",
              "city-square": "生骸村广场", "city-high": "从高处看生骸村",
              "nest":"丛生旧都的石塔与栈道", "oldcity":"石塔下的避雨处"}
    frames = []
    for key in keys:
        path = DEST / "实拍" / (key + ".png")
        if not path.is_file():
            raise FileNotFoundError(path)
        if key in CREATURE_PHOTOS:
            title = escape(LANG["entity.deepwell." + CREATURE_PHOTOS[key]])
            note = "游戏内摆拍（测试生成，展示外观）"
        else:
            title = name(key) if primary else titles[key]
            note = "游戏实拍"
        # Reserve the right space before lazy images load, even on deep links.
        with path.open("rb") as stream:
            stream.seek(16)
            width = int.from_bytes(stream.read(4), "big")
            height = int.from_bytes(stream.read(4), "big")
        frames.append(f"""<figure class="{'photo' if primary else 'detail'}">
            <button type="button" data-photo="{key}" aria-haspopup="dialog" aria-label="放大查看{title}">
            <img width="{width}" height="{height}" src="{uri(path)}" alt="{title}" loading="lazy" decoding="async">
            <span aria-hidden="true">放大 ↗</span></button>
            <figcaption><b>{title}</b> <span>{note}</span></figcaption></figure>""")
    markup = "".join(frames)
    return markup if primary or not frames else f'<div class="snapshots">{markup}</div>'


def pages():
    return {
        "rim": (
            "顺着石像膝下的白花往里走。",
            "骨头 × 1",
            """<p>先做一张拓片试试手。走过灯柱间的石桥，路两侧是一排排跪着的石像。顺着白色石路一直走到交叉口，再向前几步，两盏灯之间就是献花石。</p>"""
            + move("主手拿一根骨头", "右键献花石，带走两朵永恒香。")
            + """<p>别急着把花全种掉，留一朵装进井口的箱子。等你到了四层，带回一份巨杯露，就能用探窟锅煮汤。</p>"""
            + note("想试试用拓片认路？", "拿一张纸点献花石。把新得的跪祷拓片换到副手，主手用测线盘点空气。下到二层再试，报出来的仍是一层这座石桥的入口。")
            + """<h3>去二层之前，先试着爬回来</h3><p>在桥边搭一段短梯，把力场测绘仪拿在副手。下去五格，再往上爬，观察屏幕上的负荷。默认连续爬升超过 3.5 格才开始算，停在平台上约 1.5 秒就能清零。第一层负荷满了会反胃，等视野恢复再往崖边走。</p>
            <p>第一层的机关不会召怪。踩上跳风苔会轻轻弹一下，刺籽蒺藜只会让你短暂减速。想从崖边贴墙挪过去，按住潜行就能踩稳。</p>
            <p>越过 Y 192 再往下就是诱惑之森。临近层界、远离锚门的地方，极少会有赤红裂口蛇游上来。别先动手，让它过去。</p>""",
        ),
        "forest": (
            "听到呼救声，先别往树下跳。",
            "探窟测线盘或望远镜",
            """<p>从树根下方看，几只圆舱被铁链吊在半空。上桥后先进正中那间。测线盘拿在手里，准星对准台面，别朝着玻璃窗外点。</p>"""
            + move("主手拿测线盘或望远镜", "点逆树望台。32 格内的敌怪会亮起轮廓，持续 10 秒。等 12 秒可以再用。")
            + """<p>二层的警报响了，先就近找棵树挡住视线。每次警报最多惊动附近一只泣尸鸟。去倒悬听音塔时也一样，先空手潜行听清辨声花的声音，认准了再吹笛，吹错也可能引它过来。</p>"""
            + animal("forest_carrion", "它会模仿人受伤的声音。听见声音先用望台照一圈，看看树冠上有没有东西跟着你。地上卷起白灰时，往旁边躲两步。", "原作生物改编")
            + photos("forest-bridge", "carrion")
            + """<p>想找补给，穿过中央圆舱，沿着后面的栈桥走到最里面那间。过桥时给自己留条退路，尤其别倒着跑。</p>""",
        ),
        "fault": (
            "船搁在崖壁里，绳子却能接着用。",
            "断崖丝 × 1",
            """<p>远处先能看见两根断桅和破帆。沿石桥登上甲板，走到两盏灯中间。要下底舱，找甲板上露出木台阶的长方形缺口。那里还藏着一份补给。</p>"""
            + photos("crimsonjaw")
            + animal("rim_crimsonjaw","大断层的井壁是它常出没的地方。看见红影从岩角拐出来，先给左右留出闪身的地方。等红线停住，立刻横移。退到岩角后再看一眼头顶。","原作生物改编")
            + move("主手拿一份断崖丝", "点旧船绞盘，换 16 节探窟绳。同一份丝放进合成栏只能做 12 节。")
            + note("手里只有一份丝", "还没升月笛的话，先把这份丝留下，拿苍笛、断崖丝和紫水晶碎片合成。再去悬崖支架刷另一块遗物土，剩下的才拿去绞绳。")
            + """<p>把第一节绳挂在完整方块的底面，再拿绳点现有的绳段，就能一直接到最下头。每隔几格挖个能横着走进去的歇脚台，回来时用得上。</p>""",
        ),
        "goblets": (
            "被毒刺扎了，先去树根底下找药。",
            "带个空碗，叶子在院里采",
            """<p>巨杯花后有一座弯了两次的木桥。进树洞前先看看旁边的苔地，穿弹兽有时就在那儿。顺着木板钻过老树根，看到门前两盏暖灯就到了。</p>"""
            + diagram("goblets")
            + """<h3>进门先记住右边的药圃</h3><p>穿过右侧门，找两排粉花。每排中间的六株是净棘兰，两头长着绿叶的是巨杯花苞。空手右键一株成熟的净棘兰，摘一片叶子。根留在地里，还能再长。先带一片回正屋，别全拿去榨露。</p>"""
            + move("主手拿一片净棘兰叶", "右键书架前的树屋诊疗台。用掉一片叶子，解除自己的中毒和反胃，立刻回复 6 点生命（3 颗心）。接下来 8 秒有再生效果，诊疗台也要等这么久才能再用。上升负荷还在的话，先在屋里歇一会儿。")
            + photos("goblets-garden", "goblets-interior")
            + """<p>还有三片叶，就能拿去点药圃的萃露槽，换一份巨杯露。带了碗的话，去另一侧的露台看看，锅里留着一碗永恒香露汤。有人盛走了？在锅底的空位补上点着的营火，主手永恒香，副手巨杯露，点锅等约 8 秒，再换空碗盛。</p>"""
            + animal("goblets_orbpiercer", "它会算你下一步跑到哪儿。别一路直冲到门口。看脚边的圈，等圈定住，立刻拐弯。撤回屋后再用诊疗台解毒。", "原作生物改编")
            + photos("orbpiercer")
            + note("屋里表归零了，药圃也安全吗？", "先量一遍。以正屋中心地面为准，水平半径 9 格、向上 12 格、向下 3 格内原生力场为零。两侧露台会伸出这个范围。诊疗台要留在原址，所在区块也得加载着。屋外的锚仍能把力场排进来。"),
        ),
        "sea": (
            "吊舱能进去。去六层的路还得自己修。",
            "黑笛或自己的刻名白笛",
            """<p>沿黑石桥正中的灯带走，穿过高门，进圆厅。正对着你的那块台面是绝界行祭坛，后面的玻璃底吊舱可以走进去。先绕一圈，再回来用笛，别把水下呼吸的时间耗在逛基地上。</p>"""
            + diagram("sea")
            + animal("sea_lurefin", "冰下会移动的冷光可能是诱饵。想先看清它，就从圆厅前横向的走廊找台阶，往下走进玻璃观测廊。下水后见到白线往侧面游，挨咬会短暂陷入黑暗。")
            + photos("lurefin")
            + """<p>五层日纹出土物能开出潮汐之肺。想做黑笛，备好月笛、日轮棱晶和骸海盐。盐多挖几份，六层有人收。</p>"""
            + move("主手拿黑笛点祭坛", "自己获得 90 秒水下呼吸、45 秒缓降。聊天栏会报出生骸村的入口。")
            + move("改用自己的白笛", "让同伴站到祭坛 12 格内再点。附近没开旁观模式的玩家都能一起拿到这两种效果。")
            + note("听见吊舱响了，怎么还在原地？", "先记下刚才报出的坐标。沿岩壁继续向下，在 Y −192 附近给回程留个干燥平台。到 Y −193 就进六层了。切记，水下呼吸挡不住上升诅咒。"),
        ),
        "city": (
            "在村口把剑收起来，拿一把绒毛进去。",
            "叶耳绒、骸海盐、黑笛",
            """<p>穿过两道骨白色的拱门，抬头找挂在穹顶下的大珠子。两边遮阳棚下各有一摊。先空手点摊主听听开价，再把要卖的东西换到主手。要是街上还没人，在广场等一会儿，看看生物生成有没有开。</p>"""
            + diagram("city")
            + """<h3>一颗珠子，能买到什么？</h3>"""
            + animal("city_weaver", "拿 4 份叶耳绒换 1 颗价值珠。想修长梯，就反过来给织匠 1 颗珠，拿 2 份断崖丝。", "模组村民")
            + animal("city_cook", "拿 2 份骸海盐换 1 颗价值珠。也可以拿 1 颗珠，买一碗永恒香露汤。同一个摊主做完一笔买卖，要等约 5 秒才接下一单。", "模组村民")
            + note("摊主只说我欠了村里的价值", "生存模式下打伤摊主，两家都会停做你的生意。去六层黄金市集刷一块遗物土，能拿到两颗价值珠。主手拿这两颗珠，点广场上的村中白笛工房，结清再回摊位。")
            + """<h3>去工房，给自己刻一支白笛</h3>"""
            + photos("city-square", "city-high")
            + """
            <p>先看背包里有没有六层月纹出土物。带去鉴定台，空着副手鉴定就能拿到命响之石。只有六层日纹的话，副手放一枚鸣纹碎片翻面。两种都没有，再看看能不能凑够八颗珠子。</p>
            <fieldset class="trade"><legend>手上的货够换一块命响之石吗？</legend>
            <div class="amounts"><label>叶耳绒<input type="number" id="fluff" min="0" max="9999" value="8"></label>
            <label>骸海盐<input type="number" id="salt" min="0" max="9999" value="4"></label>
            <label>已有价值珠<input type="number" id="pearls" min="0" max="9999" value="4"></label></div>
            <label class="debt"><input type="checkbox" id="owe">还欠村里两颗价值珠</label>
            <output id="balance" aria-live="polite">八份叶耳绒、四份骸海盐，加上已有的四颗珠，刚好够买一块石头。</output></fieldset>"""
            + move("价值天平", "主手拿 8 颗价值珠，副手拿一枚日轮棱晶，右键换命响之石。棱晶留在手里。副手空着买到的会是鸣纹碎片。")
            + move("村中白笛工房", "站在大珠子下面，往坡道走几步。站直，主手命响之石，副手黑笛，点工房台面。千万别拿着石头潜行点空气，那是拿它换回程。两样都用掉，换回刻着你名字的白笛。")
            + move("出村前再来一次", "主手自己的白笛，副手一颗价值珠，点工房台面。接下来 60 秒，新增的负荷只有平时的四分之一。")
            + """<p>想看村子全貌，就顺着街道再上两段台阶。下街有住家，中街有织布机和锻造台，最上面能坐下来，回望刚才买汤的摊子。</p>"""
            + note("在膜里，表怎么还在涨？", "村中央的地面往上 17 格、往下 4 格，水平半径 22 格内，村中白笛工房完好且区块已加载时原生力场为零。入口和外街会超出这个范围。祝福只能让负荷涨得慢些，离开六层仍要付代价。")
            + """<h3>从村口往对面看</h3><p>站到村子外面，沿着来时的桥往井心走。望向对岸稍低处，找几座挤在一起的高塔。那片丛生旧都比村子低约 28 格。进了塔群，先看看头顶，有石板挡着的檐廊才是躲雨的地方。</p>"""
            + photos("nest","oldcity")
            + animal("city_turbinid","上到栈道可别回头和它拼速度。龙会追着你改变高度，钳口对准时往侧面闪。重击把毒鳞震碎，或两只龙撞到一起，赶紧钻进有实顶的石廊。站在桥上举盾，头顶还是空的。","原作生物改编")
            + photos("turbinid","mist")
            + animal("city_mist","薄膜底下是一群小生物。脚边的浅圈刚亮就往外走。来不及了，试着用火烧开膜，再从石塔背面绕过去。","原作生物改编"),
        ),
        "vortex": (
            "下到观测崖，先别顺着台阶往回走。",
            "测线盘、纸、两件稀有遗物",
            """<p>长桥尽头是断崖，石脊沿着涡口向下盘。沿正中的石板路走到测标，拿纸拓下这里的地形。崖下没有出口。七层的观测崖是模组为勘察地形布置的落脚点。</p>"""
            + move("主手拿测线盘点测标","看一眼六层村口坐标。在 Y −288 上方选个能停下来的地方。要靠自己的梯子、绳子或栈道上去。")
            + """<h3>回一趟家，包里留两件</h3>"""
            + move("七层起步前","站稳，主手拿一级或特级遗物，按住潜行，朝空气右键。物品会消失。看见提示保护到六层，才能起步。带在背包里没有用。")
            + move("Y −288，到了六层","把这格当成换班的地方。第一件遗物已经用完了。停下，换第二件，照样潜行右键。看到保护到五层的提示再继续。")
            + move("Y −192，到了五层","从这里起要自己对付上升负荷。用测绘仪看头顶六格、十二格，在低读数处接梯子。留一块能站稳的平台，等负荷清零再走。回到第一层，找表上的门坐标。")
            + note("没来得及用怎么办？","在七层触发诅咒或向上跨界会直接死亡。六层会变成生骸，走得更慢，喝牛奶、照返照镜、死亡重生都无法复原。回到主世界，再按同样方法消耗一件稀有遗物才能恢复人性。"),
        ),
    }

STYLE = """
:root{color-scheme:light;--ink:#1b3342;--blue:#3d6174;--red:#993d2b;--ochre:#a57436;--line:#c9cdbe;--paper:#faf8f1;--serif:"Source Han Serif SC","Songti SC","SimSun",serif}
*{box-sizing:border-box}
html{scroll-padding-top:14px}
body{margin:0;background:var(--paper);color:var(--ink);font:16px/1.88 "Microsoft YaHei UI","PingFang SC",sans-serif;border-top:5px solid #334f64}
a{color:var(--blue);text-decoration-thickness:1px;text-underline-offset:4px}a:hover{color:var(--red)}
a:focus-visible,input:focus-visible,summary:focus-visible,select:focus-visible{outline:3px solid var(--ochre);outline-offset:4px}
p,figure,h1,h2,h3,h4{margin:0} p+p,aside+p,.move+p,figure+p{margin-top:14px}
header,.shell,footer{max-width:1200px;width:92%;margin:auto}
header,header>div,.stamp,.headline,footer,.logo,.mastnav,.facts,.mini,.artrow,nav a,.progress{display:flex;align-items:center;gap:12px}
header,footer,.headline,.progress{justify-content:space-between}header{padding:13px 0}header a,nav a,.hero a,.stamp a,footer a{text-decoration:none}
header .logo{color:var(--ink);letter-spacing:.14em;font-weight:700}header .logo span{font:12px Georgia,serif;color:var(--blue)}.logo img{width:29px;height:29px}
.mastnav{font-size:14px;gap:20px}
.hero{min-height:385px;display:flex;align-items:center;background:linear-gradient(90deg,#162d3dd9 0,#162f40a8 26%,#25415618 68%),linear-gradient(0deg,#162d3d69 0%,transparent 46%),url("@@RIM@@") center 53%/cover;color:#fffdf6;border-bottom:3px solid #c99455}
.hero>div{width:92%;max-width:1200px;margin:auto;padding:51px 24px}
.hero .kicker{font-weight:500;color:#fff0ca;letter-spacing:.13em}.hero h1{font:500 clamp(42px,6vw,74px)/1.36 var(--serif);letter-spacing:.08em;margin:9px 0 13px}.hero p{max-width:490px;text-shadow:0 1px 5px #162d3d;font-size:17px}
.hero .links{display:flex;align-items:center;gap:13px;margin-top:23px;flex-wrap:wrap}
.hero a{display:block;background:#fff8e9;color:#593424;border:1px solid #ffe6b5;padding:6px 17px;font-size:15px;font-weight:700}.hero a:first-child{background:var(--red);border-color:#dfb790;color:#fff}.hero a:hover{background:#263f54;color:white}
.shell{display:grid;grid-template-columns:minmax(220px,268px) minmax(0,1fr);gap:clamp(28px,6vw,78px);align-items:start;padding-top:32px;margin-bottom:50px}
nav{position:sticky;top:14px;max-height:calc(100vh - 25px);overflow-y:auto;border-top:3px solid #345066;padding:10px 0}
nav a{display:flex;line-height:1.5;color:#344f61;padding:11px 4px;gap:9px;border-bottom:1px solid #d9d8c9;font-size:14px}
nav a.selected{background:#eee8d8;color:#8f3727;font-weight:bold}nav a:hover{background:#f0eadf}
nav a i{font:16px Georgia,serif;min-width:27px;text-align:center;color:var(--red)} nav a span{flex:1}
nav a img{width:24px!important;height:24px!important;opacity:.26;filter:grayscale(1)}nav a img.ink{opacity:1;filter:none}
.progress{padding:0 5px;font-weight:700;letter-spacing:.05em;font-family:var(--serif)}.progress b{color:var(--red);font:18px Georgia,serif}
progress{display:block;width:100%;height:5px;margin:8px 0 11px;appearance:none;border:0;background:#e2dfd4;accent-color:#a44330}
progress::-webkit-progress-bar{background:#e2dfd4}progress::-webkit-progress-value{background:#a44330}
#saveMode,.kicker,figcaption,.minor{font-size:13px;line-height:1.65;color:#556b79}#saveMode{margin:14px 6px}.kicker{color:var(--red);font-weight:bold;letter-spacing:.12em}
h2,h3{font-family:var(--serif);font-weight:600}h2{font-size:clamp(27px,3.3vw,40px);line-height:1.4;margin:3px 0 12px}
h3{font-size:23px;line-height:1.5;color:#2d4c61;margin-top:24px;margin-bottom:9px}h4{font-size:16px}
.headline{align-items:flex-start;gap:10px}.icon{image-rendering:pixelated;flex:none}.headline>.icon{width:62px;height:62px;margin-top:4px;filter:drop-shadow(0 4px 0 #e8e1d2)}
article,section{border-bottom:1px solid #c9b18d;padding:40px 0 34px;display:flow-root}section:first-child{padding-top:2px}section:last-child{border-bottom:0}
.facts{flex-wrap:wrap;margin:0 0 17px;gap:7px 20px;font-size:14px;color:#4c6170}.facts>span{border-left:3px solid #c59043;padding-left:8px}
.lead{font:600 20px/1.6 var(--serif);color:#853a29;margin:0 0 10px}
aside,.move,.trade,.demo{margin:17px 0;padding:14px 19px}aside{font-size:15px;border-left:3px solid #af844b;background:#f2ebdc}aside h4{color:#813b2d}
.animal{border-left-color:#557787;background:#e8eff1}.animal h4{color:#234b60}.animal small{font-weight:400;color:#506978;margin-left:12px}
.move{display:grid;grid-template-columns:160px 22px 1fr;gap:12px;align-items:center;border-top:1px solid #adc0c8;border-bottom:1px solid #adc0c8;color:#23465c;padding:11px 0}.move b{font-size:15px}.move span:first-of-type{font-size:21px;color:var(--red)}
.stamp{clear:both;flex-wrap:wrap;justify-content:space-between;padding:15px 0 0;margin-top:16px;border-top:1px dashed var(--line)}.stamp label,.debt{display:flex;align-items:center;cursor:pointer;gap:9px}.stamp label{font-weight:700}.stamp label:has(input:checked){color:#943b26}.stamp a{font-size:14px}.stamp img{width:32px;height:32px}
input[type=checkbox]{width:19px;height:19px;margin:0;accent-color:#9d402f;flex:none}
input[type=number],select{font:inherit;color:var(--ink);width:100%;min-width:0;height:41px;padding:3px 10px;border:1px solid #859aa4;border-radius:3px;background:#fffdf7;display:block}
.trade,.demo{background:#fffdf8;min-width:0;border:1px solid #b8b7a5}
legend{font-weight:bold;line-height:1.6;padding:0 8px}output{display:block;border-top:1px dashed #b3b9b5;padding-top:10px;margin-top:11px;color:#2d4c61;font-size:15px}
.amounts,.choices{display:grid;gap:14px;grid-template-columns:repeat(3,minmax(0,1fr));font-size:15px}
.choices{grid-template-columns:1fr 1fr}.debt{margin-top:13px;font-size:14px}
.plan{float:right;width:42%;margin:0 0 17px 23px;background:#f7f5e9;border:1px solid #d0ccb8}.plan svg{display:block;width:100%;font-family:inherit}.plan figcaption{text-align:left;padding:7px 11px;background:#f3eedf}.plan~aside,.plan~.move{display:flow-root}.plan~.move{display:grid;grid-template-columns:1fr}.plan~.move span:first-of-type{display:none}
.plan~.trade{clear:both}.plan~.note{clear:both}
.photo{margin-bottom:17px}.photo figcaption{padding-top:5px;text-align:right}.photo b{margin-right:.5em}
.snapshots{display:flex;gap:10px;flex-wrap:wrap;clear:both;margin:15px 0}
.detail{display:grid;grid-template-columns:42% 1fr;align-items:center;gap:12px;flex:1 1 260px;max-width:430px;background:#edece2;padding-right:9px}
.detail b{display:block;font-size:14px;color:#344f61}.detail span{font-size:12px}
[data-photo]{display:block;position:relative;width:100%;border:0;padding:0;cursor:zoom-in;background:#d3dedf;color:white}
[data-photo] img{width:100%;height:auto;display:block}
[data-photo] span{position:absolute;right:5px;bottom:5px;font:13px/1.7 "Microsoft YaHei",sans-serif;background:#162f40d9;padding:0 7px}
[data-photo]:hover span{background:var(--red)}[data-photo]:focus-visible,#viewer button:focus-visible{outline:3px solid #d89743;outline-offset:3px}
html.viewing{overflow:hidden}
#viewer{margin:0;padding:0;width:100vw;height:100vh;height:100dvh;max-width:none;max-height:none;background:#112330;color:var(--paper);border:0;overscroll-behavior:contain}
#viewer[open]{display:grid;grid-template-rows:auto minmax(0,1fr) auto}
#viewer .toolbar{display:flex;gap:8px;align-items:center;padding:10px}
#viewer .toolbar button{font:14px/1.5 "Microsoft YaHei",sans-serif;color:inherit;border:1px solid #628192;background:#233d4d;padding:8px;min-width:44px;min-height:44px;cursor:pointer}
#viewer .toolbar button:hover{background:#436a80}
#viewer .toolbar #closePic{margin-left:auto;background:var(--red);border-color:#e99b7f}
#viewer .toolbar #closePic:hover{background:#bf5138}
#stage{overflow:auto;display:flex;overscroll-behavior:contain}
#stage img{display:block;width:100%;height:100%;object-fit:contain;margin:auto;cursor:zoom-in;flex:none}
#stage.zoomed img{width:max(160%,1280px);height:auto;cursor:zoom-out}
#caption{text-align:center;font-size:14px;line-height:1.5;padding:12px 10px calc(12px + env(safe-area-inset-bottom))}
@media print{[data-photo] span,#viewer{display:none!important}}
.recipe{display:grid;grid-template-columns:232px 1fr;align-items:center;gap:22px;margin:20px 0}.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:4px;padding:6px;border:1px solid #b6ad97;background:#fffdf5}.grid span{padding:4px 1px;background:#eee9dd;color:#28495e;display:flex;justify-content:center;align-items:center;text-align:center;font-size:13px;min-height:52px;line-height:1.5}.grid span:not(:empty){background:#deeaee}.grid .icon{width:27px;height:27px;display:block;margin:0 auto}.artrow{flex-wrap:wrap;gap:17px;justify-content:center;background:#eee9dd;padding:18px 0;margin-bottom:18px}
footer{border-top:1px solid #ae8a58;align-items:flex-start;gap:30px;padding:20px 0 30px;font-size:14px;color:#4c6373}footer p{max-width:790px}
.range{display:inline-block;white-space:nowrap}
#compass .recipe h3{margin-top:0}.recipe h3 .icon{vertical-align:middle;width:31px;height:31px;margin-right:8px}
#compass .grid span:nth-child(5){border:1px solid #c3985f;background:#f7ebd1;font-weight:600}
#compass .minor{margin-top:9px}#compass .home{border-left-color:#526f7f;background:#e8eff1}
#compass .home h4{color:#234b60}
.kit{display:block;max-width:100%;min-inline-size:0}
.kit .minor{margin-top:12px}.kit [hidden]{display:none}
#packet{border-top:1px dashed #b3b9b5;padding-top:13px;margin-top:10px;font-size:15px}
#packet code{display:block;overflow-wrap:anywhere;font-size:14px;line-height:1.55;padding-bottom:12px}
#digest{display:block;width:100%;resize:none;font:14px/1.45 Consolas,monospace;color:#253d4e;border:1px solid #b3b9b5;background:#f8f7ef;padding:8px;overflow-wrap:anywhere;word-break:break-all;height:5.9em}
.down{display:flex;align-items:center;gap:12px;flex-wrap:wrap;color:#4c6373;font-size:14px;margin:11px 0}
.down button,.down a{font:inherit;font-weight:bold;text-decoration:none;color:white;cursor:pointer;border:1px solid var(--red);background:var(--red);padding:9px 15px;line-height:1.4}
.down button{color:var(--blue);background:transparent;border-color:#8ea2a9}
.down button:hover,.down a:hover{background:#2e4f62;color:white}
.down button:focus-visible,.kit textarea:focus-visible{outline:3px solid var(--ochre);outline-offset:3px}
@media(max-width:900px){
 .shell{grid-template-columns:1fr;gap:27px;padding-top:20px}nav{position:static;overflow:visible;max-height:none;padding-bottom:0}.toc{display:grid;grid-template-columns:1fr 1fr;gap:0 16px}nav a{padding:8px 3px}.hero{min-height:310px}.hero>div{padding:36px 9px}
 #saveMode{margin:10px 5px 0}.logo span{display:none}.hero p{max-width:440px}
}
@media(max-width:660px){
 .hero .kicker{letter-spacing:.04em;font-size:12px}.hero h1{font-size:41px}.hero>div{padding:31px 3px}.hero p{font-size:15px}.hero .links{gap:8px}.hero a{font-size:14px;padding:6px 10px}
 .mastnav{gap:12px;font-size:13px}.mastnav a:last-child{display:none}header{padding:10px 0}.logo img{width:24px;height:24px}.logo{gap:5px}
 .shell,footer,header{width:91%}body{font-size:15px}.toc{gap:0 10px}.toc a{font-size:13px;gap:3px}.toc i{min-width:23px;font-size:13px}.toc img{width:19px!important;height:19px!important}
 article,section{padding:29px 0 22px}.headline>.icon{width:43px;height:43px}h2{font-size:26px}h3{font-size:20px}.lead{font-size:18px}
 .recipe,.move,.plan~.move{grid-template-columns:1fr;gap:8px}.grid{width:235px;justify-self:center}.move span:first-of-type{display:none}.plan{float:none;width:100%;max-width:410px;margin:14px auto 20px}
 aside,.trade,.demo{padding:12px 14px}.choices{grid-template-columns:1fr;gap:9px}.amounts{gap:8px;font-size:13px}.stamp label{font-size:14px;gap:7px}.stamp{gap:5px}.stamp img{width:27px;height:27px}
 footer{display:block}.artrow{gap:10px}.artrow img{width:28px;height:28px}.stamp a{font-size:13px}
}
@media(max-width:379px){.toc{grid-template-columns:1fr}.hero h1{font-size:36px}.mastnav a:nth-child(2){display:none}.hero .kicker{letter-spacing:0}.amounts{grid-template-columns:1fr}#digest{height:7.6em}}
@media print{.hero{background:none;color:#1b3342;min-height:0}.hero a,header,nav,.stamp a,footer>a{display:none}.hero p,.hero .kicker{color:inherit;text-shadow:none}.shell{display:block;width:100%;padding:0}aside,.move,.photo,figure,.trade,.demo,.headline,.recipe{break-inside:avoid}article{break-before:page}body{font-size:11pt}}
"""

VIEWER = """<dialog id="viewer" aria-labelledby="caption">
<div class="toolbar">
<button type="button" id="prevPic">上一张</button><button type="button" id="nextPic">下一张</button>
<button type="button" id="zoomPic" aria-pressed="false">放大</button>
<button type="button" id="closePic" autofocus>关闭</button></div>
<div id="stage" tabindex="0"><img id="big" alt=""></div>
<p id="caption" aria-live="polite"></p></dialog>"""


JS = """
(() => {
  'use strict';
  const get=id=>document.getElementById(id);
  function planReturn(){
    const from=Number(get('fromLayer').value), paid=get('protected').checked, hollow=get('hollow').checked;
    const stock=Math.max(0,Math.floor(Number(get('stock').value)||0));
    const onRoad=from-5-(paid?1:0), need=onRoad+(hollow?1:0);
    const next=paid?(from===7?'抵达六层就停下，别直接往五层爬。':'进五层后按测绘仪的读数分段上升。'):'先站稳，主手拿遗物，潜行朝空气右键。确认收到保护提示再上升。';
    const danger=stock<onRoad?'路上还缺 '+(onRoad-stock)+' 件。先去找遗物土，别急着起步。':stock<need?'路上的够了。回家后还得备一件恢复人性。':next;
    get('returnCost').textContent='路上还要 '+onRoad+' 件'+(hollow?'，回家复原另留 1 件':'')+'。'+danger;
  }
  ['fromLayer','stock','protected','hollow'].forEach(k=>get(k).addEventListener('input',planReturn));
  get('fromLayer').addEventListener('change',()=>{get('protected').checked=false;planReturn()});
  planReturn();
  const markers=Array.from(document.querySelectorAll('input[data-seal]'));
  const note=get('saveMode'), key='deepwell.landmark.book.v1';
  const warn=()=>{note.textContent='浏览器没有保存勾选。当前页仍可用，关闭后会清空。'};
  try {
    const items=JSON.parse(localStorage.getItem(key)||'[]');
    if(Array.isArray(items))markers.forEach(el=>{el.checked=items.includes(el.dataset.seal)});
  } catch {warn()}
  function sync(save) {
    let got=[];
    markers.forEach(el=>{
      let id=el.dataset.seal;
      get('tag-'+id).classList.toggle('ink',el.checked);
      if(el.checked)got.push(id);
    });
    get('count').textContent=got.length+' / 7';
    get('bar').value=got.length;
    get('done').textContent=got.length===7?'七种拓片都找到了。再拿一个指南针，就能去工作台合地图。':'还差 '+(7-got.length)+' 种拓片。点目录里的地名，回去找漏掉的那一张。';
    if(save)try{localStorage.setItem(key,JSON.stringify(got))}catch{warn()}
  }
  markers.forEach(el=>el.addEventListener('change',()=>sync(true)));
  sync(false);
  const choose=()=>{
    const held=get('off').value, sneak=get('crouch').value==='yes';
    const outcome=held==='free' ?
      (sneak?'本层野外工坊。':'本层大遗迹的入口路碑。') :
      (held==='paper'?'本层地标入口。':held+'入口。');
    get('directions').textContent='主手拿测线盘，'+(sneak?'按住潜行':'站直')+'朝空气右键，找'+outcome+
      (held==='free'?'':'副手拿纸或拓片时，换个姿势也指向同一个入口。');
  };
  get('off').onchange=choose;get('crouch').onchange=choose;choose();
  const num=id=>Math.max(0,Math.min(9999,Math.trunc(Number(get(id).value)||0)));
  function price(){
    const a=Math.floor(num('fluff')/4),b=Math.floor(num('salt')/2),p=num('pearls'),d=get('owe').checked?2:0;
    const extra=a+b+p-d-8;
    let words=d&&p<2?'先别卖货。还得从村外带回 '+(2-p)+' 颗价值珠，凑齐两颗再去工房还账。':
      (d?'先还掉 2 颗珠。':'')+'织匠给 '+a+' 颗，汤贩给 '+b+' 颗。算上手里的，共 '+(8+extra)+' 颗。'+
      (extra<0?'还差 '+(-extra)+' 颗。再带 '+Math.max(0,-extra*2-num('salt')%2)+' 份骸海盐，就能去找汤贩换够。':extra===0?'刚好够换一块命响之石。记得带上日轮棱晶。':'换完石头还剩 '+extra+' 颗。留一颗给工房，出村前可以用。');
    get('balance').textContent=words;
  }
  ['fluff','salt','pearls','owe'].forEach(id=>get(id).oninput=price);price();
  const toc=Array.from(document.querySelectorAll('.toc a')),anchors=toc.map(a=>get(a.hash.slice(1)));
  function position(){
    let n=0;
    anchors.forEach((target,i)=>{if(target.getBoundingClientRect().top<innerHeight*.33)n=i});
    if(scrollY+innerHeight>=document.documentElement.scrollHeight-2)n=toc.length-1;
    toc.forEach((el,i)=>{
      el.classList.toggle('selected',i===n);
      if(i===n)el.setAttribute('aria-current','location');else el.removeAttribute('aria-current');
    });
  }
  position();window.addEventListener('scroll',position,{passive:true});

  const photos=Array.from(document.querySelectorAll('[data-photo]'));
  if(!photos.length)return;
  const viewer=get('viewer'), stage=get('stage'), big=get('big'), zoom=get('zoomPic');
  let current=0, origin;
  function setZoom(active,x=.5,y=.5){
    stage.classList.toggle('zoomed',active);
    zoom.textContent=active?'适屏':'放大';
    zoom.setAttribute('aria-pressed',String(active));
    stage.scrollLeft=active?x*big.clientWidth-stage.clientWidth/2:0;
    stage.scrollTop=active?y*big.clientHeight-stage.clientHeight/2:0;
  }
  function showPhoto(index){
    current=(index+photos.length)%photos.length;
    const button=photos[current], img=button.querySelector('img');
    setZoom(false);
    big.alt=img.alt;big.src=img.src;
    get('caption').textContent=(current+1)+' / '+photos.length+'　'+button.nextElementSibling.textContent;
  }
  photos.forEach((button,i)=>button.onclick=()=>{
    origin=button;
    showPhoto(i);
    viewer.showModal();
    document.documentElement.classList.add('viewing');
  });
  get('prevPic').hidden=get('nextPic').hidden=photos.length===1;
  get('prevPic').onclick=()=>showPhoto(current-1);
  get('nextPic').onclick=()=>showPhoto(current+1);
  get('closePic').onclick=()=>viewer.close();
  zoom.onclick=()=>setZoom(!stage.classList.contains('zoomed'));
  big.onclick=e=>{
    if(stage.classList.contains('zoomed'))return setZoom(false);
    if(!big.naturalWidth)return;
    const size=big.getBoundingClientRect();
    const scale=Math.min(size.width/big.naturalWidth,size.height/big.naturalHeight);
    setZoom(true,.5+(e.clientX-size.left-size.width/2)/(big.naturalWidth*scale),
                 .5+(e.clientY-size.top-size.height/2)/(big.naturalHeight*scale));
  };
  viewer.onkeydown=e=>{
    if(stage.classList.contains('zoomed'))return;
    if(e.key==='ArrowLeft'||e.key==='ArrowRight'){
      e.preventDefault();
      showPhoto(current+(e.key==='ArrowLeft'?-1:1));
    }
  };
  viewer.onclose=()=>{
    document.documentElement.classList.remove('viewing');
    big.removeAttribute('src');
    origin.focus({preventScroll:true});
  };
})();
"""


def compass():
    source = ROOT / "src/main/resources/data/deepwell/recipes/star_compass.json"
    recipe = json.loads(source.read_text(encoding="utf8"))
    ingredients = {"minecraft:compass": "指南针", "minecraft:copper_ingot": "铜锭",
                   "minecraft:diamond": "钻石", "minecraft:redstone": "红石粉"}
    keys = {key: ingredients[entry["item"]] for key, entry in recipe["key"].items()}
    keys[" "] = ""
    table = "".join(f"<span>{keys[ch]}</span>" for row in recipe["pattern"] for ch in row)
    return f"""
    <section id="compass">
    <div class="kicker">第一次下潜　/　主世界 → 深界一层</div>
    <div class="headline"><h2>第一颗钻石，<span class="range">留给星之罗盘</span></h2>{sprite('star_compass')}</div>
    <p>选好回家时想落脚的地方。站在家门口也行，挑块平整的地面，头顶留空。下潜后主世界不会多出一道门，队友也要自己用罗盘。</p>
    <div class="recipe"><div class="grid" role="img" aria-label="工作台合成星之罗盘。钻石在上，红石粉在下，指南针居中，两侧放铜锭。">{table}</div>
    <div><h3>工作台上摆个十字</h3>
    <p>正中放一个原版指南针，左右各放一块铜锭。上面放一颗钻石，下面放一份红石粉，四角留空。拿走一枚星之罗盘。</p>
    <p class="minor">手头还有一个指南针的话，把同样的配方再摆一次，顶上的钻石换成玻璃，就能做一台力场测绘仪。</p></div></div>
    <h3>先试一次往返，再往深处走</h3>
    {move('主世界 · 星之罗盘', '主手拿罗盘，对着空气右键，直达第一层。如果提示没有安全的出发点，换到一块开阔的平地再试。')}
    {move('深渊 · 记下锚门', '先别走开。记下聊天栏里的返程锚门坐标，尤其是高度 Y。空手右键来时的锚门，看看能不能回到刚才站的地方。')}
    <p><strong>可以约在锚门碰头。</strong>你从家门口出发，同伴从几千格外的矿洞出发，罗盘会把你们送到同一座大穴、同一扇门前。回程时你回家，同伴回矿洞。沿崖走再远，也不会生成另一座大穴。</p>
    <aside class="home"><h4>找不到门，先看看手里拿的是什么</h4>
    <p>在深渊右键星之罗盘，读到的是井心和水平距离。想找回家的门，拿出力场测绘仪，看屏幕上的“门”坐标。按住潜行再右键测绘仪，能翻开游戏内的探窟手册。</p>
    <p>碰到别人的返程点，就照坐标找自己来时的门。要是主世界的落脚处被堵，<strong>主手和副手都要空着</strong>，记得收起副手的盾牌或火把。按住潜行键，右键来时的锚门，试着回到主世界出生点附近。</p></aside>
    <p>第二趟带上镐、梯子和水桶。沿途把落脚台修好，一到五层爬一段就停下来，等负荷降到零再爬。床和重生锚留在家里，放到深渊里使用会爆炸。</p>
    <p class="minor">从旧版接着玩？先备份，用副本试。以前开好的基岩入口还能走，旧区块里的其他井也会保留。想完整走一遍新版大穴，建议新建世界。</p>
    <a href="#start">下一步，找第一层的祈祷骸骨墓坡 ↓</a>
    </section>"""


def intro():
    chart = ["", "纸", "", "祈祷陶片", "指南针", "祈祷陶片", "", "鸣纹碎片", ""]
    table = "".join(f"<span>{x}</span>" for x in chart)
    choices = "".join(f'<option value="{name(k)}">{rubbing(k)}</option>' for k in IDS)
    return f"""
    <section id="start">
    {note('要下六层，先在五层找月纹遗物土', '用刷子取出月纹遗物，在鉴定台上鉴定，就能拿到一级遗物冻海之眼。只有日纹就把鸣纹碎片放在副手再鉴定。下到六层留一件，下到七层留两件。在六、七层起步上升前，主手拿一级或特级遗物，按住潜行朝空气右键消耗。七层回到六层要再用一件。')}
    <p><b>上一版的老路也要重看。</b>导流锚已经失效，旧档同样适用。六层、七层没有提前付过代价，负荷满了或上穿层界都会触发诅咒。六层成骸，七层死亡。上升前先看<a href="#vortex">回程那一页</a>。</p>
    <div class="kicker">到了深渊　/　从测线盘开始</div>
    <div class="headline"><h2>拿张纸，先找一座地标</h2>{sprite('ruin_chart')}</div>
    <p>大穴周围每层各有一处地标、一座机关大厅和一间野外工坊。想去四层找小屋？到巨人之杯，副手拿纸、主手拿盘，朝空气右键。记下聊天栏里那组三维坐标，尤其是 Y。跟着火花走到桥头，再顺着灯往里找。</p>
    <div class="recipe"><div class="grid" aria-label="工作台合成测线盘">{table}</div>
    <div><h3>还没有探窟测线盘？</h3>
    <p>在一层吹赤笛找遗物土，用刷子隔半秒刷一次，刷三下就有两枚祈祷陶片。拿石镐挖一枚鸣纹碎片，再找一个指南针。带九张纸就宽裕了，合盘用一张，副手留一张指路，剩下七张拿去拓印。</p></div></div>
    <fieldset class="demo"><legend>测线盘在找什么？</legend>
    <div class="choices"><label>副手拿什么<select id="off"><option value="paper">纸</option><option value="free">空手</option>{choices}</select></label>
    <label>怎么站<select id="crouch"><option value="no">站直</option><option value="yes">按住潜行</option></select></label></div>
    <output id="directions" aria-live="polite">副手拿纸找本层地标。站直和潜行都指向同一个入口。</output></fieldset>
    <p><strong>进了建筑，先把纸换到主手。</strong>找跟手记页角一样的金边方块，空手点它会说用法，拿一张纸点就能拓印。拿到拓片后稍等片刻，再试这一层的专用操作。要是刚用过台子，等冷却结束再拓。</p>
    <p>副手换成拓片，就能跨层找拓片上的地方。想解机关，先把副手腾空。站直用盘找本层大厅的路碑，潜行用盘找野外工坊。</p>
    {note('到了坐标，眼前却只有岩壁', '区块还没加载时，测线盘只能推算位置。靠近后再测一次。旧存档可能早就生成过这里，升级不会补建房屋。旧遗迹仍能使用，请自己记下坐标，测线盘只认中央大穴的地标。')}
    </section>"""


def installers(folder, *, partial=False):
    """Read actual JAR metadata. The selector never links to another release."""
    import hashlib
    import io
    import tomllib
    import zipfile
    versions = json.loads((ROOT / "ports/versions.json").read_text(encoding="utf8"))
    matrix = {}
    missing = []
    for game, cfg in reversed(versions.items()):
        for loader in ("Fabric", "Forge"):
            fabric = loader == "Fabric"
            number = cfg["loader" if fabric else "forge"]
            if not number:
                continue
            path = folder / f"Made-in-Abyss-{game}-{loader}-{VERSION}.jar"
            if not path.is_file() or path.stat().st_size == 0:
                missing.append(path.name)
                continue
            data = path.read_bytes()
            try:
                with zipfile.ZipFile(io.BytesIO(data)) as jar:
                    if not jar.read("dev/deepwell/Deepwell.class").startswith(bytes.fromhex("CAFEBABE")):
                        raise ValueError(f"Incomplete JAR: {path}")
                    if fabric:
                        meta = json.loads(jar.read("fabric.mod.json"))
                        ok = ("META-INF/mods.toml" not in jar.namelist()
                              and meta["id"] == "deepwell" and meta["version"] == VERSION
                              and meta["depends"]["minecraft"] == f"={game}"
                              and meta["depends"]["java"] == ">=" + str(cfg["java"]))
                    else:
                        meta = tomllib.loads(jar.read("META-INF/mods.toml").decode("utf8"))
                        mod = meta["mods"][0]
                        deps = {v["modId"]: v["versionRange"] for v in meta["dependencies"]["deepwell"]}
                        ok = ("fabric.mod.json" not in jar.namelist()
                              and mod["modId"] == "deepwell" and mod["version"] == VERSION
                              and deps["minecraft"] == f"[{game}]" and number in deps["forge"])
                    if not ok:
                        raise ValueError(f"Unexpected version or loader in {path}")
            except zipfile.BadZipFile:
                if not partial:
                    raise
                missing.append(path.name)
                continue
            matrix.setdefault(game, {})[loader] = {
                "file": path.name, "java": cfg["java"], "loader": number,
                "api": cfg["api"] if fabric else "", "bytes": len(data),
                "sha": hashlib.sha256(data).hexdigest(),
            }
    if missing and not partial:
        raise SystemExit(f"Missing {len(missing)} JAR(s) under {folder}: " + ", ".join(missing))
    count = sum(map(len, matrix.values()))
    if not count or (not partial and count != 32):
        raise SystemExit(f"Unexpected package count: {count}")
    print(f"Inspected {count} JARs / {len(matrix)} Minecraft versions, {len(missing)} not yet built")
    return matrix


def selector(matrix):
    """Plain file links also work when the parent directory has a space or CJK name."""
    if not matrix:
        return ""
    rows = json.dumps(matrix, ensure_ascii=False, separators=(",", ":")).replace("<", "\\u003c")
    return """
    <section id="install">
    <div class="kicker">出发前　/　Fabric · Forge 测试版</div>
    <h2>这台电脑该装哪个包？</h2>
    <p>打开启动器，找到这次要玩的实例，照着上面的版本和加载器选。1.21 和 1.21.1 要分开选。这里只列随手记附带的文件，<strong>并非每个组合都进过游戏实测。</strong></p>
    <fieldset class="demo kit"><legend>从本地文件夹挑一个</legend>
      <div class="choices">
        <label>Minecraft Java 版<select id="game"><option value="">选完整版本号</option></select></label>
        <label>加载器<select id="loader" disabled><option value="">先选游戏版本</option></select></label>
      </div>
      <p class="minor" id="which" aria-live="polite">先将整包解压。手记和“安装包”文件夹要放在一起。</p>
      <div id="packet" hidden>
        <strong id="version"></strong><p id="dependency"></p>
        <div class="down"><a id="jar">下载这个 JAR</a><span id="size"></span></div>
        <code id="filename"></code>
        <label for="digest">SHA-256</label>
        <textarea rows="2" readonly spellcheck="false" id="digest"></textarea>
        <div class="down"><button id="copy" type="button">复制 SHA-256</button><span id="copied" role="status"></span></div>
      </div>
      <noscript>请在本机浏览器里打开手记并允许 JavaScript，或直接在“安装包”文件夹里按版本号和加载器找 JAR。</noscript>
    </fieldset>
    <p class="minor">下载链接指向旁边的本地文件。浏览器拦下了？打开“安装包”文件夹，按上面显示的完整文件名找。只复制选中的 JAR，别把 32 个包一起丢进 mods。</p>
    <h3>第一次玩，先开个小世界</h3>
    <p>退出游戏。把 JAR 放进刚选的实例的 mods 文件夹，移走同模组的旧包。Fabric 还要另装与游戏版本匹配的 Fabric API。联机时，客户端和独立服务端都要装同一组合。</p>
    <p>先新建一个创造世界，在物品栏搜“星之罗盘”和“力场测绘仪”。试着到第一层走一趟，再从原来的锚门回家。两头都走通了，再开生存档。</p>
    <h3>回来接着玩旧档</h3>
    <p>先退出游戏或停服，完整备份存档和配置。保持 Minecraft 小版本、加载器不变，先拿副本试。看到缺数据包或注册项的提示，先退出核对，别覆盖原档。</p>
    <p>旧区块里的井和建筑都保留，缺少的部分不会补建。新生成的地形里也不会再出现第二座大穴。想看完整布局，请新建世界。想退回旧版，就用升级前的备份。别让旧包直接打开玩过新版的存档。</p>
    <a href="#compass">装好了，先做星之罗盘 ↑</a>
    </section>
    <script>
    (() => {
      'use strict';
      const catalog=@@PACKAGES@@, $=id=>document.getElementById(id);
      const game=$('game'), loader=$('loader'), info=$('packet'), a=$('jar'), d=$('digest');
      function clean(){
        info.hidden=true;a.removeAttribute('href');a.removeAttribute('download');
        d.value='';$('copied').textContent='';
      }
      function selectGame(){
        clean();loader.replaceChildren();const version=catalog[game.value];
        const choices=version?Object.keys(version):[];
        loader.disabled=!choices.length;
        loader.add(new Option(choices.length?'对照启动器选择':'先选游戏版本',''));
        for(const choice of choices)loader.add(new Option(choice,choice));
        $('which').textContent=choices.length===1?'本包中 '+game.value+' 只提供 '+choices[0]+' 版。请先核对实例。':
          choices.length?'确认加载器后再下载。Forge 和 Fabric 的文件不能混用。':'先将整包解压。手记和“安装包”文件夹要放在一起。';
      }
      function selectJar(){
        clean();
        const row=catalog[game.value]?.[loader.value];if(!row)return;
        $('version').textContent='MC '+game.value+'　/　Java '+row.java+'　/　'+loader.value+' '+row.loader;
        $('dependency').textContent=row.api?'还要另装 Fabric API '+row.api+'。':'用 Forge 这个实例启动。无需 Fabric API。';
        a.href='安装包/'+row.file;a.download=row.file;
        $('size').textContent=(row.bytes/1048576).toFixed(2)+' MiB';
        $('filename').textContent=row.file;d.value=row.sha;info.hidden=false;
      }
      game.addEventListener('change',selectGame);
      loader.addEventListener('change',selectJar);
      $('copy').addEventListener('click',async()=>{
        const hash=d.value;if(!hash)return;
        let ok=false;
        try{await navigator.clipboard.writeText(hash);ok=true}catch{
          d.focus();d.select();d.setSelectionRange(0,hash.length);
          try{ok=document.execCommand('copy')}catch{}
        }
        if(d.value===hash)$('copied').textContent=ok?'已复制。':'校验值已选中，请按 Ctrl+C 或长按复制。';
      });
      for(const v of Object.keys(catalog))game.add(new Option(v,v));
      game.value=''; selectGame();
    })();
    </script>""".replace("@@PACKAGES@@", rows)


def build(matrix=None):
    content = pages()
    cards, links = [], ['<a href="#compass"><i>✦</i><span>星之罗盘与返程</span></a>',
                        '<a href="#ascent"><i>↥</i><span>回程要几件遗物</span></a>',
                        '<a href="#start"><i>◇</i><span>测线盘与拓印</span></a>']
    for i, k in enumerate(IDS):
        title, gear, text = content[k]
        icon = sprite(k + "_imprint")
        thumb = icon.replace("<img ", f'<img id="tag-{k}" ')
        links.append(f'<a href="#{k}"><i>{NUM[i]}</i><span>{name(k)}</span>{thumb}</a>')
        pic = photos(k, primary=True)
        height = HEIGHT[i] + 1
        y = str(height) if k == "sea" else f"{height-4} 至 {height+4}"
        after = IDS[i+1] if i<6 else "atlas"
        go = "下一层" if i<6 else "去合地图"
        cards.append(f"""
        <article id="{k}"><div class="headline"><div>
        <div class="kicker">深界{NUM[i]}　·　{LANG['biome.deepwell.'+k]}　/　<span class="range">入口 Y {y.replace('-', '−')}</span></div>
        <h2>{name(k)}</h2></div>{sprite(k+'_landmark', True)}</div>
        <div class="facts"><span>找{station(k)}</span><span>{gear}</span></div>
        {pic}<p class="lead">{title}</p>{text}
        <div class="stamp"><label>{icon}<input type="checkbox" data-seal="{k}">收好了{rubbing(k)}</label>
        <a href="#{after}">{go} ↓</a></div></article>""")
    links.append('<a href="#atlas"><i>◇</i><span>七层立体地图</span></a>')
    package_link = '<a href="#install">挑安装包</a>' if matrix else ''
    if matrix:
        links.append('<a href="#install"><i>↓</i><span>挑安装包与升级</span></a>')
    art = uri(ROOT / "wiki-src/art/rim.jpg")
    refs = "　".join(link("https://miabyss.com/"+tail, label) for tail,label in (
        ("story06.html","监视基地"), ("story09.html","大断层"), ("story11.html","四层藏身处"),
        ("comics.html?id=c006","前线基地"), ("story/story03.html","生骸村"), ("story/story05.html","龙鬃螺鸩"), ("story/story06.html","大霞")))
    refs += "　"+link("https://www.takeshobo.co.jp/sp/made-in-abyss/abyss_guide/index.html","竹书房深渊指南")
    refs += "　"+link("https://www.takeshobo.co.jp/book/b10075007.html","第 1 卷 · 大穴")
    refs += "　"+link("https://www.takeshobo.co.jp/book/b10084451.html","第 13 卷 · 深界七层")
    html = f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>七层地标手记 · 来自深渊 {VERSION}</title>
<style>{STYLE.replace('@@RIM@@', art)}</style></head>
<body id="top">
<header><a class="logo" href="#top">{sprite('red_whistle')}来自深渊 <span>MADE IN ABYSS</span></a>
<div class="mastnav">{package_link}<a href="#compass">第一次下潜</a><a href="#index">目录</a><a href="#atlas">合成立体地图</a></div></header>
<div class="hero"><div><div class="kicker">MINECRAFT JAVA　 /　{VERSION}「大穴」　 /　Fabric · Forge 测试版</div>
<h1>七层地标手记</h1>
<p>从哪里出发，都会来到同一座大穴。第一趟先从墓坡带一朵花回来。等你们把路修到四层，再去树屋旁的药圃看看。</p>
<div class="links"><a href="#compass">罗盘配方与返程</a><a href="#ascent">算回程要几件遗物</a><a href="#city">去生骸村换珠子</a><a href="设定对照.html">查设定和出处 ↗</a></div></div></div>
<div class="shell"><nav id="index" aria-label="地标目录"><div class="progress">拓片册 <b id="count">0 / 7</b></div>
<progress id="bar" value="0" max="7" aria-label="已收集的拓片"></progress>
<div class="toc">{''.join(links)}</div>
<p id="saveMode">勾选只记在这台设备的浏览器里，不读取游戏存档。移动文件后可能要重新勾。</p></nav>
<main>{compass()}
<section id="ascent">
<div class="kicker">出发前　/　旧存档也适用</div>
<div class="headline"><h2>包里这几件遗物，够我回来吗？</h2>{sprite('frost_eye')}</div>
<p>想走到第七层，先留出两件写着「一级」或「特级」的遗物。别把准备用来刻白笛的命响之石也算进去。走到五层就折返的话，不需要为越层交遗物。</p>
<fieldset class="demo"><legend>算一趟直接回家的用量</legend>
<div class="choices"><label>现在在哪儿<select id="fromLayer"><option value="7">七层 · 最终之涡</option><option value="6">六层 · 还来之都</option></select></label>
<label>还能用几件<input type="number" min="0" max="99" id="stock" value="2"></label></div>
<label class="debt"><input type="checkbox" id="protected">已收到当前层的保护提示</label>
<label class="debt"><input type="checkbox" id="hollow">已经成骸，打算回家复原</label>
<output id="returnCost" aria-live="polite">七到六、六到五各要一件。离开当前层后保护就会消失。</output></fieldset>
<p>保护只管当前这一层。停下来、退出重进，都不用再付。可别为了捡东西又折回下一层，离开就要重算。六、七层没有保护时，哪怕一直靠停步躲开诅咒，跨界上去的那一步也要付代价。</p>
{note('原作里的绝界行', '竹书房的深渊指南把六层的上升负荷记为丧失人性或死亡，七层为必死。花遗物换一次越层保护、在主世界复原，是这款模组给想回家的探窟者留的办法。')}
</section>
{intro()}{''.join(cards)}
<section id="atlas"><div class="headline"><div><div class="kicker">翻到末页　/　井边的收藏</div><h2>七张拓片，合一座立体地图</h2></div>
{sprite('vortex_atlas',True)}</div>
<div class="artrow">{''.join(sprite(k+'_imprint') for k in IDS)}</div>
<p id="done">核对手里的七种拓片。</p>
<p>工作台里放七种拓片各一张，再加一个指南针，八样东西随便摆。合成会用掉这七张，想留一套作纪念，就在每个台子多拓一次。</p>
<p>进深渊，把地图放在井边，两手空着点它。聊天栏会列出七处地标入口。副手拿纸只查当前层，换成拓片就只查那一层。地图不会把人传过去。往回走时，认自家那扇门还得看力场测绘仪。</p>
{note('一个人也可以只走半程', '七层彼此相通，没有必须盖完的章。收齐拓片，或者只去四层采一把药草，都可以沿原路回家。回到第一层，照力场测绘仪的门坐标，右键来时的锚门。')}
<a href="#index">回目录 ↑</a></section>{selector(matrix)}</main></div>
<footer><div><p>《来自深渊》非官方同人模组。原作中的大穴只有一座，见习赤笛常去第一层。各层 96 格的高度、罗盘直达井口、警报和机关大厅是模组设计。小屋取材于原作的藏身处，织匠和汤贩是模组添加的村民。</p>
<p>原作的第七层已有关于旋涡和感知异常的描写，大穴的底部仍未知。观测崖、拓片、遗物换回程保护都是游戏里的改编。</p>
<p>封面为井口示意插画。手记、图示和拓片册都能离线使用。下列动画官网和竹书房的资料需联网打开。</p><p>{refs}</p></div><a href="#top">回到页首 ↑</a></footer>
{VIEWER if any(' data-photo="' in card for card in cards) else ''}
<script>{JS}</script></body></html>"""
    DEST.mkdir(parents=True, exist_ok=True)
    output = DEST / "七层地标手记.html"
    output.write_text(html, encoding="utf-8", newline="\n")
    print(output, output.stat().st_size, "bytes,", html.count(' data-photo="'), "in-game photos")


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--guide-only", action="store_true", help="Rebuild the guide without the package picker")
    mode.add_argument("--packages", action="store_true", help="Require the full local 32-JAR directory")
    mode.add_argument("--check-packages", action="store_true", help="Check current build outputs only")
    args = parser.parse_args()
    if args.check_packages:
        current = installers(ROOT / "build/ports", partial=True)
        preview = selector(current)
        for choices in current.values():
            for row in choices.values():
                if row["file"] not in preview or row["sha"] not in preview:
                    raise ValueError("Missing picker data")
        print("Package selector data checked in memory. No files written.")
    else:
        folder = DEST / "安装包"
        build(installers(folder) if not args.guide_only and (args.packages or folder.is_dir()) else None)

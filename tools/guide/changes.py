"""The date is the publication date in Beijing. Old downloads are retired.

One entry per release. Sections are the changes in that release, not a
retrospective description of the current game. Internal links point to the
current articles. The short notes on saves cover compatibility exceptions.
"""
from datetime import date
from typing import NamedTuple
import re


class Section(NamedTuple):
    title: str
    lines: tuple[str, ...]


class Change(NamedTuple):
    version: str
    day: str
    title: str
    topic: str
    opening: str
    details: tuple[Section, ...]
    upgrade: str


HISTORY = (
    Change(
        "2.2.0-beta.7", "2027-01-02", "留在村里的人", "生骸村、探窟者交接、遗物出土地点",
        "玩家可以把这一生留在生骸村。交接以后，新探窟者从主世界出发，沿着从前搭的桥回到第六层，还能见到上一代。",
        (
            Section("生骸村", (
                "加入6位[[market/dealers|摊主]]。窗砂收地表的影像，半页收签过名的书，空管收在七层吹响过的探窟笛。每位摊主有一件私藏，可以拿来代替价值珠。",
                "同一支[[market/whistle|苍笛]]到了空管和豁碗手里，开价可能不同。可以在 Wiki 里改动笛子上的两处刻记，试试两人各肯出多少。",
                "书和回想器交出去以后，其他玩家也能在陈列架上翻阅或回看。工具可以在鉴定台刻记，留下持有人、转赠和修复的记录。",
                "市集下方新增[[market/street|下街]]。辘辘指路，瓮肚守锅，绕线拆衣，留声保管名册。打开手绘图按 Tab 换层。[[city/map|Wiki 的村图]]标出了从村门去18处地点的走法。",
                "重开存档时，村子会先等附近的住民加载完，再去找名册上缺席的人，避免同一个人被叫来两次。",
                "伤害同村玩家后，赔款交给受伤的人。绕线弄坏借来的剪刀也得[[market/debt|赔偿]]。欠村子两颗珠子以内可以道歉，每代限一次。",
            )),
            Section("献身与交接", (
                "在眼底可以用两颗心、左眼视野、副手、声音或鉴定和研究的记忆换取价值珠。交出去的能力这一生都无法恢复。",
                "愿意永久留村的玩家可以选择[[vow/bodies|六种身体]]之一，在旅舍开工、换住处、张贴[[vow/errands|委托]]或收取货物。",
                "住民被带回村子时，客户端会一并收到身体和视野的状态。死亡重生也不会拿回卖掉的两颗心。旅舍卧茧被拆掉后，主手留空，低头看脚下，蹲满3秒仍能交接。",
                "新增[[successor|探窟者交接]]。前代留下身体、手艺和纪念品，今后由村庄控制。下一代可以找他谈话、送一件想要的东西。世界、信箱和村债保留。",
                "六层上升受咒的玩家仍能离村，回到主世界后可以消耗高阶遗物恢复。此办法不能解除自愿献身。",
            )),
            Section("探窟与遗物", (
                "二层监视基地新增[[stations/camp|栈铃]]，可切磋和参加十天野外训练。五层伊多前线新增[[stations/ido|潜尺]]，可交样品、比对观察窗记录或挑战耐压装具。两处均可绕行。",
                "遗物的鉴定结果随[[excavation|出土地点]]变化。水、热和声音能帮助判断品级和两种可能的结果。第四层仍能取得返程用的遗物，第五层月纹仍可取得命响之石。",
                "石灯会响应附近的笛声，比较器能读出亮灭。探窟笔记由44页增至54页。",
                "修复 Minecraft 1.21.2 至 1.21.4 的一处崩溃。寄宿兽等生物要先查多远以内有人拿着食物。旧版少了诱食范围这项数值，即使玩家空手经过，服务器也可能崩溃。",
                "修正[[life/forest_rohana|落花黾]]尾光的物品提示。尾光不能照明，可用来合成翠鸣银绑件，或拿两份找织匠换一颗价值珠。",
                "[[cutaway/bridge|大断层的对照图]]可切换5区块和10区块视距。288格深的断崖取自开发时另建的试验井，安装包里的深渊仍高672格。",
            )),
        ),
        "先停服并备份。旧存档沿用原来的层界、井口和债务，已经生成的村子不补挖下街。升级前挖出的遗物仍按旧规则鉴定。交接不可撤销，回退模组版本不能恢复前代，请留好交接前的存档。",
    ),
    Change(
        "2.2.0-beta.6", "2026-12-30", "风车与石灯", "奥斯扩建、石灯探窟帽",
        "本次更新扩建了奥斯，在井口东西两侧增加了可以步行抵达的地点。生物志新增2个条目，现共收录30种可在世界中遇见的生物。",
        (
            Section("新增内容", (
                "奥斯新增星见之丘、可制动的风车、[[rim/wind|缆车]]、瀑布休息所和[[rim/water|西区石阶]]。缆车两站相差27格。",
                "加入[[rim/lamp|石灯探窟帽]]。佩戴时照亮视野，吹响探窟笛可延长照明时间。",
                "加入[[rim/nest|锤嘴鸟巢]]。锤嘴鸟会把玩家交给它的金粒带回空巢。自然生成的巢还藏有1片鸣纹碎片。",
                "加入海带饵。玩家可在石之方舟下方钓岸木鳟，在[[sea/fish|悬湖冰眼]]钓泥草鲳。瀑布休息所的探窟锅和锤嘴鸟头骨可分别用于[[rim/kitchen|煮汤]]和[[rim/skull|煎烤]]。",
                "第三层的弱者之道增加了通往果洞的[[fault/roots|绳井]]。第四层隐居小屋后方增加了温泉和[[life/goblets_springfish|温泉里的小鱼]]。",
                "第五层伊多前线增加玻璃廊和[[sea/crystal|旧祭祀场]]。祭祀场残片能长出结晶，比较器可读取生长阶段。",
                "第六层加入[[city/map|生骸村手绘图]]，村外增加[[city/towers|最后的钟塔、最最后的钟塔和尽头大草原]]。探窟队营地附近的旧行囊内有回想器。",
                "第七层加入[[vortex/current|光之潮流]]和[[life/vortex_tidebird|光流中的鸟影]]。鸟群会在受伤的玩家上空盘旋。新增的[[vortex/care|探窟敷料]]可用于自己或其他玩家。",
            )),
            Section("更改", (
                "星之罗盘在第一层增加了浸水观察功能。",
                "调节镜片可用于手持望远镜和监视基地的[[forest/lens|固定望远镜]]。后者一次最多记录3种生物。",
                "生物志按所在层编排，旧版记录列在“旧档附录”中。",
            )),
            Section("修复", (
                "修复了Fabric 1.19和1.19.1渲染探窟帽和护甲时可能导致客户端崩溃的问题。",
                "修复了部分遗物土被树枝或石道覆盖的问题。",
                "修复了尽头大草原部分石柱悬空的问题。",
                "修复了从生物志目录无法翻到温泉小鱼和光流中的鸟影的问题。",
            )),
            Section("已知问题", (
                "Forge 1.20.1的多名玩家同时连接服务器时可能超时。可以[[install/forge|错开登录或从主菜单重连]]。",
            )),
        ),
        "已生成的区块不会补建风车、钟塔等结构。在Fabric 1.20.4中从Beta 5升级的测试存档保留了村民研究记录和已生效的第七层上升保护。",
    ),
    Change(
        "2.2.0-beta.5", "2026-12-28", "探窟纪行", "白笛与下潜舱",
        "本次更新加入了从伊多前线出发的下潜舱。玩家第一次到达第五层时就能制作白笛。",
        (
            Section("新增内容", (
                "加入21种生物，野外与据点可遇见的生物由7种增至28种。",
                "第一层加入树居化石群和埋葬塔。第二层加入监视基地升降吊笼，天上瀑布的水流可将玩家向上推。",
                "第三层上升负荷产生的幻觉包括向下沉的传报船。第四层平蔓的水盆会起雾，花园中有拟态的虫群。",
                "加入[[sea/dive|下潜舱]]，每次可搭乘1至4人。启动者须持有自己的白笛。",
                "第六层加入铁雨和拟水。生骸村增加旅舍、号角及清算机制。第七层涡道会引起感觉反相。",
            )),
            Section("更改", (
                "遗物鉴定台增加了[[sea/whistle|制作白笛]]的功能。制作时消耗命响之石，保留黑笛。生骸村工房也可刻笛和打磨白笛。",
            )),
            Section("修复", (
                "修复了部分游戏版本中玩家无法登上下潜舱的问题。",
                "修复了部分Fabric独立服上两名玩家同时首次登录时断开连接的问题。",
            )),
        ),
        "旧存档中没有祭坛的伊多前线无法启动下潜舱。自行挖掘通道仍可进入第六层。",
    ),
    Change(
        "2.2.0-beta.4", "2026-12-27", "大穴", "世界生成、浅层难度",
        "从此版本起，每个新世界只生成一座大穴。不同玩家在主世界的出发点不影响井口位置。",
        (
            Section("世界生成", (
                "修复了每隔176格重复生成整座深渊的问题。每层保留一处主地标，井壁的横穴长短不一。",
                "移除了重复生成的小神殿。[[excavation|遗物土]]直接露在地表。",
            )),
            Section("难度调整", (
                "第一层的警戒石只发出声音。降低了刺丛和跳风苔对移动的影响。",
                "[[life/rim_crimsonjaw|赤红裂口蛇]]偶尔出现在第一层底部，受到攻击才会反击。第三层的个体仍会主动攻击。",
                "第二层的警戒石最多惊动1只看得见触发者的泣尸鸟。",
            )),
        ),
        "旧区块保留原来的井和建筑。新旧区块交界处可能出现断路。身处旧井的玩家仍可使用来时的门返回主世界。",
    ),
    Change(
        "2.2.0-beta.3", "2026-12-27", "还原篇", "深层诅咒、移除导流锚",
        "本次更新重做了第六、七层的上升负荷。新版规则也适用于旧存档。",
        (
            Section("新增内容", (
                "加入[[life/city_turbinid|龙鬃螺鸩]]、大霞和赤红裂口蛇。龙鬃螺鸩与同类相撞会震落毒鳞。",
                "第六层新增丛生旧都。第七层的主地标改为观测崖。",
            )),
            Section("上升负荷", (
                "第六层和第七层可在上升前主动消耗1件一级或特级遗物。[[climb/protection|保护]]仅对使用者所在层生效。",
                "无保护时，触发诅咒或向上越层会使第六层玩家成骸，第七层玩家死亡。成骸者可在主世界另用1件同级遗物恢复人性。",
            )),
            Section("移除与停用", (
                "停用两种导流锚。已放置的导流锚不再改变力场，拆除后可回收铜锭。",
                "8个原创首领、召唤仪式和相关奖励退出常规玩法。旧物品和图鉴记录继续保留。",
            )),
        ),
        "在第六层或第七层下线的玩家，升级后在原地检查返程物资。背包里的遗物不会自动消耗。",
    ),
    Change(
        "2.2.0-beta.2", "2026-12-27", "星之罗盘", "更换深渊入口",
        "本次更新以星之罗盘取代基岩钻。进入深渊不再需要挖到主世界底部。",
        (
            Section("更改", (
                "在主世界使用[[finds/star_compass|星之罗盘]]可直接进入第一层。罗盘可重复使用，出发点的方块保持原样。",
                "星之罗盘在深渊中指向井心。返程门按玩家分别记录出发点，多人可以共用一扇门。",
                "原出发点被堵时，返程门会寻找附近的安全位置。若没有落脚处，可选择返回主世界出生点附近。",
            )),
        ),
        "旧基岩钻首次对空使用时会转换为星之罗盘。旧门仍可使用。原开门者或管理员可手持罗盘，潜行对主世界的旧门按使用键，恢复原来的基岩。",
    ),
    Change(
        "2.2.0-beta.1", "2026-12-27", "七层地标与生骸村", "地标、拓片、村内交易",
        "这是2.2.0的第一个测试版。七层各增加一处可拓印的主地标，集齐7种拓片可以合成七层立体地图。",
        (
            Section("新增内容", (
                "第一层的祈祷骸骨墓坡可献花。第二层的监视基地设有望远镜。第三层的悬壁船骸有可将断崖丝搓成探窟绳的绞盘。",
                "第四层加入娜娜奇的隐居小屋和药圃。净棘兰叶可在诊疗台解除中毒。",
                "第五层加入伊多前线。此版本中，黑笛可用于在祭坛获取第六层村口的坐标。",
                "第六层加入[[city/village|生骸村]]、织匠、汤贩和白笛工房。伤害摊主的玩家须支付赔偿。",
                "第七层加入星瞳遗址。该地标在Beta 3中被观测崖取代。",
            )),
        ),
        "此版本用测线盘定位地标需要副手持纸。当前版本可直接空出副手，站立和潜行分别定位两处地点。详见[[atlas|地标与拓片]]。",
    ),
)


def history_for(version):
    """Reject a release with a missing or duplicated beta entry before packaging."""
    numbers = [row.version for row in HISTORY]
    if not numbers or numbers[0] != version or len(set(numbers)) != len(numbers):
        raise ValueError(f"Check the latest changelog entry and duplicate versions for {version}")
    previous = date.max
    expected = {}
    for row in HISTORY:
        day = date.fromisoformat(row.day)
        fields = [row.title, row.topic, row.opening, row.upgrade]
        for group in row.details:
            if not group.lines or not group.title.strip():
                raise ValueError(f"Empty section for {row.version}")
            fields.extend(group.lines)
        if day > previous or not row.details or not all(value.strip() for value in fields):
            raise ValueError(f"Missing notes or invalid date order for {row.version}")
        previous = day
        match = re.fullmatch(r"(\d+\.\d+\.\d+)(?:-beta\.([1-9]\d*))?", row.version)
        if not match:
            raise ValueError(f"Invalid guide version {row.version}")
        if match[2]:
            base, index = match[1], int(match[2])
            if expected.get(base, index) != index:
                raise ValueError(f"Missing or unordered beta before {row.version}")
            expected[base] = index - 1
    if any(expected.values()):
        raise ValueError("Keep the earlier beta entries in the Wiki")
    return HISTORY

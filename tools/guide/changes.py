"""Player-facing release history, newest first. Dates use the Beijing calendar.

Archive the text here, not the asset URLs. Old release attachments are retired.
In the notes, [[page/stop|title]] always points to a route in the current guide.
"""
from datetime import date
from typing import NamedTuple
import re


class Change(NamedTuple):
    version: str
    day: str
    title: str
    topic: str
    opening: str
    details: tuple[str, ...]
    upgrade: str


HISTORY = (
    Change(
        "2.2.0-beta.6", "2026-12-30", "风车与石灯", "奥斯新路",
        "这次从星纹门出发，面朝大穴，左右都有路了。往左过桥去星见之丘，往右下石阶到泉边。想先去吊篮挖遗物，还是走两盏灯之间的老路。",
        (
            "爬进风车给它刹车，逛完再[[rim/wind|搭缆车回到星纹门]]。去西区时，记得把星之罗盘浸进泉水。天黑了，戴上石灯探窟帽，转头就能照亮脚边的路。",
            "拿一颗金粒[[rim/nest|跟锤嘴鸟找巢]]，再去[[rim/water|石之方舟下钓岸木鳟]]。把鱼带到瀑布边，和永恒香果一起煮一锅[[rim/kitchen|莉可汤]]。留下的鱼肝还能熏。",
            "二层在监视基地[[forest/lens|拿调节镜片点望远镜]]，一次最多记下三种生物。三层沿[[fault/roots|根下绳井]]爬到果洞。四层到小屋后面[[goblets/spring|泡温泉]]，五层在[[sea/fish|悬湖冰眼钓鱼]]，再去[[sea/crystal|旧祭祀场采结晶]]。底下的残片留着，晶体还会再长。",
            "在生骸村拿一张纸[[city/map|请人画地图]]。出村后沿铜线过[[city/towers|两座钟塔]]，走到花田边的营地。七层和同伴走散了，沿光带找岩棚，[[vortex/care|循着鸟影去接人]]。",
            "生物志里多了温泉小鱼和光流中的鸟影，能遇到的生物从 28 种增至 30 种。旧存档也能从目录翻到这两页。",
            "修复了 Fabric 1.19 和 1.19.1 渲染探窟帽及护甲时的崩溃。还修了部分遗物土被树枝和石道盖住、六层草原石柱悬空的问题。",
            "Wiki 增加了每个 Beta 的更新日志。在生物志里找锤嘴鸟、温泉小鱼等生物，点地点就能翻到对应的路线。",
            "用 1.20.1 Forge 做双人测试时碰到了登录超时。先让一个人进去，另一人稍后再连。已经断开的，可以试试[[install|从主菜单重连]]。",
        ),
        "用 1.20.4 Fabric 从 Beta 5 升级实测，生骸村居民的研究记录还在。七层出发前已献过遗物的，换包后保护仍在，到了六层再用第二件。已经探过的奥斯和生骸村不会自动翻修。想走完新路线，建议保留旧档，另开新世界。",
    ),
    Change(
        "2.2.0-beta.5", "2026-12-28", "探窟纪行", "白笛下潜",
        "白笛挪到了五层。到前线基地之前，把命响之石留在自己身上。刻好笛子就能从祭坛下潜，最多四个人同乘一舱。",
        (
            "吊篮下可以去树居化石群和墓坡。二层监视基地添了吊笼，天上瀑布会把人往上送。三层爬绳时看见往下沉的传报船，可能只有你看得见。",
            "四层的花园里有拟态的虫群。六层能用石灯辨认拟水，生骸村添了旅舍、号角和清算。七层的涡道会扰乱方向。",
            "新增 21 个生物条目，当时能遇到的共有 28 种。修复了部分版本无法登舱，以及部分 Fabric 独立服上两人同时首次登录会掉线的问题。",
        ),
        "旧攻略让人去六层村里刻白笛。现在请先在[[sea|五层刻好自己的白笛]]。同伴可以搭你的舱，回来时各人仍得自己献遗物。",
    ),
    Change(
        "2.2.0-beta.4", "2026-12-27", "大穴", "只留一口井",
        "从这一版起，新地形里只有一座大穴。一个人从家门口下井，另一个人从几千格外的海边来，也会在同一座井口碰头。",
        (
            "修正每隔 176 格重复生成整座深渊的问题。七层各有一处主地标，沿岩壁分出不同长度的横穴。重复的小神殿也撤了，遗物土直接露在地表。",
            "一层警戒石只响，刺丛会绊脚。赤红裂口蛇偶尔游到一层底部，放它过去就好。到了三层，才要当心它主动扑上来。",
        ),
        "旧区块里已经生成的井和玩家建筑不会被抹掉。从以前的偏井下线，先找来时的门回家。[[cutaway|看新版井心的实测剖面]]。",
    ),
    Change(
        "2.2.0-beta.3", "2026-12-27", "还原篇", "深层返程",
        "这一版改了回家的代价。从七层回到五层，七层出发前要用一件一级或特级遗物。到了六层先停下，再用第二件。放在背包里不会自动替你挡。",
        (
            "没有保护时，一旦上升触发诅咒或越过上方层界，七层会死亡，六层会成骸。成骸后回到主世界还要再用一件才能恢复。",
            "六层加入丛生旧都和龙鬃螺鸩。看见两只在空中相撞，赶紧躲到石檐下。大霞和大断层的赤红裂口蛇也在这一版登场。",
            "两种导流锚都已失效，旧档里的铜座拆下能回收铜锭。八个原创首领、召唤仪式和相关奖励退出常规玩法，旧档登记保留。",
        ),
        "这条规则对新旧存档都生效。在深层下线的玩家，回来先别爬梯。打开[[climb|返程说明]]，按人数清点遗物。",
    ),
    Change(
        "2.2.0-beta.2", "2026-12-27", "星之罗盘", "换了入口",
        "基岩钻退出了。站在主世界想回来的地方，主手拿星之罗盘，朝空处右键。脚下的地面和基岩都会留在原处。",
        (
            "返程点改成每人单独记录。两个人可以从同一扇门离开，分别回到自己的出发地。",
            "在深渊里，星之罗盘指向井心。要回家，还得自己走回入口。原来的落脚处被堵时，门会先找附近的安全位置。",
        ),
        "旧钻具第一次朝空气使用会换成罗盘。旧门仍能用，等所有人都回来再封门。[[kit|看星之罗盘配方和第一次往返]]。",
    ),
    Change(
        "2.2.0-beta.1", "2026-12-27", "七层地标与生骸村", "七层地标",
        "七层第一次有了贯穿全程的拓片路线。带一叠纸出发，每层拓一张，回家就能把七张拼成一座立体大穴。",
        (
            "从祈祷骸骨墓坡、监视基地到悬壁船骸，一路能献花、望远、搓绳。四层遇到穿弹兽中毒，可以去娜娜奇的隐居小屋采叶解毒。",
            "五层有前线基地。六层的生骸村可以找织匠和汤贩换货，伤了摊主要赔偿。七层当时的终点叫星瞳遗址，后来换成了观测崖。",
        ),
        "当时要副手拿纸找地标，如今用测线盘时请腾空副手。站直找主地标，潜行找另一处。[[rim|从第一层开始走]]。",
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
        fields = (row.title, row.topic, row.opening, row.upgrade, *row.details)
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

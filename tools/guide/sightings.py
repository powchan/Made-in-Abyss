"""Player-facing directions to the 30 encounters. These describe this mod.

The anchor and approach come from Niches, Habitat, VillageWalk, Transect and
the two landmark trails in HabitatTests. No absolute X or Z is portable.
"""
# key -> (chapter or stop to open, short name for the route, detail to look for)
LOOKOUTS = {
    "rim_hammerbeak": ("rim/nest", "瀑布休息所", "背对水帘，先在矮树上找草窝。把鸟引到开阔处再递金粒，免得它被树叶挡住。头一回翻野巢，记得摸摸草底。"),
    "rim_gankimasu": ("rim/water", "石之方舟", "从吊篮往井心走，沿左边石阶下到 Y 215。先从岸上记一笔，别急着跳下水。墓坡的泉里也能找到它。"),
    "rim_gokouge": ("rim", "墓坡", "从泉眼绕回墓坡的标记，看另一边亮丝下的地面。离丝还有十来格就停，蹲下来观察。"),
    "rim_sakawatari": ("rim", "奥斯吊架", "站在吊架高处向井口上方看。没等到也不用守着，六层探窟队营地上空还有一次机会。"),
    "forest_inbyo": ("forest/lens", "监视基地", "乘吊笼到高处，带着生物志点阳台上的望远镜。镜筒对着远枝，镜片前别搭方块。"),
    "forest_rohana": ("forest", "天上瀑布", "沿水柱下到 Y 111 左右，站在水柱侧面，看水面上方发亮的尾巴。"),
    "forest_ottobasu": ("forest", "天上瀑布", "在瀑布下游留一段干燥的岸。看见水面有亮尾巴，再把准星移到它下面两三格。"),
    "forest_carrion": ("forest", "天上瀑布", "从卡住的飞船沿高枝找干草和白骨，隔一座树冠回头看。贴着巢等反而不容易见到。"),
    "fault_neritantan": ("fault/roots", "弱者之道", "沿树根下的红果找矮洞，跟洞口隔几格。先用果子把小家伙引出来，换生物志对准一只。"),
    "fault_amakagame": ("fault", "弱者之道", "走到横穴里有一片杯口的岔路，先看边上有没有小东西往杯口爬，再看哪一只已经不动了。"),
    "fault_madokajack": ("fault", "悬壁船骸", "从甲板看船边的干草堆，也可以退到横穴的亮窗向外看。它扑下来的时候，靠墙等它拉高再记。"),
    "rim_crimsonjaw": ("fault", "大断层", "想专程找它，选三层朝向大穴的岩窗。别在一层吊篮下等，那里的大蛇很少，还得你先招惹它才还手。"),
    "goblets_springfish": ("goblets/spring", "小屋后面的温泉", "把海带收起来，等三秒，留意血条有没有往回涨。中了毒先拿净棘兰叶到小屋的诊疗台解毒。"),
    "vortex_tidebird": ("vortex/current", "光之潮流", "站在 Y −338 的岔路口，沿光带望向有水的骨棚。有几只鸟一直绕着同一处飞，就往它们底下找。"),
    "goblets_orbpiercer": ("goblets", "不屈之花的花园", "从花园找冒白汽的水盆。你和同伴都先退到离盆沿二十二至三十格的岸上。别堵住冒气的孔，孔上也得有水。"),
    "goblets_takeguma": ("goblets", "不屈之花的花园", "在行囊附近找长苔的坡地，沿花带往外走一段再回头看。它背上的水菇远远就能认出来。"),
    "goblets_onitsuchibashi": ("goblets", "不屈之花的花园", "认准高处放黑蛋的巢。退回低一点的石头上，朝巢旁边的枝条看，留着巢再来。"),
    "goblets_kuongatari": ("goblets", "不屈之花的花园", "四层花园和六层的草原都能遇见。先退到花带外的石地，留出跑回去的路。两个人来时，一个踩进拟态花丛，另一个在石路上拿生物志观察。"),
    "sea_edusan": ("sea", "悬湖冰缘", "从冰缘朝下看，宽鳍常从鱼群下方掠过。前线基地的深水里也有机会碰上。"),
    "sea_hamashirama": ("sea/fish", "悬湖冰缘", "从冰缝斜着看 Y −136 左右的水。先用生物志，再考虑抓鱼。别在水里挨它喷出的墨汁。"),
    "sea_kassyogashira": ("sea", "悬湖下方", "沿冰缘往下找 Y −169 附近的砂岩滩。看见颜色不一样的沙地先停，隔十几格看沙面上伸出的尾巴。"),
    "city_mizoujack": ("city", "旧都热泉", "从放行囊的石廊望向热泉。找带蛋的窝，留在靠廊的一侧等它在泉边走动。"),
    "city_daiokaburi": ("city", "旧都热泉", "进入拱廊后往柱脚和石滩之间看。先拿生物志，等它抬头再决定要不要换水菇。"),
    "city_local": ("city/map", "生骸村", "沿街走到食堂和工房之间，找在街上来回走的生骸。看它们拐进哪间屋子，走丢了也能认路。"),
    "city_weaver": ("city/map", "生骸村", "到广场找两边的摊位。摊主愿意收软绒或断崖丝，就找对人了。退几步再用生物志。"),
    "city_cook": ("city/map", "生骸村", "站在摊前空手问价。听见收骸海盐和蛋，退到街心，从摊位开口看过去。"),
    "city_mist": ("city", "生骸村", "在村口号角处，向长廊外遥望。只想记下来，用不着吹号把它领进村。"),
    "city_turbinid": ("city", "不归之都下部", "在 Y −256 以下，找一处朝向井心的断崖。从檐下望向空中，同时能看见两只的话，稍等片刻，看它们会不会互相冲过去。"),
    "city_yadone": ("city/towers", "探窟队营地", "照着热泉行囊给出的坐标找到几顶帐篷，放低视线看布边。在渡界鸟靠近前把碗拿到手边。"),
    "vortex_abductor": ("vortex", "旋涡骨脊", "跟着骨脊走，观察下一个弯上方的空气。提前找一块能切断视线的实墙，不要为了追它往上爬。"),
}

# 多版本构建与复测

这里是 [Made in Abyss](../README.md) 的发行构建入口。只想游玩时，直接用 [Wiki 选包](https://powchan.github.io/made-in-abyss/wiki/#install)。每个游戏实例只安装一个匹配的模组 JAR。请按 [兼容表](../COMPATIBILITY.md) 选择 Java 和依赖。

## 本次验证分几步

1. 先运行根目录的 `gradlew.bat test runGameTest` 和 `python -X utf8 ports/test_build.py`。前者在 1.20.4 Fabric 开发环境检查玩法，后者检查发行包在编译中断时能否保住上一次成功构建的文件。
2. 用下面的脚本构建发行包，逐个查元数据与数据内容。再启动对应版本的游戏客户端和独立服。测试完成后，`catalog.py` 会读取相同 SHA-256 的运行记录和已关闭的测试存档。
3. 另做第一趟探窟、六七层回程、多人、迁移和性能等专项。文中的「测试世界」都从本项目缓存下的空目录开始。不要把日常游玩的存档移到这个位置。

## 构建一个版本

在项目根目录运行。发行验证使用 Windows x64、Python 3.11、完整的 JDK 17 和 JDK 21。请启用 Python 断言。图片像素核对另用 Pillow。建议使用没有空格的短工作目录，确保 Windows 可以创建深层文件。先把 `JAVA17_HOME`、`JAVA21_HOME` 指向相应 JDK。如果仅构建一个版本，也可以用 `JAVA_HOME` 指定该版本的 JDK。

```powershell
python -X utf8 ports/build.py forge 1.20.1
python -X utf8 ports/build.py fabric 1.20.1
```

成品在 `build/ports/`，例如 `Made-in-Abyss-1.20.1-Forge-2.2.0-beta.6.jar`。同一条命令可追加多个游戏版本。MC 1.20.5 和 1.21.2 只提供 Fabric。版本参数按 [versions.json](versions.json) 精确匹配。

- 首次运行读取 Mojang 版本元数据、游戏库、Forge 安装器或 Fabric 运行库、Yarn 和映射工具，校验下载内容后写入 `.cache/matrix`。旧版完整 Fabric API 从 Modrinth 获取。网络中断后可重试，已校验的文件会复用。用 `DEEPWELL_FETCH_THREADS` 控制并发下载数。
- `python ports/fetch.py 1.20.4` 准备两种加载器的构建依赖。随后可用 `python ports/build.py forge 1.20.4 --offline` 或 `python ports/build.py fabric 1.20.4 --offline` 复用本地依赖。运行客户端前还需要下方的资源准备步骤。
- `--compile` 只检查编译。运行验证前请进行完整构建。变更加载器或映射版本时请使用新的工作副本，避免旧的本地映射缓存影响结果。
- `src/main` 是 1.20.4 Fabric 开发源码。根目录的 Gradle 用于基础版本和 GameTest。发行包由上述脚本从同一套玩法和资源生成，支持的游戏版本、元数据、重映射和打包方式随加载器调整。

## 从源码到发布包

1. `fetch.py`、`toolchain.py` 与 `mappings.py` 处理公开依赖、安装器步骤和本地编译映射。游戏程序和中间 JAR 只留在本地缓存。
2. `prepare.py` 与 `legacy.py`、`modern.py`、`evolution.py` 按版本调整 API。Forge 使用 `forge_sources.py` 和 `forge/` 的注册、事件、网络、界面适配。生成的 Java 文件只用于构建和排错，改动应回到共用源码或适配脚本。
3. `build.py` 用匹配的 JDK 编译，重映射到运行环境。`bundle.py` 与 `port_data.py` 处理维度、配方、战利品、物品模型等资源。最终只装入本模组类和资源。原版、加载器、Fabric API 和测试驱动均不放入成品。
4. 构建全部版本后运行 `python ports/parity.py`。这个检查器直接读取发行包，按各版配方、解锁条件和模型的数据格式解析，对比 1.20.4 Fabric。它还会比对 635 张战利品表、48 个标签文件，检查新版本的装备修理标签、模型贴图和中英文名称、消息占位符。独立服测试另外验证 1.19 系列补入的刷子配方。
5. 在不同的 Git 换行设置下，源码重建的 JAR 可能有不同的 SHA-256。下载验真时按发布页的 SHA-256 对比整个文件。开发中可运行 `python ports/compare_jars.py 发布包路径 重建包路径` 对比每个条目，单独统计文本换行差异。Java 类和二进制资源必须完全一致。

## 在隔离环境运行

运行实机测试需要正常的桌面图形环境与足够的内存。每次都创建新的测试目录，无需传入游戏账号、启动器目录或现有存档。客户端使用本地测试身份，日志里可能有 Realms 和认证服务的联网提示。核验脚本单独记录这些提示和异常诊断。测试长时间运行时请查看 `.cache/matrix/play`、`dedicated` 或 `suite` 内的输出。

```powershell
python ports/runtime.py 1.20.1
python ports/verify.py client 1.20.1 --loader both
```

在 MC 1.21.3 Forge 上，请先运行 `python ports/client_control.py`。它只加载一个关闭标题画面的监听器，无贴图和模组内容。核验脚本仅在这个对照实例能复现相同的 Forge 牛奶桶模型与三条材质路径、Forge 文件校验值也一致时，才将此提示记录为 `loader_control`。其它贴图诊断仍会使检查失败。

`runtime.py` 下载游戏资源和 Fabric Loader 所需的运行库。资源缓存默认是项目下的 `.cache/gradle/caches/fabric-loom/assets`，也可设置 `GRADLE_USER_HOME`。独立服仅测试 Fabric 时可以使用 `python ports/runtime.py 1.20.1 --no-assets`。

先阅读 [Minecraft EULA](https://aka.ms/MinecraftEULA)。**只有已同意条款的人才能使用下列命令中的 `--eula-agreed`**。此参数仅在当次新建的本地独立服测试目录内记录同意。测试监听回环地址，使用临时端口，测试完毕即关闭。以下命令以已经构建的版本为例。

```powershell
python ports/verify.py server 1.20.1 --loader both --eula-agreed
python ports/verify.py clean 1.20.1 --loader forge --eula-agreed
```

| 模式 | 验证内容 |
| --- | --- |
| `client` | 实际 JAR、客户端与内置服务器，检查星之罗盘、手册、自然力场、七层连续下落、保存后重新进入与返程 |
| `server` | 独立服连续启动两次，检查注册项、实体、配方、旧方块失效、两个独立玩家 ID 的入口与图鉴、历史试炼记录和传报船物品 |
| `both` | 针对每个指定的加载器依次运行独立服和客户端测试 |
| `clean` | 独立服只加载模组和必要依赖，通过控制台放置两枚不同高度的旧方块，关服重启后复查 |
| `load` | 1.20.4 独立服复查 4,096 枚旧锚，核对力场与逐点计算结果一致，记录查询耗时 |

测试驱动单独编译。客户端测试会准备工具、移动角色、设置落水点并截图，关卡结果由游戏实际计算。服务端双 ID 测试检查存档记录，双人操作场景另见下节。报告写入 `.cache/matrix/reports`，按游戏版本、加载器、测试类型和成品 SHA-256 区分。

## 指定路线和操作的回归

`natural_check.py` 默认使用 1.20.4 Fabric，加 `--forge` 切到 1.20.1 Forge。每次只选一项。下列命令需先构建相应发行包，并用 `runtime.py` 准备资源。使用 Pillow 的对照会剔除书页外侧的动画区域。新建存档时保持默认游戏资源，测试角色使用临时本地身份。

| 命令（在项目根目录执行） | 测试重点 |
| --- | --- |
| `python ports/guide_check.py` | 中英文分别打开 44 页，逐行测实际字宽，点击目录进入第五层 |
| `python ports/natural_check.py` | 生成地形、吊篮、个人白笛、载人下潜、到生骸村的石道、声音、生物志、逆流瀑布 |
| `python ports/natural_check.py --red` | 无甲开自然刷怪，沿吊篮到草地，刷两块土、挖两块矿，回家鉴定并做测线盘。清点余料后另放一座展台，检查照明，再用第二只罗盘进井试夜视并返回 |
| `python ports/natural_check.py --grove --forge` | 从吊篮到树居化石群，再回吊篮 |
| `python ports/natural_check.py --burial --forge` | 两段台阶到埋葬塔下部，在壁龛前刷土，再走上来 |
| `python ports/natural_check.py --ride --forge` | 二层吊笼往返、负荷、望远镜、白箱 |
| `python ports/natural_check.py --vision` | 三层绳上升起的幻觉，休息后消退 |
| `python ports/natural_check.py --water --forge` | 验水，回收空瓶，比较误饮后的状态 |
| `python ports/natural_check.py --through --forge` | 预先给绳、圆石、铁斧、测绘仪和两件遗物，从井口搭桥下到 Y −376，分别付出上行代价，爬回井口 |
| `python ports/natural_check.py --memory` | 取得回想器，记录后在深渊和主世界回放，对照地形像素 |
| `python ports/natural_check.py --post` | 放飞受阻、成功后重启、仅收件一次 |
| `python ports/natural_check.py --hollow --forge` | 成骸、护甲、重载及回到主世界后的恢复 |
| `python ports/natural_check.py --rivals` | 两只龙鬃螺鸩摆位后的领地冲突和毒鳞 |
| `python ports/natural_check.py --shell --forge` | 大王卵蜥成长、体积与渲染一致，预警、咬伤、喂食后的反应 |
| `python ports/natural_check.py --swoop` | 渡界鸟叼走寄宿兽，区别已命名的个体 |
| `python ports/rim_check.py 1.20.4 fabric` | 一层 Y 199 有照明的 3 × 5 × 3 围栏内观察赤红裂口蛇，再空手引出反击，先不穿护甲用铁剑，再穿下界合金套用下界合金剑。另一组参数为 `1.20.1 forge` |
| `python ports/meal_check.py 1.21.4 fabric` | 在饥饿值已满时逐碗吃六种料理，核对计时效果和返还的碗，比较两端记录 |
| `python ports/bell_check.py 1.19.3 fabric` | 首乘者在客户端与服务端的位置、176 个下降步、44 格深度、离舱及二层吊笼往返。替换末尾两个参数可查其他组合 |

这一版还可以分开走下面十四趟。每次执行 `python -X utf8 ports/natural_check.py`，在后面加表中一个参数。默认用 1.20.4 Fabric，再加 `--forge` 则用 1.20.1 Forge。比如 `python -X utf8 ports/natural_check.py --soup --forge`。用当前版本的 JAR，进全新的测试世界，每次只开一个。

| 参数 | 看游戏里实际发生了什么 |
| --- | --- |
| `--circuit` | 从星纹门走到风车和瀑布，乘一层升降机到下站，再沿原路返回 |
| `--armor` | 先跑探窟帽的亮灭、放方块、换视角，再穿上七层各一整套护甲。核对客户端与内置服的 28 件装备，记录每套正面和背面，共 20 张画面（含入井） |
| `--cap` | 戴上探窟帽，转头、放方块、吹笛再摘下，检查光照、准星和服务端状态，另查含水栅栏 |
| `--stone` | 沿西区石坂到石之方舟，观察水中的罗盘和池塘 |
| `--beak` | 亲手递金粒给锤嘴鸟，跟到巢边取回，再喂种子取绒羽 |
| `--soup` | 熬汤，关火加香草，熏鱼肝，抹味噌，用鸟喙引火和烤肉 |
| `--lens` | 在监视基地用望远镜和调节镜片远距离登记生物 |
| `--root` | 从弱者之道上段走到根井，贴绳下到果洞，采果后走出洞口 |
| `--bath` | 从晒药架进温泉，关掉自然回血后观察鱼群靠近与生命值变化 |
| `--bait` | 带最后一份海带饵在冰眼下竿，检查收线、渔获和耐久 |
| `--altar` | 在玻璃廊采结晶，调整随机刻速度，观察结晶重新长满 |
| `--village` | 在市集换手绘图，用数字键选中眼底，再点旅舍和地点列表，核对两端保存的原点 |
| `--meadow` | 从村门沿铜线走过两座钟塔，从石路采永恒香，满血到营地。另从路边走进花丛，检查永伪虫现身 |
| `--tide` | 沿光带走到岩棚，检查左右两处接路 |
| `--rescue` | 受伤后观察鸟群，使用敷料，核对治疗和散群 |

想查不同小版本的装备、物品存储或交互差异，可在 `--cap`、`--armor`、`--village`、`--soup` 中选一项，另加 `--game`。例如 `python -X utf8 ports/natural_check.py --game 1.21.4 --cap --forge`。省略 `--forge` 用 Fabric。加 `--compile` 只编译驱动，不启动游戏。对照组为 1.19 和 1.21.4 两端的双加载器，以及 1.20.5 Fabric、1.20.6 Forge。每组各做三项，每项单开测试世界。

地形照片的机位、角色初始物资和部分生物由驱动安排。部分使用夜视。专项路线关注真实按键、位置、物品、伤害、服务端结果或画面，不代表从空背包逐个刷出所有物品。野外生成与指定生物行为分开检查。

### 护甲显示

在 1.19 和 1.19.1 的 Fabric 构建运行 `python -X utf8 ports/natural_check.py --game 1.19 --armor`，将版本号换成实际值。Fabric API 0.58.x 直接把护甲材质名接到原版目录下，材质名带冒号会在第三人称渲染时崩溃。这两个包使用 `deepwell_` 前缀，保留资源原件，另放 15 张与原件逐字节相同的贴图到旧版能读取的目录。其余版本仍按各自加载器的资源规则处理。`catalog.inspect` 会检查这两个包的兼容路径和贴图内容。

## 双人、升级与性能

以下附加驱动使用 1.20.4 Fabric。先执行 Gradle 命令，在 `build/review` 和 `build/probe` 生成单独的测试 JAR。这里只运行已构建的 `build/ports` 模组。迁移测试另需一个归档的历史 JAR，测试会用它新建世界，换包后才打开刚刚生成的同一份存档。

```powershell
.\gradlew.bat --init-script review/qa.init.gradle remapReview remapClientDriver
python ports/upgrade.py compass
python ports/upgrade.py pair
python ports/upgrade.py migration --old "build/libs/Made-in-Abyss-1.20.4-Fabric-2.1.0.jar"
python ports/upgrade.py migration --old "build/libs/Made-in-Abyss-1.20.4-Fabric-2.2.0-beta.4.jar"
python ports/upgrade.py upgrade
python ports/upgrade.py density
```

- `compass` 使用一个渲染客户端和一个在进程内模拟连接的生存玩家。两人从不同的主世界位置用星之罗盘，经过同一处落点。下降通过同一座大穴的两个空列，下面设置接水池。七层先让一人献遗物，存档、退出、重开后查两个人的物资、位置与保护。上行的分层站位由测试安排，两人分别献掉遗物。回程再让一人离线一次，检查个人记录是否互相覆盖。
- `pair` 另用历史成对门检查门的占用、封门冲突和还原基岩。`upgrade` 检查在不含模组的隔离测试世界加装本版后的主世界。
- `migration` 生成一个新旧档样本，再用当前 JAR 打开。检查历史门、旧钻转换、物品、旧生物志、跨层标记与停用锚，抽查远处三个新区块共 840 个位置。旧版配方书首次清理时，只有 `deepwell:relay` 和 `deepwell:deep_relay` 两条明确移除的配方提示会被单列。每轮结果及时另存一份，便于保留不同来源版本的结果。
- `migration` 也支持 2.2.0-beta.4 与 2.2.0-beta.5 的存档起点。旧包通过星之罗盘入井，在七层支付后保存。换包检查个人落点、两层献礼、跨层玻璃、生物志第 63 与 74 号位、遗物和传报船信件。用 Beta 5 开档，还查生物志第 95 号位的居民研究记录。两层上行使用测试摆位。每件保护分别抵一次，旧信件只能领取一次。
- `density` 将同一批测试位置从普通方块逐次换成 64、512、2,048、4,096 枚旧锚，再反向测试。核对两名测试玩家的测绘读数，统计查询与游戏刻耗时。另让两人离开深渊，等区块自然卸载再返回，检查方块数量、读数及载入时间。测试时不应同时开其他游戏进程。

### 两台客户端连同一台独立服

`loopback.py` 用三个独立的 Java 进程分别运行本机独立服和两个图形客户端。只使用 `127.0.0.1`，随机分配本机端口。测试驱动只在全新的临时目录中启用两个白名单测试名，使用 Minecraft 的本地离线模式，不读取启动器里的账户或游戏目录。不要把测试服设置或测试驱动装进自己的服务器。图形环境、客户端资源、两种加载器的构建产物都要预先准备好。

已阅读并同意 Minecraft EULA 后，可选 `--loader fabric`（依次测 1.20.4、1.20.3 和 1.20.2）、`--loader forge`（1.20.1）或依次运行全部四组。只跑某个版本可以用 `--game 1.20.3`。

```powershell
python -X utf8 ports/loopback.py --loader both --eula-agreed
```

- 两人站在两个不同的主世界坐标，各自使用星之罗盘。第一人落地时检查第二人仍在原地。等两边都能看见同伴，再从两列天然通道下到 Y −346 的接水池。Fabric 测直接落水，Forge 测沿预设的探窟绳下降。服务器逐次记录两人的高度、生命和层数。
- 第一人在七层主动消耗一件遗物，第二人留着自己的。两边都退出，再完全停止独立服。重开后校验七层位置、背包、星纹门、各自的原点及各自的保护。第二人再消耗一件。
- 两人按前进键爬梯，过第一道层界后用潜行停住，各自再用一件。到五层后按入井的相反顺序回家，再次确认个人坐标和返程记录。出发平台、装备、接水池和梯子由测试安排。井口到下落起点、水池到梯底、五层到回程门三段会移动角色，不计为连续攀爬。
- `ports/checks/LinkClient.java` 通过客户端交互管理器、按键和普通联机同步操作。`LinkServer.java` 核对各阶段状态。各方通过临时目录中的标志文件配合时序。测试只在本机运行，不能覆盖公网延迟、掉包或外部账户服务。

### 同时进服和长落差

在 1.20.4 Fabric 上，两名客户端第一次同时登录时，观察到过 `DynamicRegistriesS2CPacket.write` 期间注册表缓存抛出 `ConcurrentModificationException`。`ports/join_control.py --eula-agreed` 用同版本的 Fabric API 开一个没有本模组的测试服做对照。`RegistryPreparation` 仅用于 1.20.2 至 1.20.4 的 Fabric 独立服。它在启动时通过 Fabric 的公开接口读取各注册表的属性，再在服务器线程上编码一次动态注册表，立刻释放缓冲区，不发包。`loopback.py` 两轮都要求准备工作发生在首次登录之前。不同模组组合和公网并发量仍需另测。

在 1.20.1 Forge 上，运行 `python ports/join_control.py --game 1.20.1 --eula-agreed`，两名客户端会一起连接本机空白独立服。加 `--with-mod` 后，服务端只装发行包。加 `--ordered`，第一人进世界并记录四次位置后，才启动第二个客户端。也可用 `--after-title` 等主菜单就绪 60 刻再连接，默认用 Quick Play。换一种组合时用新目录。每组只查首次连接和重启后的连接，结果在该次测试目录的 `join.json`。有一轮没连上，命令就会以失败结束。

`ports/fall_control.py --eula-agreed` 可用无模组的 1.20.1 Forge 独立服检查超平坦世界的长距离落水。在两端只装记录高度的客户端观察器。先等两名生存角色都在 Y 300 的平台上站稳，再移开脚下玻璃，观察是否到达水面。测试不修改服务器的飞行检查。

### 旧导流锚对照

已同意 EULA 的开发者，可在准备好对应版本后运行以下本机独立服测试。

```powershell
python ports/verify.py load 1.20.4 --loader both --eula-agreed
python ports/reload_bench.py --loader both --eula-agreed
python ports/reload_bench.py --loader both --eula-agreed --reverse
python ports/field_bench.py
```

`reload_bench.py` 用同一安装包、种子、区块和查询顺序比较普通深板岩与旧导流锚。每个加载器分别跑「深板岩、旧锚、旧锚、深板岩」，加上 `--reverse` 后再测「旧锚、深板岩、深板岩、旧锚」。每次都包含新世界与一次重开。两批数据分开保存，`field_bench.py` 另外给出两批合并后每种条件八轮统计值的中位数。每轮预热 80 刻，交替记录 160 个空闲刻和 160 个查询刻。每个查询刻读八个点，每十个查询刻额外做一次平面与竖向勘测。各轮的和必须相同。记录里的纳秒数为测试回调测得的时间，不能直接换算为多人服 TPS。旧包的对比报告请看对应版本的源码与发布附件。

## 构建手记与核验发布目录

```powershell
python -X utf8 ports/parity.py
python -X utf8 tools/registry_audit.py --check
python -X utf8 tools/survival_audit.py
python -X utf8 ports/landmark_preview.py package
python -X utf8 tools/landmark_guide.py --packages --web
python -X utf8 tools/guide/check.py
```

1. `package` 会核对 32 个 JAR 后复制到 `review/探窟纪行/安装包`，写入校验值。手记由 `tools/guide` 的中文路线、源配方、游戏语言和 `docs/field` 的实拍图生成。离线版 HTML 内嵌图片，网页版只发布 `网页清单.json` 列出的文件。
2. 若只想重建正文，可用 `python -X utf8 tools/landmark_guide.py --guide-only --web`。生成的页面没有选包工具。对外发布时，按 `网页清单.json` 更新博客的 `made-in-abyss/wiki/`，首页下载按钮使用 GitHub 的 `releases/latest`。
3. 全部游戏测试完成后，运行 `python -X utf8 ports/landmark_preview.py report`。它只认可与本次成品 SHA-256 一致的运行记录，对测试存档逐个检查双向位置、玩家记录与兼容方块，读取单元测试与 GameTest 的 XML，并再次生成手记。缺少任一组验证都会停止，不会修改远程仓库。

### 每个 Beta 的更新日志

在 `tools/guide/changes.py` 的 `HISTORY` 开头加一条。在 `Change` 中填写版本号、北京时间的发布日期、标题、主题、概述、各项改动和对旧存档的影响。用 `Section` 按新增内容、更改和修复等主题归类，每条写清具体对象和改动。改过玩法的旧条目保留当时的记录，攻略链接指向今天的做法。旧版发布包不再提供下载。

网页版和离线版共用这份记录。`#changelog` 打开目录，`#changelog/2.2.0-beta.6` 直达一版。生成器会检查首条是否匹配 `gradle.properties`，同一系列的 Beta 编号是否齐全。在仓库根目录运行 `python -m unittest tools.guide.test_changes` 可单独检查漏版、空白条目和入门手册的跨页链接。导出后，`tools/guide/check.py` 会逐版核对正文，再在浏览器里检查入口、搜索、跳转和下载地址。

### 图解手册

`tools/guide/book_fonts.py` 用 fontTools 从本地的 `NotoSansSC-VF.ttf` 和 `NotoSerifSC-VF.ttf` 生成三种字重，默认读取 Windows 字体目录。可用 `--source` 指定其他目录。PDF 用 ReportLab 排版，配方来自资源文件，52 张实拍与网页读同一份 `docs/field/manifest.json`。用 pypdf 检查字体、中文、跳页、链接和 14 种遗物。先生成 PDF 再导出 HTML，离线页就会指向旁边的《入门手册.pdf》。

```powershell
python -X utf8 tools/guide/book_fonts.py
python -X utf8 tools/guide/print_book.py
python -X utf8 tools/guide/check_book.py
python -X utf8 tools/landmark_guide.py --packages --web
python -X utf8 tools/guide/check.py
```

生物志的 30 张原图在 `docs/field/journal`。每页来自同一次 1.20.4 Fabric 实测，页号 67 至 97，跳过旧档中的 69。原图保留游戏画面，网页和离线版仅用 CSS 显示模型所在的小窗。点小窗能回看整张截图。`ports/field_cases.py` 从两个加载器的实拍中分别读取 30 个图鉴页，按物种记录 SHA-256。再次实拍时模型的姿势、背景和光照可能不同。核对本次发布图应使用随源码提供的图和清单。

最后一步用 Chromium 内核的浏览器在临时目录测试网页、离线版和设定对照。测试覆盖图鉴视窗位置、逐项放大、按层筛选、44 个独立勾选项、旧版勾选继承、隐藏项搜索、中日文别名、各小节的直达链接、物品和方块词条、配方与手机菜单的滚动位置。可用 `--help` 查浏览器设置。所有公开下载都指向最新一版。旧版只在迁移记录和技术对照中出现。

发布时给下方的 `report` 加上 `--photos`。这一步读取原始客户端测试目录，查 121 张原始 PNG、转换后的 JPEG 和模组 JAR 的 SHA-256，按场景写进 `field_photos`。仅复测行为时可以省略。另一次游玩产生的截图与本次画面会有差异。

### 附加实测数据

`python ports/field_bench.py --integrated-only` 读取双人测试的两张逐刻表，复核每轮 320 个样本、玩家数、检查顺序和区块重载次数。去掉该参数，还会检查独立服两种加载器的普通方块对照。表中所有刻耗时都是回调间隔，不包括等待下一刻的睡眠时间。

`python ports/landmark_preview.py report --field-cases 文件路径` 可把上面的专项和性能数据加入同一份报告。加上 `--link-test` 会逐个核实四组独立服和双客户端的联机证据。文件是本机的 JSON 对照表，无须发布。键名见 `ports/field_cases.py` 中的 `SCENARIOS`，值填各次程序打印的独立客户端测试目录名（在 `.cache/matrix/play` 下）。`book_1`、`book_2` 分别对应中文和英文，`walk`、`walk_forge` 对应两种加载器的实景检查。可增加 `seat-1.21.4-forge` 等载具专项、`duel-1.20.4-fabric` 等实战专项和 `meal-1.21.4-fabric` 等料理专项。另用 `compass`、`pair`、`upgrade`、`migration/2.0.0`、`migration/2.1.0`、`migration/2.2.0-beta.4`、`migration/2.2.0-beta.5` 指向对应升级程序生成的 JSON 报告。这里保留原始文件时要区分不同来源的迁移测试。汇总程序核对安装包实际内容与 SHA-256，不把存档、用户路径或原始日志带进发布包。加上 `--link-test` 还会复查四组本机独立服的两名玩家，直接读取关服后的实际落点、背包标记、保护和返程记录。

### 两张大穴剖面

在两种加载器上分别运行 `natural_check.py` 和 `natural_check.py --forge`，保留各自的测试目录。只需在对照表中填好 `walk`、`walk_forge` 两项即可单独复查地形。工具会核对加载版本、JAR、种子、井心和区块完整性，再读取经过井心的两个切面。

```powershell
python -X utf8 ports/section_probe.py --field-cases gameCases.json
```

随附的数据来自拍摄手记时的两份存档。洞穴藤蔓、铜、地面的变化随时间不同，换一次运行，数字和局部方块就可能变化。默认会报出差异，检查新样本后才用 `--export` 明确替换 `tools/guide/cutaway.json`。同步检查 `cutaway.txt` 中的原版译名和七处地标。每行按从西往东或从北往南排列，按高度降序写入，使用长度减一及调色板序号两字节一组的游程编码。导出文件仅含两个切面的方块类型、取样参数与对照计数。

### 核验完整离线包

```powershell
python -X utf8 ports/guide_archive.py --check-links
python -X utf8 ports/landmark_preview.py report --field-cases gameCases.json --link-test
python -X utf8 ports/guide_archive.py
```

第一步可在 PDF、网页与 32 个安装包就位后单独运行，检查安装包摘要、站内跳转、离线文件和文内链接。最后一步还会核对实测记录，写入清单，在临时目录建包，再回读每一项的 SHA-256。默认产物在 `build/guides`。

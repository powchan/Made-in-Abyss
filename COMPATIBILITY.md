# Made in Abyss 2.2.0-beta.5 安装与实测

[选一个安装包](https://powchan.github.io/made-in-abyss/wiki/#install)　[图解手册 PDF](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-2.2.0-beta.5-Guide.pdf)　[校验与实测数据](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-2.2.0-beta.5-Verification.json)　[下载最新版](https://github.com/powchan/Made-in-Abyss/releases/latest)

第一次玩建议新建世界。旧区块里的建筑会保留，完整的奥斯、监视基地、悬湖与生骸村需要新地形。

## 选择安装包

先确认 **Minecraft Java 版的完整版本号**。同一行选 Forge 或 Fabric 其中一种。表中的加载器版本是本次实际测试所用版本。单击版本号可以下载该行对应的模组 JAR。Fabric 用户还需安装最右列的 Fabric API。不要把两个加载器的模组同时放进 `mods`。

| Minecraft | Java | Forge 版模组 | Fabric 版模组 | Fabric API 依赖 |
| --- | ---: | --- | --- | --- |
| 1.21.4 | 21 | [54.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.4-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.4-Fabric-2.2.0-beta.5.jar) | [0.119.4+1.21.4](https://modrinth.com/mod/fabric-api/version/p96k10UR) |
| 1.21.3 | 21 | [53.1.16](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.3-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.3-Fabric-2.2.0-beta.5.jar) | [0.114.1+1.21.3](https://modrinth.com/mod/fabric-api/version/wLq4rGsB) |
| 1.21.2 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.2-Fabric-2.2.0-beta.5.jar) | [0.106.1+1.21.2](https://modrinth.com/mod/fabric-api/version/UEjZZNue) |
| 1.21.1 | 21 | [52.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.1-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21.1-Fabric-2.2.0-beta.5.jar) | [0.116.19+1.21.1](https://modrinth.com/mod/fabric-api/version/xAFIszFy) |
| 1.21 | 21 | [51.0.5](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.21-Fabric-2.2.0-beta.5.jar) | [0.102.0+1.21](https://modrinth.com/mod/fabric-api/version/oGwyXeEI) |
| 1.20.6 | 21 | [50.2.17](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.6-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.6-Fabric-2.2.0-beta.5.jar) | [0.100.8+1.20.6](https://modrinth.com/mod/fabric-api/version/ocg4hG3t) |
| 1.20.5 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.5-Fabric-2.2.0-beta.5.jar) | [0.97.8+1.20.5](https://modrinth.com/mod/fabric-api/version/GCdY4I8I) |
| 1.20.4 | 17 | [49.2.13](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.4-Forge-2.2.0-beta.5.jar) | [0.15.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.4-Fabric-2.2.0-beta.5.jar) | [0.96.11+1.20.4](https://modrinth.com/mod/fabric-api/version/htRy7kbI) |
| 1.20.3 | 17 | [49.0.2](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.3-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.3-Fabric-2.2.0-beta.5.jar) | [0.91.1+1.20.3](https://modrinth.com/mod/fabric-api/version/Yolngp3s) |
| 1.20.2 | 17 | [48.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.2-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.2-Fabric-2.2.0-beta.5.jar) | [0.91.6+1.20.2](https://modrinth.com/mod/fabric-api/version/8GVp7wDk) |
| 1.20.1 | 17 | [47.4.32](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.1-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20.1-Fabric-2.2.0-beta.5.jar) | [0.92.13+1.20.1](https://modrinth.com/mod/fabric-api/version/yrEIcolH) |
| 1.20 | 17 | [46.0.14](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.20-Fabric-2.2.0-beta.5.jar) | [0.83.0+1.20](https://modrinth.com/mod/fabric-api/version/n2c5lxAo) |
| 1.19.4 | 17 | [45.4.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.4-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.4-Fabric-2.2.0-beta.5.jar) | [0.87.2+1.19.4](https://modrinth.com/mod/fabric-api/version/nyAmoHlr) |
| 1.19.3 | 17 | [44.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.3-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.3-Fabric-2.2.0-beta.5.jar) | [0.76.1+1.19.3](https://modrinth.com/mod/fabric-api/version/jyKnHEDY) |
| 1.19.2 | 17 | [43.5.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.2-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.2-Fabric-2.2.0-beta.5.jar) | [0.77.0+1.19.2](https://modrinth.com/mod/fabric-api/version/6g95K303) |
| 1.19.1 | 17 | [42.0.9](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.1-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19.1-Fabric-2.2.0-beta.5.jar) | [0.58.5+1.19.1](https://modrinth.com/mod/fabric-api/version/3fY6NddT) |
| 1.19 | 17 | [41.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19-Forge-2.2.0-beta.5.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.5/Made-in-Abyss-1.19-Fabric-2.2.0-beta.5.jar) | [0.58.0+1.19](https://modrinth.com/mod/fabric-api/version/3KmOcp6b) |

- 共 17 个游戏版本、15 个 Forge 包和 17 个 Fabric 包。MC 1.20.5 和 1.21.2 仅提供 Fabric。需要加载器时，请访问 [Forge](https://files.minecraftforge.net/) 或 [Fabric](https://fabricmc.net/use/installer/) 的安装页。
- MC 1.19、1.19.1 和 1.19.2 的 Forge 版请等数据包加载完再创建世界。在 1.19.2 的自动测试里，界面刚出现就确认创建，曾生成只有原版维度的测试存档。等模组群系加载后，实测可进出和重开。
- MC 1.21.3 的 Forge 53.1.16 可能提示 `forge:bucket_milk#inventory` 缺少三张贴图。单独使用无资源的标题画面退出工具，移除本模组后仍能复现。报告中仅将与对照完全匹配的警告单列。
- MC 1.21 的 Forge 版请用测试过的 **51.0.5**。我们曾在本机不装任何模组的 51.0.33 独立服复现过保存完成后进程不退出。表中未将 51.0.33 计为通过。
- 联机双方用同一游戏版本、加载器、模组和依赖。这里没有覆盖 NeoForge、跨加载器互联、混合服务端或其他模组的任意组合。

## 32 组版本的共同检查

表中每个下载文件都在同一台电脑做过两项检查，合计 64 项。客户端与独立服分别启动，各自使用新建世界。客户端进深渊后穿过六道层界，在保存重开后用原入口回家。独立服写入并重新读取两份个人返程记录，核对材料与生物登记。最后关闭游戏，再检查测试存档。这 64 项检查分开运行，另有四组双客户端联机测试。

另外选了八组测试升降装置。Fabric 测 1.19.3、1.21.2、1.21.3、1.21.4，Forge 测 1.19、1.19.4、1.21.3、1.21.4。每组都查首位乘客在客户端和服务端的位置，确认五层下潜舱连续下降 176 步、共 44 格，再核验二层吊笼往返。这轮复测覆盖了先前五个新版本包中无法登舱的问题。

32 个安装包也从独立解出的 Git 源码重新构建，使用本机已有的依赖和映射文件。逐个比较整个 JAR 文件，32 组的 SHA-256 一致。实测范围、版本与原始摘要见下载页的 Verification.json。

## 两个人能从同一口井回各自的家吗

另开本机独立服，让两个图形客户端同时登录。Fabric 测了 1.20.2、1.20.3 和 1.20.4，Forge 测了 1.20.1。这四组都有两轮连接。三端分别运行，使用同一个版本的发布包。

1. 两人在主世界的出发点分别是 `(48, 180, 16)` 和 `(127, 180, −80)`。各自用罗盘，到了同一个星纹门。两人分开下到 Y −346 的接水池，经过全部七层。Fabric 直接落水，Forge 抓绳下降。
2. 第一人先在七层用掉一件遗物，另一人保留。两人退出，关服再开。检查各自的背包、落脚处和上行保护，第二人再用遗物。两人爬梯回六层，各用第二件，继续爬回五层。
3. 后进井的人先回家。关服后检查两份玩家存档，七层足迹都还在，各自的随身标记和出发点都没串，遗物各消耗两件，保护和待返程记录都已清空。

测试预置了工具、接水池和梯子。井口到下落点、水池到梯底、五层到回程门由程序定位。没有测试公网延迟和大型整合包。完整记录在 `dedicated_pairs`，复测步骤见[双客户端测试](ports/README.md#两台客户端连同一台独立服)。

**同时登录**　此前在 1.20.4 Fabric 独立服上，两人同时第一次进服有机会断开。问题先后出现在动态注册表编码和 Fabric 注册表属性查询。1.20.2 至 1.20.4 的 Fabric 独立服现在会把这两步提前到开服时执行一次。开服时的这一步在六轮测试中花了约 31 至 80 毫秒，玩家登录时仍按原流程同步。

另在 1.20.5 Fabric 运行两轮双客户端同时登录测试。两轮均连接成功，该版本没有加入上述开服步骤。这一项只查登录，七层联机往返仅在前述四组测试中验证。

**长距离下落**　1.20.1 Forge 47.4.32 独立服上，两名测试玩家长时间自由落体时都曾被判为悬空而断线。移除所有模组，换成超平坦主世界从 Y 300 落向水面，也复现了两次断线。测试保留服务器原有的飞行检查。建议在这个版本沿探窟绳分段下井。

## 想接着玩旧档

先退出游戏或关服，完整备份世界、模组和配置，保留一个能用旧版打开的副本。先在另一个副本里试，保持 Minecraft 版本和加载器不变。要回退就恢复备份。

- **加装**。用原版 1.20.4 的隔离存档检查主世界。重新读取 4,096 个方块状态、箱子里的 19 颗绿宝石和 32 处远地高度，进深渊、连续过六道层界、重开后返回主世界。
- **从 2.0.0 或 2.1.0 升级**。分别用两版的 1.20.4 Fabric 归档包新建测试世界，在里面放跨层玻璃、旧锚、物资并写入两条生物志记录。换成本版重开，检查旧门往返、旧钻转星之罗盘、星纹门独立工作，以及封旧门后基岩还原。另检查三个新生成的远端区块，跨七层共 840 个实心方块采样。
- **从 2.2.0-beta.4 升级**。用旧版星之罗盘入井，在七层先献一件遗物再保存。换包重开后分别站到六、五层的测试点，检查两次保护、两件实际消耗和个人回程点。跨层玻璃和生物志第 63、74 号记录都保留下来，传报船的信件只能领一次。
- **第一次启动的提示**。旧存档中解锁过的导流锚和深层导流锚配方已撤下。Minecraft 首次整理配方书时可能报告找不到 `deepwell:relay` 或 `deepwell:deep_relay`。只在历史升级测试中将这两个 ID 的移除提示单列。遇到其他缺失内容，先退出并核对版本。
- **老路与新规则**。旧档里已经生成的井和建筑不会被重画，旧锚不再改变力场。新旧世界都要在深层上行前主动献遗物。七到六、六到五各用一件。[返程与成骸恢复](https://powchan.github.io/made-in-abyss/wiki/#climb)

## 测了哪些玩法

所有数据都来自项目新建的本地测试世界。测试工具会预置材料、控制角色、关闭自然刷怪或把动物放在指定场景中。下列专项检查有明确的游戏版本，不代表每个小版本都逐段走过同一条路线。

| 场景 | 实际操作 |
| --- | --- |
| 1.20.4 Fabric · 第一趟 | 星之罗盘入井，吹赤笛，刷土、采矿、爬回星纹门，鉴定太阳玉并合成测线盘。另查七处地标、七张拓片和重复拓印 |
| 1.20.1 Forge · 七层往返 | 生存模式备料后自行接绳，井口 Y 254 附近下到 Y −376 再返回。用 632 节绳、70 块圆石，途中停 92 次，两次主动献遗物，返回个人主世界落点 |
| 1.20.4 Fabric 与 1.20.1 Forge · 一层实战 | 普通难度关回血，在 Y 199 的平地惹怒大蛇，先挨一击再用剑。无甲铁剑 8 次命中后剩 18 点生命，下界合金全套和剑 6 次命中后剩 19.568 点。未测坠崖等额外危险。[检查过程](docs/canon-review.md#一层还会不会打不过) |
| 六组客户端 · 满饥饿进食 | 1.19、1.20.6、1.21.4 的 Forge 和 1.20.4、1.21.1、1.21.4 的 Fabric 各吃六份。生存模式下饱食度为 20 时，主手能吃完，每次只退一个碗。两端都核对了效果、等级和剩余时间 |
| 1.20.4 Fabric · 双人 | 一名本机渲染客户端和一名进程内模拟的生存访客，从两处实际使用罗盘，落在同一座井口。两人穿过六道层界，七层仅一人先付，停服重开核对两人的数据。上行分段摆位核验四次独立消耗，中途访客再次退出，两人各自返家 |
| 1.20.4 Fabric 与 1.20.1 Forge · 实景 | 两版分别用本人的白笛下潜、沿石道走到村口、双向经过天上瀑布。检查 8 个环境音事件及字幕、打开全部 96 个生物志登记页。每版 120 张截图，手册选用其中一部分和其他专项实拍 |
| 1.20.4 Fabric · 观察 | 传报船阻挡和重开投递，回想器跨维度回看，三层幻象消退，龙鬃螺鸩争斗，渡界鸟与寄宿兽。游戏内中英文手册各查 33 页并点击目录跳到第五层 |
| 1.20.1 Forge · 沿途 | 树居化石、墓坡埋葬塔、监视基地吊笼与望远镜、白箱，温泉石灯识别拟水、误饮，大王卵蜥警告和喂食，成骸后重开、恢复人性 |

### 从原版材料到带回十四条鉴定记录

在 1.20.4 Fabric 的游戏内测试中，`SupplyTests.vanillaToWhiteWhistle` 给一名探窟者准备原版材料和工具。入井后只用这一个背包。前五层各刷一处日纹土和一处月纹土，采两块鸣纹矿，逐件鉴定。完成八次合成、绑定命响之石、刻好白笛，登舱时手边仍有两件能保回程的遗物。

下潜舱走完 176 步后，再挖六、七层的四处遗物土。七层先献一件，回到六层再献一件，最后鉴定剩余四件。回到最初使用罗盘的地方，手记中十四件遗物都还在。献掉实物不会抹去鉴定记录。

这里验证物资是否够用。程序把人物放到实际生成的发掘点，略去刷子和笛子的等待时间，用工作台配方核实合成。走路、接绳、爬梯与同伴返程另有独立测试。

## 井口往下有多深

[打开大穴剖面](https://powchan.github.io/made-in-abyss/wiki/#cutaway)可以逐格读同一个实拍存档。选 Ⅴ 看舱盖，把 Y 改成 −177，试着从 X −88 往西走六格。你会从空气里穿过玻璃，走到水里。

种子 `750714`，井心 X −24、Z −9。把每一列从 Y 287 数到第一个非空气方块，再数出整列 672 格里的空气。两种计数放在一起，可以看出旁边的空洞有没有一直通到天上。

| 取样位置 | 顶部连续空气 | 整列空气 | 第一个非空气方块的 Y |
| --- | ---: | ---: | ---: |
| 井心 | 665 | 665 | −378 |
| 西 176 格 | 46 | 187 | 241 |
| 东 176 格 | 41 | 47 | 246 |
| 北 176 格 | 41 | 41 | 246 |
| 南 176 格 | 39 | 132 | 248 |

剖面取自 1.20.4 Fabric。另用 1.20.1 Forge 的同种子存档作对照。沿井心东西、南北两条取样带去重得到 47 个完整区块，共 8,085,504 个位置。5,181 处方块 ID 有别，其中草的两种注册名占 4,857 处，其余为洞穴藤蔓 248 处、泥土和草方块 42 处、铜 30 处、红蘑菇 4 处。对照只查这两份存档里的方块 ID，不比较属性、方块实体或其他存档。复核数据见实测记录的 `terrain_sample`。

## 安装旧锚的存档会不会变慢

新世界不再获得导流锚。这里测试的是旧世界里原来就有的普通锚和深压锚，它们只为兼容旧记录保留。两种锚都不再修改力场。实测用深板岩作对照，位置相同。

**双人内置服**　1.20.4 Fabric，同一名本机玩家和一名模拟访客。逐次放入 0、64、512、2,048 和 4,096 枚旧锚，再按反方向做一轮。每次预热 96 刻，记录 320 刻。下表单位为毫秒，计时从服务端游戏刻开始，到探针在结束回调里完成记录之前为止。这里不包括等待下一刻的时间，也不代表客户端帧率。

| 旧锚数 | 样本数 | 中位数 | 95% 分位 | 最长 |
| ---: | ---: | ---: | ---: | ---: |
| 0 | 640 | 1.24 | 3.39 | 26.52 |
| 64 | 640 | 0.89 | 2.99 | 8.24 |
| 512 | 640 | 0.94 | 1.98 | 12.00 |
| 2,048 | 640 | 1.22 | 2.72 | 13.84 |
| 4,096 | 640 | 1.20 | 2.54 | 10.77 |

这 3,200 刻里，耗时最长的一刻是 26.52 毫秒，出现在没有旧锚的对照组。旧锚从 0 增至 4,096 枚，每刻耗时的中位数从 1.24 毫秒变为 1.20 毫秒。没有观察到耗时随旧锚数量持续增长。

两组又各做了四次往返。两名玩家离开，等四个区块自然卸载，再回到原处。**卸载期间两组都出现了超过 50 毫秒的游戏刻**。深板岩组有 11 刻超过 50 毫秒，最长 53.96 毫秒。旧锚组有 6 刻超过 50 毫秒，最长 59.06 毫秒。两组各测了 103 刻。重载时各记录 96 刻，最长分别为 51.30 和 33.89 毫秒，只有深板岩组的一刻超过 50 毫秒。这几次短暂停顿还无法归因于某一种方块。

**独立服对照**　1.20.4，测试时没有接入玩家。每种加载器按深板岩、旧锚、旧锚、深板岩的顺序各跑四组。每组先新建世界再重开一次。每次预热 80 刻，交替记录各 160 个空闲刻和查询刻。查询时每刻取八个点，每十次另测一次平面和竖向读数。四个区块内共 4,096 个位置，重开后逐格核对方块和方块实体。16 轮的力场读数之和完全相同。

| 加载器 | 放置的方块 | 空闲刻中位数（毫秒） | 查询刻中位数（毫秒） | 查询刻 95% 分位（毫秒） | 只计查询中位数（微秒） |
| --- | --- | ---: | ---: | ---: | ---: |
| Fabric | 深板岩 | 1.228 | 1.208 | 3.811 | 14.90 |
| Fabric | 旧锚 | 1.220 | 1.120 | 3.210 | 14.70 |
| Forge | 深板岩 | 1.099 | 1.120 | 4.393 | 11.70 |
| Forge | 旧锚 | 1.186 | 1.169 | 4.455 | 11.90 |

每列先算每轮的统计值，再取同组四轮的中位数。读数见实测记录中的 `timings.dedicated`，原始单位为纳秒。与深板岩对照相比，放入 4,096 枚旧锚后，Fabric 的查询刻中位数低了约 0.09 毫秒，Forge 高了约 0.05 毫秒。单计查询代码，两种加载器下的差值都只有 0.20 微秒。这个规模下没看到明显的持续负担。样本不足以说明旧锚会让游戏加速，也不能预测大型服务器的表现。

新世界第一次请求区块时还没有放置对照方块。重开时旧区块又可能已经载入，所以这里不把 `requestChunksNs` 当作独立的磁盘重载耗时。离开再进入的耗时见上面的内置服测试。

## 数据与复测

- 531 个方块、918 个物品登记项、96 个生物登记项、5 个其他实体。野外和据点可遇见 28 种生物，其余登记位保留旧记录。方块和物品也含旧档兼容项。
- 832 条通用配方及解锁、625 张战利品表、48 个原版标签文件、适用版本的 7 个装备修理标签。中英文每种语言各 2,002 条。1.19 系列另有一把探窟刷、一条配方和一项译名。
- [测试命令与预置条件](ports/README.md)列出了如何构建模组、隔离创建世界、运行测试、检查关服后的存档并重建手册。[设定复核](docs/canon-review.md)列出游戏改编和待核项目。

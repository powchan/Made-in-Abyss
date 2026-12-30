# Made in Abyss 2.2.0-beta.6 安装与实测

[历次 Beta 更新日志](https://powchan.github.io/made-in-abyss/wiki/#changelog)　[选一个安装包](https://powchan.github.io/made-in-abyss/wiki/#install)　[图解手册 PDF](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-2.2.0-beta.6-Guide.pdf)　[校验与实测数据](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-2.2.0-beta.6-Verification.json)　[下载最新版](https://github.com/powchan/Made-in-Abyss/releases/latest)

第一次玩建议新建世界。旧区块里的建筑会保留，完整的奥斯、监视基地、悬湖与生骸村需要新地形。

## 选择安装包

先确认 **Minecraft Java 版的完整版本号**。同一行选 Forge 或 Fabric 其中一种。表中的加载器版本是本次实际测试所用版本。单击版本号可以下载该行对应的模组 JAR。Fabric 用户还需安装最右列的 Fabric API。不要把两个加载器的模组同时放进 `mods`。

| Minecraft | Java | Forge 版模组 | Fabric 版模组 | Fabric API 依赖 |
| --- | ---: | --- | --- | --- |
| 1.21.4 | 21 | [54.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.4-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.4-Fabric-2.2.0-beta.6.jar) | [0.119.4+1.21.4](https://modrinth.com/mod/fabric-api/version/p96k10UR) |
| 1.21.3 | 21 | [53.1.16](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.3-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.3-Fabric-2.2.0-beta.6.jar) | [0.114.1+1.21.3](https://modrinth.com/mod/fabric-api/version/wLq4rGsB) |
| 1.21.2 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.2-Fabric-2.2.0-beta.6.jar) | [0.106.1+1.21.2](https://modrinth.com/mod/fabric-api/version/UEjZZNue) |
| 1.21.1 | 21 | [52.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.1-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21.1-Fabric-2.2.0-beta.6.jar) | [0.116.19+1.21.1](https://modrinth.com/mod/fabric-api/version/xAFIszFy) |
| 1.21 | 21 | [51.0.5](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.21-Fabric-2.2.0-beta.6.jar) | [0.102.0+1.21](https://modrinth.com/mod/fabric-api/version/oGwyXeEI) |
| 1.20.6 | 21 | [50.2.17](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.6-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.6-Fabric-2.2.0-beta.6.jar) | [0.100.8+1.20.6](https://modrinth.com/mod/fabric-api/version/ocg4hG3t) |
| 1.20.5 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.5-Fabric-2.2.0-beta.6.jar) | [0.97.8+1.20.5](https://modrinth.com/mod/fabric-api/version/GCdY4I8I) |
| 1.20.4 | 17 | [49.2.13](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.4-Forge-2.2.0-beta.6.jar) | [0.15.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.4-Fabric-2.2.0-beta.6.jar) | [0.96.11+1.20.4](https://modrinth.com/mod/fabric-api/version/htRy7kbI) |
| 1.20.3 | 17 | [49.0.2](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.3-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.3-Fabric-2.2.0-beta.6.jar) | [0.91.1+1.20.3](https://modrinth.com/mod/fabric-api/version/Yolngp3s) |
| 1.20.2 | 17 | [48.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.2-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.2-Fabric-2.2.0-beta.6.jar) | [0.91.6+1.20.2](https://modrinth.com/mod/fabric-api/version/8GVp7wDk) |
| 1.20.1 | 17 | [47.4.32](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.1-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20.1-Fabric-2.2.0-beta.6.jar) | [0.92.13+1.20.1](https://modrinth.com/mod/fabric-api/version/yrEIcolH) |
| 1.20 | 17 | [46.0.14](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.20-Fabric-2.2.0-beta.6.jar) | [0.83.0+1.20](https://modrinth.com/mod/fabric-api/version/n2c5lxAo) |
| 1.19.4 | 17 | [45.4.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.4-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.4-Fabric-2.2.0-beta.6.jar) | [0.87.2+1.19.4](https://modrinth.com/mod/fabric-api/version/nyAmoHlr) |
| 1.19.3 | 17 | [44.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.3-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.3-Fabric-2.2.0-beta.6.jar) | [0.76.1+1.19.3](https://modrinth.com/mod/fabric-api/version/jyKnHEDY) |
| 1.19.2 | 17 | [43.5.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.2-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.2-Fabric-2.2.0-beta.6.jar) | [0.77.0+1.19.2](https://modrinth.com/mod/fabric-api/version/6g95K303) |
| 1.19.1 | 17 | [42.0.9](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.1-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19.1-Fabric-2.2.0-beta.6.jar) | [0.58.5+1.19.1](https://modrinth.com/mod/fabric-api/version/3fY6NddT) |
| 1.19 | 17 | [41.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19-Forge-2.2.0-beta.6.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.2.0-beta.6/Made-in-Abyss-1.19-Fabric-2.2.0-beta.6.jar) | [0.58.0+1.19](https://modrinth.com/mod/fabric-api/version/3KmOcp6b) |

- 共 17 个游戏版本、15 个 Forge 包和 17 个 Fabric 包。MC 1.20.5 和 1.21.2 仅提供 Fabric。需要加载器时，请访问 [Forge](https://files.minecraftforge.net/) 或 [Fabric](https://fabricmc.net/use/installer/) 的安装页。
- MC 1.19、1.19.1 和 1.19.2 的 Forge 版请等数据包加载完再创建世界。在 1.19.2 的自动测试里，界面刚出现就确认创建，曾生成只有原版维度的测试存档。等模组群系加载后，实测可进出和重开。
- MC 1.21.3 的 Forge 53.1.16 可能提示 `forge:bucket_milk#inventory` 缺少三张贴图。单独使用无资源的标题画面退出工具，移除本模组后仍能复现。报告中仅将与对照完全匹配的警告单列。
- MC 1.21 的 Forge 版请用测试过的 **51.0.5**。我们曾在本机不装任何模组的 51.0.33 独立服复现过保存完成后进程不退出。表中未将 51.0.33 计为通过。
- 联机双方用同一游戏版本、加载器、模组和依赖。这里没有覆盖 NeoForge、跨加载器互联、混合服务端或其他模组的任意组合。

## 32 组版本的共同检查

表中每个下载文件都在同一台电脑做过两项检查，合计 64 项。客户端与独立服分别启动，各自使用新建世界。客户端进深渊后穿过六道层界，在保存重开后用原入口回家。独立服写入并重新读取两份个人返程记录，核对材料与生物登记。每次启动还检查生物志里的 30 种当前生物和 68 个旧档条目能各自找到唯一的一页。最后关闭游戏，再检查测试存档。这 64 项检查分开运行，另有四组双客户端联机测试。

每个客户端留了 26 张往返截图。832 张图片的文件校验值各不相同，分辨率均为 1280 × 720。逐张统计颜色，未发现大面积纯色画面或典型的缺失材质亮紫色。这个筛查只能发现一部分渲染问题。判定条件和各图摘要放在 `screenshot_audit`。

**穿上后切到第三人称**　每个客户端另开一个世界。戴上石灯探窟帽，再依次换上七层的整套护甲，每次检查客户端与服务端的头、胸、腿、脚四个装备栏。七套都从正面和背面各拍一次。每版留下 20 张截图，其中 15 张是正面戴帽和整套护甲图，32 版共 480 张装备图。见 `armor_views`。这一轮修复了 Fabric 1.19 渲染护甲时因材质路径错误而崩溃的问题。1.19.1 用同一修复，两版均通过。

另外选了八组测试升降装置。Fabric 测 1.19.3、1.21.2、1.21.3、1.21.4，Forge 测 1.19、1.19.4、1.21.3、1.21.4。每组都查首位乘客在客户端和服务端的位置，确认五层下潜舱连续下降 176 步、共 44 格，再核验二层吊笼往返。这轮复测覆盖了先前五个新版本包中无法登舱的问题。

32 个安装包也从独立解出的 Git 源码重新构建，使用本机已有的依赖和映射文件。逐个比较整个 JAR 文件，32 组的 SHA-256 一致。实测范围、版本与原始摘要见下载页的 Verification.json。

## 两个人能从同一口井回各自的家吗

另开本机独立服，让两个图形客户端同时登录。Fabric 测了 1.20.2、1.20.3 和 1.20.4，Forge 测了 1.20.1。这四组都有两轮连接。三端分别运行，使用同一个版本的发布包。

1. 两人在主世界的出发点分别是 `(48, 180, 16)` 和 `(127, 180, −80)`。各自用罗盘，到了同一个星纹门。两人分开下到 Y −346 的接水池，经过全部七层。Fabric 直接落水，Forge 抓绳下降。
2. 第一人先在七层用掉一件遗物，另一人保留。两人退出，关服再开。检查各自的背包、落脚处和上行保护，第二人再用遗物。两人爬梯回六层，各用第二件，继续爬回五层。
3. 后进井的人先回家。关服后检查两份玩家存档，七层足迹都还在，各自的随身标记和出发点都没串，遗物各消耗两件，保护和待返程记录都已清空。

测试预置了工具、接水池和梯子。井口到下落点、水池到梯底、五层到回程门由程序定位。没有测试公网延迟和大型整合包。完整记录在 `dedicated_pairs`，复测步骤见[双客户端测试](ports/README.md#两台客户端连同一台独立服)。

**同时登录**　此前在 1.20.4 Fabric 独立服上，两人同时第一次进服有机会断开。问题先后出现在动态注册表编码和 Fabric 注册表属性查询。1.20.2 至 1.20.4 的 Fabric 独立服现在会把这两步提前到开服时执行一次。开服时的这一步在本版的六轮测试中花了约 29 至 193 毫秒，玩家登录时仍按原流程同步。

另在 1.20.5 Fabric 运行两轮双客户端同时登录测试。两轮均连接成功，该版本没有加入上述开服步骤。这一项只查登录，七层联机往返仅在前述四组测试中验证。

**1.20.1 Forge 登录超时**　第一次双人往返时，两人都到了七层。关服重开后，只有一人进了世界，另一人连接超时。换一个新测试世界、不改设置，重新跑完了上面的往返。第一次失败与复测都收在 `forge_login_followup`。

为了把进服和下井分开查，又在本机用了两组 47.4.32 独立服。对照组服务端没有模组，另一组只装本版 JAR。两组都用客户端测试工具记录人物进世界后的站位。每一轮都启动或重启服务器，表里只计两人都进了世界的轮次。

| 两个人怎么连 | 空白 Forge 服务端 | 只装来自深渊 |
| --- | ---: | ---: |
| 同时启动，用 Quick Play 直连 | 3 / 4 | 0 / 4 |
| 同时启动，主菜单就绪 60 刻后再连 | 3 / 4 | 1 / 4 |
| 第一人进世界并记下四次位置，再启动第二个客户端 | 4 / 4 | 5 / 6 |

最后一行有一次第一人就断开了，第二个客户端还没启动。错开启动且两人都进服的轮次里，第二人实际发起连接比第一人进世界晚 28 至 40 秒。另开连接调试日志后，装模组同时直连的两轮都成功。样本都来自同一台电脑，不能用来预测公网掉线率。空白服也发生过断开，模组组同时连接时失败更多，原因仍未查明。

**碰到时怎么办**　先让一人进世界，能走动后再让同伴连。有一次超时后，掉线一方回到主菜单，重连同一台测试服，两人就都进去了。另一人一直留在服内。这个重连测试又重开一次，两人首次尝试都连上了。

**长距离下落**　1.20.1 Forge 47.4.32 独立服上，两名测试玩家长时间自由落体时都曾被判为悬空而断线。移除所有模组，换成超平坦主世界从 Y 300 落向水面，也复现了两次断线。测试保留服务器原有的飞行检查。建议在这个版本沿探窟绳分段下井。

## 想接着玩旧档

先退出游戏或关服，完整备份世界、模组和配置，保留一个能用旧版打开的副本。先在另一个副本里试，保持 Minecraft 版本和加载器不变。要回退就恢复备份。

- **加装**。用原版 1.20.4 的隔离存档检查主世界。重新读取 4,096 个方块状态、箱子里的 19 颗绿宝石和 32 处远地高度，进深渊、连续过六道层界、重开后返回主世界。
- **从 2.0.0 或 2.1.0 升级**。分别用两版的 1.20.4 Fabric 归档包新建测试世界，在里面放跨层玻璃、旧锚、物资并写入两条生物志记录。换成本版重开，检查旧门往返、旧钻转星之罗盘、星纹门独立工作，以及封旧门后基岩还原。另检查三个新生成的远端区块，跨七层共 840 个实心方块采样。
- **从 2.2.0-beta.4 或 2.2.0-beta.5 升级**。分别用这两版发布的 1.20.4 Fabric 包新建世界。用星之罗盘入井，在七层先献一件遗物再保存。换包重开后，把人物放到六层测试点，确认上次付的保护生效。再献一件，移到五层测试点。两次越层各用掉一份保护，合计消耗两件遗物。个人返程点、跨层玻璃和生物志第 63、74 号记录都保留下来，传报船的信件只能领一次。Beta 5 还检查了第 95 号位的村民研究记录。以上四个历史版本的安装包校验值见实测记录 `additional_play` 中各项 `migration` 的 `previous_sha256`。
- **第一次启动的提示**。旧存档中解锁过的导流锚和深层导流锚配方已撤下。Minecraft 首次整理配方书时可能报告找不到 `deepwell:relay` 或 `deepwell:deep_relay`。只在历史升级测试中将这两个 ID 的移除提示单列。遇到其他缺失内容，先退出并核对版本。
- **老路与新规则**。旧档里已经生成的井和建筑不会被重画，旧锚不再改变力场。新旧世界都要在深层上行前主动献遗物。七到六、六到五各用一件。[返程与成骸恢复](https://powchan.github.io/made-in-abyss/wiki/#climb)

## 测了哪些玩法

所有数据都来自项目新建的本地测试世界。测试工具会预置材料、控制角色、关闭自然刷怪或把动物放在指定场景中。下列专项检查有明确的游戏版本，不代表每个小版本都逐段走过同一条路线。

| 场景 | 实际操作 |
| --- | --- |
| 1.20.4 Fabric · 第一趟 | 普通难度、无甲、自然刷怪、关闭自然回血。吹两次赤笛，刷两处纹土，采两块矿，爬绳回家时还有 20 点生命。鉴定两件遗物，合成测线盘。另放展示台查太阳玉的亮度从 0 到 15 再到 0。用备用罗盘回同一扇门，在深渊查夜视。另查七处地标、七张拓片和重复拓印 |
| 1.20.1 Forge · 七层往返 | 生存模式备料后自行接绳，井口 Y 254 附近下到 Y −376 再返回。用 632 节绳、70 块圆石，途中停 92 次，两次主动献遗物，返回个人主世界落点 |
| 1.20.4 Fabric 与 1.20.1 Forge · 一层实战 | 普通难度关回血，在 Y 199 的平地惹怒大蛇，先挨一击再用剑。无甲铁剑 8 次命中后剩 18 点生命，下界合金全套和剑 6 次命中后剩 19.568 点。未测坠崖等额外危险。[检查过程](docs/canon-review.md#一层还会不会打不过) |
| 六组客户端 · 满饥饿进食 | 1.19、1.20.6、1.21.4 的 Forge 和 1.20.4、1.21.1、1.21.4 的 Fabric 各吃六份。生存模式下饱食度为 20 时，主手能吃完，每次只退一个碗。两端都核对了效果、等级和剩余时间 |
| 1.20.4 Fabric · 双人 | 一名本机渲染客户端和一名进程内模拟的生存访客，从两处实际使用罗盘，落在同一座井口。两人穿过六道层界，七层仅一人先付，停服重开核对两人的数据。上行分段摆位核验四次独立消耗，中途访客再次退出，两人各自返家 |
| 1.20.4 Fabric 与 1.20.1 Forge · 实景 | 两版分别用本人的白笛下潜、沿石道走到村口、双向经过天上瀑布。检查 8 个环境音事件及字幕。用键盘从生物志目录翻遍 30 种当前生物，用鼠标点选四层小鱼，另查 68 个旧档条目。每版 122 张截图，手册选用其中一部分和其他专项实拍 |
| 1.20.4 Fabric · 观察 | 传报船阻挡和重开投递，回想器跨维度回看，三层幻象消退，龙鬃螺鸩争斗，渡界鸟与寄宿兽。游戏内中英文手册各查 44 页并点击目录跳到第五层 |
| 1.20.1 Forge · 沿途 | 树居化石、墓坡埋葬塔、监视基地吊笼与望远镜、白箱，温泉石灯识别拟水、误饮，大王卵蜥警告和喂食，成骸后重开、恢复人性 |

### 这一版的 14 组新玩法

下表每项都各跑了一次 1.20.4 Fabric 和 1.20.1 Forge。记录里的名字后面加 `-fabric` 或 `-forge`，就能在 `additional_play` 里找到对应的操作结果。场景间使用独立存档，测试工具会预置物资或调整起点。

| 从哪里出发 | 做了什么 | 记录名 |
| --- | --- | --- |
| 奥斯星纹门 | 走过星见之丘和风车，从瀑布旁搭缆车回到出发的门。沿另一边的石阶去泉水里看罗盘，再下到石之方舟和鱼池 | `circuit`、`stone` |
| 一层休息所 | 拿金粒跟鸟找巢，取回物品。煮汤、熏鱼肝、用绒羽生火烤肉 | `beak`、`soup` |
| 遮光测试间 | 戴上石灯探窟帽，转头、放方块、吹笛、摘帽，核对画面和服务端的实际方块 | `cap` |
| 二至四层 | 调节镜片观察并翻生物志，沿根下绳井下到果洞采果，走进温泉浅水处检查恢复 | `lens`、`root`、`bath` |
| 五层悬湖 | 在冰眼抛竿收鱼，采集长成的晶体，检查残片能否重新结晶 | `bait`、`altar` |
| 六层村门 | 取得手绘图，切换目标。沿铜线经过两座钟塔到营地，对照真花与藏虫的花 | `village`、`meadow` |
| 七层光带 | 走到会合点和两头的岔路。让角色受伤，查鸟群盘旋、包扎恢复和连续包扎的消耗 | `tide`、`rescue` |

### 换个游戏版本，照明、手绘图和做饭还能用吗

选了六个客户端再做这三件事。Fabric 用 1.19、1.20.5、1.21.4，Forge 用 1.19、1.20.6、1.21.4。每个组合单独开三个世界。18 项都通过，详见 `version_interactions`。

- **石灯探窟帽**　戴上后转头、放方块、吹笛，切第三人称再摘帽。灯光只在本机显示，照过的地方不会留下光源方块。
- **生骸村手绘图**　在天平处取得地图，分别用按键和鼠标切换目的地，核对村口方位。
- **野炊**　煮莉可汤、保存鱼肝、拿绒羽生火，烤一份鸟肉，最后把成品取出来。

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

剖面取自 1.20.4 Fabric。另用 1.20.1 Forge 的同种子存档作对照。沿井心东西、南北两条取样带去重得到 47 个完整区块，共 8,085,504 个位置。5,147 处方块 ID 有别，其中草的两种注册名占 4,849 处。其余为洞穴藤蔓 226 处、泥土和草方块 45 处、铜 24 处、红蘑菇 2 处，还有一处雪块上方的薄雪。对照只查这两份存档里的方块 ID，不比较属性、方块实体或其他存档。复核数据见实测记录的 `terrain_sample`。

## 安装旧锚的存档会不会变慢

新世界不再获得导流锚。这里测试的是旧世界里原来就有的普通锚和深压锚，它们只为兼容旧记录保留。两种锚都不再修改力场。实测用深板岩作对照，位置相同。

**双人内置服**　1.20.4 Fabric，同一名本机玩家和一名模拟访客。逐次放入 0、64、512、2,048 和 4,096 枚旧锚，再按反方向做一轮。每次预热 96 刻，记录 320 刻。下表单位为毫秒，计时从服务端游戏刻开始，到探针在结束回调里完成记录之前为止。这里不包括等待下一刻的时间，也不代表客户端帧率。

| 旧锚数 | 样本数 | 中位数 | 95% 分位 | 最长 |
| ---: | ---: | ---: | ---: | ---: |
| 0 | 640 | 1.14 | 3.80 | 25.99 |
| 64 | 640 | 1.06 | 3.01 | 8.94 |
| 512 | 640 | 0.95 | 1.78 | 12.34 |
| 2,048 | 640 | 1.07 | 2.76 | 10.17 |
| 4,096 | 640 | 1.09 | 2.33 | 12.79 |

这 3,200 刻里，没有一刻超过 50 毫秒。耗时最长的一刻是 25.99 毫秒，出现在没有旧锚的对照组。旧锚从 0 增至 4,096 枚，每刻耗时的中位数从 1.14 毫秒变为 1.09 毫秒，没有随旧锚数量持续增长。

两组又各做了四次往返。两名玩家离开，等四个区块自然卸载，再回到原处。**卸载期间两组都出现过超过 50 毫秒的游戏刻**。深板岩组共记录 104 刻，18 刻超过 50 毫秒，最长 70.47 毫秒。旧锚组共记录 101 刻，16 刻超过 50 毫秒，最长 55.97 毫秒。重载时各记录 96 刻，最长分别为 51.40 和 35.74 毫秒，只有深板岩组的一刻超过 50 毫秒。单凭这几次往返，没有办法把短暂停顿归因于旧锚。

**独立服对照**　1.20.4，测试时没有接入玩家。Fabric 和 Forge 各跑两批。第一批按「深板岩、旧锚、旧锚、深板岩」的顺序，第二批换成「旧锚、深板岩、深板岩、旧锚」。每次都新建一个世界，测完关服，再重开测一次。合计 16 个世界、32 轮。每轮预热 80 刻，交替记录各 160 个空闲刻和查询刻。查询时每刻取八个点，每十次另测一次平面和竖向读数。重开后，核对四个区块内共 4,096 个位置的方块和方块实体。32 轮的力场读数之和相同。

| 加载器 | 放置的方块 | 空闲刻中位数（毫秒） | 查询刻中位数（毫秒） | 查询刻 95% 分位（毫秒） | 只计查询中位数（微秒） |
| --- | --- | ---: | ---: | ---: | ---: |
| Fabric | 深板岩 | 1.692 | 1.429 | 3.995 | 15.10 |
| Fabric | 旧锚 | 2.227 | 1.937 | 6.012 | 19.10 |
| Forge | 深板岩 | 1.543 | 1.314 | 5.496 | 14.60 |
| Forge | 旧锚 | 1.531 | 1.337 | 5.629 | 15.50 |

每列先算每轮的统计值，再取同组八轮的中位数。合并两批后，与深板岩相比，4,096 枚旧锚组的查询刻中位数在 Fabric 上高 0.509 毫秒，在 Forge 上高 0.023 毫秒。单计查询代码，中位数分别高 4.00 和 0.90 微秒。

按批次拆开看，第一批的查询刻中位数在 Fabric 和 Forge 上分别高 0.626 和 0.686 毫秒。换顺序后，Fabric 高 0.233 毫秒，Forge 低 0.080 毫秒。Fabric 空闲刻的合并中位数也高了 0.536 毫秒。两批有波动，这组测试没能把旧锚本身的成本与后台负载等因素完全分开。不能据此预测大型服务器的表现。两批的原始数据在实测记录的 `timings.dedicated` 和 `timings.dedicated_reverse`，合并值在 `timings.dedicated_combined`，时间单位为纳秒。

新世界第一次请求区块时还没有放置对照方块。重开时旧区块又可能已经载入，所以这里不把 `requestChunksNs` 当作独立的磁盘重载耗时。离开再进入的耗时见上面的内置服测试。

## 数据与复测

- 539 个方块、944 个物品登记项、98 个生物登记项、5 个其他实体。野外和据点可遇见 30 种生物，其余登记位保留旧记录。方块和物品也含旧档兼容项。
- 845 条通用配方及解锁、635 张战利品表、48 个原版标签文件、适用版本的 7 个装备修理标签。中英文每种语言各 2,190 条。1.19 系列另有一把探窟刷、一条配方和一项译名。
- [测试命令与预置条件](ports/README.md)列出了如何构建模组、隔离创建世界、运行测试、检查关服后的存档并重建手册。[设定复核](docs/canon-review.md)列出游戏改编和待核项目。

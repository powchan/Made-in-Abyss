# Made in Abyss 2.1.0 兼容与实测

[安装教程](https://powchan.github.io/made-in-abyss/wiki/#guide-install)　[七层剖面地图](https://powchan.github.io/made-in-abyss/wiki/#atlas)　[正式版与校验值](https://github.com/powchan/Made-in-Abyss/releases/tag/v2.1.0)　[实测报告](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-2.1.0-report.zip)

## 选择安装包

先确认 **Minecraft Java 版的完整版本号**。同一行选 Forge 或 Fabric 其中一种。表中的加载器版本是本次实际测试所用版本。单击版本号可以下载该行对应的模组 JAR。Fabric 用户还需安装最右列的 Fabric API。不要把两个加载器的模组同时放进 `mods`。

| Minecraft | Java | Forge 版模组 | Fabric 版模组 | Fabric API 依赖 |
| --- | ---: | --- | --- | --- |
| 1.21.4 | 21 | [54.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.4-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.4-Fabric-2.1.0.jar) | [0.119.4+1.21.4](https://modrinth.com/mod/fabric-api/version/p96k10UR) |
| 1.21.3 | 21 | [53.1.16](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.3-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.3-Fabric-2.1.0.jar) | [0.114.1+1.21.3](https://modrinth.com/mod/fabric-api/version/wLq4rGsB) |
| 1.21.2 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.2-Fabric-2.1.0.jar) | [0.106.1+1.21.2](https://modrinth.com/mod/fabric-api/version/UEjZZNue) |
| 1.21.1 | 21 | [52.1.22](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.1-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21.1-Fabric-2.1.0.jar) | [0.116.19+1.21.1](https://modrinth.com/mod/fabric-api/version/xAFIszFy) |
| 1.21 | 21 | [51.0.5](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.21-Fabric-2.1.0.jar) | [0.102.0+1.21](https://modrinth.com/mod/fabric-api/version/oGwyXeEI) |
| 1.20.6 | 21 | [50.2.17](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.6-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.6-Fabric-2.1.0.jar) | [0.100.8+1.20.6](https://modrinth.com/mod/fabric-api/version/ocg4hG3t) |
| 1.20.5 | 21 | — | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.5-Fabric-2.1.0.jar) | [0.97.8+1.20.5](https://modrinth.com/mod/fabric-api/version/GCdY4I8I) |
| 1.20.4 | 17 | [49.2.13](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.4-Forge-2.1.0.jar) | [0.15.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.4-Fabric-2.1.0.jar) | [0.96.11+1.20.4](https://modrinth.com/mod/fabric-api/version/htRy7kbI) |
| 1.20.3 | 17 | [49.0.2](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.3-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.3-Fabric-2.1.0.jar) | [0.91.1+1.20.3](https://modrinth.com/mod/fabric-api/version/Yolngp3s) |
| 1.20.2 | 17 | [48.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.2-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.2-Fabric-2.1.0.jar) | [0.91.6+1.20.2](https://modrinth.com/mod/fabric-api/version/8GVp7wDk) |
| 1.20.1 | 17 | [47.4.32](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.1-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20.1-Fabric-2.1.0.jar) | [0.92.13+1.20.1](https://modrinth.com/mod/fabric-api/version/yrEIcolH) |
| 1.20 | 17 | [46.0.14](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.20-Fabric-2.1.0.jar) | [0.83.0+1.20](https://modrinth.com/mod/fabric-api/version/n2c5lxAo) |
| 1.19.4 | 17 | [45.4.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.4-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.4-Fabric-2.1.0.jar) | [0.87.2+1.19.4](https://modrinth.com/mod/fabric-api/version/nyAmoHlr) |
| 1.19.3 | 17 | [44.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.3-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.3-Fabric-2.1.0.jar) | [0.76.1+1.19.3](https://modrinth.com/mod/fabric-api/version/jyKnHEDY) |
| 1.19.2 | 17 | [43.5.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.2-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.2-Fabric-2.1.0.jar) | [0.77.0+1.19.2](https://modrinth.com/mod/fabric-api/version/6g95K303) |
| 1.19.1 | 17 | [42.0.9](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.1-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19.1-Fabric-2.1.0.jar) | [0.58.5+1.19.1](https://modrinth.com/mod/fabric-api/version/3fY6NddT) |
| 1.19 | 17 | [41.1.0](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19-Forge-2.1.0.jar) | [0.18.6](https://github.com/powchan/Made-in-Abyss/releases/download/v2.1.0/Made-in-Abyss-1.19-Fabric-2.1.0.jar) | [0.58.0+1.19](https://modrinth.com/mod/fabric-api/version/3KmOcp6b) |

- 共 17 个游戏版本、15 个 Forge 包和 17 个 Fabric 包。MC 1.20.5 和 1.21.2 仅提供 Fabric。需要加载器时，请访问 [Forge](https://files.minecraftforge.net/) 或 [Fabric](https://fabricmc.net/use/installer/) 的安装页。
- MC 1.19、1.19.1 和 1.19.2 的 Forge 版请等数据包加载完再创建世界。在 1.19.2 的自动测试里，界面刚出现就确认创建，曾生成只有原版维度的测试存档。等模组群系加载后，实测可进出和重开。
- MC 1.21.3 的 Forge 53.1.16 可能提示 `forge:bucket_milk#inventory` 缺少三张贴图。单独使用无资源的标题画面退出工具，移除本模组后仍能复现。报告中仅将与对照完全匹配的警告单列。
- MC 1.21 的 Forge 版请用测试过的 **51.0.5**。我们曾在本机不装任何模组的 51.0.33 独立服复现过保存完成后进程不退出。表中未将 51.0.33 计为通过。
- 所有版本都含 488 个方块、67 种生物和 869 条通用配方。MC 1.19 系列多一把探窟刷和一条羽毛配方，共 806 个物品、870 条配方。其余版本为 805 个物品，包含方块的物品形态。1.19 系列独立服还实测了三列竖排合成、横排拒绝和断崖丝无序配方。
- 逐包核对 553 张战利品表、48 个原版标签文件及适用的 7 个装备修理标签。中英文语言文件逐项配对，每种语言各 1,462 条，1.19 系列各 1,463 条。物品和方块名称、消息参数均已检查。
- 联机时每个客户端和服务器使用相同的游戏版本、加载器、模组及必要依赖。未测试 NeoForge、混合服务端、跨加载器互联和其他模组的任意组合。
- 从 2.0.0 升级时，请保留 MC 1.20.4 Fabric。关服后备份完整存档和配置，在副本上换包并检查物品与锚门。没有验证跨 MC 版本、跨加载器迁移或降级。旧版仍可在 [v2.0.0](https://github.com/powchan/Made-in-Abyss/releases/tag/v2.0.0) 下载。

## 存档与玩法回归

| 范围 | 实际核验项目 |
| --- | --- |
| 每个成品客户端 | 从天然基岩开井，进入深渊，操作探窟手册，沿受保护的回程梯上升，查看出口负荷与停步恢复，生存模式下连续跨越六次层界，保存重开后返程 |
| 每个独立服 | 启动两个进程先后加载同一测试世界，检查注册表、配方、实体、七个群系、两处不同高度的锚、红石和转向、两份独立入口及图鉴、试炼和邮件记录 |
| 1.20.4 双加载器 | 无测试驱动的独立服保存与读档，4,096 枚导流锚的数值与分段耗时，重载后复核同一组位置 |
| 1.20.4 Fabric | 30 项单元测试、38 项 GameTest、双人共门与封门冲突、旧版升级、已有主世界加装、生态、鉴定、传报船、七层装备、七座遗迹和机关领取 |

客户端和独立服用的是同一批发布文件，校验值见[逐包清单](wiki-src/distributions.json)。客户端测试由程序操作本地游戏，包含提供工具、布置落水点和移动角色。双人场景用一名真实客户端玩家和一个模拟连接的服务端玩家，验证独立物品栏、不同位置与重连。独立服上的双 ID 验证只检查存档隔离。联网账号验证、真实广域网对战和多人压力上限不在这组测试内。

### 退出游戏后的存档核对

每个组合另取客户端和独立服的最终存档各一份。退出游戏后从磁盘读取维度、七层群系顺序、到访记录和区块文件。客户端存档须有双向配对的两扇锚门，开井人须与测试玩家一致，玩家须回到原井口正上方。独立服存档须保留两位玩家各自的到访和观察记录，机关进度仅属于操作过它的玩家，邮件已领取，两枚锚保留各自的类型、朝向和供电状态。

结果在实测报告各组合的 `closed_world` 字段内。报告不包含原始存档或玩家标识。实机图索引另收录 Wiki 的 68 张图和 12 张领奖、读档与升级记录。

## 修复与性能

- 修复旁观者先抵达一层后切换回生存模式，导致漏记该层和首次进入警告的问题。
- 修复移植版 1.20.2、1.20.3 Forge 重启后无法恢复部分模组存档的问题。复查内容包括配对入口、图鉴、邮件和遗迹进度。
- 修正新版群系数据、装备和物品模型的格式。导流锚按已加载区块缓存有效状态，通电、转向、拆除和替换时更新。休息、下降以及上升宽限期内不再为诅咒重复测量，手持测绘仪的读数继续刷新。
- 1.20.4 Fabric 的力场查询测试按旧、新、新、旧四轮对照。移动点位每轮测 720 次，测绘每轮测 240 次，另有预热。下表取每个版本两轮中位数的中位数。12 组采样结果一致。

| 导流锚 | 移动采样中位数 | 测绘中位数 | 移动采样分配中位数 |
| ---: | ---: | ---: | ---: |
| 0 | 1.20 → 1.65 μs | 12.40 → 15.45 μs | 688 → 368 B |
| 64 | 4.70 → 2.15 μs | 54.45 → 38.00 μs | 1,208 → 488 B |
| 512 | 31.55 → 7.55 μs | 87.80 → 67.85 μs | 3,580 → 448 B |
| 4,096 | 81.90 → 35.95 μs | 368.15 → 194.75 μs | 22,784 → 448 B |

空场的查询耗时略有增加。密集区的移动采样耗时和分配量下降。以上只反映本机测量的单次查询，不能推导全服 TPS 或客户端帧率。完整报告包含独立服测试、每次重载后的校验值、原始测量摘要和截图。复测方法见[开发与验证说明](ports/README.md)。

### 4,096 枚导流锚的独立服对照

使用 MC 1.20.4 Fabric 和两个版本的成品包。按旧、新、新、旧的顺序开四个隔离世界，每个世界先在四个相邻区块按 32 × 32 × 4 摆放 4,096 枚导流锚，再关服重开。八轮都在 169 个位置逐点复核，力场读数与直接计算一致，累计校验值也相同。

每轮预热 80 刻，然后每 40 刻切换一次空闲与查询状态，各记录 160 刻。查询刻会测量 8 个移动点位，每 10 个查询刻额外做一次平面与垂向测绘。表内取每个版本四轮统计值的中位数，单位为毫秒。

| 测量项 | 2.0.0 | 2.1.0 |
| --- | ---: | ---: |
| 布置或重载后的首次建表 | 7.427 | 5.066 |
| 查询本身的中位数 | 0.695 | 0.325 |
| 查询本身的 P95 | 1.991 | 0.816 |
| 空闲刻中位数 | 1.516 | 1.362 |
| 空闲刻 P95 | 5.677 | 4.867 |
| 查询刻中位数 | 2.064 | 1.642 |
| 查询刻 P95 | 5.132 | 4.263 |

查询耗时单独计时。空闲刻与查询刻记录的是服务端事件之间的时间，还会受区块活动、JVM 预热和系统负载影响。8 个点位用程序模拟，没有接入 8 名玩家。逐轮数据见实测报告中的 `performance/dedicated.json`。

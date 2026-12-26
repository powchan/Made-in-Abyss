# 多版本构建与复测

这里是 [Made in Abyss](../README.md) 的发行构建入口。只想游玩时，直接用 [Wiki 选包](https://powchan.github.io/made-in-abyss/wiki/#settings)。每个游戏实例只安装一个匹配的模组 JAR。请按 [兼容表](../COMPATIBILITY.md) 选择 Java 和依赖。

## 预览版地标复测

2.2.0-beta.2 的模型、语言和数据已入源目录。重新绘制地标物品或重建生物数据时，依次运行 `python -X utf8 tools/site_fauna.py` 和 `python -X utf8 tools/landmark_resources.py`。不要单独用旧版生成器覆盖已合并的资源。

先完整构建 1.20.4 Fabric，按下文准备客户端资源。运行 `python -X utf8 ports/landmark_check.py` 会新建一次性生存世界，在主世界使用星之罗盘进入第一层，再通过测试程序移到各层，逐处验证入口、指路、力场与拓片。在游戏中生成地标，拍摄时切创造模式和夜视。三种野生动物由测试程序放到各自栖息地，村民由游戏调度。测试程序和存档均不进模组包。独立服的 `1.20.4 fabric` 测试另含两名模拟玩家、交易、治疗、刻名和重启后赔付。所有组合的独立服驱动另查同一锚门下两名玩家各自的出发位置，重启后逐人核对。

用 `python -X utf8 tools/landmark_guide.py` 生成地标手记。可选照片放在 `review/星之罗盘/实拍/`，名称依次为 rim、forest、fault、goblets、sea、city、vortex，使用 PNG。全部版本的安装包放在 `review/星之罗盘/安装包/` 后用 `--packages` 构建含下载选择器的版本。正式版公开 Wiki 的数据仍对应 2.1.0。

完整预览目录可以用 `python -X utf8 ports/landmark_preview.py package` 生成。该命令核对全部模组包和数据的一致性，只向本地预览目录写入。用最新开发源码执行 `gradlew.bat --offline test runGameTest` 并按下文完成独立服和客户端复测后，选取地标客户端原图放入手记目录。用 `python -X utf8 ports/landmark_preview.py report` 核对实拍来源、生成记录与含选包工具的手记。

## 构建一个版本

在项目根目录运行。发行验证使用 Windows x64、Python 3.11、完整的 JDK 17 和 JDK 21。脚本使用 Python 标准库，需启用断言。建议使用没有空格的短工作目录，确保 Windows 可以创建深层文件。先把 `JAVA17_HOME`、`JAVA21_HOME` 指向相应 JDK。如果仅构建一个版本，也可以用 `JAVA_HOME` 指定该版本的 JDK。

```powershell
python -X utf8 ports/build.py forge 1.20.1
python -X utf8 ports/build.py fabric 1.20.1
```

成品在 `build/ports/`，例如 `Made-in-Abyss-1.20.1-Forge-2.2.0-beta.2.jar`。同一条命令可追加多个游戏版本。MC 1.20.5 和 1.21.2 只提供 Fabric。版本参数按 [versions.json](versions.json) 精确匹配。

- 首次运行读取 Mojang 版本元数据、游戏库、Forge 安装器或 Fabric 运行库、Yarn 和映射工具，校验下载内容后写入 `.cache/matrix`。旧版完整 Fabric API 从 Modrinth 获取。网络中断后可重试，已校验的文件会复用。用 `DEEPWELL_FETCH_THREADS` 控制并发下载数。
- `python ports/fetch.py 1.20.4` 准备两种加载器的构建依赖。随后可用 `python ports/build.py forge 1.20.4 --offline` 或 `python ports/build.py fabric 1.20.4 --offline` 复用本地依赖。运行客户端前还需要下方的资源准备步骤。
- `--compile` 只检查编译。运行验证前请进行完整构建。变更加载器或映射版本时请使用新的工作副本，避免旧的本地映射缓存影响结果。
- `src/main` 是 1.20.4 Fabric 开发源码。根目录的 Gradle 用于基础版本和 GameTest。发行包由上述脚本从同一套玩法和资源生成，支持的游戏版本、元数据、重映射和打包方式随加载器调整。

## 从源码到发布包

1. `fetch.py`、`toolchain.py` 与 `mappings.py` 处理公开依赖、安装器步骤和本地编译映射。游戏程序和中间 JAR 只留在本地缓存。
2. `prepare.py` 与 `legacy.py`、`modern.py`、`evolution.py` 按版本调整 API。Forge 使用 `forge_sources.py` 和 `forge/` 的注册、事件、网络、界面适配。生成的 Java 文件只用于构建和排错，改动应回到共用源码或适配脚本。
3. `build.py` 用匹配的 JDK 编译，重映射到运行环境。`bundle.py` 与 `port_data.py` 处理维度、配方、战利品、物品模型等资源。最终只装入本模组类和资源。原版、加载器、Fabric API 和测试驱动均不放入成品。
4. 构建全部版本后运行 `python ports/parity.py`。这个检查器直接读取发行包，按各版配方、解锁条件和模型的数据格式解析，对比 1.20.4 Fabric。它还会比对 553 张战利品表、48 个标签文件，检查新版本的装备修理标签、模型贴图和中英文名称、消息占位符。独立服测试另外验证 1.19 系列补入的刷子配方。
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
| `client` | 正式包、游戏客户端与内置服务器，检查星之罗盘下潜、手册、上升、导流、七层连续下落、保存后重新进入与返程 |
| `server` | 独立服连续启动两次，检查注册项、实体、配方、导流锚、两个独立玩家 ID 的入口与图鉴、试炼进度和传报船物品 |
| `both` | 针对每个指定的加载器依次运行独立服和客户端测试 |
| `clean` | 独立服只加载正式包和必要依赖，通过游戏命令放置两枚不同高度的锚，关服重启后复查 |
| `load` | 1.20.4 独立服的 4,096 枚导流锚压力测试，直接计算作为数值对照 |

测试驱动单独编译。客户端测试会准备工具、移动角色、设置落水点并截图，关卡结果由游戏实际计算。服务端双 ID 测试检查存档记录，双人操作场景另见下节。报告写入 `.cache/matrix/reports`，按游戏版本、加载器、测试类型和成品 SHA-256 区分。

## 1.20.4 Fabric 专项回归

先完成 `python ports/build.py fabric 1.20.4` 和 `python ports/runtime.py 1.20.4`，再用 JDK 17 执行以下命令。迁移测试将旧包当作输入，先创建一个隔离的旧世界。请将已归档的旧版 JAR 路径替换为实际路径。

```powershell
.\gradlew.bat build remapClientDriver
.\gradlew.bat --init-script review/qa.init.gradle remapReview
python ports/upgrade.py migration --old "build/libs/deepwell-1.20.4-2.0.0.jar"
python ports/upgrade.py upgrade pair expedition atlas sites loadout route
```

- `migration` 验证旧版生成的门、背包、建筑、导流与回程。`upgrade` 从没有本模组的测试世界起步，检查既有主世界内容。
- `pair` 通过一个游戏客户端和模拟连接的第二名玩家，检查共门下潜、分别保存、重载后回程、离线占用和同一刻封门冲突。两个玩家具有独立身份、物品栏和位置。
- 其余场景检查刷取、鉴定、寄送、七套装备、图鉴、遗迹、工坊、移动与领取奖励。细节见[项目说明](../README.md)。

## 性能复测

```powershell
python ports/verify.py load 1.20.4 --loader both --eula-agreed
python ports/dedicated_bench.py "build/libs/deepwell-1.20.4-2.0.0.jar" --eula-agreed
```

先完整构建对应加载器。后者只比较 Fabric 1.20.4 的原始 2.0.0 包和当前成品，按旧、新、新、旧的顺序运行四组，每组含独立服创建与重载。每轮先预热 80 刻，再交替记录 160 个空闲刻与 160 个查询刻。每个查询刻模拟 8 个点位，每 10 个查询刻附加一次平面和垂向测绘。统计结果在 `.cache/matrix/dedicated-report.json`，单位是纳秒。测量的是指定查询与测试回调所覆盖的刻内时间，不等同于实际玩家数或整服 TPS。

若要只测量力场算法，可为基础版本的 `runGameTest` 设置 `DEEPWELL_BENCH=true`。保留多轮日志，前后版本必须使用同一份 `SurveyChecks.java`。用 `python ports/benchmarks.py --before 旧版日志1 旧版日志2 --after 新版日志1 新版日志2 --write .cache/matrix/dense-report.json` 比较 12 组输出校验值、耗时和分配量。

## 生成发布目录

`python ports/catalog.py --write` 逐个检查成品、加载器声明、资源数量以及两类运行记录。只有全部版本的成品与测试记录一致，才会更新 `wiki-src/distributions.json`。发布前请保留测试用的新世界。`save_check.py` 会从这些已关闭的世界中读取 NBT 和区域文件，复查双向门、最终玩家位置、导流锚、观察和试炼记录。报告只附核验摘要。

随后按 [Wiki 构建说明](../wiki-src/README.md) 生成离线单文件和在线静态站点。日常开发无需覆盖已发布的清单。打包流程不自动推送仓库或发布 Release。

要重建发布目录，需要先通过上述回归和性能测试。`python ports/release.py --photo-paths` 会输出当前 1.20.4 Fabric 成品对应的截图路径。用这些路径执行 [Wiki 构建说明](../wiki-src/README.md) 中的 `pack-v2.ps1`，完成网页和 PDF 后运行 `python ports/release.py`。该命令检查 68 份原图和网页图片、32 份 JAR 及各自的记录，生成报告和附件清单。目标目录 `release/Made-in-Abyss-2.1.0` 应当尚不存在。重复打包时可用 `--output release/新的目录名`。脚本拒绝覆盖已有目录。

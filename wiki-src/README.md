# 《来自深渊》2.0.0 离线资料

在玩家包里直接打开 `来自深渊-Wiki.html` 或 `来自深渊-探窟入门.pdf` 就能阅读。不需要联网或运行下面的命令。

## 从源码和实测包重新生成

以下步骤用 Windows PowerShell 和 Python 3.11 标准库。从源码包的 `deepwell` 目录执行。先用 Java 17 执行 `.\gradlew.bat build`。也可以把原玩家包里的 `deepwell-1.20.4-2.0.0.jar` 放在 `build\libs` 中。资料生成器从这个 JAR 读取语言、配方、模型和材质。

1. 将本版 `-report.zip` 解压到工作目录下的 `report`，确认存在 `report\screenshots\atlas`。也可以用自己运行四个测试场景所得的原图目录。
2. 运行下方命令，将游戏截图转为 JPEG 并嵌入单文件 Wiki。脚本选取 68 张原始截图。只做编码转换，保留实际拍摄内容。第一版截图与旧缓存均不需要。
3. `verify.py` 在项目的 `.cache` 下生成浏览器测试页面。用单独的本地浏览器配置打开 `wiki-check.html`，等待界面报告检查结果。多宽度组合页面有 `wiki-checksmall.html`、`wiki-checktab.html` 和 `wiki-checkwide.html`。如浏览器禁止本地框架共享文件，用临时静态服务器仅在本机浏览这些测试页。成品 Wiki 本身不要求开启文件访问选项。
4. `primer.py` 生成适合 A4 的 `tmp\pdfs\primer.html`。用 Chromium 浏览器打印，比例 100%，启用背景图形，无边距，关闭页眉页脚。保存为 `output\pdf\来自深渊-探窟入门.pdf`，检查输出共 10 页。

```powershell
.\wiki-src\pack-v2.ps1 -Atlas report\screenshots\atlas -Base report\screenshots\base -Expedition report\screenshots\expedition -Pair report\screenshots\pair
python -X utf8 wiki-src/build.py
python -X utf8 wiki-src/verify.py
python -X utf8 wiki-src/primer.py
```

## 修改及复测

- `data.py`、`atlasdata.py` 读取成品资源并建立索引。`build.py` 检查配方原料、图标、引用、条目和图片，再输出 `wiki\来自深渊-Wiki.html`。
- `expansion.py` 包含大遗迹、生物和装备讲解。其它主题按文件拆分。调整模组后请一并检查攻略中写明的数值和使用条件。
- `app.js` 负责检索、试算、翻页和读者本机的勾选记录。`checks.js` 仅在测试页面使用。
- `tools\release.py` 只接受本地复测的八个独立目录，要求模组和 Fabric API 与打包输入逐字节相同。使用 `python -X utf8 tools/release.py --help` 查看参数。实测包内包含去除本机路径及主机名的结果、日志节选和原图，不含完整测试实例、账号、游戏文件或存档。

## 探窟教程

[教程目录](https://powchan.github.io/made-in-abyss/wiki/#guides)覆盖初次探窟、七层实战与专项技巧。教程页的勾选进度、行囊清单和笔记由浏览器本地管理。计算器不会读取玩家存档。

- `tutorial_start.py` 编写入门流程，合成用量取自本版配方。
- `tutorial_layers.py` 记录七层的实际操作，例题对应实测包的 `evidence/route/puzzles.txt`。实际解谜以当前存档路碑为准。
- `tutorial_projects.py` 讲解装备、营地、寄货、白笛、交易、两类首领和返程救援。
- `tutorials.py` 生成目录、步骤与相关词条链接。调整步骤次序时请兼顾浏览器里已保存的勾选记录。`tutorials.js` 和 `tutorials.css` 提供交互和版式。
- `checks.js` 检查下载入口、教程筛选、进度导出、练习反馈、用料与负荷等计算。线上版和单文件版都能从首页跳到 [GitHub 最新发布页](https://github.com/powchan/Made-in-Abyss/releases/latest)。

## 发布到静态站点

使用以上步骤从当前分支重新生成的 `wiki/来自深渊-Wiki.html`。原版 v2.0.0 玩家整包内保留了发布当天的离线 Wiki，直接用它导出会缺少后来增补的教程。命令的第二个参数是要新建的输出目录。

```powershell
python -X utf8 wiki-src/export_web.py "wiki/来自深渊-Wiki.html" "dist/made-in-abyss/wiki"
```

脚本会生成首页、图鉴数据和独立的实机图片。把整个 `made-in-abyss/wiki/` 目录放到博客发布根目录，保持子目录结构。用 Hexo 重新发布博客时，请在生成后、部署前把该目录复制到 `public/made-in-abyss/wiki/`，以免生成过程清空已有的 Wiki。也可以把它放在 Hexo 的 `source/made-in-abyss/wiki/`，在原有 `skip_render` 配置中追加 `made-in-abyss/wiki/**` 并确认资源原样输出。

[阅读在线版](https://powchan.github.io/made-in-abyss/wiki/)　·　[下载对应版本的玩家包和实测包](https://github.com/powchan/Made-in-Abyss/releases/tag/v2.0.0)

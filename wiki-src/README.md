# Made in Abyss 《来自深渊》2.1.0 离线资料

在玩家包里直接打开 `来自深渊-Wiki.html` 或 `来自深渊-探窟入门.pdf` 就能阅读。不需要联网或运行下面的命令。

## 从源码和实测包重新生成

在项目根目录中使用 Windows PowerShell、Python 3.11 和 Java 17。用 `python ports/build.py fabric 1.20.4` 构建资料所需的 JAR，或从发布页下载 `Made-in-Abyss-1.20.4-Fabric-2.1.0.jar` 放进 `build/ports`。资料生成器从这个 JAR 读取语言、配方、模型和材质。`distributions.json` 对应发布时通过双端测试的文件，复建同一版时无需重写。

1. 将本版 `Made-in-Abyss-2.1.0-report.zip` 解压到工作目录下的 `report`，确认存在 `report\screenshots\atlas`。也可以用自己运行四个测试场景所得的原图目录。
2. 运行下方命令，将游戏截图转为 JPEG 并嵌入单文件 Wiki。脚本选取 68 张原始截图。只做编码转换，保留实际拍摄内容。第一版截图与旧缓存均不需要。
3. `verify.py` 在项目的 `.cache` 下生成浏览器测试页面。用单独的本地浏览器配置打开 `wiki-check.html`，等待界面报告检查结果。多宽度组合页面有 `wiki-checksmall.html`、`wiki-checktab.html` 和 `wiki-checkwide.html`。如浏览器禁止本地框架共享文件，用临时静态服务器仅在本机浏览这些测试页。成品 Wiki 本身不要求开启文件访问选项。
4. `primer.py` 生成适合 A4 的 `tmp\pdfs\primer-2.1.0.html`。用 Chromium 浏览器打印，比例 100%，启用背景图形，无边距，关闭页眉页脚。保存为 `output\pdf\Made-in-Abyss-2.1.0-Guide.pdf`，检查输出共 24 页，点击第 2 页目录、第 24 页速查的页码和各页底部的翻页链接。文件内部跳转可离线用，在线详解需要联网。在不打包的情况下试用离线百科时，将同一份 PDF 另存为 `wiki\来自深渊-探窟入门.pdf`，让下载区的相对链接也能打开。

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
- 下载选择器使用 `downloads.py`、`downloads.js` 和 `downloads.css`。正式版的校验值由 `python ports/catalog.py --write` 生成，要求客户端与独立服验证记录匹配同一份文件。
- 公开网页导出时，图鉴数据与界面代码保存在同一份带内容指纹的 JS 文件内。即使该文件暂时不可用，静态封面仍提供最新发布、选包表和 PDF 链接。完整页面还提供离线 Wiki 下载。
- `journal.css`、`art/rim.jpg` 与 `art/descent.jpg` 提供探窟手记主题。两幅示意插画的生成信息见 [插画说明](art/README.md)。七层地图与实机截图分开标注。地层词条、教程与地区物品共享对应的剖面局部插画。

## 探窟教程

[七层全程攻略](https://powchan.github.io/made-in-abyss/wiki/#journey) 从第一次下井讲到带冠冕回家。[分项教程](https://powchan.github.io/made-in-abyss/wiki/#guides) 可以单独查安装、发掘、七层机关、装备与救援。勾选进度、行囊清单和笔记由浏览器保管，页面不会读取玩家存档。

- `journey_data.py` 编写十章路线。`journey.py` 把每章的三个路标、对应配方、七层地图和分项教程连起来。`journey.js`、`journey.css` 负责接续阅读、筛选和排版。保留章节键名和路标顺序，以免读者勾选的进度错位。
- `handbook.py` 维护 [主副手速查](https://powchan.github.io/made-in-abyss/wiki/#hands) 的 55 种操作。主手、副手、准星目标与是否潜行要分别对照对应交互代码。
- `primer.py` 和 `primer.css` 输出 A4 入门手册。游戏版本、合成格、物品名、图标和图片取自 Wiki 使用的同一份数据。重新输出后核对七层高度、机关示例、内部目录、页脚间距和所有链接。

- `tutorial_start.py` 编写入门流程。索引以 1.20.4 的 869 条通用配方为准，刷子页另画了 1.19 系列的竖排羽毛配方。
- `tutorial_layers.py` 记录七层的实际操作，例题对应实测包的 `evidence/route/puzzles.txt`。实际解谜以当前存档路碑为准。
- `tutorial_projects.py` 讲解装备、营地、寄货、白笛、交易、两类首领和返程救援。
- `tutorials.py` 生成目录、步骤与相关词条链接。调整步骤次序时请兼顾浏览器里已保存的勾选记录。`tutorials.js` 和 `tutorials.css` 提供交互和版式。
- `checks.js` 检查全程攻略、30 个路标、速查检索、下载入口、教程筛选、进度导出、练习反馈、用料与负荷等计算。线上版和单文件版都能从首页跳到 [GitHub 最新发布页](https://github.com/powchan/Made-in-Abyss/releases/latest)。

## 发布到静态站点

使用以上步骤从当前分支重新生成的 `wiki/来自深渊-Wiki.html`。原版 v2.0.0 玩家整包内保留了发布当天的离线 Wiki，当前分支另外包含安装选择器、插画地图和教程。命令的第二个参数是要新建的输出目录。

```powershell
python -X utf8 wiki-src/export_web.py "wiki/来自深渊-Wiki.html" "dist/made-in-abyss/wiki" --public-url "https://powchan.github.io/made-in-abyss/wiki/"
```

脚本会生成首页、图鉴数据、独立插画和实机图片。下载链接直接写入首页，即使图鉴数据暂时无法加载也能使用。`--public-url` 用于生成分享时的链接和封面。部署到其它位置时请改成对应地址，或省略这个可选参数。把整个 `made-in-abyss/wiki/` 目录放到博客发布根目录，保持子目录结构。用 Hexo 重新发布博客时，请在生成后、部署前把该目录复制到 `public/made-in-abyss/wiki/`，以免生成过程清空已有的 Wiki。也可以把它放在 Hexo 的 `source/made-in-abyss/wiki/`，在原有 `skip_render` 配置中追加 `made-in-abyss/wiki/**` 并确认资源原样输出。

[阅读在线版](https://powchan.github.io/made-in-abyss/wiki/)　·　[下载对应版本的模组和实测包](https://github.com/powchan/Made-in-Abyss/releases/tag/v2.1.0)

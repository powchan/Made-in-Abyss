"""Export the self-contained Deepwell wiki to a static website. Python 3.11+."""
import argparse
import base64
from hashlib import sha256
import json
from pathlib import Path
import re
from html import escape
from urllib.parse import urlsplit


def front_page(data):
    """Make downloads accessible before the catalog loads, even without script."""
    prefix, sep, _ = data['pages']['home']['body'].partition('<div class="actions">')
    if not sep or 'id="cover-photo"' not in prefix:
        raise ValueError("The illustrated homepage changed")
    base = "https://github.com/powchan/Made-in-Abyss"
    version = data['downloads'][0]['version']
    if not re.fullmatch(r'\d+\.\d+\.\d+', version):
        raise ValueError("Missing mod version")
    prefix = prefix.replace('class="cover"', 'class="cover painted"')
    prefix = prefix.replace('id="cover-photo"', 'src="' + data['art']['rim'] + '"')
    return prefix + f"""<div class="actions">
        <a class="release" href="{base}/releases/latest">下载最新版</a>
        <a href="{base}/blob/v{version}/COMPATIBILITY.md">按版本选包</a>
        <a href="{base}/releases/download/v{version}/Made-in-Abyss-{version}-Guide.pdf">入门手册 PDF</a>
    </div></div></section>
    <div class="catalog-notice">
      <p id="loading-catalog" role="status">Minecraft Java 版　·　Forge 与 Fabric　·　{version}</p>
      <details open>
        <summary>安装前确认游戏版本与加载器</summary>
        <p>请按启动器里的完整版本号选包。1.19 至 1.20.4 使用 Java 17，1.20.5 起使用 Java 21。</p>
        <p>同一个实例只装一份模组 JAR。Fabric 还要安装对应的 Fabric API。联机时请保持客户端与服务器版本一致，升级前先备份存档。</p>
      </details>
    </div>"""


def sharing(url, image):
    if not url:
        return ""
    address = urlsplit(url)
    if address.scheme != 'https' or not address.hostname or not url.endswith('/') or address.query or address.fragment:
        raise ValueError("Use the public HTTPS directory URL, ending in /")
    return f"""<link rel="canonical" href="{escape(url)}">
<meta property="og:type" content="website">
<meta property="og:title" content="来自深渊 · Made in Abyss 模组 Wiki">
<meta property="og:description" content="在主世界钻开基岩，探访深界七层。查看七层地图、遗迹攻略和 Forge 与 Fabric 安装包。">
<meta property="og:url" content="{escape(url)}">
<meta property="og:image" content="{escape(url+image)}">
<meta property="og:image:alt" content="晨雾里的深渊井口与环崖城镇插画">
<meta name="twitter:card" content="summary_large_image">
"""


def export(source: Path, destination: Path, public_url=None):
    """Read a generated wiki and create a new, relocatable public directory."""
    text = source.read_text(encoding="utf-8")
    before, marker, tail = text.partition("<script>const DB=")
    raw, end, after = tail.partition(";</script>")
    if not marker or not end or "<script>const DB=" in after:
        raise ValueError("The input must be a generated, single-file wiki")
    data = json.loads(raw)
    files = {}
    for (key, uri) in list(data["shots"].items()) + list(data["art"].items()):
        if key in data["shots"] and key in data["art"]:raise ValueError("Duplicate image "+key)
        if not re.fullmatch("[A-Za-z0-9_-]+", key) or not uri.startswith("data:image/jpeg;base64,"):
            raise ValueError(f"Unexpected screenshot format for {key!r}")
        jpg = base64.b64decode(uri.split(",", 1)[1], validate=True)
        if not jpg.startswith(b"\xff\xd8") or not jpg.endswith(b"\xff\xd9"):
            raise ValueError(f"Invalid JPEG for {key!r}")
        filename = f"assets/{key}.{sha256(jpg).hexdigest()[:12]}.jpg"
        files[filename] = jpg
        data["art" if key in data["art"] else "shots"][key] = filename

    # An online visitor can get the original, self-contained version in the player pack.
    for page in data["pages"].values():
        for field in ("summary", "body", "text"):
            page[field] = page[field].replace("本 Wiki 可以直接离线阅读，不需要安装模组。",
                                              "阅读本 Wiki 无需安装模组。玩家包内另附可离线阅读的版本。")
    before = before.replace("打开此离线百科", "打开此百科")
    data['web'] = True
    payload = json.dumps(data, ensure_ascii=False, separators=(",", ":"))
    # Ship the application and its exact catalog together. If the asset is
    # missing there is no second script trying to read an undefined DB.
    application = re.fullmatch(r'\s*<script>(.*?)</script>(\s*</body>\s*</html>\s*)', after, re.S)
    if not application:
        raise ValueError("Unexpected Wiki script layout")
    app, closing = application.groups()
    db = ("const DB=" + payload + ";\n" + app.strip() + "\n").encode("utf-8")
    script = f"assets/catalog.{sha256(db).hexdigest()[:12]}.js"
    files[script] = db
    before = before.replace("</head>", f'<link rel="preload" as="script" href="{script}">\n</head>')
    before = before.replace('</head>', sharing(public_url, data['art']['rim']) + '</head>')
    main = '<main id="maincontent" tabindex="-1">'
    if before.count(main) != 1:raise ValueError("Missing main landmark")
    before = before.replace(main, main + front_page(data))
    # Keep the original synchronous ordering so hash navigation also works on first load.
    fail = "document.body.classList.add('catalog-missing');document.getElementById('loading-catalog').textContent='图鉴数据暂时加载失败，可刷新重试或先下载入门手册。'"
    before = before.replace('</head>', '<noscript><style>#nav,#menu,#search-open,.notes,#go-top{display:none!important}.layout{display:block}</style></noscript></head>')
    index = before + f'<script src="{script}"></script>\n<script>if(document.getElementById("loading-catalog")){{{fail}}}</script>' + closing
    if "data:image/jpeg;base64," in index or "data:image/jpeg;base64," in payload:
        raise ValueError("A screenshot was left in the catalog or HTML")
    files["index.html"] = index.encode("utf-8")
    destination.mkdir(parents=True, exist_ok=False)
    (destination / "assets").mkdir()
    for name, content in files.items():
        (destination / name).write_bytes(content)
    print(f'{len(data["pages"])} pages, {len(data["shots"])} photos, {len(data["art"])} illustrations, {len(files)} files. '
          f'HTML {len(files["index.html"]):,} B, catalog {len(db):,} B.')


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, help="Single-file HTML from the player pack")
    parser.add_argument("destination", type=Path, help="New directory for the site")
    parser.add_argument("--public-url", help="Optional final HTTPS directory for sharing links")
    args = parser.parse_args()
    export(args.source, args.destination, args.public_url)

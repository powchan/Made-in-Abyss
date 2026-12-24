"""Export the self-contained Deepwell wiki to a static website. Python 3.11+."""
import argparse
import base64
from hashlib import sha256
import json
from pathlib import Path
import re


def export(source: Path, destination: Path):
    """Read a generated wiki and create a new, relocatable public directory."""
    text = source.read_text(encoding="utf-8")
    before, marker, tail = text.partition("<script>const DB=")
    raw, end, after = tail.partition(";</script>")
    if not marker or not end or "<script>const DB=" in after:
        raise ValueError("The input must be a generated, single-file wiki")
    data = json.loads(raw)
    files = {}
    for key, uri in data["shots"].items():
        if not re.fullmatch("[A-Za-z0-9_-]+", key) or not uri.startswith("data:image/jpeg;base64,"):
            raise ValueError(f"Unexpected screenshot format for {key!r}")
        jpg = base64.b64decode(uri.split(",", 1)[1], validate=True)
        if not jpg.startswith(b"\xff\xd8") or not jpg.endswith(b"\xff\xd9"):
            raise ValueError(f"Invalid JPEG for {key!r}")
        filename = f"assets/{key}.{sha256(jpg).hexdigest()[:12]}.jpg"
        files[filename] = jpg
        data["shots"][key] = filename

    # An online visitor can get the original, self-contained version in the player pack.
    for page in data["pages"].values():
        for field in ("summary", "body", "text"):
            page[field] = page[field].replace("本 Wiki 可以直接离线阅读，不需要安装模组。",
                                              "阅读本 Wiki 无需安装模组。玩家包内另附可离线阅读的版本。")
    before = before.replace("打开此离线百科", "打开此百科")
    payload = json.dumps(data, ensure_ascii=False, separators=(",", ":"))
    db = ("const DB=" + payload + ";\n").encode("utf-8")
    script = f"assets/catalog.{sha256(db).hexdigest()[:12]}.js"
    files[script] = db
    before = before.replace("</head>", f'<link rel="preload" as="script" href="{script}">\n</head>')
    # Keep the original synchronous ordering so hash navigation also works on first load.
    index = before + f'<script src="{script}"></script>' + after
    if "data:image/jpeg;base64," in index or "data:image/jpeg;base64," in payload:
        raise ValueError("A screenshot was left in the catalog or HTML")
    files["index.html"] = index.encode("utf-8")
    destination.mkdir(parents=True, exist_ok=False)
    (destination / "assets").mkdir()
    for name, content in files.items():
        (destination / name).write_bytes(content)
    print(f'{len(data["pages"])} pages, {len(data["shots"])} photos, {len(files)} files. '
          f'HTML {len(files["index.html"]):,} B, catalog {len(db):,} B.')


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path, help="Single-file HTML from the player pack")
    parser.add_argument("destination", type=Path, help="New directory for the site")
    args = parser.parse_args()
    export(args.source, args.destination)

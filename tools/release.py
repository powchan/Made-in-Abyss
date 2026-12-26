"""Build reproducible player, source and QA archives from verified local inputs.

Requires a local build, unit tests, GameTests, the eight isolated packaged runs,
and matching offline documentation. No downloads or access to private saves.
"""
from pathlib import Path
from html import escape
from html.parser import HTMLParser
from xml.etree import ElementTree as XML
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED, ZIP_STORED
from hashlib import sha256, sha1
import json
import csv
import math
import re
import argparse
from base64 import b64encode
from collections import Counter

ROOT = Path(__file__).resolve().parents[1]
PROPS = dict(row.split("=", 1) for row in (ROOT / "gradle.properties").read_text().splitlines() if "=" in row)
MC = PROPS["minecraft_version"]
VERSION = PROPS["mod_version"]
if __name__ == "__main__" and VERSION == "2.1.0":
    # Keep the former command usable after switching to per-loader downloads.
    import runpy, sys
    sys.path.insert(0, str(ROOT / "ports"))
    runpy.run_path(str(ROOT / "ports/release.py"), run_name="__main__")
    raise SystemExit(0)
PREFIX = f"来自深渊-{MC}-Fabric-{VERSION}"
DIST = ROOT / "release" / PREFIX
MOD = f"deepwell-{MC}-{VERSION}.jar"
API = f"fabric-api-{PROPS['fabric_version']}.jar"


def check(condition, reason):
    if not condition:
        raise ValueError(reason)


def digest(data):
    return sha256(data).hexdigest()


def checksum(files):
    return "".join(f"{digest(data)}  {name}\n" for name, data in sorted(files.items())).encode()


def emit(files, base=DIST):
    for name, data in files.items():
        f = base / name
        f.parent.mkdir(exist_ok=True, parents=True)
        f.write_bytes(data)
        check(f.read_bytes() == data, f"write failed: {name}")


def archive(name, files):
    target = DIST / name
    with ZipFile(target, "w") as z:
        for filename, data in sorted(files.items()):
            info = ZipInfo(filename, (2000, 1, 1, 0, 0, 0))
            info.create_system = 3
            info.external_attr = (0o100755 if filename.endswith("/gradlew") else 0o100644) << 16
            info.compress_type = ZIP_STORED if filename.endswith((".jar", ".png")) else ZIP_DEFLATED
            z.writestr(info, data)
    with ZipFile(target) as z:
        check(z.testzip() is None and len(z.namelist()) == len(files), "damaged archive: " + name)
        for path, data in files.items():
            check(z.read(path) == data, "archive mismatch: " + path)
    print(name, target.stat().st_size, digest(target.read_bytes()))
    return target.read_bytes()


def player_files(run, proof):
    mod = (ROOT / "build/libs" / MOD).read_bytes()
    tested = (run / "mods" / MOD).read_bytes()
    check(mod == tested, "the build output does not match the tested release")
    check(digest(mod) == (proof / "release-sha256.txt").read_text().strip().lower(), "wrong test digest")
    api = run / "mods" / API
    check(sha1(api.read_bytes()).hexdigest() == "5537a4592773739e7279f3685445a84af49fde56", "wrong Fabric API")
    with ZipFile(run / "mods" / MOD) as z:
        check(z.testzip() is None, "mod archive has errors")
        names = set(z.namelist())
        check(len(names) == len(z.namelist()), "duplicate entries")
        desc = json.loads(z.read("fabric.mod.json"))
        check(desc["name"] == "来自深渊", "unexpected display name")
        check(desc["id"] == "deepwell" and desc["version"] == VERSION and desc["depends"]["minecraft"] == MC, "bad metadata")
        check(set(desc["entrypoints"]) == {"main", "client"}, "extra entrypoints")
        check(all("probe" not in s.lower() and "review/" not in s and "world_preset/" not in s and not s.endswith((".java", ".jar")) for s in names), "test assets or source in release")
        for directory, expected in [("data/deepwell/recipes/", 869), ("assets/deepwell/blockstates/", 488),
                                    ("assets/deepwell/models/item/", 805)]:
            check(sum(path.startswith(directory) and path.endswith(".json") for path in names)==expected, directory)
        roots = [s for s in names if s.startswith("data/deepwell/dimension/") and s.endswith(".json")]
        check(roots == ["data/deepwell/dimension/abyss.json"], "expected one dimension")
        check(len([s for s in names if s.startswith("data/deepwell/worldgen/biome/") and s.endswith(".json")]) == 7, "expected seven biomes")
        for path in names:
            if path.endswith((".json", ".mcmeta")):
                obj = json.loads(z.read(path))
                if path.startswith("data/minecraft/"):
                    check(path.startswith(("data/minecraft/tags/blocks/", "data/minecraft/tags/items/", "data/minecraft/tags/entity_types/")) and obj.get("replace") is False, path)
                    check(all(v.startswith("deepwell:") for v in obj["values"]), "unexpected change to vanilla blocks")
        expected = dict(crafting_shaped=427, crafting_shapeless=113, stonecutting=280,
                        smelting=21, blasting=14, campfire_cooking=7, smoking=7)
        recipes = Counter(json.loads(z.read(p))["type"].removeprefix("minecraft:") for p in names
                          if p.startswith("data/deepwell/recipes/") and p.endswith(".json"))
        check(recipes == expected, f"recipe mix changed: {recipes}")
        layers = json.loads(z.read("deepwell-depths.json"))
        check(len(layers) == 7 and all(len(b["animals"]) == 9 and len(b["blocks"]) == 65 for b in layers),
              "incomplete layer data")

    with ZipFile(api) as z:
        check(z.testzip() is None, "broken Fabric API")
        license_api = z.read("LICENSE-fabric-api")
    jars = {"mods/" + MOD: mod, "mods/" + API: api.read_bytes()}
    files = {**jars, "LICENSE-Fabric-API.txt": license_api, "README.md": (ROOT / "README.md").read_bytes(),
             "开始游戏.txt": (ROOT / "tools/quickstart.txt").read_text(encoding="utf8").replace("\n", "\r\n").encode("utf-8-sig"),
             "来自深渊-Wiki.html": (ROOT / "wiki/来自深渊-Wiki.html").read_bytes(),
             "来自深渊-探窟入门.pdf": (ROOT / "output/pdf/来自深渊-探窟入门.pdf").read_bytes()}
    wiki = files["来自深渊-Wiki.html"].decode()
    check("@@" not in wiki and "2.0.0" in wiki and digest(mod) in wiki and wiki.count("data:image/jpeg;base64,") == 68,
          "wiki does not match the release")
    pdf = files["来自深渊-探窟入门.pdf"]
    check(pdf.startswith(b"%PDF-") and pdf.rstrip().endswith(b"%%EOF"), "bad primer")
    files["SHA256SUMS.txt"] = checksum(files)
    return files


def sources():
    result = {}
    checked_dirs = set()
    for item in ["src", "gradle/wrapper", "tools", ".gitignore", "build.gradle", "settings.gradle",
                 "gradle.properties", "gradlew", "gradlew.bat", "README.md", "review/java", "review/driver",
                 "review/qa.init.gradle", "review/run.ps1", "review/pause.jfc", "review/remote",
                 "review/remote.init.gradle", "wiki-src"]:
        path = ROOT / item
        for f in (path.rglob("*") if path.is_dir() else [path]):
            if not f.is_file() or "__pycache__" in f.parts or f.name in {
                "handbook.html", "handbook.py", "test-handbook.mjs"
            }:
                continue
            if f.parent not in checked_dirs:
                check(f.parent.resolve().is_relative_to(ROOT), "invalid source directory")
                checked_dirs.add(f.parent)
            check(not f.is_symlink(), "invalid source path")
            check(f.suffix.lower() in {"", ".java", ".json", ".gradle", ".properties", ".ps1", ".png", ".mcmeta",
                                        ".txt", ".bat", ".md", ".mjs", ".py", ".html", ".jar", ".jfc", ".css", ".js"}, f"unexpected source: {f}")
            if f.suffix == ".jar":
                check(f == ROOT / "gradle/wrapper/gradle-wrapper.jar", "no dependency jars in sources")
            result["deepwell/" + f.relative_to(ROOT).as_posix()] = f.read_bytes()
    with ZipFile(ROOT / "build/libs" / MOD) as z:
        prefix="deepwell/src/main/resources/"
        for path,data in result.items():
            if path.startswith(prefix) and not path.endswith("/fabric.mod.json"):
                check(z.read(path.removeprefix(prefix)) == data, f"stale resource in build: {path}")
    result["deepwell/SHA256SUMS.txt"] = checksum({k.removeprefix("deepwell/"): v for k, v in result.items()})
    return result


def reports():
    files = {}
    count = [0, 0, 0]
    for index, paths in enumerate([(ROOT / "build/test-results/test").glob("TEST-*.xml"),
                                   [ROOT / "build/gametest.xml"], [ROOT / "build/review-remote/gametest.xml"]]):
        for f in sorted(paths):
            root = XML.parse(f).getroot()
            for tag in ("failure", "error", "skipped"):
                check(not list(root.iter(tag)), f"failed {f.name}")
            for element in root.iter():
                element.attrib.pop("hostname", None)
            count[index] += len(list(root.iter("testcase")))
            name = "gametest-remote.xml" if index == 2 else f.name
            files["evidence/" + name] = XML.tostring(root, encoding="utf-8", xml_declaration=True)
    check(count == [27, 34, 3], f"missing test results: {count}")
    runs = list((ROOT/"run").glob("expedition-tests-*/logs/latest.log"))
    check(runs, "missing ordinary GameTest log")
    latest = max(runs, key=lambda f: f.stat().st_mtime)
    check(latest.resolve().is_relative_to((ROOT/"run").resolve()), "invalid GameTest log")
    log = latest.read_text("utf8")
    registry = re.findall(r"\[REGISTRY\] [^\n]+", log)
    check(registry == ["[REGISTRY] blocks=488 items=805 block_items=479 eggs=59 other_items=267 living=67"] and
          "All 34 required tests passed" in log, "expected a complete registry count")
    files["evidence/registry.txt"] = (registry[0]+"\n").encode()
    return files


class Links(HTMLParser):
    def __init__(self):
        super().__init__()
        self.refs, self.ids = [], set()

    def handle_starttag(self, tag, attrs):
        for name, value in attrs:
            if name == "id":
                check(value not in self.ids, f"duplicate target: {value}")
                self.ids.add(value)
            if name in ("href", "src", "for"):
                self.refs.append("#" + value if name == "for" else value)


CASES = {
    "base": (26, ["baseline.log", "logs/latest.log"],
             ["control world closed", "existing save PASS", "naturally generated bedrock", "descent and rest health 14.0",
              "all six boundaries crossed without world change", "persisted across integrated server restart", "PASS. Returned"]),
    "expedition": (28, ["logs/latest.log"], ["naturally generated bedrock", "captured 03-appraisal",
                    "captured book-19", "captured 07-emperor", "unloading save", "captured 08-mail", "EXPEDITION PASS"]),
    **{f"upgrade1{minor}": (4, ["before-upgrade.log", "logs/latest.log"], [f"Migration version 1.{minor}.0",
           "captured before", f"Migration version {VERSION}", "captured after", "MIGRATION PASS"]) for minor in (0, 1)},
    "suit": (1, ["logs/latest.log"], ["naturally generated bedrock", "fall unequipped", "fall mixed",
             "fall fault-standing", "fall fault-sneaking", "fall vortex-sneaking"]),
    "atlas": (53, ["logs/latest.log"], ["naturally generated bedrock", "captured seven-sets",
              "captured journal-66", "captured hall-7", "captured post-7"]),
    "route": (10, ["logs/latest.log"], ["naturally generated bedrock", "captured backup-prompt", "captured reward-inventory",
              "HALL ROUTE PASS"]),
    "pair": (3, ["logs/latest.log"], ["guest joined using EmbeddedChannel", "both players crossed all six layer boundaries",
             "both independent inventories", "Online guest protected", "offline guest protected", "reversed order:",
             "bench PASS, 1600 measured steady ticks", "bedrock restored", "PASS ending isolated world"])
}


def case_files(key, run, files, jars):
    check(run.parent == (ROOT / "run").resolve() and run.name.startswith("review-" if key == "pair" else "packaged-"),
          "use a local QA instance")
    proofs = list((run / "proof").glob("*/PASS.txt"))
    check(len(proofs) == 1, f"missing PASS or ambiguous directory: {key}")
    proof = proofs[0].parent
    check((proof / "release-sha256.txt").read_text().strip().lower() == digest(jars["mods/" + MOD]), key + " SHA-256")
    for filename in [MOD, API]:
        check((run / "mods" / filename).read_bytes() == jars["mods/" + filename], "different binary " + key)
    folder = "evidence/" + key + "/"
    for name in ["PASS.txt", "release-sha256.txt"]:
        files[folder + name] = (proof / name).read_bytes()
    if key.startswith("upgrade"):
        old = digest((run / "mods/legacy-test.jar.disabled").read_bytes())
        check(old == {
            "upgrade10": "717338d1514f61f30e54c188b878a11ab3669e1cd9519a3022913f46dfc7355d",
            "upgrade11": "67f49872351397ff23e0ca5be804115855fee15cb71a3fba4d5fc4169aa5d10f"
        }[key], "wrong legacy build")
        files[folder + "original-sha256.txt"] = (old + "\n").encode()
    if key == "route":
        # This offline world has a single local player. Export only puzzle hints
        # from this driver's seven interaction ranges, never chat from joins.
        transcript = []
        active = False
        for line in (run/"logs/latest.log").read_text("utf8").splitlines():
            if "[PLAYTEST] route " in line:
                active = True
                transcript.append("")
            elif "unique claim confirmed" in line:
                active = False
            elif active and "[System] [CHAT] " in line:
                transcript.append(line.split("[System] [CHAT] ",1)[1])
        notes="\n".join(transcript).strip()+"\n"
        for phrase in ("尚未解开机关", "宝匣已解锁", "领到了", "你已领过这里的奖励"):
            check(notes.count(phrase)==7, "missing puzzle response: "+phrase)
        files[folder+"puzzles.txt"]=notes.encode()
    if key == "suit":
        files[folder + "falls.csv"] = (proof / "falls.csv").read_bytes()
    if key == "atlas":
        msg = files[folder + "PASS.txt"].decode()
        check("21149 baked block states/items, 63 staged animals" in msg and "67 journal entries" in msg, "atlas coverage")
    if key == "pair":
        for name in ["steady.csv", "turnover.csv", "seal.csv"]:
            files[folder + name] = (proof / name).read_bytes()
    count, logs, phrases = CASES[key]
    selected = []
    for filename in logs:
        lines = (run / filename).read_text(encoding="utf8").splitlines()
        for line in lines:
            if re.search(r"\[(?:PLAYTEST|REVIEW)\]", line):
                selected.append(line)
            if re.search(r"\b(ERROR|WARN)\]", line):
                check("deepwell:" not in line and "dev.deepwell" not in line, "unexpected mod warning " + line)
    log = "\n".join(selected) + "\n"
    for phrase in phrases:
        check(phrase in log, f"incomplete playthrough {key}: {phrase}")
    check("failed at phase" not in log and "baseline failed" not in log, "failed playthrough")
    files[folder + "client.txt"] = log.encode()
    shots = sorted(proof.glob("*.png"))
    check(len(shots) == count, f"expected {count} screenshots in " + key)
    for shot in shots:
        image = shot.read_bytes()
        wh = tuple(int.from_bytes(image[i:i+4], "big") for i in [16, 20])
        check(image[:8] == b"\x89PNG\r\n\x1a\n" and (wh == (1280, 720) if key != "pair" else min(wh) >= 400), "wrong screenshot size " + shot.name)
        files[f"screenshots/{key}/{shot.name}"] = image
    return log


def timings(files):
    def read_csv(path):
        return list(csv.DictReader(files[f"evidence/pair/{path}.csv"].decode().splitlines()))

    def stats(rows):
        values = sorted(int(r["total_ns"]) / 1e6 for r in rows)
        check(values and min(values) > 0, "timing sample missing")
        pct = lambda k: values[math.ceil(len(values) * k / 100) - 1]
        return [len(values), round(pct(50), 4), round(pct(95), 4), round(max(values), 4),
                sum(t > 50 for t in values)]

    steady, reloads = read_csv("steady"), read_csv("turnover")
    check(len(steady) == 1600 and all(r["players"] == "2" for r in steady), "invalid paired timing")
    table, data = [], {}
    for stage in ["steady", "evict", "reloading", "roundtrip"]:
        result = {}
        for n in ([0, 64, 512, 2048, 4096] if stage == "steady" else [0, 4096]):
            if stage == "steady":
                samples = [r for r in steady if int(r["anchors"]) == n]
                check(len(samples)==320 and [int(r["index"]) for r in samples]==list(range(320)), "bad steady window")
            else:
                samples = [r for r in reloads if int(r["anchors"]) == n and (stage == "roundtrip" or r["stage"] == stage)]
                check({r["cycle"] for r in samples} == {"1", "2"}, "missing cycle")
                if stage == "reloading":
                    for cycle in ("1", "2"):
                        last = [r for r in samples if r["cycle"] == cycle][-1]
                        check(last["loaded_mask"] == "15" and last["unloaded_mask"] == "15", "missing chunk")
            result[n] = s = stats(samples)
            title = {"steady":"稳定运行", "evict":"区块卸载", "reloading":"区块重载", "roundtrip":"整个往返窗口"}[stage]
            table.append(f"<tr><td>{title}</td><td>{n:,}</td><td>{s[0]}</td><td>{s[1]:.2f}</td>"
                         f"<td>{s[2]:.2f}</td><td>{s[3]:.2f}</td><td>{s[4]}</td></tr>")
        data[stage] = result
    # Isolate time spent invoking the mod from the whole server tick. Both
    # players remain logged in for the idle, one-user and two-user cases.
    compact = []
    active = {}
    for n in [0,64,512,2048,4096]:
        groups = {}
        for kind, size in [("passive",200), ("two_points",80), ("solo",20), ("pair",20)]:
            rows = [r for r in steady if int(r["anchors"]) == n and r["kind"] == kind]
            check(len(rows) == size, f"unexpected {kind} sample count")
            if kind == "passive":
                groups[kind] = stats(rows)[2]
                continue
            samples = sorted(sum(int(r[k]) for k in ("point2_ns","scan1_ns","scan2_ns")) / 1e6 for r in rows)
            check(samples[0] > 0, "incomplete survey timing")
            groups[kind] = round(samples[math.ceil(.95*size)-1], 5)
        active[n] = groups
        compact.append(f'<tr><td>{n:,}</td>' + "".join(f'<td>{x:.4f}</td>' for x in groups.values()) + "</tr>")
    files["evidence/pair/survey-p95-ms.json"] = json.dumps(active, indent=2).encode()
    files["evidence/pair/summary.json"] = json.dumps({"columns":["samples","p50_ms","p95_ms","max_ms","over_50_ms"], "values":data}, indent=2).encode()
    return "".join(table), data, "".join(compact)


def evidence(runs, player):
    files = reports()
    logs = {key: case_files(key, runs[key], files, player) for key in CASES}
    cache = ROOT/".cache/wiki-v2-photos"
    manifest = json.loads((cache/"manifest.json").read_text("ascii"))
    check(len(manifest) == 68, "wrong photo manifest")
    for name,record in manifest.items():
        check(re.fullmatch(r"[a-z0-9-]+",name), "invalid photo name")
        path = f"screenshots/{record['group']}/{name}.png"
        photo_bytes = (cache/(name+".jpg")).read_bytes()
        check(digest(files[path])==record["png"] and digest(photo_bytes)==record["jpg"], "different capture: "+name)
        check(b64encode(photo_bytes) in player["来自深渊-Wiki.html"], "missing wiki photo: "+name)
    files["evidence/wiki-photos.json"] = json.dumps(manifest,indent=2).encode()
    log = logs["base"]
    drop = re.findall(r"survival drop (\w+) y=(-?[\d.]+) health=([\d.]+)", log)
    layer_ids = "rim forest fault goblets sea city vortex".split()
    check([v[0] for v in drop] == layer_ids and all(float(v[2]) == 20 for v in drop), "descent check")
    climb = re.findall(r"(protected|diverted) ascent ([\d.]+) health ([\d.]+)", log)
    check(len(climb) == 2 and float(climb[0][1]) >= 15 and [float(i[2]) for i in climb] == [20,14], "bad ladder test")
    check(logs["pair"].count("all four chunks naturally evicted") == 4 and logs["pair"].count("layout verified") == 9,
          "missing benchmark layout verification")
    check(logs["route"].count("unique claim confirmed") == 7, "missing treasure counts")
    check("4096 overworld block states, chest with 19 emeralds, 32 distant terrain heights" in log, "baseline")
    actions = re.findall(r" actions=(\d+) turn=", logs["route"])
    check(len(actions) == 7, "missing route")
    falls = list(csv.DictReader(files["evidence/suit/falls.csv"].decode().splitlines()))
    check([row["case"] for row in falls] == ["unequipped","mixed","fault-standing","fault-sneaking","vortex-sneaking"], "controls")
    check([r["clientSlow"] for r in falls] == ["false"] * 3 + ["true"] * 2 and
          all((int(r["serverSlow"]) > 0) == (i >= 3) for i,r in enumerate(falls)), "slow falling")
    check(min(int(r["clientTicks"]) for r in falls[3:]) > max(int(r["clientTicks"]) for r in falls[:3]), "fall duration")
    times = [int(row["clientTicks"]) for row in falls]
    table, metrics, survey_rows = timings(files)
    lang = json.loads((ROOT / "src/main/resources/assets/deepwell/lang/zh_cn.json").read_text("utf8"))
    def photo(key, filename, label):
        path = f"screenshots/{key}/{filename}.png"
        txt = escape(label)
        return (f'<figure><a href="{path}"><img src="{path}" alt="{txt}" loading="lazy"></a>'
                f'<figcaption>{txt}</figcaption></figure>')
    def photos(key, pairs):
        return "".join(photo(key, name, label) for name, label in pairs)
    expedition = photos("expedition", [
        ("00-bedrock","旧版生存实测 · 钻开天然基岩"), ("01-echo","在第一层吹笛寻迹"), ("02-brush","遗物土上的发掘进度"),
        ("03-appraisal","鉴定星之罗盘（实拍时名为星引罗盘），登记图鉴"), ("04-fauna","展示场 · 叶耳兽、棘背兽与灯冠螯"),
        ("05-collection","展示场 · 十五件图鉴遗物"), ("06-bell","第七层天然唤钟台"),
        ("07-emperor","召唤鸣渊甲皇后查看血条"), ("08-mail","重载并返回主世界取回包裹")])
    book = photos("expedition", [(f"book-{i+1:02}", f"{i+1:02} · "+lang["deepwell.book."+str(i)]) for i in range(19)])
    base = photos("base", [("00-bedrock","旧版主世界 · 钻开后的实心锚门"),("01-arrival","抵达第一层"),("02-handbook","第一次下潜"),
            ("02b-measure","查看力场说明"),("03-relay-notes","导流方向"),("03b-deep","深层装备"),("04-layers","七层高度"),
            ("09-relay-placed","放置导流锚"),("10-redirect","检查排放方向"),("11-survey","测绘力场"),
            ("05-test-shaft","两条试验梯井"),("06-clear","保护区上升后仍为满血"),("07-spill","排放区触发诅咒"),
            ("12-descent","连续下落至接水池"),("08-return","重载后由原门返回")])
    base += photos("base", [(f"book-{k:02}", f"{k:02} · "+lang["deepwell.book."+str(k-1)]) for k in range(16,20)])
    lands = photos("base", [(f"layer-{i+1}", lang["biome.deepwell."+k]+f" · 下落初次记录 Y {float(drop[i][1]):.2f}") for i,k in enumerate(layer_ids)])
    upgrade = ""
    for n in range(2):
        old = f"1.{n}.0"
        upgrade += photos("upgrade1"+str(n), [("00-bedrock", f"{old} · 钻开后的锚门"),("before", f"{old} · 保存测试世界"),
                            ("after", f"{old} → {VERSION} · 读档"),("return", f"{old} → {VERSION} · 原门返程")])
    layers = json.loads((ROOT / "src/main/resources/deepwell-depths.json").read_text("utf8"))
    atlas = photos("atlas", [("00-bedrock", "图鉴验证 · 主世界锚门"),("seven-sets","七套装备穿戴效果 · 人工展台")])
    atlas += photos("atlas", [(f"journal-{i}", f"生物志 · 第 {i+1} 条") for i in [0,8,17,26,35,44,53,62,66]])
    gallery, route = "", ""
    for n, b in enumerate(layers, 1):
        title = b["hall"][0]
        gallery += photos("atlas", [(f"hall-{n}", f"{n} · {title}"),(f"node-{n}", lang["block.deepwell."+b["id"]+"_rune"]),
                                    (f"post-{n}", b["hall"][2])])
        route += photo("route", f"reward-{n}", title+" · "+lang["item.deepwell."+b["id"]+"_prize"])
    route += photos("route", [("reward-inventory","重开后背包中的七件珍宝与七枚唤兽印"),("00-bedrock","解谜测试 · 起点")])
    backup = photo("route","backup-prompt","本次重开世界时，游戏提供了创建备份后加载的选项。")
    wild = ""
    for n, b in enumerate(layers, 1):
        for group in range(3):
            names = "、".join(lang["entity.deepwell."+s["id"]] for s in b["animals"][group*4:group*4+4])
            wild += photo("atlas",f"fauna-{n}-{group+1}",f"{n} · {names}")
    suit = photo("suit","00-bedrock","装备落差对照 · 测试世界起点")
    fall_rows = "".join(f'<tr><td>{label}</td><td>{r["clientTicks"]}</td><td>{r["serverSamples"]}</td>'
                        f'<td>{r["serverSlow"]}</td><td>{r["serverMinVy"]}</td></tr>'
                        for label,r in zip(["空装潜行","混穿潜行","三层套装站立","三层套装潜行","七层套装潜行"], falls))
    pair = photos("pair", [("01-entrance","双人 · 入口"),("02-together","双人 · 同一井口"),("03-layer-seven","双人 · 第七层")])
    refs = "".join(f'<li><a href="{f}">{escape(f.removeprefix("evidence/"))}</a></li>' for f in sorted(files) if f.startswith("evidence/"))
    template = (ROOT / "tools/report.html").read_text(encoding="utf8")
    values = {"HASH": digest(player["mods/" + MOD]), "CLIMB": f"{float(climb[0][1]):.2f}", "SPILL": f"{float(climb[1][1]):.2f}",
              "P95": f'{metrics["steady"][4096][2]:.2f}', "BASE95": f'{metrics["steady"][0][2]:.2f}',
              "LONG": str(sum(row[4] for row in metrics["steady"].values())),
              "REMAX": f'{metrics["reloading"][4096][3]:.2f}', "RELONG":str(metrics["reloading"][4096][4]),
              "EVICT0": str(metrics["evict"][0][4]), "EVICT4": str(metrics["evict"][4096][4]),
              "RESIZE":str(metrics["reloading"][4096][0]), "VERSION":VERSION, "MC":MC, "MOD":MOD,
              "ACTIONS":str(sum(map(int, actions))), "TIME1":str(times[3]),"TIME2":str(times[4]),
              "COUNT":str(sum(entry[0] for entry in CASES.values()))}
    for key, val in values.items():
        template = template.replace("@@" + key + "@@", escape(val))
    for key, val in dict(TABLE=table, SURVEYROWS=survey_rows, BASE=base, EXPEDITION=expedition, BOOK=book, LANDS=lands, UPGRADE=upgrade, PAIR=pair, REFS=refs, ATLAS=atlas, GALLERY=gallery,
                         WILD=wild, SUIT=suit, ROUTE=route, FALLS=fall_rows, BACKUP=backup).items():
        template = template.replace("@@" + key + "@@", val)
    check("@@" not in template, "missing template variable")
    html = Links()
    html.feed(template)
    for ref in html.refs:
        if ref.startswith("#"):
            check(ref[1:] in html.ids, "broken anchor: " + ref)
        else:
            check(ref in files, "broken local reference: " + ref)
    check(all(path in html.refs for path in files if path.endswith(".png")), "unreferenced image")
    files["index.html"] = template.encode()
    for path, value in files.items():
        if not path.endswith(".png"):
            check(not re.search(r"[a-zA-Z]:[\\/]|hostname=|accessToken", value.decode("utf8")), "private path in " + path)
    files["SHA256SUMS.txt"] = checksum(files)
    return files


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for k, label in zip(CASES, ("-ExistingWorld", "-Expedition", "-MigrateFrom 1.0.0", "-MigrateFrom 1.1.0",
                               "-Loadout", "-Atlas", "-Route", "review/run.ps1 -Scope both -Runs 1"), strict=True):
        parser.add_argument("--"+k, type=Path, required=True, metavar="RUN", help="local run/ directory for "+label)
    runs = {k:p.resolve() for k,p in vars(parser.parse_args()).items()}
    check(len(set(runs.values())) == len(CASES) and all(p.parent == (ROOT / "run").resolve() for p in runs.values()),
          "supply eight separate test directories")
    check(VERSION == "2.0.0", "packaging script is scoped to 2.0.0")
    player = player_files(runs["base"], runs["base"] / "proof/deepwell-upgrade-control")
    evidence_files = evidence(runs, player)
    code = sources()
    emit(player)
    emit(evidence_files, DIST / "report")
    outputs = {}
    for suffix, content in [("", player), ("-source", code), ("-report", evidence_files)]:
        name = PREFIX + suffix + ".zip"
        outputs[name] = archive(name, content)
    emit({"archives.sha256": checksum(outputs)})
    print(f"Verified {len(CASES)} matching builds, Fabric API, 27 unit tests, 37 GameTests, "
          f"{sum(t[0] for t in CASES.values())} screenshots and all local references.")


if __name__ == "__main__":
    main()

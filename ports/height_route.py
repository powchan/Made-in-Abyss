"""A dev-only scale comparison inside one new Fabric 1.20.4 save.

Run after a local production build. Two experimental dimension keys link the
same bare palette to the control and trial profiles. No shipped dimension,
game jar, player's directory or existing world is modified.
"""
from __future__ import annotations

import argparse
import csv
import json
import math
import re
import tempfile
import zipfile
from pathlib import Path

from build import build_cp, compile_src
from bundle import OUT, encode, jar_name, writejar
from client_check import main_jar, metadata, play, probe
from fetch import CACHE, ROOT, configs, digest
from mappings import devdir, tiny_map
from verify import RESULTS, inspect_run, run_exclusive

GAME, LOADER = "1.20.4", "fabric"
LEVELS = {"control": [288,192,96,0,-96,-192,-288,-384],
          "tall": [288,192,80,-208,-528,-592,-752,-864]}
START = 273


def build_driver(distance):
    cfg = configs()[GAME]
    folder = devdir(GAME, LOADER)
    target = Path(tempfile.mkdtemp(prefix="scale-probe-", dir=folder))
    visit = (Path(__file__).with_name("checks") / "HeightVisit.inc").read_text("utf8")
    prefix, mark, _ = probe(GAME, LOADER).partition("            case 1 -> {")
    assert mark and distance in (5, 10)
    place = "mc.createIntegratedServerLoader().createAndStart("
    assert prefix.count(place) == 1
    prefix = prefix.replace(place, f"mc.options.getViewDistance().setValue({distance});\n"
                                     "                mc.options.write();\n                " + place)
    trial = ROOT / "src/probe/java/dev/deepwell/world/DepthTrial.java"
    source, mark, _ = trial.read_text("utf8").partition("    private static long timed(")
    assert mark and ",FabricGameTest" in source
    source = source.replace(",FabricGameTest", "")
    source = re.sub(r"(?m)^import .*\.(FabricGameTest|GameTest|TestContext);\s*\n", "", source) + "}\n"
    assert "{" + ",".join(map(str, LEVELS["tall"])) + "}" in source
    cp = [main_jar(GAME, LOADER), *build_cp(GAME, LOADER)]
    classes = compile_src(GAME, LOADER, target, [
        (Path("dev/deepwell/world/DepthTrial.java"), source),
        (Path("dev/matrix/ClientProbe.java"), prefix + visit)], cp)
    files = [(file.relative_to(classes).as_posix(), file.read_bytes()) for file in classes.rglob("*.class")]
    name, raw = metadata(GAME, LOADER, "dev.matrix.ClientProbe")
    mod = json.loads(raw)
    mod["entrypoints"]["main"] = ["dev.deepwell.world.DepthTrial"]
    files += [(name, encode(mod)), ("pack.mcmeta", encode({"pack": {
        "pack_format": cfg["pack"], "description": "Temporary height experiment"}}))]
    data = ROOT / "src/main/resources/data/deepwell"
    profile = json.loads((data / "dimension_type/abyss.json").read_bytes())
    assert profile["min_y"] == -384 and profile["height"] == 672
    profile.update(min_y=-864, height=1152, logical_height=1152)
    files.append(("data/deepwell_probe/dimension_type/tall.json", encode(profile)))
    for key in LEVELS:
        level = json.loads((data / "dimension/abyss.json").read_bytes())
        level["generator"]["type"] = "deepwell_probe:section"
        if key == "tall":
            level["type"] = "deepwell_probe:tall"
            level["generator"]["biome_source"]["type"] = "deepwell_probe:section"
        files.append(("data/deepwell_probe/dimension/" + key + ".json", encode(level)))
    named, out = target / "named-driver.jar", target / "height-driver.jar"
    writejar(named, files)
    tiny_map(cfg["java"], named, out, folder / "mappings.tiny", "named", "intermediary", cp)
    return out


def check(wd):
    assert wd.resolve().parent == (CACHE / "play").resolve()
    assert wd.name.startswith(GAME + "-" + LOADER + "-")
    jar = OUT / jar_name(GAME, LOADER)
    with zipfile.ZipFile(jar) as z:
        assert not any("deepwell_probe" in n or "DepthTrial" in n or "ClientProbe" in n for n in z.namelist())
        assert json.loads(z.read("data/deepwell/dimension_type/abyss.json"))["height"] == 672
    opts = (wd / "options.txt").read_text("utf8")
    distance = int(re.search(r"(?m)^renderDistance:(\d+)$", opts)[1])
    assert distance in (5, 10) and "simulationDistance:5" in opts
    result = dict(game=GAME, loader=LOADER, sha256=digest(jar, "sha256"), seed=750714, distance=distance,
                  start_y=START, directory=wd.name, profiles={})
    assert digest(wd / "mods" / jar.name, "sha256") == result["sha256"]
    events = inspect_run(wd, "client", GAME, LOADER)
    assert not events["diagnostics"], events["diagnostics"]
    assert events["screenshots"] == 10 and "both pool landings confirmed" in events["notes"]
    folders = [p.parent for p in (wd / "proof").glob("*/PASS.txt")]
    assert len(folders) == 1
    proof = folders[0]
    for key, limits in LEVELS.items():
        places = re.findall(r"profile=" + key + r" x=(-?\d+) z=(-?\d+) pool=(-?\d+) start=(\d+)", "\n".join(events["events"]))
        assert len(places) == 1
        x, z, pool, start = map(int, places[0])
        assert start == START and pool == limits[-1] + 38
        assert result.setdefault("axis", [x, z]) == [x, z]
        file = proof / (key + ".csv")
        with file.open(encoding="ascii", newline="") as f:
            rows = list(csv.DictReader(f))
        y = START
        transitions, maximum = [], 0
        for i, row in enumerate(rows, 1):
            now, step = float(row["y"]), float(row["delta"])
            assert int(row["client_tick"]) == i and float(row["health"]) == 20
            assert 0 < step < 4.1 and math.isclose(y-now, step, abs_tol=1e-8)
            assert row["in_water"] == ("true" if i == len(rows) else "false")
            y, maximum = now, max(maximum, step)
            band = next(b for b in range(1, 8) if y >= limits[b])
            assert band == int(row["band"])
            if band > len(transitions):
                assert band == 1 + len(transitions)
                transitions.append(i)
        assert len(transitions) == 7 and pool - 3 <= y <= pool + 2
        photos = {p.name: digest(p, "sha256") for p in sorted(proof.glob(key+"-*.png"))}
        assert len(photos) == 5
        row = dict(height=limits[0]-limits[-1], ticks=len(rows), pool_y=pool, final_y=y,
                   max_step=maximum, entry_ticks=transitions, trace=digest(file, "sha256"), photos=photos)
        result["profiles"][key] = row
        print(key, "ticks", len(rows), "entry", transitions, "max delta", maximum, "pool", pool)
    assert result["profiles"]["tall"]["ticks"] > result["profiles"]["control"]["ticks"]
    RESULTS.mkdir(exist_ok=True)
    dest = RESULTS / (f"height-route-{distance}-" + result["sha256"][:12] + ".json")
    dest.write_bytes(encode(result))
    print("Verified test-only scale trial", dest)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--distance", type=int, choices=(5, 10), default=5, help="Render distance in this new test instance only")
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--compile", action="store_true")
    group.add_argument("--check", type=Path, help="Recheck a completed isolated play directory")
    options = parser.parse_args()
    if options.check:
        check(options.check)
    elif options.compile:
        print(build_driver(options.distance))
    else:
        verified = check(play(GAME, LOADER, build_driver(options.distance)))
        assert verified["distance"] == options.distance


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run without -O to enable checks.")
    run_exclusive(main)

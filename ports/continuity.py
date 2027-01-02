"""Fresh survival worlds for retirement and for a sale without a village vow.

The first fixture removes the lodge's cocoon, then uses only vanilla respawn
packets, the ordinary sneak key and real confirmation screens. With --sight,
sell an eye, return to the surface, drink milk and reload. No live saves,
no concurrent game process. Run from a checkout with both local builds ready.
"""
from __future__ import annotations
import argparse
import sys
import json
from pathlib import Path

from catalog import identity
from client_check import driver, play, probe
from fetch import CACHE, digest
from verify import inspect_run, RESULTS, run_exclusive

GAMES = {"fabric": "1.20.4", "forge": "1.20.1"}
SHOTS = ("00-compass", "01-eye", "02-hearts", "03-recalled", "04-still-here",
         "05-first-death", "06-returned", "07-kneel", "08-next", "09-next-death", "10-free")
EXPECT = ("External move to Overworld accepted", "Local body after return", "Local body before save",
          "unloading save", "Enforced while bound after restart",
          "Local body after respawn", "First life respawned as resident", "Handoff on bare ground", "Continuity PASS:")


SIGHT_SHOTS = ("00-compass", "01-eye", "02-warning", "03-sold", "04-landing", "05-home",
               "06-drink", "07-empty", "08-after-load")
SIGHT_EXPECT = ("Eye only in village", "Eye only on surface", "Eye only after milk",
                "unloading save", "Eye only after reload", "Sight PASS:")


def compile_case(game, loader, sight=False):
    checks = Path(__file__).with_name("checks")
    start = probe(game, loader)
    host = (checks / "SuccessionVisit.inc").read_text("utf8")
    visit = (checks / ("SightVisit.inc" if sight else "ContinuityVisit.inc")).read_text("utf8")
    reload = start[start.index("            case 17 -> {"):start.index("            case 19 -> {")]
    assert reload.count("!world.getBlockState(gate).isOf(Content.GATE)") == 1
    missing = "world.getRegistryKey()!=World.OVERWORLD" if sight else "!Deepwell.inside(world)"
    reload = reload.replace("!world.getBlockState(gate).isOf(Content.GATE)", missing)
    code = start[:start.index("            case 5 -> {")] + host[:host.index("            case 7 -> {")]
    code += visit.replace("            // SAVE_AND_LOAD\n", reload)
    code += host[host.index("    private static void moveTo("):]
    return driver(game, loader, "ClientProbe", code)


def read(wd, info, sight=False):
    shots, expect = (SIGHT_SHOTS, SIGHT_EXPECT) if sight else (SHOTS, EXPECT)
    assert wd.resolve().parent == (CACHE / "play").resolve()
    assert wd.name.startswith(info["game"] + "-" + info["loader"] + "-")
    assert digest(wd / "mods" / info["filename"], "sha256") == info["sha256"]
    summary = inspect_run(wd, "client", info["game"], info["loader"])
    assert not summary["diagnostics"], summary["diagnostics"]
    events = [e for e in summary["events"] if any(word in e for word in expect)]
    assert len(events) == len(expect)
    assert all(word in event for word, event in zip(expect, events))
    photos = {p.stem: digest(p, "sha256") for p in sorted((wd / "proof").glob("*/*.png"))}
    assert tuple(photos) == shots and summary["screenshots"] == len(shots)
    assert len(set(photos.values())) == len(shots)
    # The Chinese 1280x720 loading screen can linger for a frame after the player is ready.
    assert '4f84e68be6124d2f0cc096c07da07ab5a16fbd245504142646bf28a3e59cb80b' not in photos.values()
    assert not list((wd / "proof").glob("*/FAILED.txt"))
    if sight:
        return dict(**info, result="pass", events=events, pearls=18, max_health=20, resident=False,
                    milk_consumed=True, images=photos, notes=summary["notes"])
    return dict(**info, result="pass", events=events, survival_deaths=2, former_residents=1, deposited_pearls=16,
                max_health=[16,20], images=photos, notes=summary["notes"])


def receipt(info, sight=False):
    prefix = "sight-" if sight else "continuity-"
    return RESULTS / (prefix + info["loader"] + "-" + info["sha256"][:12] + ".json")


def run(loader, compile_only, sight=False):
    v = GAMES[loader]
    info = identity(v, loader)
    jar = compile_case(v, loader, sight)
    if compile_only:
        print("Compiled", v, loader)
        return
    wd = play(v, loader, jar)
    proof = read(wd, info, sight)
    RESULTS.mkdir(exist_ok=True)
    receipt(info, sight).write_text(json.dumps(dict(directory=wd.name, report=proof), indent=2) + "\n", "utf8")
    print("Sight verified" if sight else "Continuity verified", v, loader, wd.name, flush=True)


def results(sight=False):
    records = {}
    for loader, version in GAMES.items():
        info = identity(version, loader)
        saved = json.loads(receipt(info, sight).read_bytes())
        proof = read(CACHE / "play" / saved["directory"], info, sight)
        assert proof == saved["report"]
        records[loader] = proof
    return records


def illustrations():
    """Replay the receipt validation before binding Wiki photographs to the two runs."""
    info = identity(GAMES["fabric"], "fabric")
    for mode, key, images in [(False, "continuity-fabric", ("06-returned", "10-free")),
                              (True, "sight-fabric", ("03-sold", "07-empty"))]:
        saved = json.loads(receipt(info, mode).read_bytes())
        folder = saved["directory"]
        report = read(CACHE / "play" / folder, info, mode)
        assert report == saved["report"] and set(images) <= set(report["images"])
        yield key, folder, report, images


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--loader", choices=(*GAMES,"both"), default="both")
    parser.add_argument("--sight", action="store_true", help="test a permanent sale without residence")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--compile", action="store_true")
    mode.add_argument("--check", action="store_true")
    opts = parser.parse_args()
    if opts.check:
        print("Checked records", list(results(opts.sight)))
        return
    for loader in (GAMES if opts.loader == "both" else [opts.loader]):
        run(loader, opts.compile, opts.sight)


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run without -O to enable checks.")
    if "--compile" in sys.argv:
        main()
    else:
        run_exclusive(main)

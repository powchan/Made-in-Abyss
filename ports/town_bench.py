"""Stress the village roll on a loopback-only 1.20.4 Fabric dedicated server.

Uses the packaged mod, a separate probe, and two runs of a disposable world.
The extra simulated check on EVERY tick is intentional. No network player
is connected. This does not predict the TPS of a public server.
"""
import argparse
import csv
import json
import math
from pathlib import Path
import statistics

from client_check import driver
from fetch import CACHE, digest
from loopback import identity
from save_check import nbt, inside
from server_check import local_run
from verify import ANSI, NOISE, PROBLEMS, RESULTS, run_exclusive

GAME, LOADER = "1.20.4", "fabric"
CHECKS = Path(__file__).with_name("checks")
SAMPLES = 400


def build():
    shared = (CHECKS / "SettlementScenario.inc").read_text("utf8")
    visitor = shared[shared.index("    private static final class Visitor"):shared.index("    private static dev.deepwell.world.Landmark")]
    code = (CHECKS / "TownProbe.java").read_text("utf8")
    assert code.count("// VISITOR") == 1
    return driver(GAME, LOADER, "TownProbe", code.replace("    // VISITOR", visitor), "server")


def summary(samples):
    nums = sorted(samples)
    assert len(nums) == SAMPLES and nums[0] > 0
    return dict(median=statistics.median(nums), p95=nums[math.ceil(.95 * SAMPLES) - 1],
                maximum=nums[-1], above_50ms=sum(v > 50_000_000 for v in nums))


def report(wd):
    assert wd == wd.resolve() and wd.parent == (CACHE / "dedicated").resolve()
    info = identity(GAME, LOADER)
    assert wd.name.startswith(GAME + "-" + LOADER + "-")
    assert digest(inside(wd, wd / "mods" / info["filename"]), "sha256") == info["sha256"]
    groups = []
    deferred = 0
    for number, counts in enumerate(([0, 12, 256, 4096], [4096]), 1):
        path = inside(wd, wd / f"street-{number}.csv")
        log = ANSI.sub("", inside(wd, wd / f"output{number}.txt").read_text("utf8", errors="replace"))
        assert f"MATRIX PASS round={number} records=4096" in log and "MATRIX FAIL" not in log
        assert not [s for s in log.splitlines() if PROBLEMS.search(s) and not NOISE.search(s)]
        if number == 2:
            deferred = log.count("MATRIX street deferred")
        with path.open("r", encoding="ascii", newline="") as f:
            rows = [[int(cell) for cell in row] for row in list(csv.reader(f))[1:]]
        assert len(rows) == SAMPLES * len(counts)
        for index, value in enumerate(counts):
            block = rows[index * SAMPLES:(index + 1) * SAMPLES]
            active = min(12, value)
            assert f"round={number} entries={value} live={active} samples={SAMPLES}" in log
            assert all(n == value and i == t and total >= direct > 0
                       for t, (n, i, total, direct) in enumerate(block))
            groups.append(dict(round=number, records=value, active=active, samples=SAMPLES,
                               tick_ns=summary(row[2] for row in block),
                               visit_ns=summary(row[3] for row in block),
                               csv_sha256=digest(path, "sha256")))
    file = inside(wd, wd / "isolated-abyss/data/deepwell_folio.dat")
    root = nbt(wd, file)["data"]
    old = root["Ancestors"]
    assert len(old) == len({tuple(row["Id"]) for row in old}) == 4096
    for i, row in enumerate(old):
        assert row["Seat"] == i and row["Generation"] == i + 1 and row["Name"] == f"Guest{i}"
        assert row["Token"]["id"] == "minecraft:apple" and row["Hat"]["id"] == "minecraft:golden_helmet"
    return dict(**info, groups=groups, deferred_ticks_on_restart=deferred, final_folio_bytes=file.stat().st_size, final_sha256=digest(file, "sha256"),
                scope="One simulated visit per tick after 100 warm-up ticks per group. 25 forced chunks in the village. No clients. Natural mob spawning disabled. Tick interval is between Fabric callbacks, without the wait for the next tick. Setup and save outside the samples.")


def reference():
    return RESULTS / ("street-" + identity(GAME, LOADER)["sha256"][:12] + ".json")


def results():
    saved = json.loads(reference().read_bytes())
    actual = report(CACHE / "dedicated" / saved["directory"])
    assert saved["report"] == actual
    return actual


def main():
    args = argparse.ArgumentParser()
    mode = args.add_mutually_exclusive_group(required=True)
    mode.add_argument("--compile", action="store_true")
    mode.add_argument("--check", action="store_true")
    mode.add_argument("--eula-agreed", action="store_true")
    options = args.parse_args()
    if options.compile:
        print(build())
        return
    if options.eula_agreed:
        def execute():
            wd = local_run(GAME, LOADER, build())
            record = dict(directory=wd.name, report=report(wd))
            RESULTS.mkdir(parents=True, exist_ok=True)
            reference().write_text(json.dumps(record, indent=2) + "\n", "utf8")
        run_exclusive(execute)
    for row in results()["groups"]:
        print("run", row["round"], row["records"], "entries,", row["active"], "active,",
              "tick median and p95 in ms:", *(round(row["tick_ns"][k]/1e6, 4) for k in ("median", "p95")),
              "visit median and p95 in us:", *(round(row["visit_ns"][k]/1e3, 3) for k in ("median", "p95")))


if __name__ == "__main__":
    assert __debug__
    main()

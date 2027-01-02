"""Reconstruct the paths printed in the guide from two closed village visits.

Accepts only QA profiles checked by field_cases.py. Exports local street
geometry, never block entities, inventories, player data or raw save paths.
"""
import argparse
from collections import Counter
from heapq import heappop, heappush
from itertools import count
from hashlib import sha256
import json
from pathlib import Path
import re

from section_probe import read_world, SEED, ROOT, MOD_VERSION
from save_check import chunk

TARGET = ROOT / "tools/guide/market.json"
# The guide seed faces west. Street coordinates point left, up and into
# the market, as on the two sides of an in-game village sketch.
ORIGIN = (-71, -244, -10)
START = (0, 1, -26)
POINTS = ROOT / "src/main/java/dev/deepwell/explore/VillageMap.java"
SURFACES = ("deepwell:village_lure", "deepwell:honey_cot", "deepwell:expedition_pot",
            "deepwell:value_scale", "minecraft:spruce_planks", "deepwell:city_landmark",
            "deepwell:village_lap", "minecraft:loom", "deepwell:balancing_eye",
            "minecraft:air", "minecraft:air", *(["deepwell:relic_stand"] * 6), "minecraft:air")


def plan():
    stops = re.findall(r'new Stop\("(\w+)",(-?\d+),(-?\d+),(-?\d+)\)', POINTS.read_text("utf8"))
    points = {key: (int(u), int(h), int(v)) for key, u, h, v in stops}
    assert len(points) == len(stops) == 18
    return points


def read_map(root):
    data = {}
    cx, cy, cz = ORIGIN
    for x in range((cx-28)//16, (cx+28)//16+1):
        for z in range((cz-28)//16, (cz+28)//16+1):
            saved = chunk(root, root / "dimensions/deepwell/abyss", (16*x, cy, 16*z))
            assert saved["Status"].split(":")[-1] == "full"
            for section in saved["sections"]:
                if not -17 <= section["Y"] <= -15:
                    continue
                states = section["block_states"]
                palette = [b["Name"] for b in states["palette"]]
                bits = max(4, (len(palette)-1).bit_length())
                count = 64//bits
                mask = (1 << bits)-1
                for i in range(4096):
                    u = z*16 + ((i >> 4) & 15) - cz
                    v = cx - x*16 - (i & 15)
                    h = section["Y"]*16 + (i >> 8) - cy
                    if u*u + v*v > 812 or not -16 <= h <= 10:
                        continue
                    if len(palette) == 1:
                        block = palette[0]
                    else:
                        word, offset = divmod(i, count)
                        block = palette[(states["data"][word] >> (offset*bits)) & mask]
                    data[u, h, v] = block
    for (key, location), block in zip(plan().items(), SURFACES, strict=True):
        assert data[location] == block, (key, data[location])
    return data

# A conservative route. Full cubes, room for head and feet, and a third
# clear block on the low side of a step. Never jump diagonally or drop more
# than one block, never assume a display, fence, sign or door is safe floor.
FLOOR = {"deepwell:city_"+k for k in ("tiles", "ashlar", "mosaic", "planks", "lamp", "bricks", "weave")}
FLOOR.update("minecraft:"+k for k in ("blackstone", "black_stained_glass", "purple_terracotta",
             "brown_terracotta", "bone_block", "red_wool", "smooth_sandstone",
             "waxed_weathered_copper", "weathered_cut_copper", "white_terracotta", "obsidian"))
AIR = "minecraft:air"


def ground(node):
    """The public floors only, leaving out rooftops and stall counters."""
    u, h, v = node
    if h == 1 + min(3,max(0,v-3)) + min(3,max(0,v-14)):
        return True
    if -17 <= v <= -15 and 5 <= abs(u) <= 21:
        return h == max(-15,5-abs(u))
    if h == -15:
        return True
    if v >= 21 and -1 <= u <= 9:
        if v >= 25:
            return h == (2 if u <= 1 else max(-4,3-u))
        if u <= 1:
            return h == 27-v
        if u >= 7:
            return h == v-29
    return h == -9 and v >= 3


def terrace(node):
    u, h, v = node
    if h < 1 and (v < 2 or h == -15):
        return 1
    if v >= 21 and h < 7 or 3 <= v < 21 and h < 0:
        return 2
    return 0


def walk(data):
    paths = {}
    u, h, v = START
    assert data[u,h-1,v] in FLOOR and data[START] == data[u,h+1,v] == AIR
    order = count()
    todo = [(0,next(order),START,(0,0),None)]
    while todo:
        cost, _, here, direction, source = heappop(todo)
        if here in paths:
            continue
        paths[here] = paths[source] + [here] if source else [START]
        u, h, v = here
        for a, b in ((0,1), (-1,0), (1,0), (0,-1)):
            for dh in (0, -1, 1):
                dest = x, y, z = (u+a, h+dh, v+b)
                if dest in paths or not ground(dest) or data.get((x,y-1,z)) not in FLOOR:
                    continue
                if data.get(dest) != AIR or data.get((x,y+1,z)) != AIR:
                    continue
                if dh and data.get((u,h+2,v) if dh > 0 else (x,y+2,z)) != AIR:
                    continue
                # Prefer gently turning passages; this is not a speedrun.
                heappush(todo,(cost + 16 + 5*((a,b) != direction), next(order),dest,(a,b),here))
    return paths


def arrival(paths, loc):
    if loc in paths:
        return paths[loc]
    u, h, v = loc
    near = [path for (x, y, z), path in paths.items()
            if abs(x-u)+abs(z-v) <= 1 and abs(y-h) <= 1]
    if not near:
        return []
    return min(near, key=len)

def spans(paths, level):
    """Encode each horizontal strip as (left, top, length) in the sketch."""
    rows = sorted({(28-v,28-u) for (u,h,v) in paths if terrace((u,h,v)) == level})
    runs = []
    for row,col in rows:
        if runs and row == runs[-1][1] and col == runs[-1][0]+runs[-1][2]:
            runs[-1][2] += 1
        else:
            runs.append([col,row,1])
    return runs


def trace(paths):
    out = []
    for name, target in plan().items():
        path = arrival(paths, target)
        assert path and path[0] == START and len(path)==len(set(path)), name
        for (x,y,z), (a,b,c) in zip(path,path[1:]):
            assert abs(x-a) + abs(z-c) == 1 and abs(y-b) <= 1
        assert terrace(path[-1]) == (2 if name == "eye" else int(len(out) >= 9)), name
        out.append(dict(key=name, point=target, path=path))
    return out


def collect(path):
    profiles = json.loads(path.read_bytes())
    labs, hashes = [], {}
    for loader, game in (("fabric","1.20.4"), ("forge","1.20.1")):
        key = "bazaar-"+loader
        root, digest = read_world(key,profiles[key],game,loader)
        hashes[game+"-"+loader] = digest
        labs.append(read_map(root))
    main, other = labs
    assert main.keys() == other.keys() and len(main) == 69147
    steps = walk(main)
    assert steps == walk(other), "Walkable surfaces or routes differ between clients"
    diff = Counter(a+" / "+other[pos] for pos,a in main.items() if a!=other[pos])
    cards = trace(steps)
    board = dict(version=MOD_VERSION, seed=SEED, profiles=hashes, stops=cards,
                 floors=[spans(steps,n) for n in range(3)])
    raw = (json.dumps(board, separators=(",",":"), ensure_ascii=False)+"\n").encode("utf8")
    print("Read",len(main),"positions per save. Deltas",dict(diff))
    print("Same",len(steps),"walkable cells and",len(cards),"paths on both loaders.")
    stats = dict(seed=SEED, profiles=hashes, checked=len(main), differences=dict(diff),
                 guide_data_sha256_lf=sha256(raw).hexdigest(), connected=len(steps),
                 paths={s["key"]:len(s["path"])-1 for s in cards},
                 method="Read block IDs in two closed test saves. Trace from the gate to each marked position or an adjacent standing block. No diagonal steps, drops greater than one, or block changes. Accounts for headroom, not entities or player movement.")
    return raw, stats


def verification(path):
    raw, stats = collect(path)
    if raw != TARGET.read_bytes().replace(b"\r\n",b"\n"):
        raise ValueError("Guide streets do not match the tested saves")
    return stats


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--field-cases",required=True,type=Path)
    parser.add_argument("--export",action="store_true")
    args = parser.parse_args()
    if not __debug__:
        parser.error("Run with assertions enabled")
    if args.export:
        TARGET.write_bytes(collect(args.field_cases)[0])
    else:
        verification(args.field_cases)

"""Read every deposit profile directly from the game's item tables."""
import re
from pathlib import Path
from .names import RELICS

JAVA = Path(__file__).resolve().parents[2] / "src/main/java/dev/deepwell/explore"


def profiles():
    text = (JAVA / "Relic.java").read_text("utf8")
    entries = text.split("JOURNAL=List.of(", 1)[1].split(");", 1)[0]
    base = tuple(re.sub(r"\s+", "", entries).lower().split(","))
    if base != RELICS:
        raise ValueError("Check the relic catalogue against the in-game handbook")
    table = text.split("LENSES={", 1)[1].split("};", 1)[0].strip()
    if not table.startswith("JOURNAL.toArray("):
        raise ValueError("Missing ordinary deposit profile")
    groups = [base]
    for row in re.findall(r"\{([^{}]+)\}", table):
        goods = tuple(re.sub(r"\s+", "", row).lower().split(","))
        if len(goods) != 14 or not set(goods).issubset(base):
            raise ValueError("Unrecognized deposit order")
        groups.append(goods)
    if len(groups) != 4:
        raise ValueError("Check the excavation guide for new profiles")
    return tuple(groups)


BEDS = profiles()


def origin_lines(item, roman, names):
    # Distinguish the two sides of a find. A repeated entry at the same
    # depth is still a real source in a different environment.
    out = []
    for i, row in enumerate(BEDS):
        for col, key in enumerate(row):
            if key == item:
                out.append(f"{roman[col//2]} {names[i]}{'月纹' if col%2 else '日纹'}")
    return "、".join(out)

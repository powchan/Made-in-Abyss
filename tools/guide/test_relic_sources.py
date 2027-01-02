"""Regression tests for the player-facing examples and all 56 outcomes."""
import json
from pathlib import Path
import unittest

from .relic_sources import BEDS, origin_lines
from .topics import TOPICS


class ExcavationGuideTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        root = Path(__file__).resolve().parents[2]
        cls.zh = json.loads((root / "src/main/resources/assets/deepwell/lang/zh_cn.json").read_bytes())

    def test_examples_match_the_item(self):
        day, moon = [self.zh["item.deepwell." + key] for key in BEDS[1][:2]]
        self.assertIn(f"一层的残墙下找到月纹，照原纹开出{moon}，反转才是{day}",
                      TOPICS["excavation"][2])
        self.assertEqual("sun_sphere", BEDS[0][1])  # First dig by the lift.
        self.assertEqual("star_compass", BEDS[2][1])  # Root example in the printed guide.
        for profile in BEDS:
            self.assertEqual(profile[9], "life_stone")  # Every fifth-layer moon.
            for item in profile[6:8]:  # Either side of a fourth-layer find pays for a return.
                self.assertIn(item, {"ghost_seek", "iron_shears", "water_cup"})

    def test_each_side_is_listed_exactly_once(self):
        roman = "ⅠⅡⅢⅣⅤⅥⅦ"
        names = [self.zh[f"deepwell.assay.ground.{i}"].removeprefix("出土于") for i in range(4)]
        self.assertEqual(names, ["原生矿层", "残墙下", "盘根间", "旧营火旁"])
        actual = [(item, place) for item in BEDS[0]
                  for place in origin_lines(item, roman, names).split("、")]
        expected = [(item, f"{roman[i//2]} {name}{('日纹', '月纹')[i%2]}")
                    for name, items in zip(names, BEDS) for i, item in enumerate(items)]
        self.assertEqual(len(actual), 56)
        self.assertCountEqual(actual, expected)

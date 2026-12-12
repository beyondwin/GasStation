"""Check the README images and offline copies of the Android reports without network access."""

import json
import re
import unittest
from html.parser import HTMLParser
from pathlib import Path


ROOT = Path(__file__).resolve().parents[3]
DRIVE = ROOT / "docs/design-assets/drive"


class ReportLinks(HTMLParser):
    def __init__(self, page):
        super().__init__()
        self.files = set()
        self.images = []
        self.ids = set()
        self.anchors = set()
        self.feed(page.read_text(encoding="utf-8"))
        self.close()

    def handle_starttag(self, tag, attrs):
        for name, value in attrs:
            if name == "id":
                self.ids.add(value)
            elif name in ("href", "src"):
                if value.startswith("#"):
                    self.anchors.add(value[1:])
                else:
                    self.files.add(value)
                if tag == "img" and name == "src":
                    self.images.append(value)


class DesignAssetsTest(unittest.TestCase):
    def test_readme_previews_match_assets(self):
        readme = (ROOT / "README.md").read_text(encoding="utf-8")
        previews = set(re.findall(r'(?:src|srcset)="docs/readme-assets/([^"]+)"', readme))
        assets = {p.name for p in (ROOT / "docs/readme-assets").glob("*.png")}
        self.assertEqual(previews, assets)

    def test_offline_reports_have_local_targets_and_complete_galleries(self):
        current = {p.name for p in (DRIVE / "evidence/current").glob("*.webp")}
        self.assertEqual(20, len(current))
        for name, count in (("index.html", 96 + 20), ("compare.html", 88 + 12)):
            page = DRIVE / "reports" / name
            with self.subTest(page=name):
                report = ReportLinks(page)
                self.assertFalse(report.anchors - report.ids)
                for target in sorted(report.files):
                    file, _, anchor = target.partition("#")
                    destination = page.parent / file
                    self.assertTrue(destination.is_file(), target)
                    if anchor and destination.parent == page.parent:
                        self.assertIn(anchor, ReportLinks(destination).ids)
                if name == "index.html":
                    paths = {f"../evidence/current/{file}" for file in current}
                    paths.update(f"../evidence/walkthrough/{i:02d}.webp" for i in range(1, 97))
                    self.assertEqual(paths, set(report.images))
                    self.assertIn("../evidence/current/demo.mp4", report.files)
                    self.assertIn("../GasStation-Guide.pdf", report.files)
                else:
                    self.assertEqual(6, sum("/current/" in src for src in report.images))
                    self.assertEqual(44, sum("/reference/" in src for src in report.images))
                self.assertEqual(count, len(report.images))
                self.assertEqual(count, len(set(report.images)))

    def test_web_prices_match_android_demo_for_each_fuel_and_radius(self):
        source = (DRIVE / "seed.js").read_text(encoding="utf-8")
        stations = json.loads(source.split("const seed = ", 1)[1])
        demo = ROOT / "app/src/demo/assets/demo-station-seed.json"
        queries = json.loads(demo.read_text(encoding="utf-8"))["queries"]
        self.assertEqual(15, len(queries))
        for query in queries:
            fuel = query["fuelType"]
            radius = query["radiusMeters"] // 1000
            with self.subTest(fuel=fuel, radius=radius):
                expected = {s["stationId"]: s["priceWon"] for s in query["stations"]}
                actual = {}
                for station_id, station in stations.items():
                    price = station["prices"].get(fuel)
                    if price and radius in price[2]:
                        actual[station_id] = price[0]
                self.assertEqual(expected, actual)

    def test_comparison_keys_and_test_methods_match_evidence(self):
        evidence = (DRIVE / "EVIDENCE.md").read_text(encoding="utf-8")
        keys = re.findall(r"^\| `(\w+)` \|", evidence, re.MULTILINE)
        report = ReportLinks(DRIVE / "reports/compare.html")
        references = [Path(src).stem for src in report.images if "/reference/" in src]
        self.assertCountEqual(keys, references)
        methods = re.findall(r"\[`(\w+)`\]\(([^)]+\.kt)\)", evidence)
        self.assertEqual(18, len(methods))
        for method, path in methods:
            with self.subTest(method=method):
                self.assertIn(f"fun {method}(", (DRIVE / path).read_text(encoding="utf-8"))

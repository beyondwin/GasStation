"""Check the README images, the web demo and the screen state table without network access."""

import importlib.util
import json
import re
import shutil
import subprocess
import tempfile
import unittest
from html.parser import HTMLParser
from pathlib import Path
from unittest import mock
from urllib.parse import urlsplit


ROOT = Path(__file__).resolve().parents[3]
WEB = ROOT / "web/demo"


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

    def assert_links_open(self, page, site):
        report = ReportLinks(page)
        self.assertFalse(report.anchors - report.ids)
        for target in sorted(report.files):
            if "://" in target or target.startswith("data:"):
                continue
            url = urlsplit(target)
            destination = (page.parent / url.path).resolve()
            self.assertTrue(destination.is_file(), target)
            self.assertTrue(destination.is_relative_to(site), target)
            if url.fragment and destination.parent == page.parent:
                self.assertIn(url.fragment, ReportLinks(destination).ids)
        return report

    def test_report_shows_every_current_screen(self):
        current = {p.name for p in (WEB / "evidence/current").glob("*.webp")}
        self.assertEqual(20, len(current))
        report = self.assert_links_open(WEB / "reports/index.html", ROOT)
        self.assertCountEqual([f"../evidence/current/{file}" for file in current], report.images)
        self.assertIn("../evidence/current/demo.mp4", report.files)
        self.assertIn("../GasStation-Guide.pdf", report.files)

    def test_site_built_into_an_empty_folder_has_every_file_it_uses(self):
        spec = importlib.util.spec_from_file_location("gasstation_build_site", WEB / "build_site.py")
        builder = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(builder)
        with tempfile.TemporaryDirectory() as directory:
            site = Path(directory).resolve() / "site"
            builder.DIST = site
            with mock.patch("builtins.print"):
                builder.build()
            for page in sorted(site.rglob("*.html")):
                with self.subTest(page=page.relative_to(site).as_posix()):
                    self.assert_links_open(page, site)
            used = set()
            for source in [*site.glob("*.js"), *site.glob("*.css"), *(site / "reports").glob("*.css")]:
                text = source.read_text(encoding="utf-8")
                self.assertNotIn("core/designsystem", text, source.name)
                for path in re.findall(r"(?<![\w/])(?:assets|evidence|reports)/[\w./-]+\.\w+|GasStation-Guide\.pdf", text):
                    used.add(path)
            # screens.js draws guide pictures by name, except the names that are icon paths.
            screens = (site / "screens.js").read_text(encoding="utf-8")
            guides = re.findall(r"^  \w+:\['(\w+)','", screens, re.MULTILINE)
            pictures = {*re.findall(r"art\('(\w+)'", screens), *guides} - {"clock", "error", "refresh", "search", "radius"}
            self.assertEqual({"location", "bookmark", "station"}, pictures)
            used.update(f"assets/{name}.webp" for name in pictures)
            self.assertGreater(len(used), 5)
            for path in sorted(used):
                self.assertTrue((site / path).is_file(), path)

    def test_document_links_exist_in_the_repository(self):
        source = (WEB / "showcase.js").read_text(encoding="utf-8")
        topics = source[source.index("const topics=["):source.index('return `<section class="wrap writing">')]
        documents = re.findall(r"','([a-zA-Z/-]+)','[^']+'\]", topics) + re.findall(r"/blob/main/docs/([\w/-]+)\.md", source)
        self.assertEqual(6, len(documents))
        for document in documents:
            self.assertTrue((ROOT / f"docs/{document}.md").is_file(), document)

    def test_apk_links_use_the_app_version(self):
        build = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
        version = re.search(r'versionName = "([\d.]+)"', build).group(1)
        source = (WEB / "showcase.js").read_text(encoding="utf-8")
        self.assertEqual({version}, set(re.findall(r"/v(\d+\.\d+\.\d+)", source)))
        self.assertIn(f"/v{version}/GasStation-{version}-demo-debug.apk", source)

    @unittest.skipUnless(shutil.which("node"), "node is not installed")
    def test_trip_cost_and_goal_message(self):
        source = (WEB / "calculator.js").read_text(encoding="utf-8")
        formulas = re.findall(r"^const (?:tripCost|goalText)=.*$", source, re.MULTILINE)
        self.assertEqual(2, len(formulas))
        script = "const won=v=>v+'원'\n" + "\n".join(formulas) + """
console.log(JSON.stringify([tripCost(0,12,1968),tripCost(6,12,1968),tripCost(0.3,12,1987),goalText(1968,1980),goalText(1981,1980)]))"""
        output = subprocess.run(["node", "-e", script], check=True, capture_output=True, text=True).stdout
        free, trip, rounded, reached, remaining = json.loads(output)
        self.assertEqual([0, 984, 50], [free, trip, rounded])
        self.assertIn("목표 도달", reached)
        self.assertIn("1원 더 내려야", remaining)

    def test_web_prices_match_android_demo_for_each_fuel_and_radius(self):
        source = (WEB / "seed.js").read_text(encoding="utf-8")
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

    def test_state_table_matches_the_web_screens_and_the_tests(self):
        table = ROOT / "docs/design/STATES.md"
        states = table.read_text(encoding="utf-8")
        keys = re.findall(r"^\| `(\w+)` \|", states, re.MULTILINE)
        screens = (WEB / "screens.js").read_text(encoding="utf-8")
        groups = screens[screens.index("const groups = ["):screens.index("const titles=")]
        self.assertEqual(44, len(keys))
        self.assertCountEqual(re.findall(r"(\w+):'", groups), keys)
        methods = re.findall(r"\[`(\w+)`\]\(([^)]+\.kt)\)", states)
        self.assertEqual(18, len(methods))
        for method, path in methods:
            with self.subTest(method=method):
                self.assertIn(f"fun {method}(", (table.parent / path).read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()

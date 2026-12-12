"""Check the README images and offline copies of the Android reports without network access."""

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
        for name, count in (("index.html", 96), ("compare.html", 88)):
            page = DRIVE / "reports" / name
            with self.subTest(page=name):
                report = ReportLinks(page)
                self.assertFalse(report.anchors - report.ids)
                for target in sorted(report.files):
                    self.assertTrue((page.parent / target).is_file(), target)
                self.assertEqual(count, len(report.images))
                self.assertEqual(count, len(set(report.images)))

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

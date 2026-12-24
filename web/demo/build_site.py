"""Assemble the public demo without serving the Android checkout."""
from hashlib import sha256
from pathlib import Path
from shutil import copy2, copytree
import re

SOURCE = Path(__file__).resolve().parent
ROOT = SOURCE.parents[1]
DIST = ROOT / "build/gasstation-web"
LOGOS = "core/designsystem/src/main/res/drawable-nodpi"


def write_page(page, html):
    # Version the final bytes so a cached script cannot render old markup with new styles.
    def versioned(match):
        asset = page.parent / match[2]
        version = sha256(asset.read_bytes()).hexdigest()[:12]
        return f'{match[1]}="{asset.name}?v={version}"'

    page.write_text(re.sub(r'\b(href|src)="([\w.-]+\.(?:js|css))"', versioned, html))


def build():
    DIST.mkdir(parents=True, exist_ok=True)
    for folder in ("assets", "evidence/current"):
        copytree(SOURCE / folder, DIST / folder, dirs_exist_ok=True, ignore=ignore_private)

    for pattern in ("*.js", "*.css", "*.pdf", "preview.png"):
        for source in SOURCE.glob(pattern):
            copy2(source, DIST / source.name)

    brands = DIST / "assets/brands"
    brands.mkdir(exist_ok=True)
    for code in ("e1g", "etc", "gsc", "hdo", "rtx", "ske", "skg", "sol"):
        copy2(ROOT / LOGOS / f"ic_{code}.png", brands)
    components = DIST / "components.js"
    components.write_text(components.read_text().replace(f"../../{LOGOS}/", "assets/brands/"))
    write_page(DIST / "index.html", (SOURCE / "index.html").read_text())

    tests = DIST / "reports/tests"
    tests.mkdir(parents=True, exist_ok=True)

    def snapshot(match):
        source = ROOT / match[1]
        copy2(source, tests)
        return f"tests/{source.name}"

    reports = DIST / "reports"
    copy2(SOURCE / "reports/reports.css", reports)
    html = (SOURCE / "reports/index.html").read_text()
    html = re.sub(r"\.\./\.\./\.\./(feature/[\w-]+/src/test/snapshots/[\w-]+\.png)", snapshot, html)
    write_page(reports / "index.html", html)
    # Old bookmarks open the current gallery. The comparison archive stays offline.
    (reports / "compare.html").write_text(
        '<!doctype html><html lang="ko"><meta charset="utf-8">'
        '<meta http-equiv="refresh" content="0;url=index.html">'
        '<title>주유주유소 · Android 화면 안내</title>'
        '<a href="index.html">현재 Android 화면 보기</a></html>\n'
    )
    copy2(DIST / "evidence/current/demo.mp4", DIST / "reports/walkthrough.mp4")
    print(DIST)


def ignore_private(directory, files):
    return [name for name in files if name.startswith(".")]


if __name__ == "__main__":
    build()

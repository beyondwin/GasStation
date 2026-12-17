from __future__ import annotations

import contextlib
import io
import json
import subprocess
import tempfile
import unittest
from pathlib import Path

from scripts.quality import verify_mutations as mutations


ROOT = Path(__file__).resolve().parents[3]
FLOORS = {"location": 75, "settings": None, "station": 45}
KILLED = ["KILLED"] * 8 + ["SURVIVED", "NO_COVERAGE"]


class VerifyMutationsTest(unittest.TestCase):
    def setUp(self) -> None:
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.write("config/quality/mutation-policy.json", (ROOT / "config/quality/mutation-policy.json").read_text())
        self.write("gradle/libs.versions.toml", (ROOT / "gradle/libs.versions.toml").read_text())
        self.write("core/model/build.gradle.kts", "")
        self.write("core/model/src/main/kotlin/Model.kt", "class Model\n")
        self.write(".gitignore", "build/\n")
        for module in FLOORS:
            self.write(f"domain/{module}/build.gradle.kts", "")
            self.write(f"domain/{module}/src/main/kotlin/Code.kt", "class Code\n")
            self.write(f"domain/{module}/src/test/kotlin/CodeTest.kt", "class CodeTest\n")
        self.git("init", "-q")
        self.commit()
        self.run_tool("select")
        for module in FLOORS:
            self.report(module, KILLED)
        self.assertEqual((0, ""), self.run_tool("capture"))
        self.base = self.commit()

    def write(self, path: str, text: str) -> None:
        target = self.root / path
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(text, encoding="utf-8")

    def git(self, *arguments: str) -> str:
        identity = ["-c", "user.name=test", "-c", "user.email=test@example.invalid"]
        return subprocess.run(["git", *identity, *arguments], cwd=self.root, check=True, text=True, capture_output=True).stdout

    def commit(self) -> str:
        self.git("add", "-A")
        self.git("commit", "-qm", "change")
        return self.git("rev-parse", "HEAD").strip()

    def run_tool(self, *arguments: str) -> tuple[int, str]:
        errors = io.StringIO()
        with contextlib.redirect_stderr(errors), contextlib.redirect_stdout(io.StringIO()):
            code = mutations.main(list(arguments), self.root)
        return code, errors.getvalue()

    def report(self, module: str, statuses: list[str], *, name: str = "Code", threshold: object = "policy") -> None:
        mutants = "".join(
            f"<mutation detected='{str(status == 'KILLED').lower()}' status='{status}'><mutatedClass>com.gasstation.domain.{module}.{name}</mutatedClass>"
            f"<mutatedMethod>run</mutatedMethod><methodDescription>()V</methodDescription><mutator>Math</mutator>"
            f"<indexes><index>{index}</index></indexes></mutation>"
            for index, status in enumerate(statuses)
        )
        self.write(f"domain/{module}/build/reports/pitest/mutations.xml", f"<mutations>{mutants}</mutations>")
        self.write(f"domain/{module}/build/classes/kotlin/main/com/gasstation/domain/{module}/{name}.class", "")
        configuration = {
            "mutationThreshold": FLOORS[module] if threshold == "policy" else threshold,
            "values": {"pit.mutators": "DEFAULTS", "pit.reportDir": str(self.root)},
        }
        self.write(f"domain/{module}/build/reports/quality/pitest-configuration.json", json.dumps(configuration))

    def full_run(self, **changed: list[str]) -> tuple[int, str]:
        self.run_tool("select")
        for module in FLOORS:
            self.report(module, changed.get(module, KILLED))
        return self.run_tool("verify")

    def change_code(self, module: str) -> None:
        self.write(f"domain/{module}/src/main/kotlin/Code.kt", "class Code { val changed = true }\n")

    def test_same_results_pass(self) -> None:
        self.assertEqual((0, ""), self.full_run())
        summary = json.loads((self.root / mutations.VERIFICATION).read_text())
        self.assertEqual("pass", summary["status"])
        self.assertTrue(all(result["sameInputsAsBaseline"] for result in summary["results"].values()))

    def test_score_below_floor_fails(self) -> None:
        self.change_code("location")
        code, errors = self.full_run(location=["KILLED"] * 7 + ["SURVIVED"] * 3)
        self.assertEqual(1, code)
        self.assertIn("location: 7/10 mutants killed, below 75%", errors)

    def test_more_uncovered_mutants_fail_even_without_a_floor(self) -> None:
        self.change_code("settings")
        code, errors = self.full_run(settings=["KILLED"] * 8 + ["NO_COVERAGE"] * 2)
        self.assertEqual(1, code)
        self.assertIn("settings: com.gasstation.domain.settings has 2 mutants without a test, baseline 1", errors)

    def test_changed_result_fails_only_for_the_same_inputs(self) -> None:
        swapped = ["KILLED"] * 7 + ["SURVIVED", "KILLED", "NO_COVERAGE"]
        code, errors = self.full_run(station=swapped)
        self.assertEqual(1, code)
        self.assertIn("station: same inputs gave 2 different results", errors)
        self.change_code("station")
        self.assertEqual((0, ""), self.full_run(station=swapped))

    def test_shared_model_change_is_a_different_input(self) -> None:
        self.write("core/model/src/main/kotlin/Model.kt", "class Model { val changed = true }\n")
        self.assertEqual((0, ""), self.full_run(station=["KILLED"] * 9 + ["NO_COVERAGE"]))

    def test_module_that_did_not_run_fails(self) -> None:
        self.run_tool("select")
        self.report("location", KILLED)
        self.report("settings", KILLED)
        code, errors = self.run_tool("verify")
        self.assertEqual(1, code)
        self.assertIn("station: PIT did not run", errors)

    def test_class_left_out_of_pit_fails_but_a_deleted_class_passes(self) -> None:
        self.change_code("settings")
        self.run_tool("select")
        for module in ("location", "station"):
            self.report(module, KILLED)
        self.report("settings", ["KILLED"], name="Renamed")
        code, errors = self.run_tool("verify")
        self.assertEqual(1, code)
        self.assertIn("settings: PIT no longer mutates com.gasstation.domain.settings.Code", errors)
        (self.root / "domain/settings/build/classes/kotlin/main/com/gasstation/domain/settings/Code.class").unlink()
        self.assertEqual((0, ""), self.run_tool("verify"))

    def test_timeout_empty_report_and_different_threshold_fail(self) -> None:
        self.assertIn("PIT status TIMED_OUT is not a result", self.full_run(station=["TIMED_OUT"])[1])
        self.assertIn("PIT reported no mutants", self.full_run(station=[])[1])
        self.full_run()
        self.report("location", KILLED, threshold=10)
        self.assertIn("location: the Gradle threshold differs", self.run_tool("verify")[1])

    def test_contradicting_result_and_unknown_class_fail(self) -> None:
        report = self.root / "domain/station/build/reports/pitest/mutations.xml"
        for old, new, expected in (
            ("detected='true'", "detected='false'", "contradicts itself"),
            ("<index>0</index>", "", "contradicts itself"),
            (".Code<", ".Ghost<", "which was not compiled"),
        ):
            with self.subTest(new=new):
                self.full_run()
                report.write_text(report.read_text().replace(old, new, 1))
                self.assertIn(expected, self.run_tool("verify")[1])
                self.assertIn(expected, self.run_tool("capture")[1])

    def test_pull_request_selects_changed_modules_and_shared_inputs_select_all(self) -> None:
        policy = mutations.read_json(self.root / mutations.POLICY)
        for changed, expected in (
            (["docs/README.md", "domain/README.md", "core/modelling/A.kt"], []),
            (["domain/station/src/test/kotlin/A.kt"], ["station"]),
            (["domain/location/build.gradle.kts", "domain/settings/src/main/kotlin/A.kt"], ["location", "settings"]),
            (["core/model/src/main/kotlin/A.kt"], sorted(FLOORS)),
            (["build-logic/build.gradle.kts"], sorted(FLOORS)),
            (["config/quality/mutation-baseline.json"], sorted(FLOORS)),
        ):
            with self.subTest(changed=changed):
                self.assertEqual(expected, mutations.select_modules(policy, changed))

        self.git("mv", "domain/station/src/main/kotlin/Code.kt", "domain/settings/src/main/kotlin/Moved.kt")
        self.commit()
        self.assertEqual(["settings", "station"], mutations.select(self.root, self.base))
        self.assertFalse((self.root / "domain/station/build/reports/pitest").exists())
        self.assertTrue((self.root / "domain/location/build/reports/pitest").exists())
        self.assertEqual(1, self.run_tool("select", "--base", "main")[0])

    def test_pull_request_without_domain_changes_passes_without_pit(self) -> None:
        self.write("docs/README.md", "text\n")
        self.commit()
        self.assertEqual(0, self.run_tool("select", "--base", self.git("rev-parse", "HEAD").strip())[0])
        self.assertEqual((0, ""), self.run_tool("verify"))
        self.assertEqual("not-applicable", json.loads((self.root / mutations.VERIFICATION).read_text())["status"])

    def test_uncommitted_change_selects_its_module_and_a_shortened_selection_fails(self) -> None:
        self.change_code("station")
        self.write("domain/settings/src/main/kotlin/New.kt", "class New\n")
        self.assertEqual(["settings", "station"], mutations.select(self.root, self.base))
        selection = self.root / mutations.SELECTION
        selection.write_text(json.dumps({**json.loads(selection.read_text()), "modules": []}))
        self.assertIn("does not match the changed modules", self.run_tool("verify")[1])

    def test_selection_of_another_commit_fails(self) -> None:
        self.full_run()
        self.write("docs/README.md", "text\n")
        self.commit()
        self.assertIn("the selection belongs to another commit", self.run_tool("verify")[1])

    def test_capture_needs_a_full_run_above_the_floors(self) -> None:
        before = (self.root / mutations.BASELINE).read_bytes()
        self.change_code("station")
        self.commit()
        self.run_tool("select", "--base", self.base)
        self.report("station", KILLED)
        self.assertIn("a baseline needs a full run", self.run_tool("capture")[1])
        self.full_run(station=["SURVIVED"] * 9 + ["KILLED"])
        self.assertEqual(1, self.run_tool("capture")[0])
        self.assertEqual(before, (self.root / mutations.BASELINE).read_bytes())

    def test_checked_in_baseline_covers_every_module(self) -> None:
        policy, baseline = (mutations.read_json(ROOT / path) for path in (mutations.POLICY, mutations.BASELINE))
        self.assertEqual(FLOORS, {name: module["floorPercent"] for name, module in policy["modules"].items()})
        self.assertEqual(sorted(FLOORS), sorted(baseline["modules"]))
        for name, module in baseline["modules"].items():
            self.assertEqual([], mutations.floor_violations(name, FLOORS[name], module["mutants"]))


if __name__ == "__main__":
    unittest.main()

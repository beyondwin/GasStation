#!/usr/bin/env python3
"""Choose the domain modules to mutate and judge their PIT reports.

Run it through scripts/quality/run_pitest.sh. `select` writes the modules and removes their old
reports, so `verify` can only read reports of the same run. `capture` writes the one baseline.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path


POLICY = "config/quality/mutation-policy.json"
BASELINE = "config/quality/mutation-baseline.json"
REPORTS = "build/reports/pitest"
SELECTION = f"{REPORTS}/selection.json"
VERIFICATION = f"{REPORTS}/verification.json"
STATUSES = ("KILLED", "SURVIVED", "NO_COVERAGE")
IDENTITY = ("mutatedClass", "mutatedMethod", "methodDescription", "mutator")


class MutationError(RuntimeError):
    """The mutation check cannot give a result."""


def read_json(path: Path) -> dict:
    try:
        value = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        raise MutationError(f"cannot read {path.name}: {error}") from error
    if not isinstance(value, dict):
        raise MutationError(f"{path.name} must be a JSON object")
    return value


def write_json(path: Path, value: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=1, sort_keys=True) + "\n", encoding="utf-8")


def git(root: Path, *arguments: str) -> str:
    result = subprocess.run(["git", *arguments], cwd=root, text=True, capture_output=True)
    if result.returncode:
        raise MutationError(f"git {arguments[0]} failed: {result.stderr.strip()}")
    return result.stdout


def select_modules(policy: dict, changed: list[str]) -> list[str]:
    """A shared input selects every module, a module's own sources select only that module."""
    shared = policy["sharedInputs"]
    if any(path == item or (item.endswith("/") and path.startswith(item)) for path in changed for item in shared):
        return sorted(policy["modules"])
    return sorted(
        name
        for name in policy["modules"]
        if any(path == f"domain/{name}/build.gradle.kts" or path.startswith(f"domain/{name}/src/") for path in changed)
    )


def changed_paths(root: Path, base: str) -> list[str]:
    if not re.fullmatch(r"[0-9a-f]{40}", base) or base == "0" * 40:
        raise MutationError("a pull request needs the exact base commit")
    merge_base = git(root, "merge-base", base, "HEAD").strip()
    # --no-renames reports a moved file as deleted and added, so both modules are selected.
    # Comparing with the working tree includes changes that are not committed yet.
    changed = git(root, "diff", "--name-only", "--no-renames", "-z", merge_base)
    untracked = git(root, "ls-files", "--others", "--exclude-standard", "-z")
    return [path for path in (changed + untracked).split("\0") if path]


def modules_to_run(root: Path, policy: dict, base: str | None) -> list[str]:
    return sorted(policy["modules"]) if base is None else select_modules(policy, changed_paths(root, base))


def select(root: Path, base: str | None) -> list[str]:
    policy = read_json(root / POLICY)
    modules = modules_to_run(root, policy, base)
    shutil.rmtree(root / REPORTS, ignore_errors=True)
    for name in modules:
        shutil.rmtree(root / f"domain/{name}/build/reports/pitest", ignore_errors=True)
        (root / f"domain/{name}/build/reports/quality/pitest-configuration.json").unlink(missing_ok=True)
    write_json(root / SELECTION, {"base": base, "commit": git(root, "rev-parse", "HEAD").strip(), "modules": modules})
    return modules


def parse_report(data: bytes, package: str) -> list[dict]:
    """Read the mutants of one PIT report. Line numbers are left out because any edit moves them."""
    try:
        document = ET.fromstring(data)
    except ET.ParseError as error:
        raise MutationError(f"invalid PIT report: {error}") from error
    mutants = []
    for node in document.iter("mutation"):
        mutant: dict = {field: node.findtext(field) or "" for field in IDENTITY}
        mutant["indexes"] = [int(item.text or "") for item in node.iter("index")]
        mutant["status"] = node.get("status", "")
        if mutant["status"] not in STATUSES:
            raise MutationError(f"{mutant['mutatedClass']}: PIT status {mutant['status'] or 'missing'} is not a result")
        if not mutant["indexes"] or (mutant["status"] == "KILLED") != (node.get("detected") == "true"):
            raise MutationError(f"{mutant['mutatedClass']}: the PIT result contradicts itself")
        if not all(mutant[field] for field in IDENTITY) or not mutant["mutatedClass"].startswith(f"{package}."):
            raise MutationError(f"PIT reported a mutant outside {package}")
        mutants.append(mutant)
    if not mutants:
        raise MutationError(f"PIT reported no mutants for {package}")
    mutants.sort(key=mutant_key)
    if len({mutant_key(mutant) for mutant in mutants}) != len(mutants):
        raise MutationError(f"PIT reported the same mutant twice for {package}")
    return mutants


def mutant_key(mutant: dict) -> tuple:
    return (*(mutant[field] for field in IDENTITY), tuple(mutant["indexes"]))


def package_of(mutant: dict) -> str:
    return mutant["mutatedClass"].rsplit(".", 1)[0]


def input_digest(root: Path, module: str, configuration: dict) -> str:
    """Identify what decides a module's result: its code, core:model, library versions and PIT settings."""
    files = [root / f"domain/{module}/build.gradle.kts", root / "core/model/build.gradle.kts"]
    for directory in (f"domain/{module}/src", "core/model/src/main"):
        files += [path for path in (root / directory).rglob("*") if path.is_file() and path.suffix in {".kt", ".java"}]
    catalog = (root / "gradle/libs.versions.toml").read_text(encoding="utf-8")
    versions = dict(re.findall(r'(?m)^(\w+) = "([^"]+)"$', catalog))
    paths = {"pit.reportDir", "pit.sourceDirs", "pit.additionalClasspath", "pit.additionalClasspathFile",
             "pit.mutableCodePaths", "pit.launchClasspath", "pit.defaultFileForHistoryData"}
    values = configuration["values"]
    identity = {
        "files": {path.relative_to(root).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest() for path in files},
        "settings": {key: values[key] for key in sorted(values) if key.startswith("pit.") and key not in paths},
        "versions": {name: versions[name] for name in ("kotlin", "coroutines", "junit4", "pitestEngine", "pitestPlugin")},
    }
    return hashlib.sha256(json.dumps(identity, sort_keys=True).encode("utf-8")).hexdigest()


def measure(root: Path, policy: dict, module: str) -> dict:
    """Read one module's fresh report. A module that did not run has none."""
    report = root / f"domain/{module}/build/reports/pitest/mutations.xml"
    if not report.is_file():
        raise MutationError(f"{module}: PIT did not run")
    configuration = read_json(root / f"domain/{module}/build/reports/quality/pitest-configuration.json")
    if configuration.get("mutationThreshold") != policy["modules"][module]["floorPercent"]:
        raise MutationError(f"{module}: the Gradle threshold differs from {POLICY}")
    mutants = parse_report(report.read_bytes(), policy["modules"][module]["package"])
    for name in sorted({mutant["mutatedClass"] for mutant in mutants}):
        if not compiled(root, module, name):
            raise MutationError(f"{module}: the report names {name}, which was not compiled")
    return {"inputs": input_digest(root, module, configuration), "mutants": mutants}


def compiled(root: Path, module: str, name: str) -> bool:
    relative = name.replace(".", "/") + ".class"
    return any((root / f"domain/{module}/build/classes/{language}/main" / relative).is_file() for language in ("kotlin", "java"))


def floor_violations(module: str, floor: int | None, mutants: list[dict]) -> list[str]:
    killed = sum(mutant["status"] == "KILLED" for mutant in mutants)
    if floor is None or 100 * killed >= floor * len(mutants):
        return []
    return [f"{module}: {killed}/{len(mutants)} mutants killed, below {floor}%"]


def module_violations(root: Path, module: str, floor: int | None, before: dict, now: dict) -> list[str]:
    violations = floor_violations(module, floor, now["mutants"])

    uncovered = [Counter(package_of(mutant) for mutant in report["mutants"] if mutant["status"] == "NO_COVERAGE") for report in (before, now)]
    for package in sorted(uncovered[1]):
        if uncovered[1][package] > uncovered[0][package]:
            violations.append(f"{module}: {package} has {uncovered[1][package]} mutants without a test, baseline {uncovered[0][package]}")

    classes = [{mutant["mutatedClass"] for mutant in report["mutants"]} for report in (before, now)]
    for name in sorted(classes[0] - classes[1]):
        if compiled(root, module, name):
            violations.append(f"{module}: PIT no longer mutates {name}")

    if before["inputs"] == now["inputs"] and before["mutants"] != now["mutants"]:
        old, new = ({mutant_key(mutant): mutant["status"] for mutant in report["mutants"]} for report in (before, now))
        changed = sorted(key for key in old.keys() | new.keys() if old.get(key) != new.get(key))
        key = changed[0]
        violations.append(
            f"{module}: same inputs gave {len(changed)} different results, first "
            f"{key[0]}.{key[1]}: {old.get(key, 'absent')} -> {new.get(key, 'absent')}"
        )
    return violations


def verify(root: Path) -> list[str]:
    policy, selection = read_json(root / POLICY), read_json(root / SELECTION)
    if selection["commit"] != git(root, "rev-parse", "HEAD").strip():
        raise MutationError("the selection belongs to another commit")
    if selection["modules"] != modules_to_run(root, policy, selection["base"]):
        raise MutationError("the selection does not match the changed modules")
    violations: list[str] = []
    summary = {}
    if selection["modules"]:
        baseline = read_json(root / BASELINE)["modules"]
        for module in selection["modules"]:
            now = measure(root, policy, module)
            violations += module_violations(root, module, policy["modules"][module]["floorPercent"], baseline[module], now)
            summary[module] = {
                **Counter(mutant["status"] for mutant in now["mutants"]),
                "sameInputsAsBaseline": now["inputs"] == baseline[module]["inputs"],
            }
    status = "fail" if violations else "pass" if selection["modules"] else "not-applicable"
    write_json(root / VERIFICATION, {**selection, "results": summary, "status": status, "violations": violations})
    return violations


def capture(root: Path) -> list[str]:
    """Write a new baseline from a full run. Review its diff: it can accept more uncovered mutants."""
    policy, selection = read_json(root / POLICY), read_json(root / SELECTION)
    if selection["modules"] != sorted(policy["modules"]):
        raise MutationError("a baseline needs a full run")
    modules = {module: measure(root, policy, module) for module in selection["modules"]}
    violations = [
        violation
        for module, report in modules.items()
        for violation in floor_violations(module, policy["modules"][module]["floorPercent"], report["mutants"])
    ]
    if not violations:
        write_json(root / BASELINE, {"schemaVersion": 2, "modules": modules})
    return violations


def main(arguments: list[str] | None = None, root: Path = Path(__file__).resolve().parents[2]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    selecting = commands.add_parser("select")
    selecting.add_argument("--base", help="check only the modules changed since this commit")
    commands.add_parser("verify")
    commands.add_parser("capture")
    options = parser.parse_args(arguments)
    try:
        if options.command == "select":
            for module in select(root, options.base):
                print(f":domain:{module}:pitestVerified")
            return 0
        violations = verify(root) if options.command == "verify" else capture(root)
    except (KeyError, MutationError, OSError, ValueError) as error:
        violations = [f"{type(error).__name__}: {error}" if not isinstance(error, MutationError) else str(error)]
    for violation in violations:
        print(f"mutation: {violation}", file=sys.stderr)
    if options.command != "select" and not violations:
        print(f"mutation {options.command}: PASS")
    return 1 if violations else 0


if __name__ == "__main__":
    raise SystemExit(main())

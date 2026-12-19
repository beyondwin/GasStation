#!/usr/bin/env python3
"""Check repository contracts used by the agent workflow.

Secret and artifact checks intentionally inspect Git-tracked files only. This
avoids reading ignored or untracked local credentials while still detecting an
accidental attempt to commit them.
"""

from __future__ import annotations

import argparse
import ast
import json
import os
import re
import shlex
import subprocess
import sys
from pathlib import Path


PERSONAL_PATH = re.compile(
    r"(?:/Users/[^/$\s]+/|/home/[^/$\s]+/|[A-Za-z]:\\Users\\[^\\\s]+\\)"
)
DIFF_CHECK_ISSUE = re.compile(r"^(.*?):(?:(\d+):)?\s*(.*)$")
REPO_HOOK_TARGET = re.compile(r"^(scripts/agent/[A-Za-z0-9_.-]+)$")
ROOT_HOOK_TARGET = re.compile(
    r"^\$\(git rev-parse --show-toplevel\)/(scripts/agent/[A-Za-z0-9_.-]+)$"
)
CI_REQUIRED_FILES = [
    ".codex/config.toml",
    ".codex/hooks.json",
    ".claude/settings.json",
    ".github/workflows/android.yml",
    ".github/workflows/device-evidence.yml",
    "config/quality/device-evidence-policy.json",
    "config/quality/device-evidence-quarantine.json",
    "scripts/agent/verify-room-schemas.sh",
    "config/quality/production-dependency-policy.txt",
    "build-logic/convention/src/main/kotlin/GasStationContractApiConvention.kt",
]
CI_REQUIRED_ANCHORS = {
    "AGENTS.md": ["scripts/agent/preflight.sh", "scripts/agent/verify.sh auto"],
    "docs/AGENTS.md": ["scripts/agent/verify.sh docs", "docs/history/"],
    "core/database/AGENTS.md": [
        "StationSearchResult.hasCachedSnapshot",
        "fallbackToDestructiveMigration",
    ],
    "benchmark/AGENTS.md": ["demoBenchmark", "ANDROID_SERIAL"],
    ".codex/config.toml": ["hooks = true"],
    ".github/workflows/android.yml": [
        "fetch-depth: 0",
        "GASSTATION_CI_BASE_REF",
        "scripts/agent/verify-room-schemas.sh",
    ],
}
HOOK_CONFIG_EVENTS = {
    ".codex/hooks.json": {
        "SessionStart": "scripts/agent/preflight.sh",
        "PreToolUse": "scripts/agent/pre_tool_policy.py",
        "Stop": "scripts/agent/stop_check.py",
    },
    ".claude/settings.json": {
        "PreToolUse": "scripts/agent/pre_tool_policy.py",
        "PostToolUse": "scripts/agent/check-contracts.sh",
        "SubagentStop": "scripts/agent/check-contracts.sh",
    },
}
RELEASE_JOB = re.compile(
    r"(?ms)^  release-publish:\s*\n(?P<body>.*?)(?=^  [A-Za-z0-9_-]+:\s*$|\Z)"
)
RELEASE_JOB_ANCHORS = {
    "tag-only condition": "startsWith(github.ref, 'refs/tags/v')",
    "upstream verification dependencies": "needs:",
    "job-scoped release permission": "contents: write",
    "built artifact download": "actions/download-artifact@",
    "release-note source": "docs/release-notes/",
    "GitHub CLI authentication": "GH_TOKEN:",
    "GitHub Release creation": "gh release create",
    "APK release assets": "release-assets/*.apk",
    "portable checksum directory": "cd release-assets",
    "SHA-256 checksum creation": "sha256sum",
}
RELEASE_JOB_PREREQUISITES = {
    "agent-contracts",
    "build-inputs",
    "convention-tests",
    "static-analysis",
    "lint-tests",
    "screenshot-tests",
    "assemble",
    "release-assemble",
    "coverage",
}
TAG_CONDITION = "${{ startsWith(github.ref, 'refs/tags/v') }}"
RELEASE_JOB_CONDITIONS = {
    "build-inputs": "${{ needs.scope.outputs.build == 'true' }}",
    "convention-tests": "${{ needs.scope.outputs.build == 'true' }}",
    "release-assemble": "${{ github.event_name == 'push' && (github.ref == 'refs/heads/main' || startsWith(github.ref, 'refs/tags/v')) }}",
    "release-publish": TAG_CONDITION,
}
# The verifier decides coverage. Codecov only draws the graph.
OPTIONAL_STEPS = {"Download verified Codecov CLI", "Upload to Codecov"}
ASSEMBLE_COMMANDS = {
    ":app:assembleDemoDebug",
    ":app:assembleProdDebug",
    ":benchmark:assemble",
    ":app:compileDemoDebugAndroidTestKotlin",
    ":core:database:compileDebugAndroidTestKotlin",
    ":core:location:compileDebugAndroidTestKotlin",
    "scripts/agent/verify-room-schemas.sh",
}
WORKFLOW_JOB_TEMPLATE = (
    r"(?ms)^  {job}:\s*\n(?P<body>.*?)(?=^  [A-Za-z0-9_-]+:\s*$|\Z)"
)
QUALITY_ABI_TASKS = [
    ":core:model:checkKotlinAbi",
    ":core:observability:checkKotlinAbi",
    ":domain:location:checkKotlinAbi",
    ":domain:settings:checkKotlinAbi",
    ":domain:station:checkKotlinAbi",
]
QUALITY_REPORT_PATHS = [
    "build/reports/quality/module-boundaries.json",
    "build/reports/quality/production-dependency-graph.json",
    "build/reports/quality/public-api-boundaries.json",
]
ABI_DUMP_MAPPINGS = [
    (":core:model", "core/model/api/model.api"),
    (":core:observability", "core/observability/api/observability.api"),
    (":domain:location", "domain/location/api/location.api"),
    (":domain:settings", "domain/settings/api/settings.api"),
    (":domain:station", "domain/station/api/station.api"),
]
FORBIDDEN_PUBLIC_API_FAMILIES = [
    "android.*",
    "androidx.*",
    "com.google.android.gms.*",
    "retrofit2.*",
    "okhttp3.*",
    "com.google.gson.*",
]
ABI_MAPPING_BLOCK = [f"{module}|{dump}" for module, dump in ABI_DUMP_MAPPINGS]
QUALITY_VERIFICATION_BLOCK = [
    *QUALITY_ABI_TASKS,
    "verifyPublicApiBoundaries",
    "verifyModuleBoundaries",
    "productionDependencyInventory",
]
ABI_UPDATE_OPERATOR_BLOCK = [task.replace("checkKotlinAbi", "updateKotlinAbi") for task in QUALITY_ABI_TASKS]
LINT_JOB_CONTRACTS = {
    "static-analysis": {
        "property": "-Pgasstation.lintTestSources=false",
        "artifact": "lint-production-reports",
        "arguments": [
            "spotlessCheck",
            ":app:lintDemoDebug",
            ":app:lintProdDebug",
            "lint",
            *QUALITY_ABI_TASKS,
            "verifyPublicApiBoundaries",
            "verifyModuleBoundaries",
            "productionDependencyInventory",
            "verifyNoDeprecatedComposeTestApis",
            "verifyCiRobolectricRuntime",
            "-Pgasstation.lintTestSources=false",
            "--warning-mode=fail",
            "--continue",
        ],
        "commands": {
            "Spotless": "spotlessCheck",
            "demo app lint task": ":app:lintDemoDebug",
            "prod app lint task": ":app:lintProdDebug",
            "five exact ABI checks": QUALITY_ABI_TASKS[0],
            "public API boundary guard": "verifyPublicApiBoundaries",
            "module boundary guard": "verifyModuleBoundaries",
            "resolved production dependency inventory": "productionDependencyInventory",
            "Compose test API guard": "verifyNoDeprecatedComposeTestApis",
            "Robolectric runtime guard": "verifyCiRobolectricRuntime",
        },
    },
    "lint-tests": {
        "property": "-Pgasstation.lintTestSources=true",
        "artifact": "lint-test-source-reports",
        "arguments": [
            ":app:lintDemoDebug",
            ":app:lintProdDebug",
            "lint",
            "-Pgasstation.lintTestSources=true",
            "--warning-mode=fail",
            "--continue",
        ],
        "commands": {
            "demo app lint task": ":app:lintDemoDebug",
            "prod app lint task": ":app:lintProdDebug",
        },
    },
}
CONVENTION_TEST_ARGUMENTS = [
    ":build-logic:convention:test",
    "--no-configuration-cache",
    "--warning-mode=fail",
]
CONVENTION_TEST_MATRIX = '''
    strategy:
      fail-fast: false
      matrix:
        shard: ["1/3", "2/3", "3/3"]
'''
CONVENTION_TEST_ENV = {"GASSTATION_CONVENTION_TEST_SHARD": "${{ matrix.shard }}"}
BUILD_GATE_EXPRESSION = "${{ needs.scope.outputs.build == 'true' }}"
BUILD_SCOPE_OUTPUT = "${{ steps.paths.outputs.build }}"
BUILD_SCOPE_SCRIPT = r"""
build=false
if [[ -z $BASE ]] || ! git diff --quiet "$BASE...HEAD" -- \
  .github build-logic config/quality config/robolectric gradle gradle.properties gradlew \
  '*.gradle.kts' '*.pro' scripts/quality; then
  build=true
fi
echo "build=$build" >> "$GITHUB_OUTPUT"
""".strip()
COVERAGE_GRADLE_ARGUMENTS = [
    "coverageXmlReport",
    "verifyCoverageReport",
    "-Pgasstation.coverageSourceCommit=$GITHUB_SHA",
    "-Pgasstation.coverageEvent=$GASSTATION_COVERAGE_EVENT",
    "-Pgasstation.coverageBaseRef=$GASSTATION_COVERAGE_BASE_REF",
    "--warning-mode=fail",
]
COVERAGE_EVENT_EXPRESSION = (
    "${{ github.event_name == 'pull_request' && 'pull-request' || "
    "startsWith(github.ref, 'refs/tags/v') && 'tag' || 'main' }}"
)
COVERAGE_BASE_EXPRESSION = (
    "${{ github.event_name == 'pull_request' && github.event.pull_request.base.sha "
    "|| (github.ref == 'refs/heads/main' && github.event.before) || '' }}"
)


def issue(path, line: int, message: str) -> str:
    """Format every checker failure with a stable path-and-line location."""
    return f"{path}:{line}: {message}"


def tracked_files(root: Path) -> list[Path]:
    """Return Git-indexed paths without inspecting ignored or untracked files."""
    output = subprocess.check_output(
        ["git", "-C", str(root), "ls-files", "-z"], text=True
    )
    return [root / line for line in output.split("\0") if line]


def check_documentation_contracts(root: Path) -> list[str]:
    """Delegate cataloged live-document checks to the focused validator."""
    catalog = root / "docs" / "documentation-catalog.json"
    if not catalog.is_file():
        return [issue("docs/documentation-catalog.json", 1, "documentation catalog missing")]
    validator = Path(__file__).resolve().parents[1] / "docs" / "validate.py"
    if not validator.is_file():
        return [issue("scripts/docs/validate.py", 1, "documentation validator missing")]
    command = [sys.executable, str(validator), "--root", str(root)]
    result = subprocess.run(
        command,
        cwd=root,
        text=True,
        capture_output=True,
    )
    if result.returncode == 0:
        return []
    issues = []
    for line in result.stderr.splitlines():
        if line.startswith("ERROR: "):
            issues.append(line.removeprefix("ERROR: "))
    if issues:
        return issues
    detail = (result.stderr or result.stdout).strip().splitlines()
    summary = detail[0][:200] if detail else "documentation validation failed"
    return [issue("docs/documentation-catalog.json", 1, summary)]


def check_build_contract(root: Path) -> list[str]:
    issues: list[str] = []
    settings = (root / "settings.gradle.kts").read_text()
    modules = re.findall(r'"(:[^"]+)"', settings)
    readme_file = root / "README.md"
    readme = readme_file.read_text() if readme_file.exists() else ""
    app_build_file = root / "app" / "build.gradle.kts"
    app_build = app_build_file.read_text() if app_build_file.exists() else ""
    version_name = re.search(r'versionName\s*=\s*"([^"]+)"', app_build)
    version_code = re.search(r"versionCode\s*=\s*(\d+)", app_build)
    compile_sdk = re.search(r"compileSdk\s*=\s*(\d+)", app_build)
    versions_file = root / "gradle" / "libs.versions.toml"
    if not compile_sdk and versions_file.exists():
        compile_sdk = re.search(
            r'(?m)^compileSdk\s*=\s*"(\d+)"', versions_file.read_text()
        )

    if readme and not re.search(rf"\b{len(modules)}-module\b", readme):
        issues.append(issue("README.md", 1, f"active module count is {len(modules)}"))

    module_contract_file = root / "docs" / "module-contracts.md"
    if module_contract_file.exists():
        module_contract = module_contract_file.read_text()
        for module in modules:
            documented = module[1:] if module.startswith(":") else module
            if f"`{documented}`" not in module_contract:
                issues.append(
                    issue(
                        "docs/module-contracts.md",
                        1,
                        f"active module missing: {module}",
                    )
                )

    if version_name and version_code and readme:
        expected = f"`{version_name.group(1)}` (`versionCode` {version_code.group(1)})"
        if expected not in readme:
            issues.append(issue("README.md", 1, f"expected current version {expected}"))

    if version_name and version_code:
        current_version = version_name.group(1)
        release_notes = sorted(
            (root / "docs" / "release-notes").glob(f"*-v{current_version}.md")
        )
        if len(release_notes) != 1:
            issues.append(
                issue(
                    "docs/release-notes",
                    1,
                    f"current version release note missing or ambiguous: v{current_version}",
                )
            )
        else:
            release_note = release_notes[0]
            release_note_text = release_note.read_text(errors="replace")
            expected_release_anchors = (
                f"`versionName` | `{current_version}`",
                f"`versionCode` | `{version_code.group(1)}`",
                f"릴리즈 태그 | `v{current_version}`",
            )
            for anchor in expected_release_anchors:
                if anchor not in release_note_text:
                    issues.append(
                        issue(
                            release_note.relative_to(root),
                            1,
                            f"current version release note contract missing: {anchor}",
                        )
                    )

    contributing_file = root / "CONTRIBUTING.md"
    contributing = contributing_file.read_text() if contributing_file.exists() else ""
    if contributing and "Java 21" not in contributing:
        issues.append(issue("CONTRIBUTING.md", 1, "Java 21+ contract missing"))
    if contributing and "Python 3.9" not in contributing:
        issues.append(
            issue("CONTRIBUTING.md", 1, "Python 3.9+ agent-tool contract missing")
        )
    if contributing and compile_sdk and f"SDK {compile_sdk.group(1)}" not in contributing:
        issues.append(
            issue(
                "CONTRIBUTING.md",
                1,
                f"Android SDK {compile_sdk.group(1)} contract missing",
            )
        )

    workflow = root / ".github" / "workflows" / "android.yml"
    if workflow.exists() and not re.search(
        r"(?m)^  agent-contracts:\s*$", workflow.read_text()
    ):
        issues.append(
            issue(
                ".github/workflows/android.yml",
                1,
                "agent-contracts job missing",
            )
        )
    return issues


def check_portable_agent_paths(root: Path) -> list[str]:
    issues: list[str] = []
    candidates = [
        path
        for path in tracked_files(root)
        if path.is_file()
        and path.name != "check_contracts.py"
        and "tests" not in path.parts
        and (
            ".codex" in path.parts
            or ".claude" in path.parts
            or ("scripts" in path.parts and "agent" in path.parts)
        )
    ]
    for file in candidates:
        for line_number, line in enumerate(
            file.read_text(errors="replace").splitlines(), 1
        ):
            if PERSONAL_PATH.search(line):
                issues.append(
                    issue(file.relative_to(root), line_number, "personal absolute path")
                )
    return issues


def check_secrets_and_artifacts(root: Path) -> list[str]:
    issues: list[str] = []
    artifact_names = {"local.properties", "keystore.properties"}
    artifact_suffixes = {
        ".jks", ".keystore", ".p12", ".pem", ".hprof", ".log", ".apk", ".aab",
    }
    for file in tracked_files(root):
        relative = file.relative_to(root)
        if (
            file.name in artifact_names
            or file.suffix in artifact_suffixes
            or any(part in {".worktrees", ".superpowers", ".gstack"} for part in relative.parts)
        ):
            issues.append(issue(relative, 1, "tracked local/generated artifact"))
        if file.name in {"gradle.properties", "keystore.properties"} or file.name.startswith(".env"):
            for line_number, line in enumerate(
                file.read_text(errors="replace").splitlines(), 1
            ):
                if re.match(
                    r"\s*(?:[A-Za-z0-9_.-]*(?:api.?key|password|secret|token)[A-Za-z0-9_.-]*)\s*=\s*[^\s#<]+",
                    line,
                    re.IGNORECASE,
                ):
                    issues.append(
                        issue(relative, line_number, "non-empty secret assignment")
                    )
    return issues


def check_shell_syntax(root: Path) -> list[str]:
    issues: list[str] = []
    for script in sorted((root / "scripts" / "agent").glob("*.sh")):
        relative_script = script.relative_to(root)
        result = subprocess.run(
            ["bash", "-n", str(relative_script)],
            cwd=root,
            text=True,
            capture_output=True,
        )
        if result.returncode:
            syntax_message = " ".join(result.stderr.split()) or "bash -n failed"
            issues.append(
                issue(
                    relative_script,
                    1,
                    f"shell syntax error: {syntax_message}",
                )
            )
    return issues


def hook_commands(value):
    if isinstance(value, dict):
        for key, nested in value.items():
            if key == "command" and isinstance(nested, str):
                yield nested
            else:
                yield from hook_commands(nested)
    elif isinstance(value, list):
        for nested in value:
            yield from hook_commands(nested)


def event_command_hooks(value):
    if not isinstance(value, list):
        return
    for group in value:
        if not isinstance(group, dict) or not isinstance(group.get("hooks"), list):
            continue
        for hook in group["hooks"]:
            if not isinstance(hook, dict):
                continue
            command = hook.get("command")
            if (
                hook.get("type") == "command"
                and isinstance(command, str)
                and command.strip()
            ):
                yield command


def exact_hook_target(token: str):
    for pattern in (REPO_HOOK_TARGET, ROOT_HOOK_TARGET):
        match = pattern.fullmatch(token)
        if match:
            return match.group(1)
    return None


def command_hook_targets(command: str) -> list[str]:
    try:
        words = shlex.split(command, comments=True, posix=True)
    except ValueError:
        return []
    index = 0
    while index < len(words) and re.match(r"^[A-Za-z_][A-Za-z0-9_]*=", words[index]):
        index += 1
    if index < len(words) and Path(words[index]).name == "command":
        index += 1
    if index < len(words) and Path(words[index]).name == "env":
        index += 1
        while index < len(words) and (
            re.match(r"^[A-Za-z_][A-Za-z0-9_]*=", words[index])
            or words[index].startswith("-")
        ):
            index += 1
    if index >= len(words):
        return []

    executable = Path(words[index]).name
    executable_target = exact_hook_target(words[index])
    if executable_target:
        return [executable_target]
    if executable not in {"bash", "sh", "python", "python3"}:
        return []
    for token in words[index + 1 :]:
        if token == "--command" or (
            token.startswith("-")
            and not token.startswith("--")
            and "c" in token[1:]
        ):
            return []
        if token == "--" or token.startswith(("-", "+")):
            continue
        target = exact_hook_target(token)
        return [target] if target else []
    return []


def command_named_targets(command: str) -> list[str]:
    try:
        words = shlex.split(command, comments=True, posix=True)
    except ValueError:
        return []
    return [target for word in words if (target := exact_hook_target(word))]


def source_line(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def yaml_scalar(value: str) -> str:
    """Return an active scalar value without treating comments as data."""
    try:
        words = shlex.split(value, comments=True, posix=True)
    except ValueError:
        return ""
    return " ".join(words)


def yaml_mapping_entry(line: str, indent: int) -> tuple[str, str] | None:
    """Parse one exact-indentation YAML mapping entry used by CI contracts."""
    if len(line) - len(line.lstrip(" ")) != indent:
        return None
    content = line[indent:]
    if not content or content.startswith("#") or ":" not in content:
        return None
    key, value = content.split(":", 1)
    if not re.fullmatch(r"[A-Za-z0-9_-]+", key):
        return None
    return key, yaml_scalar(value.strip())


def workflow_job_fields(body: str) -> dict[str, str]:
    return {
        key: value
        for line in body.splitlines()
        if (entry := yaml_mapping_entry(line, 4)) is not None
        for key, value in [entry]
    }


def workflow_job_raw_fields(body: str) -> dict[str, str]:
    """Retain scalar spelling where a contract permits one literal form only."""
    fields: dict[str, str] = {}
    for line in body.splitlines():
        if len(line) - len(line.lstrip(" ")) != 4:
            continue
        content = line[4:]
        if not content or content.startswith("#") or ":" not in content:
            continue
        key, value = content.split(":", 1)
        if re.fullmatch(r"[A-Za-z0-9_-]+", key):
            fields[key] = value.strip()
    return fields


def workflow_job_environment(body: str) -> dict[str, str]:
    lines = body.splitlines()
    for index, line in enumerate(lines):
        if yaml_mapping_entry(line, 4) == ("env", ""):
            environment: dict[str, str] = {}
            for child in lines[index + 1:]:
                entry = yaml_mapping_entry(child, 6)
                if entry is None:
                    break
                environment[entry[0]] = entry[1]
            return environment
    return {}


def coverage_attempt_script_is_exact(script: str) -> bool:
    lines = script.splitlines()
    if len(lines) < 4 or lines[0] != "mkdir -p build/reports/coverage":
        return False
    if lines[1] != "python3 - <<'PY'" or lines[-1] != "PY":
        return False
    actual_python = "\n".join(lines[2:-1]).strip()
    expected_python = '''
import json
import os
from pathlib import Path

payload = {
    "baseRef": os.environ["GASSTATION_COVERAGE_BASE_REF"],
    "event": os.environ["GASSTATION_COVERAGE_EVENT"],
    "expectedTasks": ["coverageXmlReport", "verifyCoverageReport"],
    "policy": "config/quality/coverage-policy.json",
    "baseline": "config/quality/coverage-baseline.json",
    "schemaVersion": 1,
    "sourceCommit": os.environ["COVERAGE_SOURCE_SHA"],
}
Path("build/reports/coverage/coverage-attempt.json").write_text(
    json.dumps(payload, ensure_ascii=False, sort_keys=True, separators=(",", ":")) + "\\n",
    encoding="utf-8",
)
'''.strip()
    try:
        actual = ast.dump(ast.parse(actual_python), include_attributes=False)
        expected = ast.dump(ast.parse(expected_python), include_attributes=False)
    except SyntaxError:
        return False
    return actual == expected


def workflow_steps(body: str) -> list[dict[str, object]]:
    """Parse the active fields needed from conventional GitHub Actions steps."""
    steps: list[dict[str, object]] = []
    lines = body.splitlines()
    index = 0
    while index < len(lines):
        line = lines[index]
        if not line.startswith("      - ") or line[8:].startswith("#"):
            index += 1
            continue

        fields: dict[str, str] = {}
        nested: dict[str, dict[str, str]] = {}
        first_entry = yaml_mapping_entry("        " + line[8:], 8)
        if first_entry is not None:
            fields[first_entry[0]] = first_entry[1]
        index += 1

        while index < len(lines) and not lines[index].startswith("      - "):
            current = lines[index]
            if current.startswith("  ") and not current.startswith("        "):
                break
            entry = yaml_mapping_entry(current, 8)
            if entry is None:
                index += 1
                continue
            key, value = entry
            fields[key] = value
            index += 1

            if key == "run" and value in {"|", "|-", "|+", ">", ">-", ">+"}:
                block_lines = []
                while index < len(lines):
                    block_line = lines[index]
                    if block_line.strip() and not block_line.startswith("          "):
                        break
                    block_lines.append(block_line[10:] if block_line.startswith("          ") else "")
                    index += 1
                fields[key] = "\n".join(block_lines)
                continue

            if not value:
                children: dict[str, str] = {}
                while index < len(lines):
                    child = yaml_mapping_entry(lines[index], 10)
                    if child is None:
                        break
                    child_key, child_value = child
                    children[child_key] = child_value
                    index += 1
                    if child_value in {"|", "|-", "|+", ">", ">-", ">+"}:
                        block_lines = []
                        while index < len(lines):
                            block_line = lines[index]
                            if block_line.strip() and not block_line.startswith("            "):
                                break
                            block_lines.append(
                                block_line[12:] if block_line.startswith("            ") else ""
                            )
                            index += 1
                        children[child_key] = "\n".join(block_lines)
                nested[key] = children

        steps.append({"fields": fields, "nested": nested})
    return steps


def shell_gradle_arguments(script: str) -> tuple[list[list[str]], bool]:
    """Return active Gradle arguments and whether the script is only that command."""
    logical_lines: list[str] = []
    pending = ""
    for raw_line in script.splitlines():
        stripped = raw_line.strip()
        if not pending and (not stripped or stripped.startswith("#")):
            continue
        if stripped.endswith("\\"):
            pending += stripped[:-1] + " "
            continue
        logical_lines.append(pending + stripped)
        pending = ""
    if pending:
        logical_lines.append(pending)

    invocations: list[list[str]] = []
    standalone = len(logical_lines) == 1
    for command in logical_lines:
        try:
            lexer = shlex.shlex(command, posix=True, punctuation_chars=";&|")
            lexer.whitespace_split = True
            lexer.commenters = "#"
            words = list(lexer)
        except ValueError:
            standalone = False
            continue
        launchers = {"./gradlew", "scripts/quality/build_inputs/run_gradle.sh"}
        if not words or words[0] not in launchers or any(
            word in {";", "&", "&&", "|", "||"} for word in words
        ):
            standalone = False
        segment: list[str] = []
        for word in words + [";"]:
            if word in {";", "&", "&&", "|", "||"}:
                if segment and segment[0] in launchers:
                    invocations.append(segment[1:])
                segment = []
            else:
                segment.append(word)
    return invocations, standalone and len(invocations) == 1


def normalize_gradle_arguments(arguments: list[str]) -> list[str]:
    """Normalize the one supported two-token Gradle option spelling."""
    normalized: list[str] = []
    index = 0
    while index < len(arguments):
        argument = arguments[index]
        if argument == "--warning-mode" and index + 1 < len(arguments):
            normalized.append(f"--warning-mode={arguments[index + 1]}")
            index += 2
            continue
        normalized.append(argument)
        index += 1
    return normalized


def check_release_gate_contracts(workflow: str) -> list[str]:
    """A failed or skipped job must stop a release, and no step may be skipped or ignored on the way."""
    path = ".github/workflows/android.yml"
    issues: list[str] = []
    for name in sorted(RELEASE_JOB_PREREQUISITES | {"scope", "mutation", "release-publish"}):
        match = re.search(WORKFLOW_JOB_TEMPLATE.format(job=name), workflow)
        if match is None:
            continue
        body, line = match.group("body"), source_line(workflow, match.start())
        condition = workflow_job_fields(body).get("if")
        expected = RELEASE_JOB_CONDITIONS.get(name)
        if condition != (yaml_scalar(expected) if expected else None):
            issues.append(issue(path, line, f"{name} job condition is not reviewed"))
        if workflow_job_raw_fields(body).get("continue-on-error", "false") != "false":
            issues.append(issue(path, line, f"{name} must be blocking"))
        for step in workflow_steps(body):
            fields = step["fields"]
            label = fields.get("name") or fields.get("uses") or fields.get("run", "")
            if fields.get("continue-on-error", "false") != "false" and label not in OPTIONAL_STEPS:
                issues.append(issue(path, line, f"{name} step must be blocking: {label}"))
            allowed = {yaml_scalar(TAG_CONDITION)} if name in {"assemble", "release-assemble"} else set()
            if fields.get("uses", "").startswith("actions/upload-artifact@"):
                allowed |= {"always()", "failure()", "success()"}
            if "if" in fields and (fields["if"] not in allowed or "release-bind" in fields.get("run", "")):
                issues.append(issue(path, line, f"{name} step condition is not reviewed: {label}"))
        if name == "assemble":
            words = {word for step in workflow_steps(body) for word in step["fields"].get("run", "").split()}
            for command in sorted(ASSEMBLE_COMMANDS - words):
                issues.append(issue(path, line, f"assemble command missing: {command}"))
    return issues


def check_mutation_workflow_contracts(root: Path) -> list[str]:
    """Pull requests check changed modules, everything else checks all, and a failure blocks a release."""
    policy = "config/quality/mutation-policy.json"
    if not (root / policy).is_file():
        return []
    issues: list[str] = []
    runs = {
        (".github/workflows/android.yml", "mutation"): (
            'if [[ -n $BASE ]]; then scripts/quality/run_pitest.sh --base "$BASE"; else scripts/quality/run_pitest.sh; fi',
            {"BASE": "${{ needs.scope.outputs.build != 'true' && github.event.pull_request.base.sha || '' }}"},
        ),
        (".github/workflows/mutation-schedule.yml", "mutation-scheduled"): ("scripts/quality/run_pitest.sh", {}),
    }
    for (path, name), (command, environment) in runs.items():
        text = (root / path).read_text(errors="replace") if (root / path).is_file() else ""
        match = re.search(WORKFLOW_JOB_TEMPLATE.format(job=name), text)
        if match is None:
            issues.append(issue(path, 1, f"workflow job missing: {name}"))
            continue
        body, line = match.group("body"), source_line(text, match.start())
        fields, steps = workflow_job_fields(body), workflow_steps(body)
        if "if" in fields or "continue-on-error" in fields or any("continue-on-error" in step["fields"] for step in steps):
            issues.append(issue(path, line, "mutation job must always run and must be blocking"))
        # An ordinary pull request skips the build jobs, and a job that needs a skipped job is skipped too.
        if fields.get("needs") != ("scope" if name == "mutation" else None):
            issues.append(issue(path, line, "mutation may only depend on the build scope"))
        if not steps or steps[0]["nested"].get("with", {}).get("fetch-depth") != "0":
            issues.append(issue(path, line, "mutation checkout must fetch full history"))
        if not any(step["fields"].get("uses") == "./.github/actions/setup-build-inputs" for step in steps):
            issues.append(issue(path, line, "mutation must use the verified JDKs"))
        measured = [step for step in steps if "run_pitest.sh" in step["fields"].get("run", "")]
        if (
            len(measured) != 1
            or measured[0]["fields"]["run"].strip() != command
            or "if" in measured[0]["fields"]
            or measured[0]["nested"].get("env", {}) != {key: yaml_scalar(value) for key, value in environment.items()}
        ):
            issues.append(issue(path, line, "mutation command drifted"))
        if not any("upload-artifact@" in step["fields"].get("uses", "") and step["fields"].get("if") == "always()" for step in steps):
            issues.append(issue(path, line, "mutation reports must be uploaded after a failure too"))

    if "schedule:" not in (root / ".github/workflows/mutation-schedule.yml").read_text(errors="replace"):
        issues.append(issue(".github/workflows/mutation-schedule.yml", 1, "weekly mutation schedule missing"))
    release = RELEASE_JOB.search((root / ".github/workflows/android.yml").read_text(errors="replace"))
    needs = re.search(r"(?m)^\s+needs:\s*\[([^\]]+)\]\s*$", release.group("body")) if release else None
    if needs is None or "mutation" not in {value.strip() for value in needs.group(1).split(",")}:
        issues.append(issue(".github/workflows/android.yml", 1, "blocking mutation must gate tag release"))

    agent_test = root / "scripts/agent/test.sh"
    expected_quality_suite = (
        'PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover '
        '-s "$repo_root/scripts/quality/tests" -v'
    )
    if not agent_test.is_file() or agent_test.read_text().count(expected_quality_suite) != 1:
        issues.append(issue("scripts/agent/test.sh", 1, "quality Python suite must run exactly once"))
    verifier = root / "scripts/agent/verify.sh"
    verifier_text = verifier.read_text() if verifier.is_file() else ""
    if "verifyPitestConfiguration" in verifier_text or "pitestVerified" in verifier_text:
        issues.append(issue("scripts/agent/verify.sh", 1, "agent scopes must not bypass the PIT runner"))
    return issues


def static_workflow_boolean(value: str) -> bool | None:
    """Resolve only literal booleans and literal GitHub expression booleans."""
    normalized = value.strip().lower()
    expression = re.fullmatch(r"\$\{\{\s*(true|false)\s*\}\}", normalized)
    if expression is not None:
        normalized = expression.group(1)
    if normalized == "true":
        return True
    if normalized == "false":
        return False
    return None


def check_lint_workflow_contracts(workflow: str) -> list[str]:
    issues: list[str] = []
    workflow_path = ".github/workflows/android.yml"
    for job_name, contract in LINT_JOB_CONTRACTS.items():
        match = re.search(
            WORKFLOW_JOB_TEMPLATE.format(job=re.escape(job_name)),
            workflow,
        )
        if match is None:
            issues.append(issue(workflow_path, 1, f"workflow job missing: {job_name}"))
            continue

        body = match.group("body")
        job_line = source_line(workflow, match.start())
        job_fields = workflow_job_fields(body)
        job_raw_fields = workflow_job_raw_fields(body)
        if job_fields.get("timeout-minutes") != "30":
            issues.append(
                issue(workflow_path, job_line, f"{job_name} timeout must be 30 minutes")
            )
        if "if" in job_fields:
            issues.append(
                issue(workflow_path, job_line, f"{job_name} job must not declare if")
            )
        if (
            "continue-on-error" in job_fields
            and job_raw_fields.get("continue-on-error") != "false"
        ):
            issues.append(issue(workflow_path, job_line, f"{job_name} must be blocking"))

        steps = workflow_steps(body)
        required_argument_values = {
            **{name: value for name, value in contract["commands"].items()},
            "root lint task": "lint",
            "test-source property": contract["property"],
            "Gradle warning policy": "--warning-mode=fail",
            "complete failure collection": "--continue",
        }
        parsed_runs = [
            shell_gradle_arguments(step["fields"].get("run", "")) for step in steps
        ]
        gradle_invocations = [
            (arguments, standalone)
            for invocations, standalone in parsed_runs
            for arguments in invocations
        ]
        lint_arguments = max(
            gradle_invocations,
            key=lambda invocation: sum(
                value in normalize_gradle_arguments(invocation[0])
                for value in required_argument_values.values()
            ),
            default=([], False),
        )
        normalized_arguments = normalize_gradle_arguments(lint_arguments[0])
        for name, argument in required_argument_values.items():
            if argument not in normalized_arguments:
                issues.append(
                    issue(workflow_path, job_line, f"{job_name} command missing: {name}")
                )
        if any(argument in {"--dry-run", "-m"} for argument in normalized_arguments):
            issues.append(
                issue(
                    workflow_path,
                    job_line,
                    f"{job_name} command must execute lint: dry-run option forbidden",
                )
            )
        if any(
            argument in {"-x", "--exclude-task"}
            or argument.startswith("--exclude-task=")
            for argument in normalized_arguments
        ):
            issues.append(
                issue(
                    workflow_path,
                    job_line,
                    f"{job_name} command must not exclude lint tasks",
                )
            )
        if gradle_invocations and (len(gradle_invocations) != 1 or not lint_arguments[1]):
            issues.append(
                issue(
                    workflow_path,
                    job_line,
                    f"{job_name} command must be one standalone ./gradlew invocation",
                )
            )
        if job_name == "static-analysis":
            lint_step = max(
                (
                    step
                    for step, (invocations, _) in zip(steps, parsed_runs)
                    if any(
                        normalize_gradle_arguments(arguments) == contract["arguments"]
                        for arguments in invocations
                    )
                ),
                default=None,
                key=lambda _: 1,
            )
            if lint_step is not None:
                lint_fields = lint_step["fields"]
                if "if" in lint_fields or "continue-on-error" in lint_fields:
                    issues.append(
                        issue(
                            workflow_path,
                            job_line,
                            "static-analysis dependency and ABI gate step must be unconditional and blocking",
                        )
                    )
        if normalized_arguments and normalized_arguments != contract["arguments"]:
            issues.append(
                issue(
                    workflow_path,
                    job_line,
                    f"{job_name} command arguments must exactly match the lint contract",
                )
            )

        artifact_step = next(
            (
                step
                for step in steps
                if step["fields"].get("uses", "").startswith("actions/upload-artifact@")
                and step["nested"].get("with", {}).get("name") == contract["artifact"]
            ),
            None,
        )
        if artifact_step is None:
            issues.append(
                issue(
                    workflow_path,
                    job_line,
                    f"{job_name} lint artifact upload missing: {contract['artifact']}",
                )
            )
            continue
        artifact_fields = artifact_step["fields"]
        artifact_with = artifact_step["nested"].get("with", {})
        artifact_requirements = {
            "always condition": (artifact_fields, "if", "always()"),
            "report glob": (artifact_with, "path", "**/build/reports/lint-results-*"),
            "missing-report failure": (artifact_with, "if-no-files-found", "error"),
            "bounded retention": (artifact_with, "retention-days", "7"),
        }
        for name, (mapping, key, expected) in artifact_requirements.items():
            if mapping.get(key) != expected:
                issues.append(
                    issue(
                        workflow_path,
                        job_line,
                        f"{job_name} lint artifact upload missing: {name}",
                    )
                )
        if job_name == "static-analysis":
            quality_artifact = next(
                (
                    step
                    for step in steps
                    if step["fields"].get("uses", "").startswith("actions/upload-artifact@")
                    and step["nested"].get("with", {}).get("name")
                    == "dependency-public-api-reports"
                ),
                None,
            )
            if quality_artifact is None:
                issues.append(
                    issue(workflow_path, job_line, "dependency and public API report upload missing")
                )
            else:
                quality_fields = quality_artifact["fields"]
                quality_with = quality_artifact["nested"].get("with", {})
                actual_paths = quality_with.get("path", "").splitlines()
                if (
                    quality_fields.get("if") != "always()"
                    or quality_with.get("if-no-files-found") != "error"
                    or quality_with.get("retention-days") != "7"
                    or actual_paths != QUALITY_REPORT_PATHS
                ):
                    issues.append(
                        issue(
                            workflow_path,
                            job_line,
                            "dependency and public API report upload must use exact blocking paths",
                        )
                    )
    return issues


def check_build_gate_contracts(workflow: str) -> list[str]:
    """Long build jobs may be skipped only on a pull request that leaves the build alone."""
    path = ".github/workflows/android.yml"
    issues: list[str] = []
    bodies: dict[str, str] = {}
    for name in ("scope", "convention-tests", "build-inputs"):
        match = re.search(WORKFLOW_JOB_TEMPLATE.format(job=name), workflow)
        if match is None:
            issues.append(issue(path, 1, f"workflow job missing: {name}"))
            continue
        body = bodies[name] = match.group("body")
        fields, line = workflow_job_fields(body), source_line(workflow, match.start())
        if "continue-on-error" in fields:
            issues.append(issue(path, line, f"{name} must be blocking"))
        if name != "scope" and (
            fields.get("needs") != "scope" or fields.get("if") != yaml_scalar(BUILD_GATE_EXPRESSION)
        ):
            issues.append(issue(path, line, f"{name} may only depend on the build scope"))

    if "scope" in bodies:
        steps = workflow_steps(bodies["scope"])
        if (
            "if" in workflow_job_fields(bodies["scope"])
            or f"      build: {BUILD_SCOPE_OUTPUT}" not in bodies["scope"].splitlines()
            or len(steps) != 2
            or steps[0]["nested"].get("with", {}).get("fetch-depth") != "0"
            or any({"if", "continue-on-error"} & set(step["fields"]) for step in steps)
            or steps[1]["fields"].get("id") != "paths"
            or steps[1]["nested"].get("env") != {"BASE": "${{ github.event.pull_request.base.sha }}"}
            or steps[1]["fields"].get("run", "").strip() != BUILD_SCOPE_SCRIPT
        ):
            issues.append(issue(path, 1, "build scope must fail toward running the long jobs"))

    if "convention-tests" in bodies:
        runs = [
            (step, arguments, standalone)
            for step in workflow_steps(bodies["convention-tests"])
            for invocations, standalone in [shell_gradle_arguments(step["fields"].get("run", ""))]
            for arguments in invocations
        ]
        if (
            len(runs) != 1
            or not runs[0][2]
            or normalize_gradle_arguments(runs[0][1]) != CONVENTION_TEST_ARGUMENTS
        ):
            issues.append(issue(path, 1, "convention-tests must run the convention plugin tests"))
        elif {"if", "continue-on-error"} & set(runs[0][0]["fields"]):
            issues.append(issue(path, 1, "convention plugin tests must be unconditional and blocking"))
        # A missing shard would silently drop a third of the tests.
        elif (
            CONVENTION_TEST_MATRIX not in f"\n{bodies['convention-tests']}"
            or runs[0][0]["nested"].get("env") != CONVENTION_TEST_ENV
        ):
            issues.append(issue(path, 1, "convention-tests must run every shard"))
    return issues


def check_forbidden_abi_automation(root: Path, workflow: str) -> list[str]:
    """Keep reviewed ABI baseline updates and deprecated aliases out of automation."""
    issues: list[str] = []
    forbidden = ("updateKotlinAbi", "checkLegacyAbi", "updateLegacyAbi")
    for step in workflow_steps(workflow):
        run = str(step["fields"].get("run", ""))
        for task in forbidden:
            if task in run:
                issues.append(
                    issue(
                        ".github/workflows/android.yml",
                        1,
                        f"forbidden ABI automation task: {task}",
                    )
                )
    for script in sorted((root / "scripts" / "agent").glob("*.sh")):
        text = script.read_text(errors="replace")
        for task in forbidden:
            if task in text:
                issues.append(
                    issue(
                        script.relative_to(root),
                        1,
                        f"forbidden ABI automation task: {task}",
                    )
                )
    return issues


def check_dependency_and_abi_repository_contracts(root: Path) -> list[str]:
    issues: list[str] = []
    policy_path = root / "config" / "quality" / "production-dependency-policy.txt"
    if policy_path.is_file():
        policy = policy_path.read_text(errors="replace")
        if "\nenforcement=blocking\n" not in f"\n{policy}":
            issues.append(
                issue(
                    "config/quality/production-dependency-policy.txt",
                    1,
                    "production dependency policy must be blocking",
                )
            )
    helper_path = (
        root
        / "build-logic"
        / "convention"
        / "src"
        / "main"
        / "kotlin"
        / "GasStationContractApiConvention.kt"
    )
    if helper_path.is_file():
        helper = helper_path.read_text(errors="replace")
        if "explicitApi()" not in helper or "explicitApiWarning()" in helper:
            issues.append(
                issue(
                    helper_path.relative_to(root),
                    1,
                    "contract API convention must use strict explicitApi",
                )
            )
    module_doc_path = root / "docs" / "module-contracts.md"
    module_doc = module_doc_path.read_text(errors="replace") if module_doc_path.is_file() else ""
    mapping_block = markdown_fenced_block(module_doc, "Exact public ABI mappings")
    if mapping_block != ABI_MAPPING_BLOCK:
        issues.append(
            issue(
                "docs/module-contracts.md",
                1,
                "docs must contain the exact ordered ABI mapping block",
            )
        )
    for family in FORBIDDEN_PUBLIC_API_FAMILIES:
        if family not in module_doc:
            issues.append(
                issue(
                    "docs/module-contracts.md",
                    1,
                    f"forbidden public API family missing: {family}",
                )
            )
    baselines_path = root / "docs" / "runbooks" / "quality-baselines.md"
    baselines = baselines_path.read_text(errors="replace") if baselines_path.is_file() else ""
    verification_block = markdown_fenced_block(
        baselines,
        "Production dependency and public ABI verification",
    )
    if verification_block != QUALITY_VERIFICATION_BLOCK:
        issues.append(
            issue(
                "docs/runbooks/quality-baselines.md",
                1,
                "docs must contain the exact ordered verification block",
            )
        )
    report_block = markdown_fenced_block(baselines, "Quality report upload paths")
    if report_block != QUALITY_REPORT_PATHS:
        issues.append(
            issue(
                "docs/runbooks/quality-baselines.md",
                1,
                "docs must contain the exact ordered quality report block",
            )
        )
    operator_block = markdown_fenced_block(
        baselines,
        "ABI baseline operator mutation, not verification",
    )
    if operator_block != ABI_UPDATE_OPERATOR_BLOCK:
        issues.append(
            issue(
                "docs/runbooks/quality-baselines.md",
                1,
                "docs must contain the exact ordered ABI operator block",
            )
        )
    return issues


def markdown_fenced_block(document: str, heading: str) -> list[str] | None:
    """Return the one exact text fence owned by a level-two heading."""
    headings = list(re.finditer(rf"(?m)^## {re.escape(heading)}\s*$", document))
    if len(headings) != 1:
        return None
    owned = headings[0]
    next_heading = re.search(r"(?m)^## .+$", document[owned.end() :])
    section_end = owned.end() + next_heading.start() if next_heading else len(document)
    section = document[owned.end() : section_end]
    fences = list(
        re.finditer(
            r"(?ms)^```text\s*$\n(?P<body>.*?)^```\s*$",
            section,
        )
    )
    if len(fences) != 1 or section[: fences[0].start()].strip():
        return None
    match = fences[0]
    body = match.group("body")
    if not body.endswith("\n") or "\r" in body:
        return None
    lines = body[:-1].split("\n")
    if not lines or any(not line or line != line.strip() for line in lines):
        return None
    return lines


def check_coverage_workflow_contract(workflow: str) -> list[str]:
    """Require the one blocking, evidence-producing coverage invocation."""
    issues: list[str] = []
    workflow_path = ".github/workflows/android.yml"
    if not re.search(
        r'(?m)^on:\n  pull_request:\n  push:\n    branches:\n      - main\n    tags:\n      - "v\*"$',
        workflow,
    ):
        issues.append(
            issue(
                workflow_path,
                1,
                "coverage workflow must run for pull requests, main pushes, and v tags",
            )
        )
    match = re.search(WORKFLOW_JOB_TEMPLATE.format(job="coverage"), workflow)
    if match is None:
        return [issue(workflow_path, 1, "workflow job missing: coverage")]

    body = match.group("body")
    job_line = source_line(workflow, match.start())
    job_fields = workflow_job_fields(body)
    if job_fields.get("runs-on") != "ubuntu-24.04":
        issues.append(issue(workflow_path, job_line, "coverage runner must be ubuntu-24.04"))
    if job_fields.get("timeout-minutes") != "45":
        issues.append(issue(workflow_path, job_line, "coverage timeout must be 45 minutes"))
    if "if" in job_fields:
        issues.append(issue(workflow_path, job_line, "coverage job must not be disabled"))
    if (
        "continue-on-error" in job_fields
        and static_workflow_boolean(job_fields["continue-on-error"]) is not False
    ):
        issues.append(issue(workflow_path, job_line, "coverage job must be blocking"))

    job_environment = workflow_job_environment(body)
    if "CODECOV_TOKEN" in job_environment:
        issues.append(issue(workflow_path, job_line, "Codecov token must not be job-scoped"))
    if job_environment.get("GASSTATION_COVERAGE_EVENT") != yaml_scalar(COVERAGE_EVENT_EXPRESSION):
        issues.append(issue(workflow_path, job_line, "coverage event routing must use the immutable contract"))
    if job_environment.get("GASSTATION_COVERAGE_BASE_REF") != yaml_scalar(COVERAGE_BASE_EXPRESSION):
        issues.append(issue(workflow_path, job_line, "coverage base routing must use the immutable contract"))

    steps = workflow_steps(body)
    checkout_steps = [
        step
        for step in steps
        if str(step["fields"].get("uses", "")).startswith("actions/checkout@")
        and step["nested"].get("with", {}).get("fetch-depth") == "0"
    ]
    if len(checkout_steps) != 1:
        issues.append(issue(workflow_path, job_line, "coverage checkout must use fetch-depth: 0"))

    attempt_steps = [
        step for step in steps
        if step["fields"].get("name") == "Create coverage attempt envelope"
    ]
    if len(attempt_steps) != 1:
        issues.append(issue(workflow_path, job_line, "coverage attempt envelope step missing"))
    else:
        attempt = attempt_steps[0]
        attempt_run = str(attempt["fields"].get("run", ""))
        attempt_env = attempt["nested"].get("env", {})
        if (
            attempt_env != {"COVERAGE_SOURCE_SHA": "${{ github.sha }}"}
            or not coverage_attempt_script_is_exact(attempt_run)
        ):
            issues.append(issue(workflow_path, job_line, "coverage attempt envelope must be deterministic and complete"))

    parsed_runs = [shell_gradle_arguments(str(step["fields"].get("run", ""))) for step in steps]
    gradle_invocations = [
        (step, arguments, standalone)
        for step, (invocations, standalone) in zip(steps, parsed_runs)
        for arguments in invocations
    ]
    valid_invocations = [
        (step, standalone)
        for step, arguments, standalone in gradle_invocations
        if normalize_gradle_arguments(arguments) == COVERAGE_GRADLE_ARGUMENTS
    ]
    if len(gradle_invocations) != 1 or len(valid_invocations) != 1:
        issues.append(issue(workflow_path, job_line, "coverage command arguments must exactly match the blocking contract"))
    elif not valid_invocations[0][1]:
        issues.append(issue(workflow_path, job_line, "coverage command must be one standalone ./gradlew invocation"))
    else:
        verification_step = valid_invocations[0][0]
        verification_fields = verification_step["fields"]
        if "if" in verification_fields:
            issues.append(issue(workflow_path, job_line, "coverage verification step must not be disabled"))
        if (
            "continue-on-error" in verification_fields
            and static_workflow_boolean(verification_fields["continue-on-error"]) is not False
        ):
            issues.append(issue(workflow_path, job_line, "coverage verification step must be blocking"))

    evidence_steps = [
        step
        for step in steps
        if str(step["fields"].get("uses", "")).startswith("actions/upload-artifact@")
        and step["nested"].get("with", {}).get("name") == "coverage-evidence"
    ]
    required_evidence_paths = (
        "build/reports/coverage/coverage-attempt.json",
        "build/reports/coverage/report-manifest.json",
        "build/reports/coverage/verification-summary.json",
        "**/build/reports/coverage/*/manifest-entry.json",
        "**/build/reports/coverage/*/report.xml",
    )
    if len(evidence_steps) != 1:
        issues.append(issue(workflow_path, job_line, "coverage evidence upload missing"))
    else:
        evidence = evidence_steps[0]
        evidence_with = evidence["nested"].get("with", {})
        if (
            evidence["fields"].get("if") != "always()"
            or evidence_with.get("if-no-files-found") != "error"
            or evidence_with.get("retention-days") != "7"
            or tuple(line.strip() for line in evidence_with.get("path", "").splitlines() if line.strip())
            != required_evidence_paths
        ):
            issues.append(issue(workflow_path, job_line, "coverage evidence upload must retain every produced artifact"))

    codecov_steps = [
        step
        for step in steps
        if str(step["fields"].get("uses", "")).startswith("codecov/codecov-action@")
    ]
    if len(codecov_steps) != 1:
        issues.append(issue(workflow_path, job_line, "optional Codecov upload missing"))
    else:
        codecov = codecov_steps[0]
        codecov_with = codecov["nested"].get("with", {})
        if (
            "if" in codecov["fields"]
            or static_workflow_boolean(codecov["fields"].get("continue-on-error", "")) is not True
            or codecov_with.get("token") != yaml_scalar("${{ secrets.CODECOV_TOKEN }}")
            or codecov_with.get("files")
            != "**/build/reports/coverage/*/report.xml"
        ):
            issues.append(issue(workflow_path, job_line, "Codecov secret must be action-scoped and nonblocking"))
    return issues


def check_ci_contracts(root: Path) -> list[str]:
    issues: list[str] = []
    for relative in CI_REQUIRED_FILES:
        if not (root / relative).is_file():
            issues.append(issue(relative, 1, "required CI contract file missing"))

    for relative, anchors in CI_REQUIRED_ANCHORS.items():
        contract = root / relative
        if not contract.is_file():
            continue
        text = contract.read_text(errors="replace")
        for anchor in anchors:
            if anchor not in text:
                issues.append(issue(relative, 1, "required contract anchor missing"))

    configured_targets = set()
    for relative, required_events in HOOK_CONFIG_EVENTS.items():
        config = root / relative
        if not config.is_file():
            continue
        try:
            payload = json.loads(config.read_text())
        except json.JSONDecodeError as error:
            issues.append(issue(relative, error.lineno, "malformed JSON hook config"))
            continue
        hooks = payload.get("hooks") if isinstance(payload, dict) else None
        if not isinstance(hooks, dict):
            issues.append(issue(relative, 1, "hook config must contain a hooks object"))
            continue
        for event, expected_target in required_events.items():
            if event not in hooks:
                issues.append(issue(relative, 1, f"required hook event missing: {event}"))
                continue
            event_value = hooks[event]
            if not isinstance(event_value, list) or not event_value:
                issues.append(
                    issue(
                        relative,
                        1,
                        f"required hook event must be a non-empty list: {event}",
                    )
                )
                continue
            event_commands = list(event_command_hooks(event_value))
            event_targets = {
                target
                for command in event_commands
                for target in command_hook_targets(command)
            }
            if not event_commands:
                issues.append(
                    issue(
                        relative,
                        1,
                        f"required hook event has no well-formed command hook: {event}",
                    )
                )
            elif expected_target not in event_targets:
                issues.append(
                    issue(
                        relative,
                        1,
                        f"required hook target missing for {event}: {expected_target}",
                    )
                )
        for command in hook_commands(hooks):
            configured_targets.update(command_named_targets(command))

    for target in sorted(configured_targets):
        if not (root / target).is_file():
            issues.append(issue(target, 1, "configured hook target missing"))

    issues += check_dependency_and_abi_repository_contracts(root)

    workflow_path = root / ".github" / "workflows" / "android.yml"
    if workflow_path.is_file():
        workflow = workflow_path.read_text(errors="replace")
        issues += check_lint_workflow_contracts(workflow)
        issues += check_build_gate_contracts(workflow)
        issues += check_release_gate_contracts(workflow)
        issues += check_forbidden_abi_automation(root, workflow)
        issues += check_coverage_workflow_contract(workflow)
        release_job = RELEASE_JOB.search(workflow)
        if release_job is None:
            issues.append(
                issue(
                    ".github/workflows/android.yml",
                    1,
                    "tag release publishing contract missing",
                )
            )
        else:
            body = release_job.group("body")
            for name, anchor in RELEASE_JOB_ANCHORS.items():
                if anchor not in body:
                    issues.append(
                        issue(
                            ".github/workflows/android.yml",
                            1,
                            f"tag release publishing contract missing: {name}",
                        )
                    )
            needs_match = re.search(r"(?m)^\s+needs:\s*\[([^\]]+)\]\s*$", body)
            prerequisites = (
                {
                    prerequisite.strip()
                    for prerequisite in needs_match.group(1).split(",")
                    if prerequisite.strip()
                }
                if needs_match
                else set()
            )
            for prerequisite in sorted(RELEASE_JOB_PREREQUISITES - prerequisites):
                issues.append(
                    issue(
                        ".github/workflows/android.yml",
                        1,
                        f"tag release publishing prerequisite missing: {prerequisite}",
                    )
                    )
    issues += check_mutation_workflow_contracts(root)
    return issues


def check_device_evidence_contracts(root: Path) -> list[str]:
    quality_dir = Path(__file__).resolve().parents[1] / "quality"
    sys.path.insert(0, str(quality_dir))
    try:
        try:
            from device_workflow import check_device_contracts
        except ModuleNotFoundError:
            return [issue("scripts/quality/device_workflow.py", 1, "device workflow checker missing")]
    finally:
        sys.path.pop(0)
    return check_device_contracts(root)


def parse_diff_issues(output: str) -> list[str]:
    issues: list[str] = []
    for line in output.splitlines():
        if not line:
            continue
        match = DIFF_CHECK_ISSUE.match(line)
        if match:
            path, line_number, message = match.groups()
            issues.append(issue(path, int(line_number or 1), message))
        else:
            issues.append(issue("git-diff", 1, line.strip()))
    return issues


def run_diff_check(root: Path, arguments: list[str]) -> list[str]:
    result = subprocess.run(
        ["git", "-C", str(root), "diff", "--check"] + arguments,
        text=True,
        capture_output=True,
    )
    if result.returncode:
        issues = parse_diff_issues(result.stdout)
        return issues or [issue("git-diff", 1, "git diff --check failed")]
    return []


def commit_exists(root: Path, reference: str) -> bool:
    result = subprocess.run(
        ["git", "-C", str(root), "rev-parse", "--verify", "--quiet", f"{reference}^{{commit}}"],
        text=True,
        capture_output=True,
    )
    return result.returncode == 0


def check_diff(root: Path, ci: bool = False) -> list[str]:
    issues = run_diff_check(root, [])
    issues += run_diff_check(root, ["--cached"])
    if not ci:
        return issues

    configured_base = os.environ.get("GASSTATION_CI_BASE_REF", "").strip()
    all_zero_sha = configured_base and set(configured_base) == {"0"}
    if configured_base and not all_zero_sha:
        if not commit_exists(root, configured_base):
            issues.append(issue("git-diff", 1, "configured CI diff base is not a commit"))
            return issues
        base = configured_base
    elif commit_exists(root, "HEAD^"):
        base = "HEAD^"
    else:
        return issues
    issues += run_diff_check(root, [f"{base}...HEAD"])
    return issues


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path)
    parser.add_argument("--quick", action="store_true")
    parser.add_argument(
        "--ci",
        action="store_true",
        help="run the full contract check for CI",
    )
    args = parser.parse_args()
    root = (
        args.root
        or Path(
            subprocess.check_output(
                ["git", "rev-parse", "--show-toplevel"], text=True
            ).strip()
        )
    ).resolve()

    issues = check_portable_agent_paths(root) + check_secrets_and_artifacts(root)
    if not args.quick:
        issues += check_documentation_contracts(root)
        issues += check_build_contract(root)
        issues += check_shell_syntax(root)
        issues += check_device_evidence_contracts(root)
        issues += check_diff(root, ci=args.ci)
        if args.ci:
            issues += check_ci_contracts(root)
    if issues:
        for issue in sorted(set(issues)):
            print(f"ERROR: {issue}", file=sys.stderr)
        return 1
    print("agent-contracts: PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

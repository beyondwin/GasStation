#!/usr/bin/env python3
"""Validate GasStation's cataloged live documentation without network access."""

from __future__ import annotations

import argparse
import importlib.util
import json
import os
import re
import shlex
import subprocess
import sys
from collections import Counter, deque
from pathlib import Path
from typing import Optional
from urllib.parse import unquote, urlsplit


CATALOG_PATH = "docs/documentation-catalog.json"
HUB_PATH = "docs/README.md"
GRADLE_TASK_LINE = re.compile(r"^(:?[A-Za-z][\w-]*(?::[A-Za-z][\w-]*)*)(?: - .*)?$", re.MULTILINE)
# `tasks --all` on the root build leaves out included builds.
INCLUDED_BUILD_PROJECTS = (":build-logic:convention",)
STATION_DATA_POLICY_PATH = "docs/station-data-policy.json"
STATION_DATA_POLICY_CONSUMERS_PATH = "docs/station-data-policy-consumers.json"
STATION_DATA_POLICY_OWNER = "docs/offline-strategy.md"
STATION_DATA_POLICY_START = "<!-- station-data-policy:start -->"
STATION_DATA_POLICY_END = "<!-- station-data-policy:end -->"
STATION_DATA_POLICY_REFERENCE = re.compile(
    r"<!--\s*station-data-policy-ref:\s*(retry|freshness|schema|superseded)\s*-->"
)
STATION_DATA_POLICY_INLINE_LINK = re.compile(
    r"^\[(?P<label>[^\]\r\n]+)\]\((?:<[^>\r\n]+>|[^\s\r\n]+)\)$"
)
STATION_DATA_POLICY_FIELDS = {"retry", "freshness", "schema", "superseded"}
STATION_LIST_STATE_CONTRACT_PATH = "docs/station-list-state-contract.json"
STATION_LIST_STATE_CONSUMERS_PATH = "docs/station-list-state-contract-consumers.json"
STATION_LIST_STATE_OWNER = "docs/state-model.md"
STATION_LIST_STATE_CONTRACT_START = "<!-- station-list-state-contract:start -->"
STATION_LIST_STATE_CONTRACT_END = "<!-- station-list-state-contract:end -->"
STATION_LIST_STATE_CONTRACT_REFERENCE = re.compile(
    r"<!--\s*station-list-state-contract-ref\s*-->"
)
STATION_LIST_STATE_CONTRACT_INLINE_LINK = re.compile(
    r"^\[(?P<label>[^\]\r\n]+)\]\((?:<[^>\r\n]+>|[^\s\r\n]+)\)$"
)
REQUIRED_FIELDS = ("path", "status", "owner")
# live: checked and reachable from the hub. active: a plan in progress. record: kept as written.
# excluded: not documentation.
# A path that ends with "/" covers every document under it that has no entry of its own.
ALLOWED_STATUSES = {"live", "active", "record", "excluded"}

FENCE = re.compile(r"^\s*(```|~~~)")
INLINE_CODE = re.compile(r"`[^`\n]*`")
INLINE_VALUE = re.compile(r"`([^`\n]+)`")
LINK_LABEL = re.compile(r"!?\[[^\]]*\]\(")
HEADING = re.compile(r"^\s{0,3}#{1,6}\s+(.+?)\s*#*\s*$")
COMMAND_OWNER = re.compile(r"<!--\s*command-owner:\s*([A-Za-z0-9][A-Za-z0-9_.-]*)\s*-->")
PERSONAL_HOME = re.compile(r"(?:/Users/[^/\s]+(?:/|\b)|/home/[^/\s]+(?:/|\b)|[A-Za-z]:\\Users\\[^\\\s]+(?:\\|\b))")
SECRET_ASSIGNMENT = re.compile(
    r"(?im)(?<![A-Za-z0-9_.-])([A-Za-z0-9_.-]*(?:API[_-]?KEY|TOKEN|SECRET)[A-Za-z0-9_.-]*)[ \t]*=[ \t]*([^\s#]+)"
)
CI_REFERENCE = re.compile(r"\bCI(?:\s+job)?\s+`([A-Za-z0-9_-]+)`", re.IGNORECASE)
GRADLE_TOKEN = re.compile(r"^:?[A-Za-z0-9_-]+(?::[A-Za-z0-9_-]+)+$")
REPOSITORY_TOP_LEVELS = {
    ".github", ".codex", ".claude", "app", "benchmark", "build-logic", "core",
    "data", "docs", "domain", "feature", "gradle", "scripts", "tools", "web",
}

RETRY_POLICY_SOURCE = "data/station/src/main/kotlin/com/gasstation/data/station/StationRetryPolicy.kt"
CACHE_POLICY_SOURCE = "data/station/src/main/kotlin/com/gasstation/data/station/StationCachePolicy.kt"
DATABASE_SOURCE = "core/database/src/main/kotlin/com/gasstation/core/database/GasStationDatabase.kt"
DATABASE_SCHEMAS = "core/database/schemas"
DURATION_UNIT_MS = {"Millis": 1, "Seconds": 1_000, "Minutes": 60_000, "Hours": 3_600_000}

EXPECTED_STATION_LIST_STATE_CONTRACT = {
    "schemaVersion": 1,
    "contractId": "station-list-state-concurrency-v1",
    "location": {
        "owner": "LocationStateMachine",
        "generations": ["permission", "gps", "locationRequest", "addressRequest"],
        "providerBoundary": "suspend_outside_lock_then_active_check_and_atomic_commit",
        "precisionDowngrade": "clear_coordinates_address_and_recovery",
        "superseded": "normal_silent",
    },
    "observation": {
        "owner": "StationSearchOrchestrator",
        "failureBoundary": "inside_active_query_session",
        "normalCompletion": "observation_failed",
        "cancellation": "rethrow",
        "sameQueryRetry": "resubscribe_without_remote_refresh",
        "queryChange": "project_only_matching_query_and_clear_old_failures",
        "cacheEvidence": "hasCachedSnapshot",
    },
    "watch": {
        "owner": "LatestWatchIntentGate",
        "domainResult": "WatchMutationResult",
        "key": "stationId",
        "sharedOperations": ["updateWatchState", "removeWatchedStation", "restoreWatchedStation"],
        "onConflict": "insert_ignore_preserves_original_watchedAt",
        "ordering": ["watchedAtEpochMillis DESC", "stationId ASC"],
        "superseded": "normal_silent",
    },
    "command": {
        "owner": "StationListCommandQueue",
        "stateField": "StationListUiState.pendingCommands",
        "delivery": "viewmodel_lifetime_fifo",
        "acknowledgement": "exact_head_after_normal_handler_completion_and_active_check",
        "handlerFailure": "retain_head_for_next_start_or_attachment",
        "externalSideEffect": "at_least_once",
        "processDeathPersistence": "not_promised",
    },
    "refresh": {
        "owner": "RefreshCoordinator",
        "work": "single_exact_identity_job",
        "displayChange": "join_active_or_wait_for_snapshot_refresh_only_missing_or_stale",
        "completion": "registered_before_start_and_identity_guarded",
        "query": "revalidate_exact_coordinates_radius_fuel_and_deliver_latest_display",
        "address": "caller_scope_nonblocking_after_successful_acquisition",
        "resultDelivery": "inline_suspending_callback",
        "superseded": "normal_silent",
    },
    "projection": {
        "owner": "StationListStateAssembler",
        "input": "StationListStateInputs",
        "purity": ["no_io", "no_coroutines", "no_clock", "no_logging", "no_mutation"],
        "cacheMarker": "hasCachedSnapshot",
        "listIdentityOwner": "projectStationSearchResult",
    },
    "viewModel": {
        "owner": "StationListViewModel",
        "responsibilities": [
            "viewmodel_lifetime_collection",
            "preference_read_write_admission",
            "action_routing",
            "typed_result_translation",
            "assembler_publication",
            "foreground_gps_suspend_bridge",
        ],
        "forbiddenResponsibilities": [
            "location_or_address_generation",
            "refresh_job_or_work_identity",
            "search_session_retry_or_cache_failure_policy",
            "ui_field_projection_or_body_precedence",
            "command_retention_or_acknowledgement_policy",
            "watch_latest_intent_serialization",
            "one_shot_effect_stream",
        ],
    },
    "verification": {
        "primary": "host_coroutine_room_robolectric_and_app_graph",
        "connectedDeviceRequired": False,
        "connectedDeviceEvidence": "not_claimed",
    },
}

def location(path: str, line: int, message: str) -> str:
    return f"{path}:{line}: {message}"


def line_number(text: str, offset: int) -> int:
    return text.count("\n", 0, offset) + 1


def strip_fenced_code(text: str) -> str:
    output: list[str] = []
    marker: Optional[str] = None
    for line in text.splitlines(keepends=True):
        match = FENCE.match(line)
        if match and marker is None:
            marker = match.group(1)
            output.append("\n" if line.endswith("\n") else "")
        elif match and marker and match.group(1) == marker:
            marker = None
            output.append("\n" if line.endswith("\n") else "")
        elif marker:
            output.append("\n" if line.endswith("\n") else "")
        else:
            output.append(line)
    return "".join(output)


def strip_fenced_code_preserving_offsets(text: str) -> str:
    output: list[str] = []
    marker: Optional[str] = None
    for line in text.splitlines(keepends=True):
        match = FENCE.match(line)
        hidden = marker is not None or match is not None
        if match and marker is None:
            marker = match.group(1)
        elif match and marker and match.group(1) == marker:
            marker = None
        if hidden:
            newline = "\n" if line.endswith("\n") else ""
            output.append(" " * (len(line) - len(newline)) + newline)
        else:
            output.append(line)
    return "".join(output)


def strip_kotlin_comments_and_literals(text: str, *, strip_literals: bool = True) -> str:
    """Mask Kotlin comments and, optionally, literals while preserving offsets/newlines."""
    output: list[str] = []
    index = 0
    length = len(text)

    def append(character: str, *, masked: bool) -> None:
        output.append("\n" if masked and character == "\n" else " " if masked else character)

    def append_segment(segment: str, *, masked: bool) -> None:
        for character in segment:
            append(character, masked=masked)

    while index < length:
        if text.startswith("//", index):
            while index < length and text[index] != "\n":
                append(text[index], masked=True)
                index += 1
            continue

        if text.startswith("/*", index):
            depth = 1
            append_segment("/*", masked=True)
            index += 2
            while index < length and depth:
                if text.startswith("/*", index):
                    depth += 1
                    append_segment("/*", masked=True)
                    index += 2
                elif text.startswith("*/", index):
                    depth -= 1
                    append_segment("*/", masked=True)
                    index += 2
                else:
                    append(text[index], masked=True)
                    index += 1
            continue

        delimiter = ""
        if text.startswith('"""', index):
            delimiter = '"""'
        elif text[index] == '"':
            delimiter = '"'
        elif text[index] == "'":
            delimiter = "'"

        if delimiter:
            triple_quoted = delimiter == '"""'
            append_segment(delimiter, masked=strip_literals)
            index += len(delimiter)
            escaped = False
            while index < length:
                if triple_quoted and text.startswith(delimiter, index):
                    append_segment(delimiter, masked=strip_literals)
                    index += len(delimiter)
                    break
                character = text[index]
                append(character, masked=strip_literals)
                index += 1
                if triple_quoted:
                    continue
                if escaped:
                    escaped = False
                elif character == "\\":
                    escaped = True
                elif character == delimiter:
                    break
            continue

        output.append(text[index])
        index += 1
    return "".join(output)


def kotlin_room_query_bindings(text: str) -> list[tuple[str, str]]:
    executable = strip_kotlin_comments_and_literals(text)
    comment_free = strip_kotlin_comments_and_literals(text, strip_literals=False)
    bindings: list[tuple[str, str]] = []
    function_pattern = re.compile(
        r"\s*"
        r"(?:@[A-Za-z_][\w.]*(?:\s*\([^)]*\))?\s*)*"
        r"(?:(?:public|private|protected|internal|abstract|final|open|override|expect|actual|"
        r"external|tailrec|operator|infix|inline|suspend)\s+)*"
        r"fun\s+(?P<name>[A-Za-z_][\w]*|`[^`\n]+`)",
    )
    for match in re.finditer(r"(?<![\w])@Query\b", executable):
        cursor = match.end()
        while cursor < len(comment_free) and comment_free[cursor].isspace():
            cursor += 1
        if cursor >= len(comment_free) or comment_free[cursor] != "(":
            continue

        cursor += 1
        while cursor < len(comment_free) and comment_free[cursor].isspace():
            cursor += 1
        if comment_free.startswith('"""', cursor):
            value_start = cursor + 3
            value_end = comment_free.find('"""', value_start)
            literal_end = value_end + 3
        elif cursor < len(comment_free) and comment_free[cursor] == '"':
            value_start = cursor + 1
            value_end = value_start
            escaped = False
            while value_end < len(comment_free):
                character = comment_free[value_end]
                if not escaped and character == '"':
                    break
                if escaped:
                    escaped = False
                elif character == "\\":
                    escaped = True
                value_end += 1
            literal_end = value_end + 1
        else:
            continue

        if value_end < value_start or literal_end > len(comment_free):
            continue
        cursor = literal_end
        while cursor < len(comment_free) and comment_free[cursor].isspace():
            cursor += 1
        if cursor >= len(comment_free) or comment_free[cursor] != ")":
            continue
        function_match = function_pattern.match(executable, cursor + 1)
        if function_match is None:
            continue
        bindings.append((function_match.group("name").strip("`"), comment_free[value_start:value_end]))
    return bindings


def kotlin_room_query_literals(text: str) -> list[str]:
    return [query for _, query in kotlin_room_query_bindings(text)]


def kotlin_function_names(text: str) -> list[str]:
    executable = strip_kotlin_comments_and_literals(text)
    pattern = re.compile(r"\bfun\s+(?:<[^>\n]+>\s*)?(?P<name>[A-Za-z_][\w]*|`[^`\n]+`)")
    return [match.group("name").strip("`") for match in pattern.finditer(executable)]


def watched_station_dao_direct_source(text: str) -> str:
    executable = strip_kotlin_comments_and_literals(text)
    depths: list[int] = []
    depth = 0
    for character in executable:
        depths.append(depth)
        if character == "{":
            depth += 1
        elif character == "}":
            depth = max(0, depth - 1)

    interfaces = [
        match
        for match in re.finditer(r"\binterface\s+WatchedStationDao\b", executable)
        if depths[match.start()] == 0
    ]
    if len(interfaces) != 1:
        return ""
    dao_annotation = re.search(r"@Dao\s*$", executable[: interfaces[0].start()])
    if dao_annotation is None or depths[dao_annotation.start()] != 0:
        return ""
    opening_brace = executable.find("{", interfaces[0].end())
    if opening_brace < 0 or depths[opening_brace] != 0:
        return ""
    closing_brace = next(
        (
            index
            for index in range(opening_brace + 1, len(executable))
            if executable[index] == "}" and depths[index] == 1
        ),
        -1,
    )
    if closing_brace < 0:
        return ""

    return "".join(
        character
        if opening_brace < index < closing_brace and depths[index] == 1 and character not in "{}"
        else "\n" if character == "\n" else " "
        for index, character in enumerate(text)
    )


def strip_code(text: str) -> str:
    return INLINE_CODE.sub("", strip_fenced_code(text))


def github_slug(value: str) -> str:
    value = unquote(value).strip().lower()
    value = re.sub(r"[^\w\- ]", "", value, flags=re.UNICODE)
    return value.replace(" ", "-")


def headings(text: str) -> set[str]:
    result: set[str] = set()
    counts: Counter[str] = Counter()
    for line in strip_fenced_code(text).splitlines():
        match = HEADING.match(line)
        if not match:
            continue
        base = github_slug(INLINE_CODE.sub(lambda item: item.group(0).strip("`"), match.group(1)))
        suffix = counts[base]
        counts[base] += 1
        result.add(base if suffix == 0 else f"{base}-{suffix}")
    return result


def safe_repo_path(root: Path, raw: str) -> Optional[Path]:
    candidate = Path(unquote(raw))
    if candidate.is_absolute():
        return None
    resolved = (root / candidate).resolve()
    try:
        resolved.relative_to(root)
    except ValueError:
        return None
    return resolved


def load_catalog(root: Path) -> tuple[list[dict[str, object]], list[str]]:
    issues: list[str] = []
    catalog = root / CATALOG_PATH
    if not catalog.is_file():
        return [], [location(CATALOG_PATH, 1, "catalog missing")]
    try:
        payload = json.loads(catalog.read_text(errors="replace"))
    except json.JSONDecodeError as error:
        return [], [location(CATALOG_PATH, error.lineno, "malformed catalog JSON")]
    if (
        not isinstance(payload, dict)
        or type(payload.get("schemaVersion")) is not int
        or payload.get("schemaVersion") != 2
    ):
        issues.append(location(CATALOG_PATH, 1, "schemaVersion must be 2"))
    documents = payload.get("documents") if isinstance(payload, dict) else None
    if not isinstance(documents, list):
        return [], issues + [location(CATALOG_PATH, 1, "documents must be an array")]
    valid_entries: list[dict[str, object]] = []
    paths: list[str] = []
    for index, entry in enumerate(documents, 1):
        if not isinstance(entry, dict):
            issues.append(location(CATALOG_PATH, index, "catalog entry must be an object"))
            continue
        valid_entries.append(entry)
        path_value = entry.get("path")
        if isinstance(path_value, str) and path_value.strip():
            paths.append(path_value)
        for field in REQUIRED_FIELDS:
            value = entry.get(field)
            if value is None or value == "" or value == []:
                issues.append(location(CATALOG_PATH, index, f"required field missing or empty: {field}"))
        for string_field in ("path", "owner"):
            value = entry.get(string_field)
            if value is not None and (not isinstance(value, str) or not value.strip()):
                issues.append(location(CATALOG_PATH, index, f"{string_field} must be a non-empty string"))
        status = entry.get("status")
        if status not in ALLOWED_STATUSES:
            issues.append(location(CATALOG_PATH, index, f"invalid document status: {status}"))
        sources = entry.get("sources")
        if status == "live" and not sources:
            issues.append(location(CATALOG_PATH, index, "live document needs sources"))
        if sources is not None and (not isinstance(sources, list) or not all(isinstance(item, str) and item for item in sources)):
            issues.append(location(CATALOG_PATH, index, "sources must be a string array"))
        if status == "live" and isinstance(path_value, str) and path_value.endswith("/"):
            issues.append(location(CATALOG_PATH, index, f"a live entry must name one document: {path_value}"))
    for path, count in Counter(paths).items():
        if count > 1:
            issues.append(location(CATALOG_PATH, 1, f"duplicate catalog entry: {path}"))
    for path in sorted(set(paths)):
        resolved = safe_repo_path(root, path)
        if resolved is None or not (resolved.is_dir() if path.endswith("/") else resolved.is_file()):
            issues.append(location(CATALOG_PATH, 1, f"catalog path does not exist: {path}"))
    return valid_entries, issues


def unlisted_document_issues(root: Path, entries: list[dict[str, object]]) -> list[str]:
    """Every tracked Markdown file is in the catalog or under a cataloged directory."""
    result = subprocess.run(
        ["git", "-C", str(root), "ls-files", "-z", "--", "*.md"],
        text=True,
        capture_output=True,
    )
    if result.returncode != 0:
        return [location(CATALOG_PATH, 1, "tracked Markdown cannot be listed with git")]
    paths = [entry["path"] for entry in entries if isinstance(entry.get("path"), str)]
    files = {path for path in paths if not path.endswith("/")}
    directories = tuple(path for path in paths if path.endswith("/"))
    return [
        location(CATALOG_PATH, 1, f"tracked document missing from catalog: {path}")
        for path in sorted(filter(None, result.stdout.split("\0")))
        if path not in files and not path.startswith(directories) and (root / path).is_file()
    ]


def markdown_link_destinations(text: str):
    """Yield Markdown inline destinations with balanced parentheses."""
    for label in LINK_LABEL.finditer(text):
        index = label.end()
        while index < len(text) and text[index].isspace():
            index += 1
        if index >= len(text):
            continue
        if text[index] == "<":
            end = text.find(">", index + 1)
            if end < 0:
                continue
            destination = text[index + 1:end]
            cursor = end + 1
        else:
            start = index
            depth = 0
            while index < len(text):
                character = text[index]
                if character == "\\":
                    index += 2
                    continue
                if character == "(":
                    depth += 1
                elif character == ")":
                    if depth == 0:
                        break
                    depth -= 1
                elif character.isspace() and depth == 0:
                    break
                index += 1
            destination = text[start:index]
            cursor = index
        while cursor < len(text) and text[cursor].isspace():
            cursor += 1
        if cursor < len(text) and text[cursor] in {'"', "'"}:
            quote = text[cursor]
            cursor += 1
            while cursor < len(text) and text[cursor] != quote:
                cursor += 2 if text[cursor] == "\\" else 1
            if cursor >= len(text):
                continue
            cursor += 1
            while cursor < len(text) and text[cursor].isspace():
                cursor += 1
        if cursor < len(text) and text[cursor] == ")":
            yield destination, label.start(), cursor + 1


def parse_links(root: Path, relative: str, text: str) -> tuple[list[tuple[str, int]], list[str]]:
    links: list[tuple[str, int]] = []
    issues: list[str] = []
    clean = strip_code(text)
    source = root / relative
    for raw, offset, _ in markdown_link_destinations(clean):
        parsed = urlsplit(raw)
        if parsed.scheme or raw.startswith("//"):
            continue
        target_part = unquote(parsed.path)
        if not target_part:
            target = source
        else:
            target = (source.parent / target_part).resolve()
        try:
            target_relative = target.relative_to(root).as_posix()
        except ValueError:
            issues.append(location(relative, line_number(clean, offset), f"link escapes repository: {raw}"))
            continue
        if not target.exists():
            issues.append(location(relative, line_number(clean, offset), f"missing link target: {target_part}"))
            continue
        links.append((target_relative, line_number(clean, offset)))
        if parsed.fragment and target.is_file() and target.suffix.lower() == ".md":
            wanted = github_slug(parsed.fragment)
            if wanted not in headings(target.read_text(errors="replace")):
                issues.append(location(relative, line_number(clean, offset), f"missing link anchor: {raw}"))
    return links, issues


def active_modules(root: Path) -> set[str]:
    settings = (root / "settings.gradle.kts").read_text(errors="replace")
    return set(re.findall(r"['\"](:[A-Za-z0-9_-]+(?::[A-Za-z0-9_-]+)*)['\"]", settings))


def ci_jobs(root: Path) -> set[str]:
    workflow = root / ".github/workflows/android.yml"
    if not workflow.is_file():
        return set()
    return set(re.findall(r"(?m)^  ([A-Za-z0-9_-]+):\s*(?:#.*)?$", workflow.read_text(errors="replace")))


def is_example_secret(value: str) -> bool:
    lowered = value.strip("'\"").lower()
    return (
        not lowered
        or lowered.startswith(("<", "${", "$"))
        or lowered.endswith(">")
        or any(word in lowered for word in ("example", "placeholder", "redacted", "changeme", "dummy"))
        or set(lowered) <= {"x", "*"}
    )


def repository_reference_issues(
    root: Path,
    relative: str,
    text: str,
    modules: set[str],
    jobs: set[str],
) -> list[str]:
    issues: list[str] = []
    for match in PERSONAL_HOME.finditer(text):
        issues.append(location(relative, line_number(text, match.start()), "personal home path"))
    for match in SECRET_ASSIGNMENT.finditer(text):
        if not is_example_secret(match.group(2)):
            issues.append(location(relative, line_number(text, match.start()), f"likely secret assignment: {match.group(1)}"))

    without_fences = strip_fenced_code(text)
    for match in INLINE_VALUE.finditer(without_fences):
        token = match.group(1).strip().strip(".,;:()[]{}")
        if "*" not in token and GRADLE_TOKEN.fullmatch(token):
            module = token if token.startswith(":") else f":{token}"
            if module not in modules:
                components = module.split(":")
                task_owner = ":".join(components[:-1])
                if task_owner not in modules:
                    issues.append(location(relative, line_number(without_fences, match.start()), f"inactive Gradle module: {module}"))
        try:
            path_token = shlex.split(token, comments=True, posix=True)[0]
        except (ValueError, IndexError):
            path_token = token.split()[0] if token.split() else ""
        path_token = path_token.split("#", 1)[0]
        first = path_token.split("/", 1)[0]
        is_generated = "/build/" in f"/{path_token}"
        is_template = any(char in path_token for char in "*$<>{}") or "YYYY-MM-DD" in path_token
        if "/" in path_token and first in REPOSITORY_TOP_LEVELS and not is_generated and not is_template:
            path = safe_repo_path(root, path_token)
            if path is None or not repository_path_exists(root, path_token):
                issues.append(location(relative, line_number(without_fences, match.start()), f"missing repository path: {path_token}"))
    for match in CI_REFERENCE.finditer(without_fences):
        if match.group(1) not in jobs:
            issues.append(location(relative, line_number(without_fences, match.start()), f"missing CI job: {match.group(1)}"))
    return issues


def repository_path_exists(root: Path, path_token: str) -> bool:
    direct = safe_repo_path(root, path_token)
    if direct is not None and direct.exists():
        return True
    parts = Path(path_token).parts
    if len(parts) < 2:
        return False
    module_root = root / parts[0]
    if len(parts) >= 3 and (root / parts[0] / parts[1]).is_dir():
        module_root = root / parts[0] / parts[1]
        suffix = Path(*parts[2:])
    else:
        suffix = Path(*parts[1:])
    source_root = module_root / "src"
    if not source_root.is_dir():
        return False
    return any(candidate.is_file() and candidate.as_posix().endswith(suffix.as_posix()) for candidate in source_root.rglob(suffix.name))


def catalog_source_issues(root: Path, entries: list[dict[str, object]]) -> list[str]:
    issues: list[str] = []
    for entry in entries:
        path = entry.get("path")
        sources = entry.get("sources")
        if not isinstance(path, str) or not isinstance(sources, list):
            continue
        for source in sources:
            if not isinstance(source, str):
                continue
            resolved = safe_repo_path(root, source)
            if resolved is None or not resolved.exists():
                issues.append(location(CATALOG_PATH, 1, f"authoritative source does not exist for {path}: {source}"))
    return issues


def reject_duplicate_json_keys(pairs: list[tuple[str, object]]) -> dict[str, object]:
    result: dict[str, object] = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


def strict_json_loads(payload: str) -> object:
    return json.loads(payload, object_pairs_hook=reject_duplicate_json_keys)


def station_policy_code_values(root: Path) -> tuple[dict[tuple[str, ...], object], list[str]]:
    """Read the values the app uses, so the documented policy cannot drift from the code."""
    issues: list[str] = []

    def read(relative: str) -> str:
        try:
            return strip_kotlin_comments_and_literals((root / relative).read_text(encoding="utf-8"))
        except OSError:
            issues.append(location(relative, 1, "station policy source unavailable"))
            return ""

    def find(relative: str, source: str, name: str, pattern: str) -> Optional[re.Match[str]]:
        match = re.search(pattern, source, re.DOTALL)
        if match is None and source:
            issues.append(location(relative, 1, f"station policy value not found: {name}"))
        return match

    values: dict[tuple[str, ...], object] = {}
    retry = read(RETRY_POLICY_SOURCE)
    if delay := find(RETRY_POLICY_SOURCE, retry, "retry delay", r"RETRY_DELAY_MS\s*=\s*([\d_]+)L"):
        values["retry", "delayMs"] = int(delay.group(1))
    if retry:
        values["retry", "maxRetries"] = len(re.findall(r"\bblock\(\)", retry)) - 1
    if reasons := find(
        RETRY_POLICY_SOURCE,
        retry,
        "retryable reasons",
        r"isRetryable\(\): Boolean = when \(this\) \{(.*?)->\s*true(.*?)->\s*false(.*?)\n    \}",
    ):
        names = [re.findall(r"StationRefreshFailureReason\.(\w+)", part) for part in reasons.groups()[:2]]
        http = reasons.group(3)
        values["retry", "retryableReasons"] = names[0]
        values["retry", "nonRetryableReasons"] = names[1] + ["Cancellation", "Superseded"]
        statuses = [int(value) for value in re.findall(r"statusCode == (\d+)", http)]
        ranges = [(int(low), int(high)) for low, high in re.findall(r"statusCode in (\d+)\.\.(\d+)", http)]
        values["retry", "retryableHttpStatuses"] = statuses
        values["retry", "retryableHttpRanges"] = [{"minInclusive": low, "maxInclusive": high} for low, high in ranges]
        # Only a plain list of alternatives proves that every other status is not retried.
        status = r"statusCode (?:== \d+|in \d+\.\.\d+)"
        if re.fullmatch(rf"\W*is StationRefreshFailureReason\.Http -> {status}(?: \|\| {status})*", " ".join(http.split())):
            values["retry", "unlistedHttpRetryable"] = False
        else:
            issues.append(location(RETRY_POLICY_SOURCE, 1, "station policy value not readable: retryable HTTP statuses"))

    cache = read(CACHE_POLICY_SOURCE)
    age = find(CACHE_POLICY_SOURCE, cache, "stale age", r"staleAfter: Duration = Duration\.of(\w+)\((\d+)\)")
    stale = find(CACHE_POLICY_SOURCE, cache, "stale comparison", r"Duration\.between\(fetchedAt, now\) (>=?) staleAfter")
    if age and age.group(1) not in DURATION_UNIT_MS:
        issues.append(location(CACHE_POLICY_SOURCE, 1, f"station policy value not readable: Duration.of{age.group(1)}"))
    elif age and stale:
        age_ms = int(age.group(2)) * DURATION_UNIT_MS[age.group(1)]
        strict = stale.group(1) == ">"
        values["freshness", "stale"] = {"operator": stale.group(1), "ageMs": age_ms}
        values["freshness", "fresh"] = {"operator": "<=" if strict else "<", "ageMs": age_ms}
        values["freshness", "firstStaleAgeMs"] = age_ms + (1 if strict else 0)

    database = read(DATABASE_SOURCE)
    if version := find(DATABASE_SOURCE, database, "database version", r"\bversion = (\d+)"):
        values["schema", "currentVersion"] = int(version.group(1))
    if database:
        values["schema", "supportedMigrationStarts"] = sorted(
            {int(start) for start in re.findall(r"object : Migration\((\d+), \d+\)", database)}
        )
    values["schema", "exportedVersions"] = sorted(
        int(path.stem) for path in (root / DATABASE_SCHEMAS).glob("*/*.json") if path.stem.isdigit()
    )
    return values, issues


def station_policy_code_issues(root: Path, policy: object) -> list[str]:
    values, issues = station_policy_code_values(root)
    for (section, field), expected in values.items():
        fields = policy.get(section) if isinstance(policy, dict) else None
        actual = fields.get(field) if isinstance(fields, dict) else None
        if field == "exportedVersions" and isinstance(actual, list):
            actual = [item.get("version") if isinstance(item, dict) else item for item in actual]
        if json.dumps(actual, sort_keys=True) != json.dumps(expected, sort_keys=True):
            issues.append(
                location(
                    STATION_DATA_POLICY_PATH,
                    1,
                    f"{section}.{field} differs from the code: documented {actual}, code {expected}",
                )
            )
    return issues


def parse_station_data_policy_block(text: str) -> dict[str, object]:
    if text.count(STATION_DATA_POLICY_START) != 1 or text.count(STATION_DATA_POLICY_END) != 1:
        raise AssertionError("station data policy block must occur exactly once")
    start = text.index(STATION_DATA_POLICY_START) + len(STATION_DATA_POLICY_START)
    end = text.index(STATION_DATA_POLICY_END, start)
    block = text[start:end].strip()
    if not block.startswith("```json\n") or not block.endswith("\n```"):
        raise AssertionError("station data policy block must contain one JSON fence")
    payload = block.removeprefix("```json\n").removesuffix("\n```")
    try:
        parsed = strict_json_loads(payload)
    except (json.JSONDecodeError, ValueError) as error:
        raise AssertionError(f"station data policy block is invalid JSON: {error}") from error
    if not isinstance(parsed, dict):
        raise AssertionError("station data policy block must be a JSON object")
    return parsed


def station_data_policy_issues(
    root: Path,
    entries: list[dict[str, object]],
    texts: dict[str, str],
) -> list[str]:
    issues: list[str] = []
    source_path = root / STATION_DATA_POLICY_PATH
    try:
        source_policy = strict_json_loads(source_path.read_text(encoding="utf-8"))
    except OSError as error:
        return [location(STATION_DATA_POLICY_PATH, 1, f"station data policy unavailable: {error}")]
    except (json.JSONDecodeError, ValueError) as error:
        line = error.lineno if isinstance(error, json.JSONDecodeError) else 1
        return [location(STATION_DATA_POLICY_PATH, line, f"station data policy is invalid JSON: {error}")]
    issues.extend(station_policy_code_issues(root, source_policy))

    owners = [path for path, text in texts.items() if STATION_DATA_POLICY_START in text or STATION_DATA_POLICY_END in text]
    if owners != [STATION_DATA_POLICY_OWNER]:
        issues.append(
            location(
                STATION_DATA_POLICY_OWNER,
                1,
                f"station data policy block owner must be exactly {STATION_DATA_POLICY_OWNER}: {owners}",
            )
        )
    owner_text = texts.get(STATION_DATA_POLICY_OWNER)
    if owner_text is not None:
        schema = source_policy.get("schema") if isinstance(source_policy, dict) else None
        evidence = str(schema.get("migrationVerificationOwner", "")) if isinstance(schema, dict) else ""
        evidence_path, _, evidence_anchor = evidence.partition("#")
        if evidence_path not in texts or evidence_anchor not in headings(texts[evidence_path]):
            issues.append(location(STATION_DATA_POLICY_OWNER, 1, "migration verification owner heading missing"))
        try:
            rendered_policy = parse_station_data_policy_block(owner_text)
            if rendered_policy != source_policy:
                raise AssertionError("offline policy block does not equal the structured policy source")
        except AssertionError as error:
            issues.append(location(STATION_DATA_POLICY_OWNER, 1, str(error)))

    catalog_owners = [
        entry.get("path")
        for entry in entries
        if isinstance(entry.get("sources"), list)
        for source in entry["sources"]
        if source == STATION_DATA_POLICY_PATH
    ]
    if catalog_owners != [STATION_DATA_POLICY_OWNER]:
        issues.append(
            location(
                CATALOG_PATH,
                1,
                f"structured station policy catalog owner must be exactly {STATION_DATA_POLICY_OWNER}: {catalog_owners}",
            )
        )
    return issues


def load_station_data_policy_consumers(root: Path) -> tuple[dict[str, object], list[str]]:
    path = root / STATION_DATA_POLICY_CONSUMERS_PATH
    try:
        payload = strict_json_loads(path.read_text(encoding="utf-8"))
    except OSError as error:
        return {}, [location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, f"consumer manifest unavailable: {error}")]
    except (json.JSONDecodeError, ValueError) as error:
        line = error.lineno if isinstance(error, json.JSONDecodeError) else 1
        return {}, [location(STATION_DATA_POLICY_CONSUMERS_PATH, line, f"invalid consumer manifest: {error}")]
    if not isinstance(payload, dict):
        return {}, [location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer manifest must be an object")]
    expected_keys = {"schemaVersion", "canonicalOwner", "canonicalAnchor", "statementMode", "consumers"}
    issues: list[str] = []
    if set(payload) != expected_keys:
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer manifest keys differ"))
    if type(payload.get("schemaVersion")) is not int or payload.get("schemaVersion") != 1:
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer schemaVersion must be 1"))
    if payload.get("canonicalOwner") != STATION_DATA_POLICY_OWNER:
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer canonicalOwner differs"))
    if payload.get("canonicalAnchor") != "기계-판독-정책-계약":
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer canonicalAnchor differs"))
    if payload.get("statementMode") != "reference_only":
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumer statementMode differs"))
    consumers = payload.get("consumers")
    if not isinstance(consumers, dict):
        issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "consumers must be an object"))
        return payload, issues
    for consumer, counts in consumers.items():
        if not isinstance(consumer, str) or not consumer.endswith(".md") or not isinstance(counts, dict):
            issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, "invalid consumer entry"))
            continue
        if not counts or set(counts) - STATION_DATA_POLICY_FIELDS:
            issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, f"invalid policy fields for {consumer}"))
        if any(type(count) is not int or count <= 0 for count in counts.values()):
            issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, f"invalid policy count for {consumer}"))
    return payload, issues


def resolve_policy_link(root: Path, relative: str, raw: str) -> Optional[tuple[str, str]]:
    parsed = urlsplit(raw)
    if parsed.scheme or parsed.netloc or raw.startswith("//"):
        return None
    source = root / relative
    target_part = unquote(parsed.path)
    target = source if not target_part else (source.parent / target_part).resolve()
    try:
        target_relative = target.relative_to(root).as_posix()
    except ValueError:
        return None
    return target_relative, github_slug(unquote(parsed.fragment))


def station_policy_reference_issues(
    root: Path,
    entries: list[dict[str, object]],
    texts: dict[str, str],
) -> list[str]:
    manifest, issues = load_station_data_policy_consumers(root)
    consumers = manifest.get("consumers") if isinstance(manifest, dict) else None
    if not isinstance(consumers, dict):
        return issues
    live_paths = {entry.get("path") for entry in entries if entry.get("status") == "live"}
    canonical_owner = manifest.get("canonicalOwner")
    canonical_anchor = github_slug(str(manifest.get("canonicalAnchor", "")))
    manifest_catalog_owners = [
        entry.get("path")
        for entry in entries
        if isinstance(entry.get("sources"), list)
        for source in entry["sources"]
        if source == STATION_DATA_POLICY_CONSUMERS_PATH
    ]
    if manifest_catalog_owners != [canonical_owner]:
        issues.append(
            location(
                CATALOG_PATH,
                1,
                f"station policy consumer manifest catalog owner must be exactly {canonical_owner}",
            )
        )

    actual: dict[str, Counter[str]] = {}
    for path, text in texts.items():
        matches = list(STATION_DATA_POLICY_REFERENCE.finditer(strip_fenced_code_preserving_offsets(text)))
        if matches:
            actual[path] = Counter(match.group(1) for match in matches)
        for match in matches:
            line_no = line_number(text, match.start())
            line_start = text.rfind("\n", 0, match.start()) + 1
            line_end = text.find("\n", match.end())
            if line_end < 0:
                line_end = len(text)
            prefix = text[line_start:match.start()].strip()
            suffix = text[match.end():line_end].strip()
            links = list(markdown_link_destinations(suffix))
            policy = match.group(1)
            reference_only = (
                not prefix
                and len(links) == 1
                and links[0][1] == 0
                and links[0][2] == len(suffix)
            )
            if not reference_only:
                issues.append(location(path, line_no, "station data policy marker must be a reference-only statement"))
                continue
            inline_link = STATION_DATA_POLICY_INLINE_LINK.fullmatch(suffix)
            allowed_labels = {
                f"structured `{policy}` contract",
                f"구조화된 `{policy}` 계약",
                f"오프라인 전략의 구조화된 `{policy}` 계약",
            }
            if inline_link is None or inline_link.group("label") not in allowed_labels:
                issues.append(
                    location(path, line_no, "station data policy reference must use a generic policy label without a title")
                )
                continue
            resolved = resolve_policy_link(root, path, links[0][0])
            if resolved != (canonical_owner, canonical_anchor):
                issues.append(location(path, line_no, "station data policy link must resolve to the canonical owner and anchor"))

    for path in sorted(set(actual) - set(consumers)):
        issues.append(location(path, 1, "unregistered station data policy consumer"))
    for path, expected in consumers.items():
        if path not in live_paths or path not in texts:
            issues.append(location(STATION_DATA_POLICY_CONSUMERS_PATH, 1, f"consumer is not cataloged live Markdown: {path}"))
            continue
        expected_counter = Counter(expected)
        if actual.get(path, Counter()) != expected_counter:
            issues.append(location(path, 1, f"station data policy marker counts differ: expected {dict(expected_counter)}"))
    return issues


def station_policy_claim_issues(texts: dict[str, str]) -> list[str]:
    """Target high-risk duplicate values; structural references remain the primary gate."""
    issues: list[str] = []
    for path, text in texts.items():
        if path == STATION_DATA_POLICY_OWNER:
            continue
        prose = strip_fenced_code(text)
        for line_no, line in enumerate(prose.splitlines(), 1):
            if STATION_DATA_POLICY_REFERENCE.search(line):
                continue
            normalized = INLINE_CODE.sub(lambda match: match.group(0).strip("`"), line).casefold()
            timeout_category = "timeout" in normalized or "타임아웃" in normalized
            network_category = "network" in normalized or "네트워크" in normalized or re.search(
                r"통신\s*장애", normalized
            )
            exclusive = any(token in normalized for token in ("only", "한해", "경우에만")) or bool(
                re.search(r"(?:실패|오류)\s*(?:에\s*)?만", normalized)
            )
            retry_action = any(token in normalized for token in ("retry", "재시도", "더 요청")) or bool(
                re.search(r"\b(?:retries|retried|retrying)\b", normalized)
            )
            if timeout_category and network_category and exclusive and retry_action:
                issues.append(location(path, line_no, "duplicate automatic retry policy claim"))

            stale_state = "stale" in normalized or "오래된" in normalized
            boundary = any(
                re.search(pattern, normalized)
                for pattern in (
                    r"300\s*초",
                    r"5\s*분",
                    r"300\s*s\b",
                    r"5\s*m\b",
                    r"300000\s*ms",
                    r"300001\s*ms",
                )
            )
            if stale_state and boundary:
                issues.append(location(path, line_no, "duplicate freshness boundary claim"))

            for claim_clause in re.split(r";+|(?<=[.!?])(?:\s+|$)", normalized):
                migration_subject = "migrationtesthelper" in claim_clause or any(
                    token in claim_clause for token in ("migration", "마이그레이션")
                )
                connected_device = any(
                    token in claim_clause
                    for token in (
                        "device-executed",
                        "connected device",
                        "connected-device",
                        "연결된 기기",
                        "연결된 디바이스",
                    )
                )
                positive_execution = re.search(
                    r"\b(?:device-executed|executed|passed|ran)\b|"
                    r"실행했습니다|실행\s*완료|실행했다|통과했습니다|완료했습니다",
                    claim_clause,
                )
                negative = any(
                    token in claim_clause
                    for token in (
                        "아닙니다",
                        "아니다",
                        "미실행",
                        "있지 않",
                        "쓰지 말",
                        "unavailable",
                        "not executed",
                    )
                )
                execution_prefix = claim_clause[: positive_execution.start()] if positive_execution else ""
                conditional = any(
                    token in execution_prefix for token in ("없으면", "있을 때", "if ", "when ")
                ) or any(token in claim_clause for token in ("only when", "있을 때만"))
                if migration_subject and connected_device and positive_execution and not negative and not conditional:
                    issues.append(location(path, line_no, "connected-device migration execution overclaim"))
                    break
    return issues


def validate_station_list_state_contract(contract: object) -> None:
    actual = json.dumps(contract, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    expected = json.dumps(
        EXPECTED_STATION_LIST_STATE_CONTRACT,
        ensure_ascii=False,
        sort_keys=True,
        separators=(",", ":"),
    )
    if actual != expected:
        raise AssertionError("station-list state fields differ from the approved contract")


def station_list_state_contract_payload(text: str) -> str:
    if text.count(STATION_LIST_STATE_CONTRACT_START) != 1 or text.count(STATION_LIST_STATE_CONTRACT_END) != 1:
        raise AssertionError("station-list state contract block must occur exactly once")
    start = text.index(STATION_LIST_STATE_CONTRACT_START) + len(STATION_LIST_STATE_CONTRACT_START)
    end = text.index(STATION_LIST_STATE_CONTRACT_END, start)
    block = text[start:end]
    prefix = "\n```json\n"
    suffix = "\n```\n"
    if not block.startswith(prefix) or not block.endswith(suffix):
        raise AssertionError("station-list state contract block must contain one exact JSON fence")
    return block[len(prefix):-len(suffix)]


def parse_station_list_state_contract_block(text: str) -> dict[str, object]:
    payload = station_list_state_contract_payload(text)
    try:
        parsed = strict_json_loads(payload)
    except (json.JSONDecodeError, ValueError) as error:
        raise AssertionError(f"station-list state contract block is invalid JSON: {error}") from error
    if not isinstance(parsed, dict):
        raise AssertionError("station-list state contract block must be a JSON object")
    return parsed


def station_list_state_contract_issues(
    root: Path,
    entries: list[dict[str, object]],
    texts: dict[str, str],
) -> list[str]:
    issues: list[str] = []
    source_path = root / STATION_LIST_STATE_CONTRACT_PATH
    source_payload: Optional[str] = None
    source_contract: object = None
    try:
        source_text = source_path.read_text(encoding="utf-8")
        source_payload = source_text.removesuffix("\n")
        source_contract = strict_json_loads(source_text)
        validate_station_list_state_contract(source_contract)
    except OSError as error:
        return [location(STATION_LIST_STATE_CONTRACT_PATH, 1, f"station-list state contract unavailable: {error}")]
    except (json.JSONDecodeError, ValueError) as error:
        line = error.lineno if isinstance(error, json.JSONDecodeError) else 1
        return [location(STATION_LIST_STATE_CONTRACT_PATH, line, f"station-list state contract is invalid JSON: {error}")]
    except AssertionError as error:
        issues.append(location(STATION_LIST_STATE_CONTRACT_PATH, 1, str(error)))

    owners = [
        path
        for path, text in texts.items()
        if STATION_LIST_STATE_CONTRACT_START in text or STATION_LIST_STATE_CONTRACT_END in text
    ]
    if owners != [STATION_LIST_STATE_OWNER]:
        issues.append(
            location(
                STATION_LIST_STATE_OWNER,
                1,
                f"station-list state contract block owner must be exactly {STATION_LIST_STATE_OWNER}: {owners}",
            )
        )
    owner_text = texts.get(STATION_LIST_STATE_OWNER)
    if owner_text is not None:
        try:
            rendered_payload = station_list_state_contract_payload(owner_text)
            rendered_contract = parse_station_list_state_contract_block(owner_text)
            validate_station_list_state_contract(rendered_contract)
            if source_payload != rendered_payload:
                raise AssertionError("station-list state block is not byte-identical to the structured source")
            if source_contract != rendered_contract:
                raise AssertionError("station-list state block does not equal the structured source")
        except AssertionError as error:
            issues.append(location(STATION_LIST_STATE_OWNER, 1, str(error)))

    for structured_path in (STATION_LIST_STATE_CONTRACT_PATH, STATION_LIST_STATE_CONSUMERS_PATH):
        catalog_owners = [
            entry.get("path")
            for entry in entries
            if isinstance(entry.get("sources"), list)
            for source in entry["sources"]
            if source == structured_path
        ]
        if catalog_owners != [STATION_LIST_STATE_OWNER]:
            issues.append(
                location(
                    CATALOG_PATH,
                    1,
                    f"{structured_path} catalog owner must be exactly {STATION_LIST_STATE_OWNER}: {catalog_owners}",
                )
            )
    return issues


def load_station_list_state_consumers(root: Path) -> tuple[dict[str, object], list[str]]:
    path = root / STATION_LIST_STATE_CONSUMERS_PATH
    try:
        payload = strict_json_loads(path.read_text(encoding="utf-8"))
    except OSError as error:
        return {}, [location(STATION_LIST_STATE_CONSUMERS_PATH, 1, f"consumer manifest unavailable: {error}")]
    except (json.JSONDecodeError, ValueError) as error:
        line = error.lineno if isinstance(error, json.JSONDecodeError) else 1
        return {}, [location(STATION_LIST_STATE_CONSUMERS_PATH, line, f"invalid consumer manifest: {error}")]
    if not isinstance(payload, dict):
        return {}, [location(STATION_LIST_STATE_CONSUMERS_PATH, 1, "consumer manifest must be an object")]
    consumers = payload.get("consumers")
    valid = (
        payload.get("canonicalOwner") == STATION_LIST_STATE_OWNER
        and isinstance(payload.get("canonicalAnchor"), str)
        and isinstance(consumers, dict)
        and all(type(count) is int and count > 0 for count in consumers.values())
    )
    return payload, [] if valid else [
        location(STATION_LIST_STATE_CONSUMERS_PATH, 1, "station-list state consumer manifest is malformed")
    ]


def station_list_state_reference_issues(
    root: Path,
    entries: list[dict[str, object]],
    texts: dict[str, str],
) -> list[str]:
    manifest, issues = load_station_list_state_consumers(root)
    consumers = manifest.get("consumers") if isinstance(manifest, dict) else None
    if not isinstance(consumers, dict):
        return issues
    live_paths = {entry.get("path") for entry in entries if entry.get("status") == "live"}
    canonical_owner = manifest.get("canonicalOwner")
    canonical_anchor = github_slug(str(manifest.get("canonicalAnchor", "")))
    owner_text = texts.get(str(canonical_owner), "")
    if canonical_anchor not in headings(owner_text):
        issues.append(location(str(canonical_owner), 1, "station-list state canonical heading is missing"))

    actual: Counter[str] = Counter()
    for path, text in texts.items():
        visible = strip_fenced_code_preserving_offsets(text)
        matches = list(STATION_LIST_STATE_CONTRACT_REFERENCE.finditer(visible))
        if matches:
            actual[path] = len(matches)
        for match in matches:
            line_no = line_number(text, match.start())
            line_start = text.rfind("\n", 0, match.start()) + 1
            line_end = text.find("\n", match.end())
            if line_end < 0:
                line_end = len(text)
            prefix = text[line_start:match.start()].strip()
            suffix = text[match.end():line_end].strip()
            links = list(markdown_link_destinations(suffix))
            reference_only = (
                not prefix
                and len(links) == 1
                and links[0][1] == 0
                and links[0][2] == len(suffix)
            )
            if not reference_only:
                issues.append(location(path, line_no, "station-list state marker must be a reference-only statement"))
                continue
            inline_link = STATION_LIST_STATE_CONTRACT_INLINE_LINK.fullmatch(suffix)
            allowed_labels = {
                "상태 모델의 구조화된 station-list 계약",
                "structured station-list state contract",
            }
            if inline_link is None or inline_link.group("label") not in allowed_labels:
                issues.append(location(path, line_no, "station-list state reference must use a generic label without a title"))
                continue
            resolved = resolve_policy_link(root, path, links[0][0])
            if resolved != (canonical_owner, canonical_anchor):
                issues.append(location(path, line_no, "station-list state link must resolve to the canonical owner and anchor"))

    for path in sorted(set(actual) - set(consumers)):
        issues.append(location(path, 1, "unregistered station-list state contract consumer"))
    for path, expected_count in consumers.items():
        if path not in live_paths or path not in texts or not path.endswith(".md"):
            issues.append(location(STATION_LIST_STATE_CONSUMERS_PATH, 1, f"consumer is not cataloged live Markdown: {path}"))
            continue
        if actual.get(path, 0) != expected_count:
            issues.append(location(path, 1, f"station-list state marker count differs: expected {expected_count}"))
    return issues


def station_list_state_source_surface_issues(root: Path) -> list[str]:
    issues: list[str] = []
    paths = {
        "location": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/LocationStateMachine.kt",
        "observation": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationSearchOrchestrator.kt",
        "refresh": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/RefreshCoordinator.kt",
        "command": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListCommandQueue.kt",
        "assembler": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListStateAssembler.kt",
        "inputs": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListStateInputs.kt",
        "viewmodel": "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListViewModel.kt",
        "repository": "data/station/src/main/kotlin/com/gasstation/data/station/DefaultStationRepository.kt",
        "watch_dao": "core/database/src/main/kotlin/com/gasstation/core/database/station/WatchedStationDao.kt",
    }
    sources: dict[str, str] = {}
    for name, relative in paths.items():
        try:
            sources[name] = (root / relative).read_text(encoding="utf-8")
        except OSError as error:
            issues.append(location(relative, 1, f"state contract source unavailable: {error}"))
            sources[name] = ""
    executable_sources = {
        name: strip_kotlin_comments_and_literals(source)
        for name, source in sources.items()
    }

    required_tokens = {
        "location": (
            "LocationAcquisitionResult.Superseded",
            "suspend fun resolveAddressLabel",
            "permissionGeneration",
            "gpsGeneration",
            "locationRequestGeneration",
            "addressRequestGeneration",
        ),
        "observation": ("observationFailed", "retryObservation", "ObservationSession"),
        "refresh": ("ActiveRefreshWork", "invokeOnCompletion", "scope.launch", "resolveAddressLabel", "onResult: suspend"),
        "command": ("MutableStateFlow<List<StationListUiCommand>>", "mutableCommands.value + command"),
        "assembler": ("object StationListStateAssembler", "fun assemble(inputs: StationListStateInputs)"),
        "inputs": ("data class StationListStateInputs", "fun projectStationSearchResult"),
        "repository": (
            "latestWatchIntentGate",
            "WatchMutationResult.Committed",
            "WatchMutationResult.Superseded",
            "updateWatchState",
            "removeWatchedStation",
            "restoreWatchedStation",
        ),
    }
    for name, tokens in required_tokens.items():
        for token in tokens:
            if token not in executable_sources[name]:
                issues.append(location(paths[name], 1, f"state contract source token missing: {token}"))

    if "current.firstOrNull()?.id == commandId" not in executable_sources["command"]:
        issues.append(location(paths["command"], 1, "command queue must retain exact-head acknowledgement"))
    if "OnConflictStrategy.IGNORE" not in executable_sources["watch_dao"]:
        issues.append(location(paths["watch_dao"], 1, "watch DAO must retain OnConflictStrategy.IGNORE"))
    direct_watch_source = watched_station_dao_direct_source(sources["watch_dao"])
    watch_bindings = kotlin_room_query_bindings(direct_watch_source)
    expected_watch_observations = {
        "observeWatchedStationIds": (
            "SELECT stationId FROM watched_station "
            "ORDER BY watchedAtEpochMillis DESC, stationId ASC",
            "Flow<List<String>>",
        ),
        "observeWatchedStations": (
            "SELECT * FROM watched_station "
            "ORDER BY watchedAtEpochMillis DESC, stationId ASC",
            "Flow<List<WatchedStationEntity>>",
        ),
    }
    watch_queries_by_function = {
        name: [" ".join(query.split()) for bound_name, query in watch_bindings if bound_name == name]
        for name in expected_watch_observations
    }
    watch_function_counts = Counter(kotlin_function_names(direct_watch_source))
    direct_watch_executable = strip_kotlin_comments_and_literals(direct_watch_source)
    signature_pattern = re.compile(
        r"\bfun\s+(?P<name>observeWatchedStationIds|observeWatchedStations)\s*"
        r"\((?P<parameters>[^()\n]*)\)\s*:\s*(?P<return_type>[^\n={]+)",
    )
    watch_signatures_by_function = {
        name: [
            (
                re.sub(r"\s+", "", match.group("parameters")),
                re.sub(r"\s+", "", match.group("return_type")),
            )
            for match in signature_pattern.finditer(direct_watch_executable)
            if match.group("name") == name
        ]
        for name in expected_watch_observations
    }
    if any(
        watch_function_counts[name] != 1
        or watch_queries_by_function[name] != [expected_query]
        or watch_signatures_by_function[name] != [("", expected_return_type)]
        for name, (expected_query, expected_return_type) in expected_watch_observations.items()
    ):
        issues.append(location(paths["watch_dao"], 1, "watch DAO must retain deterministic watched ordering in both observations"))

    viewmodel = executable_sources["viewmodel"]
    if viewmodel.count("StationListStateAssembler.assemble") != 1:
        issues.append(location(paths["viewmodel"], 1, "ViewModel must have exactly one StationListStateAssembler.assemble call"))
    forbidden_patterns = (
        r"\bMutableSharedFlow\b",
        r"\bSharedFlow\b",
        r"\bStationListEffect\b",
        r"\bmutableEffects\b",
        r"\.effects\b",
        r"\bactiveRefreshJob\b",
        r"\brefreshWorkId\b",
        r"\bRefreshOutcome\b",
        r"\bRefreshNearbyStationsUseCase\b",
        r"\bObserveNearbyStationsUseCase\b",
        r"\bStationRepository\b",
        r"\bresolveAddressLabel\b",
    )
    for pattern in forbidden_patterns:
        if re.search(pattern, viewmodel):
            issues.append(location(paths["viewmodel"], 1, f"forbidden ViewModel ownership token: {pattern}"))

    removed_paths = (
        "feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListEffect.kt",
        "feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/StationListViewModelTest.kt",
    )
    for relative in removed_paths:
        if (root / relative).exists():
            issues.append(location(relative, 1, f"{Path(relative).name} must remain absent"))
    return issues


def station_list_state_claim_issues(texts: dict[str, str]) -> list[str]:
    issues: list[str] = []
    stale_phrases = (
        "최종 ui state/effect 조합",
        "loading/effect/action dispatch와 최종 ui 조합",
        "preferences, location state, search projection, loading flag",
    )
    for path, text in texts.items():
        prose = strip_fenced_code(text)
        for line_no, line in enumerate(prose.splitlines(), 1):
            normalized = line.casefold()
            if re.search(r"(?<!Command)\bStationListEffect\b", line):
                issues.append(location(path, line_no, "deleted StationListEffect described as current"))
            if re.search(r"\bMutableSharedFlow\b|\bSharedFlow\b", line):
                issues.append(location(path, line_no, "deleted station-list effect flow described as current"))
            station_context = any(
                token in normalized
                for token in ("station-list", "station list", "nearby", "목록", "snackbar", "외부 지도")
            )
            if station_context and any(token in normalized for token in ("effect stream", "effect 스트림", "one-shot effect")):
                issues.append(location(path, line_no, "deleted station-list effect stream described as current"))
            if any(phrase in normalized for phrase in stale_phrases):
                issues.append(location(path, line_no, "obsolete StationListViewModel responsibility claim"))
            if re.search(r"\bStationListViewModelTest\b", line):
                issues.append(location(path, line_no, "deleted station-list test monolith described as current"))

            connected = any(
                token in normalized
                for token in ("connected device", "connected-device", "device", "emulator", "기기", "디바이스", "에뮬레이터")
            )
            state_subject = any(
                token in normalized
                for token in ("phase 2", "phase2", "state-concurrency", "state concurrency", "station-list state", "상태 동시성")
            )
            positive = bool(re.search(r"\b(?:passed|executed|ran)\b|통과|실행\s*(?:완료|했|됨)", normalized))
            conditional = any(
                token in normalized
                for token in ("if ", "when ", "available", "있을 때", "가능하면", "가능한 경우")
            )
            negative = any(
                token in normalized
                for token in ("not executed", "not claimed", "미실행", "실행하지 않", "아니", "주장하지 않")
            )
            if connected and state_subject and positive and not conditional and not negative:
                issues.append(location(path, line_no, "connected-device state-concurrency execution overclaim"))
    return issues


def navigation_issues(live_paths: set[str], graph: dict[str, set[str]]) -> list[str]:
    distances = {HUB_PATH: 0}
    queue = deque([HUB_PATH])
    while queue:
        current = queue.popleft()
        if distances[current] >= 2:
            continue
        for target in graph.get(current, set()):
            if target not in distances:
                distances[target] = distances[current] + 1
                queue.append(target)
    return [
        location(path, 1, f"not reachable from {HUB_PATH} within 2 links: {path}")
        for path in sorted(live_paths)
        if path.endswith(".md") and path != HUB_PATH and path not in distances
    ]


def owner_issues(texts: dict[str, str]) -> list[str]:
    owners: dict[str, list[tuple[str, int]]] = {}
    for path, text in texts.items():
        for match in COMMAND_OWNER.finditer(text):
            owners.setdefault(match.group(1), []).append((path, line_number(text, match.start())))
    issues: list[str] = []
    for owner, locations in owners.items():
        if len(locations) > 1:
            path, line = locations[1]
            issues.append(location(path, line, f"duplicate command-owner id: {owner}"))
    return issues


GRADLE_OPTIONS_WITH_VALUE = {
    "--build-file", "-b", "--configuration-cache-problems",
    "--console", "--dependency-verification", "--gradle-user-home", "--group",
    "-g", "--include-build", "--init-script", "-I", "--max-workers",
    "--priority", "--project-cache-dir", "--project-dir", "-p",
    "--settings-file", "-c", "--tests", "--warning-mode",
    "--write-verification-metadata",
}
GRADLE_TASK = re.compile(r":[A-Za-z0-9_-]+(?::[A-Za-z0-9_-]+)+|[A-Za-z][A-Za-z0-9_-]*")


def gradle_tasks_in_command(line: str) -> set[str]:
    """Read the tasks that one shell line passes to ./gradlew, up to the next shell operator."""
    lexer = shlex.shlex(line, posix=True, punctuation_chars=True)
    lexer.whitespace_split = True
    try:
        words = list(lexer)
    except ValueError:
        return set()
    tasks: set[str] = set()
    in_gradle = skip_value = False
    for word in words:
        if set(word) <= set("();<>|&"):
            in_gradle = skip_value = False
        elif word == "./gradlew":
            in_gradle, skip_value = True, False
        elif not in_gradle:
            continue
        elif skip_value:
            skip_value = False
        elif word in GRADLE_OPTIONS_WITH_VALUE:
            skip_value = True
        elif GRADLE_TASK.fullmatch(word):
            tasks.add(word)
    return tasks


def canonical_gradle_tasks(texts: dict[str, str]) -> set[str]:
    """Collect the tasks of every shell block and inline ./gradlew command in the live documents."""
    tasks: set[str] = set()
    for path, text in texts.items():
        if path == "CHANGELOG.md":  # Past releases name the tasks of their own time.
            continue
        blocks = re.findall(r"(?ms)^ *```(?:bash|sh|shell)\s*\n(.*?)^ *```\s*$", text)
        for command in [*blocks, *re.findall(r"`(\./gradlew [^`\n]+)`", text)]:
            for line in command.replace("\\\n", " ").splitlines():
                tasks.update(gradle_tasks_in_command(line))
    return tasks


def parse_gradle_tasks(output: str, project: str = "") -> frozenset[str]:
    """Read the task paths printed by `gradle tasks --all`."""
    names = GRADLE_TASK_LINE.findall(output)
    return frozenset(f"{project}:{name.lstrip(':')}" if project else name for name in names)


def discover_gradle_tasks(root: Path) -> frozenset[str]:
    """Ask Gradle which tasks exist. Evidence sessions must use the governed launcher."""
    sealed = os.environ.get("GASSTATION_BUILD_INPUT_EVIDENCE") == "sealed-v1"
    launcher = "scripts/quality/build_inputs/run_gradle.sh" if sealed else "./gradlew"
    discovered: set[str] = set()
    for project in ("", *INCLUDED_BUILD_PROJECTS):
        command = [launcher, f"{project}:tasks" if project else "tasks", "--all"]
        command += ["--no-configuration-cache", "--warning-mode", "fail"]
        result = subprocess.run(command, cwd=root, text=True, capture_output=True, timeout=600)
        if result.returncode:
            detail = (result.stderr or result.stdout).strip()[-2000:]
            raise RuntimeError(f"Gradle task discovery failed: {' '.join(command)}\n{detail}")
        tasks = parse_gradle_tasks(result.stdout, project)
        if not tasks:
            raise RuntimeError(f"Gradle listed no tasks: {' '.join(command)}")
        discovered |= tasks
    return frozenset(discovered)


def check_gradle_tasks(
    root: Path,
    texts: dict[str, str],
    discovered_gradle_tasks: frozenset[str],
) -> list[str]:
    expected = canonical_gradle_tasks(texts)
    if not expected:
        return []
    paths = {task.lstrip(":") for task in discovered_gradle_tasks}
    names = {path.rsplit(":", 1)[-1] for path in paths}
    return [
        location(CATALOG_PATH, 1, f"missing Gradle task: {task}")
        for task in sorted(expected)
        if (task.lstrip(":") not in paths if ":" in task else task not in names)
    ]


def run_extensions(
    root: Path,
    *,
    discovered_gradle_tasks: frozenset[str] | None,
) -> list[str]:
    extension_root = root / "scripts/docs/extensions"
    if not extension_root.is_dir():
        return []
    issues: list[str] = []
    for index, path in enumerate(sorted(extension_root.glob("*.py"))):
        if path.name == "__init__.py" or not path.is_file() or path.is_symlink():
            continue
        module_name = f"gasstation_docs_extension_{index}_{path.stem}"
        spec = importlib.util.spec_from_file_location(module_name, path)
        if spec is None or spec.loader is None:
            issues.append(location(path.relative_to(root).as_posix(), 1, "extension cannot be loaded"))
            continue
        module = importlib.util.module_from_spec(spec)
        sys.modules[module_name] = module
        try:
            spec.loader.exec_module(module)
            validate_extension = getattr(module, "validate")
            extension_issues = validate_extension(root, discovered_gradle_tasks)
        except (OSError, ValueError, TypeError, AttributeError, ImportError) as error:
            sys.modules.pop(module_name, None)
            issues.append(
                location(
                    path.relative_to(root).as_posix(),
                    1,
                    f"extension contract failure: {error}",
                ),
            )
            continue
        if not isinstance(extension_issues, list) or any(not isinstance(item, str) for item in extension_issues):
            issues.append(location(path.relative_to(root).as_posix(), 1, "extension validate() must return list[str]"))
            continue
        issues.extend(extension_issues)
    return issues


def validate_repository(
    root: Path,
    *,
    discovered_gradle_tasks: frozenset[str] | None,
) -> list[str]:
    entries, issues = load_catalog(root)
    live_paths = {entry["path"] for entry in entries if entry.get("status") == "live" and isinstance(entry.get("path"), str)}
    issues.extend(catalog_source_issues(root, entries))
    issues.extend(unlisted_document_issues(root, entries))
    modules = active_modules(root)
    jobs = ci_jobs(root)
    texts: dict[str, str] = {}
    graph: dict[str, set[str]] = {}
    for relative in sorted(live_paths):
        path = root / relative
        if not path.is_file() or path.suffix.lower() != ".md":
            continue
        text = path.read_text(errors="replace")
        texts[relative] = text
        links, link_issues = parse_links(root, relative, text)
        graph[relative] = {target for target, _ in links}
        issues.extend(link_issues)
        issues.extend(repository_reference_issues(root, relative, text, modules, jobs))
    issues.extend(navigation_issues(live_paths, graph))
    issues.extend(owner_issues(texts))
    issues.extend(station_data_policy_issues(root, entries, texts))
    issues.extend(station_policy_reference_issues(root, entries, texts))
    issues.extend(station_policy_claim_issues(texts))
    issues.extend(station_list_state_contract_issues(root, entries, texts))
    issues.extend(station_list_state_reference_issues(root, entries, texts))
    state_manifest, _ = load_station_list_state_consumers(root)
    state_consumers = state_manifest.get("consumers") if isinstance(state_manifest, dict) else None
    state_claim_paths = {STATION_LIST_STATE_OWNER}
    if isinstance(state_consumers, dict):
        state_claim_paths.update(path for path in state_consumers if isinstance(path, str))
    issues.extend(station_list_state_claim_issues({path: texts[path] for path in state_claim_paths if path in texts}))
    issues.extend(station_list_state_source_surface_issues(root))
    if discovered_gradle_tasks is not None:
        issues.extend(check_gradle_tasks(root, texts, discovered_gradle_tasks))
    issues.extend(run_extensions(root, discovered_gradle_tasks=discovered_gradle_tasks))
    return sorted(set(issues))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path)
    parser.add_argument("--check-gradle-tasks", action="store_true")
    args = parser.parse_args()
    if args.root:
        root = args.root.resolve()
    else:
        root = Path(subprocess.check_output(["git", "rev-parse", "--show-toplevel"], text=True).strip()).resolve()
    discovered = None
    if args.check_gradle_tasks:
        try:
            discovered = discover_gradle_tasks(root)
        except (OSError, RuntimeError, subprocess.TimeoutExpired) as error:
            print(f"ERROR: {error}", file=sys.stderr)
            return 1
    issues = validate_repository(root, discovered_gradle_tasks=discovered)
    if issues:
        for item in issues:
            print(f"ERROR: {item}", file=sys.stderr)
        return 1
    print("docs-validation: PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

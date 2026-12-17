"""Guard the structured Phase 1 station-data documentation contract."""

from __future__ import annotations

import copy
import json
import shutil
import tempfile
import unittest
from pathlib import Path

from scripts.docs.validate import (
    CACHE_POLICY_SOURCE,
    DATABASE_SCHEMAS,
    DATABASE_SOURCE,
    RETRY_POLICY_SOURCE,
    STATION_DATA_POLICY_END,
    STATION_DATA_POLICY_OWNER,
    STATION_DATA_POLICY_PATH,
    STATION_DATA_POLICY_START,
    load_catalog,
    load_station_data_policy_consumers,
    parse_station_data_policy_block,
    station_policy_code_issues,
    station_data_policy_issues,
    station_policy_reference_issues,
    strict_json_loads,
)


ROOT = Path(__file__).resolve().parents[3]
OFFLINE = ROOT / STATION_DATA_POLICY_OWNER
POLICY = ROOT / STATION_DATA_POLICY_PATH


def replace_policy_block(text: str, policy: object) -> str:
    start = text.index(STATION_DATA_POLICY_START) + len(STATION_DATA_POLICY_START)
    end = text.index(STATION_DATA_POLICY_END, start)
    rendered = "\n```json\n" + json.dumps(policy, indent=2) + "\n```\n"
    return text[:start] + rendered + text[end:]


def changed(policy: dict[str, object], path: tuple[object, ...], value: object) -> dict[str, object]:
    result = copy.deepcopy(policy)
    target: object = result
    for component in path[:-1]:
        target = target[component]  # type: ignore[index]
    target[path[-1]] = value  # type: ignore[index]
    return result


class DataCorrectnessContractDocsTest(unittest.TestCase):
    def setUp(self) -> None:
        self.offline = OFFLINE.read_text(encoding="utf-8")
        self.policy = strict_json_loads(POLICY.read_text(encoding="utf-8"))
        if not isinstance(self.policy, dict):
            raise AssertionError("station data policy fixture must be an object")

    def test_documented_policy_matches_the_code_and_the_rendered_block(self) -> None:
        self.assertEqual([], station_policy_code_issues(ROOT, self.policy))
        self.assertEqual(self.policy, parse_station_data_policy_block(self.offline))

    def test_documented_values_that_differ_from_the_code_are_rejected(self) -> None:
        mutations = (
            (("retry", "maxRetries"), 2),
            (("retry", "maxRetries"), True),
            (("retry", "delayMs"), 0),
            (("retry", "retryableReasons"), ["Timeout"]),
            (("retry", "nonRetryableReasons"), ["InvalidPayload"]),
            (("retry", "retryableHttpStatuses"), [404, 408, 429]),
            (("retry", "retryableHttpRanges"), [{"minInclusive": 500, "maxInclusive": 503}]),
            (("retry", "unlistedHttpRetryable"), True),
            (("freshness", "fresh", "operator"), "<"),
            (("freshness", "stale", "ageMs"), 600000),
            (("freshness", "firstStaleAgeMs"), 300000),
            (("schema", "currentVersion"), 4),
            (("schema", "supportedMigrationStarts"), [1, 2, 3]),
            (("schema", "exportedVersions"), [{"version": 5}]),
        )
        for path, value in mutations:
            with self.subTest(path=path, value=value):
                issues = station_policy_code_issues(ROOT, changed(self.policy, path, value))
                self.assertTrue(any(f"{path[0]}.{path[1]} differs from the code" in issue for issue in issues), issues)

    def test_code_changes_without_a_document_change_are_rejected(self) -> None:
        changes = (
            (RETRY_POLICY_SOURCE, "RETRY_DELAY_MS = 500L", "RETRY_DELAY_MS = 750L", "retry.delayMs"),
            (RETRY_POLICY_SOURCE, "statusCode == 429", "statusCode == 425", "retry.retryableHttpStatuses"),
            (RETRY_POLICY_SOURCE, "500..599", "500..504", "retry.retryableHttpRanges"),
            (CACHE_POLICY_SOURCE, "Duration.ofMinutes(5)", "Duration.ofMinutes(10)", "freshness.stale"),
            (CACHE_POLICY_SOURCE, "now) > staleAfter", "now) >= staleAfter", "freshness.fresh"),
            (DATABASE_SOURCE, "version = 5", "version = 6", "schema.currentVersion"),
            (CACHE_POLICY_SOURCE, "Duration.ofMinutes(5)", "Duration.ofDays(5)", "value not readable: Duration.ofDays"),
            (RETRY_POLICY_SOURCE, "408 ||", "408 &&", "value not readable: retryable HTTP statuses"),
            (CACHE_POLICY_SOURCE, "staleAfter: Duration = ", "staleAfter: Duration? = ", "value not found: stale age"),
        )
        for source, old, new, expected in changes:
            with self.subTest(expected=expected), tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                for path in (RETRY_POLICY_SOURCE, CACHE_POLICY_SOURCE, DATABASE_SOURCE):
                    (root / path).parent.mkdir(parents=True, exist_ok=True)
                    shutil.copy(ROOT / path, root / path)
                shutil.copytree(ROOT / DATABASE_SCHEMAS, root / DATABASE_SCHEMAS)
                text = (root / source).read_text(encoding="utf-8")
                self.assertIn(old, text)
                (root / source).write_text(text.replace(old, new), encoding="utf-8")
                self.assertIn(expected, "\n".join(station_policy_code_issues(root, self.policy)))

    def test_duplicate_json_keys_are_rejected_in_source_and_block(self) -> None:
        duplicate = '{"schemaVersion": 1, "schemaVersion": 1}'
        with self.assertRaisesRegex(ValueError, "duplicate JSON key"):
            strict_json_loads(duplicate)

        duplicate_block = (
            self.offline[: self.offline.index(STATION_DATA_POLICY_START)]
            + STATION_DATA_POLICY_START
            + "\n```json\n"
            + duplicate
            + "\n```\n"
            + STATION_DATA_POLICY_END
        )
        with self.assertRaisesRegex(AssertionError, "duplicate JSON key"):
            parse_station_data_policy_block(duplicate_block)

    def test_owner_and_catalog_source_are_unique(self) -> None:
        entries, catalog_issues = load_catalog(ROOT)
        self.assertEqual([], catalog_issues)
        texts = {
            entry["path"]: (ROOT / entry["path"]).read_text(encoding="utf-8")
            for entry in entries
            if isinstance(entry.get("path"), str) and entry["path"].endswith(".md")
        }
        self.assertEqual([], station_data_policy_issues(ROOT, entries, texts))

        missing_heading = dict(texts)
        missing_heading[STATION_DATA_POLICY_OWNER] = missing_heading[STATION_DATA_POLICY_OWNER].replace(
            "## 마이그레이션 검증 기록", "## Old record",
        )
        self.assertTrue(any(
            "migration verification owner heading missing" in issue
            for issue in station_data_policy_issues(ROOT, entries, missing_heading)
        ))

        duplicate_texts = dict(texts)
        duplicate_texts["docs/architecture.md"] += (
            "\n" + STATION_DATA_POLICY_START + "\n" + STATION_DATA_POLICY_END + "\n"
        )
        duplicate_issues = station_data_policy_issues(ROOT, entries, duplicate_texts)
        self.assertTrue(any("block owner must be exactly" in issue for issue in duplicate_issues))

        duplicate_entries = copy.deepcopy(entries)
        architecture = next(entry for entry in duplicate_entries if entry["path"] == "docs/architecture.md")
        architecture["sources"].append(STATION_DATA_POLICY_PATH)
        catalog_owner_issues = station_data_policy_issues(ROOT, duplicate_entries, texts)
        self.assertTrue(any("catalog owner must be exactly" in issue for issue in catalog_owner_issues))

        duplicate_in_owner = copy.deepcopy(entries)
        offline = next(entry for entry in duplicate_in_owner if entry["path"] == STATION_DATA_POLICY_OWNER)
        offline["sources"].append(STATION_DATA_POLICY_PATH)
        duplicate_source_issues = station_data_policy_issues(ROOT, duplicate_in_owner, texts)
        self.assertTrue(any("catalog owner must be exactly" in issue for issue in duplicate_source_issues))

    def test_cataloged_policy_consumers_match_manifest(self) -> None:
        entries, catalog_issues = load_catalog(ROOT)
        self.assertEqual([], catalog_issues)
        texts = {
            entry["path"]: (ROOT / entry["path"]).read_text(encoding="utf-8")
            for entry in entries
            if isinstance(entry.get("path"), str) and entry["path"].endswith(".md")
        }
        _, manifest_issues = load_station_data_policy_consumers(ROOT)
        self.assertEqual([], manifest_issues)
        self.assertEqual([], station_policy_reference_issues(ROOT, entries, texts))


if __name__ == "__main__":
    unittest.main()

from __future__ import annotations

import hashlib
import json
import os
import re
from pathlib import Path
from typing import Any, Iterable, Mapping
from urllib.parse import urlsplit


HEX64 = re.compile(r"^[0-9a-f]{64}$")
HEX40 = re.compile(r"^[0-9a-f]{40}$")
PROTECTED_OPTION_ENVIRONMENT = (
    "GRADLE_OPTS",
    "JAVA_OPTS",
    "JAVA_TOOL_OPTIONS",
    "JDK_JAVA_OPTIONS",
    "_JAVA_OPTIONS",
)
TOP_LEVEL_KEYS = {
    "actions",
    "android",
    "codecovCli",
    "configurationCacheChecks",
    "evidence",
    "gradleWrapper",
    "jdks",
    "reproducibleArtifact",
    "runner",
    "schemaVersion",
}

class BuildInputError(ValueError):
    """A checked build-input contract is malformed or does not match the repository."""


def _reject_duplicate_keys(pairs: list[tuple[str, Any]]) -> dict[str, Any]:
    result: dict[str, Any] = {}
    for key, value in pairs:
        if key in result:
            raise BuildInputError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


def canonical_json_bytes(value: Any) -> bytes:
    return (
        json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(",", ":")) + "\n"
    ).encode("utf-8")


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _require_keys(value: Any, expected: set[str], context: str) -> dict[str, Any]:
    if not isinstance(value, dict):
        raise BuildInputError(f"{context} must be an object")
    actual = set(value)
    if actual != expected:
        missing = sorted(expected - actual)
        unknown = sorted(actual - expected)
        details = []
        if missing:
            details.append(f"missing keys {missing}")
        if unknown:
            details.append(f"unknown keys {unknown}")
        raise BuildInputError(f"{context}: {'; '.join(details)}")
    return value


def _require_https(value: Any, context: str) -> str:
    if not isinstance(value, str):
        raise BuildInputError(f"{context} must be a string")
    parsed = urlsplit(value)
    if (
        parsed.scheme != "https"
        or not parsed.hostname
        or parsed.username is not None
        or parsed.password is not None
        or parsed.query
        or parsed.fragment
    ):
        raise BuildInputError(f"{context} must be a canonical HTTPS URL without userinfo/query/fragment")
    return value


def _require_sha256(value: Any, context: str) -> str:
    if not isinstance(value, str) or HEX64.fullmatch(value) is None:
        raise BuildInputError(f"{context} must be a lowercase SHA-256")
    return value


def _require_relative_path(value: Any, context: str) -> str:
    if not isinstance(value, str) or not value:
        raise BuildInputError(f"{context} must be a repository-relative path")
    path = Path(value)
    if path.is_absolute() or ".." in path.parts or value.startswith("~"):
        raise BuildInputError(f"{context} must be a repository-relative path")
    return path.as_posix()


def _require_sorted_unique(values: Any, context: str, *, key=None) -> list[Any]:
    if not isinstance(values, list):
        raise BuildInputError(f"{context} must be an array")
    ordered = sorted(values, key=key)
    if values != ordered:
        raise BuildInputError(f"{context} must be sorted")
    identities = [key(value) if key else canonical_json_bytes(value) for value in values]
    if len(identities) != len(set(identities)):
        raise BuildInputError(f"{context} must not contain duplicates")
    return values


def load_policy(path: Path, *, root: Path) -> dict[str, Any]:
    try:
        raw = path.read_bytes()
        text = raw.decode("utf-8")
    except (OSError, UnicodeDecodeError) as error:
        raise BuildInputError(f"policy is not readable UTF-8: {error}") from error
    try:
        value = json.loads(text, object_pairs_hook=_reject_duplicate_keys)
    except (json.JSONDecodeError, BuildInputError) as error:
        if isinstance(error, BuildInputError):
            raise
        raise BuildInputError(f"policy JSON is malformed: {error}") from error
    policy = _require_keys(value, TOP_LEVEL_KEYS, "policy")
    if raw != canonical_json_bytes(policy):
        raise BuildInputError("policy must use canonical JSON with one trailing newline")
    if type(policy["schemaVersion"]) is not int or policy["schemaVersion"] != 1:
        raise BuildInputError("schemaVersion must be integer 1")

    wrapper = _require_keys(
        policy["gradleWrapper"],
        {
            "distributionSha256",
            "distributionUrl",
            "networkTimeout",
            "retries",
            "retryBackOffMs",
            "validateDistributionUrl",
            "version",
            "wrapperJarPath",
            "wrapperJarSha256",
        },
        "gradleWrapper",
    )
    _require_https(wrapper["distributionUrl"], "gradleWrapper.distributionUrl")
    _require_sha256(wrapper["distributionSha256"], "gradleWrapper.distributionSha256")
    _require_sha256(wrapper["wrapperJarSha256"], "gradleWrapper.wrapperJarSha256")
    _require_relative_path(wrapper["wrapperJarPath"], "gradleWrapper.wrapperJarPath")
    if (
        wrapper["version"] != "9.6.1"
        or wrapper["networkTimeout"] != 10000
        or wrapper["retries"] != 0
        or wrapper["retryBackOffMs"] != 500
        or wrapper["validateDistributionUrl"] is not True
    ):
        raise BuildInputError("Gradle wrapper policy drift")

    configuration_cache_checks = policy["configurationCacheChecks"]
    if not isinstance(configuration_cache_checks, list) or not configuration_cache_checks:
        raise BuildInputError("configurationCacheChecks must be nonempty")
    for index, argv in enumerate(configuration_cache_checks):
        if not isinstance(argv, list) or not argv or argv[0] != "./gradlew" or any(not isinstance(item, str) or not item for item in argv):
            raise BuildInputError(f"configurationCacheChecks[{index}] must be a literal wrapper argv")

    android = _require_keys(
        policy["android"],
        {
            "buildTools",
            "compileSdk",
            "minSdk",
            "packages",
            "requiredPackages",
            "targetSdk",
        },
        "android",
    )
    if (android["compileSdk"], android["minSdk"], android["targetSdk"], android["buildTools"]) != (37, 24, 36, "36.0.0"):
        raise BuildInputError("Android catalog/effective SDK contract drift")
    packages = _require_sorted_unique(
        android["packages"],
        "android.packages",
        key=lambda row: row.get("coordinate", "") if isinstance(row, dict) else "",
    )
    expected_coordinates = {
        "build-tools;36.0.0",
        "cmdline-tools;latest",
        "emulator",
        "platform-tools",
        "platforms;android-37.0",
        "system-images;android-24;google_apis;x86_64",
        "system-images;android-28;default;x86_64",
        "system-images;android-36;google_apis;x86_64",
    }
    if {row.get("coordinate") for row in packages if isinstance(row, dict)} != expected_coordinates:
        raise BuildInputError("Android package coordinate inventory drift")
    command_line_package = next(
        row for row in packages if isinstance(row, dict) and row.get("coordinate") == "cmdline-tools;latest"
    )
    if command_line_package != {
        "coordinate": "cmdline-tools;latest",
        "revision": "NOT RUN",
        "runtimeEvidence": "NOT RUN",
    }:
        raise BuildInputError("Android command-line tools package policy drift")
    platform_package = next(
        row for row in packages if isinstance(row, dict) and row.get("coordinate") == "platforms;android-37.0"
    )
    if platform_package != {
        "coordinate": "platforms;android-37.0",
        "revision": "2",
        "runtimeEvidence": "NOT RUN",
    }:
        raise BuildInputError("Android platform package policy drift")
    logical = {
        row["coordinate"]: row.get("logicalIdentity")
        for row in packages
        if isinstance(row, dict) and "logicalIdentity" in row
    }
    if logical != {
        "system-images;android-24;google_apis;x86_64": "system-images;android-24;google_apis;x86_64",
        "system-images;android-28;default;x86_64": "system-images;android-28;aosp;x86_64",
        "system-images;android-36;google_apis;x86_64": "system-images;android-36;google;x86_64",
    }:
        raise BuildInputError("Task-8 logical-to-installed system-image mapping drift")
    required_packages = _require_sorted_unique(
        android["requiredPackages"],
        "android.requiredPackages",
        key=lambda row: row.get("coordinate", "") if isinstance(row, dict) else "",
    )
    if required_packages != [
        {"coordinate": "build-tools;36.0.0", "revision": "36.0.0"},
        {"coordinate": "platform-tools", "revision": "NOT RUN"},
        {"coordinate": "platforms;android-37.0", "revision": "2"},
    ]:
        raise BuildInputError("Android build-required package inventory drift")
    runner = policy["runner"]
    if runner != {
        "architecture": "x64",
        "label": "ubuntu-24.04",
        "mutableHostedImage": True,
        "os": "Linux",
    }:
        raise BuildInputError("runner must retain the explicit mutable ubuntu-24.04 Linux x64 boundary")

    reproducible = _require_keys(
        policy["reproducibleArtifact"],
        {
            "artifactName",
            "buildCache",
            "configurationCache",
            "gradleHomes",
            "outputGlob",
            "outputIdentity",
            "receiptPath",
            "receiptSchemaVersion",
            "requiredCardinality",
            "signingSecretsAllowed",
            "sourceCopies",
            "task",
            "unsigned",
        },
        "reproducibleArtifact",
    )
    if reproducible != {
        "artifactName": "reproducible-prod-release-receipt-{sourceSha}",
        "buildCache": False,
        "configurationCache": False,
        "gradleHomes": 2,
        "outputGlob": "app/build/outputs/apk/prod/release/*.apk",
        "outputIdentity": "prod-release-unsigned.apk",
        "receiptPath": "build/reports/build-inputs/reproducible-prod-release-receipt.json",
        "receiptSchemaVersion": 1,
        "requiredCardinality": 1,
        "signingSecretsAllowed": False,
        "sourceCopies": 2,
        "task": ":app:assembleProdRelease",
        "unsigned": True,
    }:
        raise BuildInputError("reproducible unsigned APK policy drift")

    for role in ("compile", "runtime"):
        record = policy["jdks"].get(role) if isinstance(policy["jdks"], dict) else None
        if not isinstance(record, dict):
            raise BuildInputError(f"jdks.{role} is missing")
        _require_keys(
            record,
            {
                "architecture",
                "archiveRoot",
                "archiveSha256",
                "archiveSize",
                "archiveUrl",
                "checksumUrl",
                "filename",
                "major",
                "os",
                "packageType",
                "releaseAssetRedirect",
                "vendor",
                "version",
                "vm",
            },
            f"jdks.{role}",
        )
        for field in ("archiveSha256", "archiveUrl", "checksumUrl"):
            if field.endswith("Sha256"):
                _require_sha256(record.get(field), f"jdks.{role}.{field}")
            else:
                _require_https(record.get(field), f"jdks.{role}.{field}")
        if type(record.get("archiveSize")) is not int or record["archiveSize"] <= 0:
            raise BuildInputError(f"jdks.{role}.archiveSize must be a positive integer")
        if record.get("vendor") != "Eclipse Temurin" or record.get("os") != "Linux" or record.get("architecture") != "x64" or record.get("packageType") != "JDK" or record.get("vm") != "HotSpot":
            raise BuildInputError(f"jdks.{role} identity drift")
        exact = {
            "compile": {
                "archiveRoot": "jdk-17.0.20+8",
                "archiveSha256": "be7668bc030d578b83d6d5ef9221d6d6729bbbca8cf94a7d52e16ac68b5a5a35",
                "archiveSize": 193273593,
                "archiveUrl": "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.20%2B8/OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                "checksumUrl": "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.20%2B8/OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz.sha256.txt",
                "finalPath": "/github-production-release-asset/372925194/fa1e0dc6-b748-4eaf-8e2d-0c47f9a31ffa",
                "filename": "OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                "major": 17,
                "version": "17.0.20+8",
            },
            "runtime": {
                "archiveRoot": "jdk-21.0.12.1+1",
                "archiveSha256": "ce79869e1307ed8ee1e2baa86a412b1eb5b75d10a01006d788a6f968bcfaee94",
                "archiveSize": 207473347,
                "archiveUrl": "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.12.1%2B1/OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                "checksumUrl": "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.12.1%2B1/OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz.sha256.txt",
                "finalPath": "/github-production-release-asset/602574963/be5ef440-7bad-40e3-9188-9e7648842040",
                "filename": "OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                "major": 21,
                "version": "21.0.12.1+1",
            },
        }[role]
        for field, expected in exact.items():
            if field == "finalPath":
                continue
            if record.get(field) != expected:
                raise BuildInputError(f"jdks.{role}.{field} must equal the reviewed exact identity")
        filename = exact["filename"]
        redirect = _require_keys(
            record.get("releaseAssetRedirect"),
            {
                "finalHeaders",
                "finalHost",
                "finalPath",
                "finalStatus",
                "fixedQueryValues",
                "initialStatus",
                "initialUrl",
                "jwtLength",
                "queryKeys",
                "redirectCount",
                "signatureLength",
                "timestampKeys",
                "uuidKeys",
            },
            f"jdks.{role}.releaseAssetRedirect",
        )
        expected_redirect = {
            "finalHeaders": {
                "acceptRanges": "bytes",
                "contentLength": exact["archiveSize"],
                "contentType": "application/octet-stream",
            },
            "finalHost": "release-assets.githubusercontent.com",
            "finalPath": exact["finalPath"],
            "finalStatus": 200,
            "fixedQueryValues": {
                "response-content-disposition": f"attachment; filename={filename}",
                "response-content-type": "application/octet-stream",
                "rscd": f"attachment; filename={filename}",
                "rsct": "application/octet-stream",
                "sks": "b",
                "skv": "2018-11-09",
                "sp": "r",
                "spr": "https",
                "sr": "b",
                "sv": "2018-11-09",
            },
            "initialStatus": 302,
            "initialUrl": exact["archiveUrl"],
            "jwtLength": 303,
            "queryKeys": [
                "jwt", "response-content-disposition", "response-content-type", "rscd", "rsct",
                "se", "sig", "ske", "skoid", "sks", "skt", "sktid", "skv", "sp", "spr",
                "sr", "sv",
            ],
            "redirectCount": 1,
            "signatureLength": 44,
            "timestampKeys": ["skt", "se", "ske"],
            "uuidKeys": ["skoid", "sktid"],
        }
        if redirect != expected_redirect:
            raise BuildInputError(f"jdks.{role}.releaseAssetRedirect must equal the reviewed exact contract")

    actions = _require_keys(policy["actions"], {"transitiveUses", "workflowUses"}, "actions")
    action_keys = {
        "annotatedTag",
        "commit",
        "kind",
        "manifestPath",
        "manifestSha256",
        "officialRepositoryUrl",
        "owner",
        "parentChains",
        "path",
        "peeledCommit",
        "repository",
        "sourceTag",
    }
    action_identity = lambda row: (
        row.get("owner", ""), row.get("repository", ""), row.get("path", "")
    ) if isinstance(row, dict) else ("", "", "")
    seen_actions: set[tuple[str, str, str]] = set()
    for section in ("workflowUses", "transitiveUses"):
        rows = _require_sorted_unique(actions[section], f"actions.{section}", key=action_identity)
        for index, row in enumerate(rows):
            row = _require_keys(row, action_keys, f"actions.{section}[{index}]")
            identity = action_identity(row)
            if identity in seen_actions:
                raise BuildInputError(f"duplicate action identity across closure: {identity}")
            seen_actions.add(identity)
            if HEX40.fullmatch(str(row["commit"])) is None or row["peeledCommit"] != row["commit"]:
                raise BuildInputError(f"actions.{section}[{index}] commit identity is invalid")
            _require_https(row["officialRepositoryUrl"], f"actions.{section}[{index}].officialRepositoryUrl")
            expected_url = f"https://github.com/{row['owner']}/{row['repository']}"
            if row["officialRepositoryUrl"] != expected_url:
                raise BuildInputError(f"actions.{section}[{index}] official repository URL drift")
            _require_relative_path(row["manifestPath"], f"actions.{section}[{index}].manifestPath")
            _require_sha256(row["manifestSha256"], f"actions.{section}[{index}].manifestSha256")
            if row["kind"] not in {"node24", "composite"}:
                raise BuildInputError(f"actions.{section}[{index}] kind is unsupported")
            if not isinstance(row["parentChains"], list):
                raise BuildInputError(f"actions.{section}[{index}] parentChains must be an array")
    if len(seen_actions) != 6:
        raise BuildInputError("action closure must contain the reviewed six identities")

    return policy


def verify_wrapper(root: Path, policy: Mapping[str, Any]) -> None:
    wrapper = policy["gradleWrapper"]
    properties_path = root / "gradle/wrapper/gradle-wrapper.properties"
    properties: dict[str, str] = {}
    for line in properties_path.read_text(encoding="utf-8").splitlines():
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            properties[key] = value.replace("\\:", ":")
    expected = {
        "distributionSha256Sum": wrapper["distributionSha256"],
        "distributionUrl": wrapper["distributionUrl"],
        "networkTimeout": str(wrapper["networkTimeout"]),
        "retries": str(wrapper["retries"]),
        "retryBackOffMs": str(wrapper["retryBackOffMs"]),
        "validateDistributionUrl": "true",
    }
    for key, value in expected.items():
        if properties.get(key) != value:
            raise BuildInputError(f"Gradle wrapper property mismatch: {key}")
    jar = root / wrapper["wrapperJarPath"]
    actual = sha256_file(jar)
    if actual != wrapper["wrapperJarSha256"]:
        raise BuildInputError("Gradle wrapper JAR SHA-256 mismatch")


def validate_protected_environment(
    environment: Mapping[str, str],
    *,
    compile_home: str,
    runtime_home: str,
    gradle_home: str,
) -> None:
    for name in PROTECTED_OPTION_ENVIRONMENT:
        if environment.get(name):
            raise BuildInputError(f"protected environment must be empty: {name}")
    for name, value in environment.items():
        if name.startswith("ORG_GRADLE_PROJECT_") and value:
            raise BuildInputError(f"protected environment must be empty: {name}")
    expected = {
        "JAVA_HOME": runtime_home,
        "JAVA_HOME_17_X64": compile_home,
        "JAVA_HOME_21_X64": runtime_home,
        "GRADLE_USER_HOME": gradle_home,
    }
    for name, value in expected.items():
        if environment.get(name) != value:
            raise BuildInputError(f"protected environment mismatch: {name}")
    path_entries = environment.get("PATH", "").split(os.pathsep)
    if not path_entries or Path(path_entries[0]) != Path(runtime_home) / "bin":
        raise BuildInputError("protected environment mismatch: PATH must start with runtime bin")


def _contains_init_script(argv: list[str]) -> bool:
    for token in argv:
        if token in {"-" + "I", "--init-" + "script"} or token.startswith("-" + "I") or token.startswith("--init-" + "script="):
            return True
    return False


def validate_gradle_arguments(argv: Iterable[str]) -> None:
    values = list(argv)
    if not values or Path(values[0]).name != "gradlew":
        raise BuildInputError("governed Gradle argv must start with the checked wrapper")
    if _contains_init_script(values):
        raise BuildInputError("governed Gradle argv may not contain an init script")
    required = {
        "-Dorg.gradle.java.installations.auto-detect=false",
        "-Dorg.gradle.java.installations.auto-download=false",
    }
    if not required.issubset(values) or not any(token.startswith("-Dorg.gradle.java.installations.paths=") for token in values):
        raise BuildInputError("governed Gradle argv must seal toolchain discovery")


_ACTIVE_SOURCE_SUFFIXES = {
    ".gradle",
    ".groovy",
    ".java",
    ".kts",
    ".kt",
    ".properties",
    ".py",
    ".sh",
    ".toml",
    ".yaml",
    ".yml",
}
_EXCLUDED_SOURCE_PARTS = {
    ".codex",
    ".git",
    ".gradle",
    "build",
    "fixtures",
    "testFixtures",
    "tests",
}


def _active_source_paths(root: Path) -> list[Path]:
    paths: list[Path] = []
    for path in root.rglob("*"):
        if not path.is_file() or path.is_symlink():
            continue
        relative = path.relative_to(root)
        if any(part in _EXCLUDED_SOURCE_PARTS for part in relative.parts[:-1]):
            continue
        if path.name in {"gradlew", "gradlew.bat"} or path.suffix in _ACTIVE_SOURCE_SUFFIXES:
            paths.append(path)
    return sorted(paths)


def _without_comment_only_lines(text: str) -> str:
    output: list[str] = []
    block = False
    for line in text.splitlines(keepends=True):
        stripped = line.lstrip()
        if block:
            if "*/" in stripped:
                block = False
            output.append("\n" if line.endswith("\n") else "")
            continue
        if stripped.startswith("/*"):
            block = "*/" not in stripped
            output.append("\n" if line.endswith("\n") else "")
            continue
        if stripped.startswith(("#", "//", "@rem")):
            output.append("\n" if line.endswith("\n") else "")
            continue
        output.append(line)
    return "".join(output)


_QUOTED_LITERAL = re.compile(
    r"(?P<quote>['\"])(?P<value>(?:\\.|(?!(?P=quote))[^\\\r\n])*)(?P=quote)",
)
_DYNAMIC_SELECTOR = re.compile(
    r"(?:\+|SNAPSHOT|latest|[\[\](,)\s][0-9]+\.[0-9]+)",
    re.IGNORECASE,
)


def scan_dynamic_dependency_selectors(root: Path) -> list[str]:
    issues: list[str] = []
    candidates = [
        path
        for path in _active_source_paths(root)
        if path.name.endswith((".gradle", ".gradle.kts", ".versions.toml"))
        or path.name == "libs.versions.toml"
    ]
    for path in candidates:
        text = path.read_text(encoding="utf-8")
        for match in _QUOTED_LITERAL.finditer(_without_comment_only_lines(text)):
            value = match.group("value")
            if value.startswith(("https://", "http://")) or _DYNAMIC_SELECTOR.search(value) is None:
                continue
            line = text.count("\n", 0, match.start()) + 1
            issues.append(
                f"{path.relative_to(root).as_posix()}:{line}: dynamic dependency selector: {value}",
            )
    return issues

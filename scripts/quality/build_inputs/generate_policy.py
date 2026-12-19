#!/usr/bin/env python3
"""Generate the build-input policy from reviewed constants."""

from __future__ import annotations

import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[3]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from scripts.quality.build_inputs.contracts import canonical_json_bytes  # noqa: E402


OUTPUT = ROOT / "config/quality/build-inputs.json"


def action(
    owner: str,
    repository: str,
    path: str,
    commit: str,
    source_tag: str,
    manifest_path: str,
    manifest_sha256: str,
    kind: str,
    annotated_tag: bool = False,
) -> dict[str, object]:
    return {
        "annotatedTag": annotated_tag,
        "commit": commit,
        "kind": kind,
        "manifestPath": manifest_path,
        "manifestSha256": manifest_sha256,
        "officialRepositoryUrl": f"https://github.com/{owner}/{repository}",
        "owner": owner,
        "parentChains": [],
        "path": path,
        "peeledCommit": commit,
        "repository": repository,
        "sourceTag": source_tag,
    }


def github_release_redirect(
    *,
    initial_url: str,
    filename: str,
    final_path: str,
    archive_size: int,
) -> dict[str, object]:
    return {
        "finalHeaders": {
            "acceptRanges": "bytes",
            "contentLength": archive_size,
            "contentType": "application/octet-stream",
        },
        "finalHost": "release-assets.githubusercontent.com",
        "finalPath": final_path,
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
        "initialUrl": initial_url,
        "jwtLength": 303,
        "queryKeys": [
            "jwt",
            "response-content-disposition",
            "response-content-type",
            "rscd",
            "rsct",
            "se",
            "sig",
            "ske",
            "skoid",
            "sks",
            "skt",
            "sktid",
            "skv",
            "sp",
            "spr",
            "sr",
            "sv",
        ],
        "redirectCount": 1,
        "signatureLength": 44,
        "timestampKeys": ["skt", "se", "ske"],
        "uuidKeys": ["skoid", "sktid"],
    }


def policy() -> dict[str, object]:
    actions = [
        action("actions", "checkout", "", "3d3c42e5aac5ba805825da76410c181273ba90b1", "v7", "action.yml", "d59219cb79590abdb877deaa14e3b65a00c05318bf5a6f3b989b9162b5d08c35", "node24"),
        action("actions", "download-artifact", "", "9000827ccba6bdab643e8b6fd33ac0654aef8333", "v8", "action.yml", "e98559b7a31ba31be4709f20d22102dc2737fa630f69a339eb89981151e505fe", "node24"),
        action("actions", "upload-artifact", "", "cf430e030ddbb5b0abf93d22962f4752f3646cd9", "v7", "action.yml", "c5979822866a72362e609844b6ebe77d4b7e759af68cc1c2c425dcf51481fab4", "node24"),
        action("codecov", "codecov-action", "", "303a32d7a59b442fa8d48b6a1cc6825c09c847a5", "v7", "action.yml", "d7b9f940d006bf3096bcda6f763aef0df89f9d8dd09768e35b37b4ad68d678cc", "composite", annotated_tag=True),
        action("gradle", "actions", "setup-gradle", "9c971963bec38e04b3d30dcc455b5382be2fdbfb", "v6", "setup-gradle/action.yml", "2349387452e549e19d18088c56dbde623896688ec624338cac09c1adfc754f45", "node24"),
    ]
    closure = actions + [
        action("actions", "github-script", "", "ed597411d8f924073f98dfc5c65a23a2325f34cd", "v8", "action.yml", "2155c7b84863afcfe81a73ab8eafcb2c2f304a995cbe282c31617aa847dff1d8", "node24"),
    ]
    closure[-1]["parentChains"] = [
        ["codecov/codecov-action@303a32d7a59b442fa8d48b6a1cc6825c09c847a5"],
    ]
    return {
        "actions": {
            "transitiveUses": sorted(closure[-1:], key=lambda row: (row["owner"], row["repository"], row["path"])),
            "workflowUses": sorted(actions, key=lambda row: (row["owner"], row["repository"], row["path"])),
        },
        "android": {
            "buildTools": "36.0.0",
            "compileSdk": 37,
            "minSdk": 24,
            "packages": [
                {"coordinate": "build-tools;36.0.0", "revision": "36.0.0", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "cmdline-tools;latest", "revision": "NOT RUN", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "emulator", "revision": "NOT RUN", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "platform-tools", "revision": "NOT RUN", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "platforms;android-37.0", "revision": "2", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "system-images;android-24;google_apis;x86_64", "logicalIdentity": "system-images;android-24;google_apis;x86_64", "revision": "27", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "system-images;android-28;default;x86_64", "logicalIdentity": "system-images;android-28;aosp;x86_64", "revision": "4", "runtimeEvidence": "NOT RUN"},
                {"coordinate": "system-images;android-36;google_apis;x86_64", "logicalIdentity": "system-images;android-36;google;x86_64", "revision": "7", "runtimeEvidence": "NOT RUN"},
            ],
            "requiredPackages": [
                {"coordinate": "build-tools;36.0.0", "revision": "36.0.0"},
                {"coordinate": "platform-tools", "revision": "NOT RUN"},
                {"coordinate": "platforms;android-37.0", "revision": "2"},
            ],
            "targetSdk": 36,
        },
        "codecovCli": {
            "architecture": "x64",
            "binarySha256": "ca1d64196d2d34771084afe76ea657d581bf628e31d993ff8e52ea09cc88a56d",
            "binarySize": 10402464,
            "binaryUrl": "https://github.com/codecov/codecov-cli/releases/download/v11.3.1/codecovcli_linux",
            "os": "Linux",
            "version": "11.3.1",
        },
        "configurationCacheChecks": [
            ["./gradlew", "verifyModuleBoundaries", "verifyPublicApiBoundaries"],
            ["./gradlew", ":app:assembleProdRelease"],
        ],
        "evidence": {
            "artifactName": "build-input-evidence-{sourceSha}-{runAttempt}",
            "fieldAllowlist": ["android", "attempt", "evidenceFiles", "gradle", "jdks", "policySha256", "runner", "schemaVersion", "sourceCommit", "wrapper"],
            "receiptPath": "build/reports/build-inputs/build-input-receipt.json",
            "reproducibilityPath": "build/reports/build-inputs/reproducible-build.json",
            "retentionDays": 7,
            "root": "build/reports/build-inputs",
            "schemaVersion": 1,
        },
        "gradleWrapper": {
            "distributionSha256": "9c0f7faeeb306cb14e4279a3e084ca6b596894089a0638e68a07c945a32c9e14",
            "distributionUrl": "https://services.gradle.org/distributions/gradle-9.6.1-bin.zip",
            "networkTimeout": 10000,
            "retries": 0,
            "retryBackOffMs": 500,
            "validateDistributionUrl": True,
            "version": "9.6.1",
            "wrapperJarPath": "gradle/wrapper/gradle-wrapper.jar",
            "wrapperJarSha256": "497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7",
        },
        "jdks": {
            "compile": {
                "architecture": "x64",
                "archiveRoot": "jdk-17.0.20+8",
                "archiveSha256": "be7668bc030d578b83d6d5ef9221d6d6729bbbca8cf94a7d52e16ac68b5a5a35",
                "archiveSize": 193273593,
                "archiveUrl": "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.20%2B8/OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                "checksumUrl": "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.20%2B8/OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz.sha256.txt",
                "filename": "OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                "releaseAssetRedirect": github_release_redirect(
                    initial_url="https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.20%2B8/OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                    filename="OpenJDK17U-jdk_x64_linux_hotspot_17.0.20_8.tar.gz",
                    final_path="/github-production-release-asset/372925194/fa1e0dc6-b748-4eaf-8e2d-0c47f9a31ffa",
                    archive_size=193273593,
                ),
                "major": 17,
                "os": "Linux",
                "packageType": "JDK",
                "vendor": "Eclipse Temurin",
                "version": "17.0.20+8",
                "vm": "HotSpot",
            },
            "runtime": {
                "architecture": "x64",
                "archiveRoot": "jdk-21.0.12.1+1",
                "archiveSha256": "ce79869e1307ed8ee1e2baa86a412b1eb5b75d10a01006d788a6f968bcfaee94",
                "archiveSize": 207473347,
                "archiveUrl": "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.12.1%2B1/OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                "checksumUrl": "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.12.1%2B1/OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz.sha256.txt",
                "filename": "OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                "releaseAssetRedirect": github_release_redirect(
                    initial_url="https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.12.1%2B1/OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                    filename="OpenJDK21U-jdk_x64_linux_hotspot_21.0.12.1_1.tar.gz",
                    final_path="/github-production-release-asset/602574963/be5ef440-7bad-40e3-9188-9e7648842040",
                    archive_size=207473347,
                ),
                "major": 21,
                "os": "Linux",
                "packageType": "JDK",
                "vendor": "Eclipse Temurin",
                "version": "21.0.12.1+1",
                "vm": "HotSpot",
            },
        },
        "reproducibleArtifact": {
            "artifactName": "reproducible-prod-release-receipt-{sourceSha}",
            "buildCache": False,
            "configurationCache": False,
            "gradleHomes": 2,
            "outputGlob": "app/build/outputs/apk/prod/release/*.apk",
            "outputIdentity": "prod-release-unsigned.apk",
            "requiredCardinality": 1,
            "receiptPath": "build/reports/build-inputs/reproducible-prod-release-receipt.json",
            "receiptSchemaVersion": 1,
            "signingSecretsAllowed": False,
            "sourceCopies": 2,
            "task": ":app:assembleProdRelease",
            "unsigned": True,
        },
        "runner": {"architecture": "x64", "label": "ubuntu-24.04", "mutableHostedImage": True, "os": "Linux"},
        "schemaVersion": 1,
    }


def main() -> int:
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_bytes(canonical_json_bytes(policy()))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

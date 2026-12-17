# 배포

GitHub Release에는 설치 가능한 데모 APK와 서명 전 운영 APK를 올린다. Play Store 등록과 운영 앱 서명은 배포자가 별도로 진행한다.

## CI 운영 상태

2026년 12월 18일에 확인한 기본 상태다. 릴리스 검증과 발행을 위해 일시적으로 켠 Android CI는 작업 후 원래 상태로 돌린다. 공개된 버전과 파일은 [GitHub Releases](https://github.com/beyondwin/GasStation/releases)에서 확인한다.

| 워크플로 | 상태 |
| --- | --- |
| Android CI | 수동 중지 (`disabled_manually`) |
| Android Device Evidence | 수동 중지 (`disabled_manually`) |
| Scheduled mutation verification | 수동 중지 (`disabled_manually`) |
| PR checks | 활성 (`active`) |
| Dependabot Updates | 활성 (`active`) |

**Android CI가 중지된 동안에는 `main`과 태그를 푸시해도 검증과 릴리스 발행이 시작되지 않는다.** PR을 열면 [PR checks](../.github/workflows/pr-checks.yml)가 저장소 규칙, 포맷과 모듈 경계, 공개 ABI, 단위 테스트, 화면 이미지만 검사한다. 원격 설정은 바뀔 수 있으니 배포 전에 아래 명령으로 확인한다. 워크플로는 별도 요청이 있을 때만 다시 켠다.

```bash
gh workflow list --all --json name,path,state
```

## 경계

[Android CI](../.github/workflows/android.yml)가 활성화돼 있을 때 적용되는 절차다.

| 검사 | 일반 PR | 빌드 설정 PR | `main`, `v*` 태그 |
| --- | --- | --- | --- |
| 저장소 규칙(`agent-contracts`), 정적 분석과 ABI(`static-analysis`), 테스트 코드 Lint(`lint-tests`) | ✓ | ✓ | ✓ |
| 단위 테스트와 커버리지(`coverage`), 화면 이미지(`screenshot-tests`) | ✓ | ✓ | ✓ |
| 디버그 앱과 벤치마크 빌드, 기기 테스트 컴파일, Room 스키마(`assemble`) | ✓ | ✓ | ✓ |
| 변이 테스트(`mutation`) | 바뀐 도메인 모듈 | 세 모듈 | 세 모듈 |
| Gradle 규칙 테스트(`convention-tests`) | | ✓ | ✓ |
| 재현 빌드(`build-inputs`) | | ✓ | ✓ |
| 운영 APK 대조(`release-assemble`) | | | ✓ |
| GitHub Release 발행(`release-publish`) | | | 태그에서만 |

`scope` 작업이 바뀐 경로를 보고 빌드 설정 PR인지 정한다. `.github`, `build-logic`, `gradle`, `*.gradle.kts`, `*.pro`, `scripts/quality`, `config/quality`, `config/robolectric` 중 하나라도 바뀌거나 비교에 실패하면 전부 실행한다. `release-publish`는 위 작업이 모두 성공해야 시작한다. 건너뛰거나 실패한 작업이 있으면 발행하지 않는다. 변경한 줄의 커버리지는 PR과 `main`에서만 검사한다. 태그는 검사를 통과한 `main` 커밋에 붙인다.

기본 토큰에는 읽기 권한만 있다. 태그에서 실행하는 `release-publish`만 `contents: write` 권한을 받는다. 서명 키 저장소, 비밀번호, 서비스 계정 JSON은 저장소 밖에서 관리한다.

## 릴리스 PR 준비

1. `main`에서 릴리스 브랜치를 만든다.
2. `app/build.gradle.kts`의 `versionCode`를 1 올리고 `versionName`을 새 버전으로 바꾼다.
3. [변경 이력](../CHANGELOG.md)의 `Unreleased` 내용을 새 버전으로 옮기고 다음 변경을 위한 빈 `Unreleased` 섹션을 남긴다.
4. `docs/release-notes/YYYY-MM-DD-vX.Y.Z.md`에 릴리스 노트를 작성한다.
5. [README](../README.md)와 [릴리스 노트 목록](release-notes/README.md)에서 버전과 링크를 확인한다.
6. 배포나 검사 절차가 달라졌다면 이 문서와 [검증 매트릭스](verification-matrix.md)를 같은 PR에서 고친다.

## 필수 검증

문서와 버전만 바꾼 릴리스 PR에서는 다음 검사를 실행한다.

```bash
git diff --check -- README.md CHANGELOG.md CONTRIBUTING.md app/build.gradle.kts .github/workflows/android.yml docs/deployment.md docs/test-strategy.md docs/verification-matrix.md docs/release-notes/*.md
scripts/agent/tests/check_contracts_test.sh
scripts/agent/check-contracts.sh
scripts/agent/verify.sh release
```

`release`는 서명하지 않은 `prodRelease`를 만든다. `demoDebug`는 `./gradlew :app:assembleDemoDebug`로 따로 빌드한다. 앱 동작, 캐시, 위치, 관심 목록, 시작 처리나 성능 측정 기준이 바뀌었다면 [검증 매트릭스](verification-matrix.md#변경-유형별-추가-확인)에서 추가 검사를 고른다.

## Merge 후 tag

[CI 운영 상태](#ci-운영-상태)를 확인한 뒤 `main`에 반영한 커밋의 `Android CI`가 끝날 때까지 기다린다. **검증에 성공한 커밋에만 태그를 붙인다.** 아래 명령에서 실행 ID와 버전을 실제 값으로 바꾼다.

```bash
git switch main
git pull --ff-only
git rev-parse HEAD
gh run list --workflow android.yml --branch main --limit 5 --json databaseId,headSha,status,conclusion
gh run watch <run-id> --exit-status
```

로컬 `HEAD`와 성공한 실행의 `headSha`가 같은지 확인한다. `gh`를 사용할 수 없으면 GitHub Actions 웹 화면에서 커밋 SHA와 작업별 결과를 확인한다. 실행이 없거나 진행 중이거나 실패했다면 여기서 멈춘다.

```bash
git tag vX.Y.Z
git push origin vX.Y.Z
gh run list --workflow android.yml --branch vX.Y.Z --limit 1
gh run watch <tag-run-id> --exit-status
gh release view vX.Y.Z --json tagName,url,assets
gh release download vX.Y.Z --dir <empty-directory>
(cd <empty-directory> && sha256sum -c SHA256SUMS.txt)
```

태그를 푸시하면 해당 커밋으로 검사를 다시 실행한다. 커버리지 보고서를 만들지 못하거나 허용 범위보다 커버리지가 떨어지면 발행을 중단한다. 변이 테스트도 필수다. 판정 기준은 [품질 기준](runbooks/quality-baselines.md#변이-테스트)에 있다.

발행할 때는 태그가 `v`와 `versionName`을 이은 값과 같아야 한다. `docs/release-notes/*-vX.Y.Z.md`가 정확히 하나 있어야 하며 [두 APK](#android-산출물)가 모두 필요하다. 같은 태그로 다시 실행하면 태그는 그대로 두고 노트를 갱신한 뒤 `--clobber`로 파일을 교체한다.

자동화 도입 전 태그에 릴리스 기록만 추가할 때는 해당 태그의 CI 성공과 노트를 확인하고 `gh release create <tag> --verify-tag --notes-file <note>`를 사용한다.

## Unsigned prod-release build-input prerequisite

1. `build-inputs`가 같은 커밋을 서로 다른 두 작업 디렉터리에서 빌드한다. 서명 전 운영 APK의 크기와 SHA-256이 같아야 한다.
2. `release-assemble`이 해당 커밋의 검증 기록과 APK를 받아 게시할 파일을 대조한다.
3. `release-publish`가 체크섬을 만들기 전에 한 번 더 확인한다. 검증 기록은 CI에만 보관한다.

이 검사는 같은 호스트에서 만든 서명 전 운영 APK만 다룬다. 데모 디버그 APK, 서명한 APK, 서로 다른 운영체제에서의 재현성은 별도 검증이 필요하다. GitHub에서 해당 커밋을 실행한 기록이 없으면 `HOSTED BUILD-INPUT EVIDENCE: NOT RUN`으로 남긴다. 결과가 다를 때는 [빌드 입력과 재현성](runbooks/build-input-provenance.md)을 참고한다.

초기 구현 `12e619b8`과 후속 수정 `4173dd05`의 검토 결과, Linux 사전 점검에서 중단된 기록은 [빌드 속도](build-velocity.md#convention-quality-gate-timing-snapshot)에 있다.

## 기기 진단 workflow와 release 경계

[기기 검증 워크플로](../.github/workflows/device-evidence.yml)는 수동으로만 실행하며 `release-publish`의 선행 조건에 포함되지 않는다. 필수 검사로 바꾸려면 [기기 검증 지침](runbooks/device-verification.md#판정-승격-격리)의 조건을 충족해야 한다. GitHub에서 실행하지 않은 검사는 `HOSTED NOT RUN`으로 기록한다.

## Android 산출물

로컬에서 운영 APK를 빌드하고 파일을 확인한다.

<!-- command-owner: release.assemble -->

```bash
./gradlew :app:assembleProdRelease
ls -l app/build/outputs/apk/prod/release/
```

| GitHub Release 파일 | 용도 |
| --- | --- |
| `GasStation-X.Y.Z-demo-debug.apk` | API 키 없이 설치해 고정 데이터로 앱을 확인한다. |
| `GasStation-X.Y.Z-prod-release-unsigned.apk` | R8로 코드를 축소한 운영 빌드다. 설치·배포하려면 외부 키로 서명해야 한다. |
| `SHA256SUMS.txt` | 두 APK의 파일명과 SHA-256을 담는다. |

세 파일을 같은 폴더에 받은 뒤 그 폴더에서 `sha256sum -c SHA256SUMS.txt`를 실행한다. 운영 APK나 AAB는 Android Studio 또는 별도 배포 작업에서 서명한다.

## 공개 배포 전 보안 gate

배포할 때는 같은 Gradle 속성으로 `./gradlew :app:verifyProdDeployment`를 실행하고 `./gradlew :app:assembleProdRelease -Pgasstation.deployment=true`로 빌드한다. 이 옵션을 쓰면 운영 빌드 과정에서도 직접 연결 키 누락이나 잘못된 HTTPS 프록시 주소를 차단한다. 키의 유효성이나 서버 응답은 별도 확인이 필요하다. `scripts/agent/verify.sh release`는 키 없이도 서명 전 APK를 빌드할 수 있다.

기본 모드인 `gasstation.stationEndpointMode=direct`에서는 앱을 시작할 때 Opinet 키가 필요하다. 개발용 키는 `~/.gradle/gradle.properties`의 `opinet.apikey` 또는 `-Popinet.apikey=<issued-key>`로 전달한다. 운영 빌드에 키를 넘기면 `BuildConfig`에 들어가 APK에서 꺼낼 수 있다.

프록시를 쓰려면 키를 빌드에 넘기지 않고 `-Pgasstation.stationEndpointMode=proxy -Pgasstation.proxyBaseUrl=<https-url>`을 지정한다. 앱은 `BuildConfig`의 `STATION_ENDPOINT_MODE`와 `PROXY_BASE_URL`을 읽는다.

설치 수나 API 사용 비용이 늘거나, 키 오용·할당량 소진·키 교체에 대응해야 하거나, 민감한 데이터나 사용자 식별이 필요해지면 배포 전에 프록시 전환부터 검토한다. 세부 기준은 [보안](security-trade-offs.md)과 [프록시 전환 결정 기록](adr/2026-05-18-backend-proxy-escalation.md)에 있다.

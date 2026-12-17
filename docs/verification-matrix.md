# 검증 매트릭스

변경한 내용에 맞는 검증 명령을 찾을 때 이 문서를 사용한다. 각 테스트가 어떤 오류를 잡는지는 [테스트 전략](test-strategy.md)에 정리했다.

[문서](#문서-변경) · [로컬 검사](#빠른-로컬-확인) · [주변 목록](#station-list-상태-동시성-집중-회귀) · [화면과 설정](#nearby-고밀도-ui-집중-회귀) · [머지 전 검사](#머지-전-권장-회귀-세트) · [기기 테스트](#기기-기반-ui-확인) · [성능 측정](#물리-기기-성능-증거) · [CI](#ci-연결)

## 전제

- Gradle과 Robolectric은 Java 21 이상으로 실행한다. 앱의 JVM 타깃은 17이다.
- `demo`와 `prod` 모두 키 없이 빌드할 수 있다. `prod`를 직접 연결 모드로 실행할 때만 `opinet.apikey`가 필요하다.
- 벤치마크에는 `demo` 데이터를 쓴다.

## 문서 변경

### 1. 이력 문구만 수정한 경우

`docs/history/`, `docs/improvements/`, `docs/compose-metrics/`에 있는 과거 기록의 문구만 고쳤다면 해당 파일의 변경 내역을 확인한다.

```bash
git diff --check -- <changed files>
```

이 경우에는 Gradle을 실행할 필요가 없다. 현재 동작이나 실행 방법을 추가했다면 다음 절도 따른다.

### 2. 현재 동작을 설명하는 문서

앱 코드가 그대로여도 문서의 링크와 명령이 유효한지 확인한다.

```bash
git diff --check
git diff --cached --check
scripts/agent/verify.sh auto
```

일반 문서는 `docs`로 분류한다. `docs/deployment.md`, `docs/release-notes/`, `CHANGELOG.md`는 `docs`와 `release`를 함께 실행한다. `auto`는 기준 브랜치와의 차이, 스테이징한 변경, 작업 트리 변경, 미추적 파일을 합친다. 다른 작업이 섞여 있으면 `scripts/agent/verify.sh auto --dry-run`으로 범위를 먼저 확인한다.

경로, Gradle task, 모듈, CI job을 언급하면 실제 파일과 정의도 확인한다.

```bash
sed -n '1,220p' settings.gradle.kts
find docs -maxdepth 3 -type f | sort
```

API 키, HTTP 통신, 백업, 캐시, 위치, 브랜드 처리 규칙을 설명했다면 아래에서 관련 테스트를 고른다.

```bash
./gradlew \
  :core:model:test \
  :core:network:test \
  :domain:location:test \
  :domain:station:test \
  :core:observability:test \
  :core:database:testDebugUnitTest \
  :core:location:testDebugUnitTest \
  :core:designsystem:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest
```

### 3. README, 릴리스, 성능

실행 결과나 측정값을 인용할 때는 명령을 다시 실행하거나 당시 보고서를 연결한다.

```bash
git diff --check -- README.md CHANGELOG.md CONTRIBUTING.md docs/deployment.md docs/performance.md docs/verification-matrix.md docs/release-notes/*.md
```

- README 명령을 바꿨으면 그 명령이나 더 좁은 관련 명령을 돌린다.
- 데모 절차나 화면 이미지를 바꿨다면 `:app:assembleDemoDebug`를 실행하거나 관련 UI 테스트로 확인한다.
- 배포 절차는 `docs/deployment.md`와 이 문서의 릴리스 절을 같이 본다. 배포 대상은 `./gradlew :app:verifyProdDeployment`로 직접 연결 키 또는 HTTPS 프록시 주소를 확인한다.
- 성능 숫자는 `docs/performance.md`와 이 문서의 물리 기기 성능 증거를 같이 본다.

## 빠른 로컬 확인

변경한 파일에 맞춰 검사를 선택하려면 `scripts/agent/verify.sh auto`를 실행한다. 실행할 명령만 보려면 끝에 `--dry-run`을 붙인다.

<!-- command-owner: verification.fast -->

문서의 링크, 경로, 개발 도구 버전, 모듈 구성을 빠르게 확인할 때는 Gradle 없이 다음 명령을 쓸 수 있다.

```bash
scripts/agent/check-contracts.sh
```

| 검사 범위 | 확인하는 내용 |
| --- | --- |
| `docs` | 문서의 링크와 경로, 개발 도구 버전, 모듈 구성 |
| `design` | 웹 데모와 오프라인 보고서의 링크·이미지, Android 데모 가격과의 일치 |
| `tooling` | 개발 도구와 문서·품질 검사 스크립트, 로컬 훅의 테스트(`scripts/agent/test.sh`) |
| `convention` | 구성 캐시를 끄고 Gradle 공통 설정의 TestKit 전체 실행 |
| `seed` | 데모 생성 도구 단위 테스트와 저장소에 포함된 데이터의 오프라인 검사 |
| `fast` | 주요 단위 테스트와 데모 빌드 |
| `ui` | 디자인 시스템과 기능별 화면 테스트, Roborazzi 이미지 비교, 해당 모듈의 Lint, 포맷과 모듈 의존성 검사 |
| `data` | 모델·도메인·데이터·인프라 테스트, 다섯 모듈의 공개 ABI, 포맷과 모듈 의존성 검사 |
| `room` | Room 스키마 이력과 재생성 결과 비교, 마이그레이션 기기 테스트 컴파일 |
| `app` | 데모 및 운영 앱 테스트와 디버그 빌드, 기기 테스트 컴파일, 벤치마크 빌드, 포맷과 모듈, 테스트 환경 검사 |
| `release` | 머지 전 회귀 검사와 서명하지 않은 `prodRelease` 빌드 |
| `auto` | 변경 파일에 해당하는 검사를 모두 선택 |

Codex와 Claude의 로컬 훅은 Gradle을 실행하지 않는다. 테스트와 빌드는 `scripts/agent/verify.sh <scope>`로 실행한다.

`auto`의 경로별 선택 규칙은 [verify.sh](../scripts/agent/verify.sh)에서 확인할 수 있다.

- `scripts/agent/`, `scripts/docs/`, 로컬 훅 설정을 바꾸면 `tooling`을 실행한다. `scripts/quality/`, `config/quality/`, `.github/actions/setup-build-inputs/`를 바꾸면 `data app release`도 추가한다.
- `build-logic/` 변경에는 `convention app`을, 변이 테스트용 플러그인 변경에는 `data release`까지 실행한다. TestKit은 구성 캐시를 끈 별도 프로세스에서 실행한다.
- `tools/demo-seed/`를 바꾸면 `seed`를, 앱에 포함된 데모 데이터를 바꾸면 `seed app design`을 실행한다. 오피넷에 접속하는 `generateDemoSeed`는 자동 검사에서 제외한다.
- `core/database/`를 바꾸면 `data room`을 실행한다. README, 디자인 자산, 화면 테스트의 기준 이미지를 바꾸면 `design`을 더한다. 앱 아이콘 원본 `mark.svg`를 바꾸면 `app`도 실행한다.

`fast`에 포함되는 Gradle 작업은 다음과 같다.

```bash
./gradlew \
  :core:model:test \
  :core:network:test \
  :domain:location:test \
  :core:observability:test \
  :core:designsystem:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :feature:settings:testDebugUnitTest \
  :app:assembleDemoDebug \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :benchmark:assemble
```

## Station data correctness 집중 회귀

통신 오류와 재시도, 진단 정보, 검색 결과의 일괄 저장, 시간에 따른 캐시 만료, 요청 간 저장 순서, Room 스키마를 함께 변경하거나 문서화할 때 다음 검사를 실행한다.

<!-- command-owner: verification.data -->

```bash
./gradlew \
  :domain:station:test \
  :core:network:test \
  :core:observability:test \
  :core:database:testDebugUnitTest \
  :core:database:compileDebugAndroidTestKotlin \
  :core:database:mergeDebugAndroidTestAssets \
  :core:location:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  verifyModuleBoundaries \
  --warning-mode fail

scripts/agent/verify-room-schemas.sh
for version in 1 2 3 4 5; do
  cmp \
    "core/database/schemas/com.gasstation.core.database.GasStationDatabase/$version.json" \
    "core/database/build/intermediates/assets/debugAndroidTest/mergeDebugAndroidTestAssets/com.gasstation.core.database.GasStationDatabase/$version.json"
done
PYTHONDONTWRITEBYTECODE=1 scripts/agent/test.sh
PYTHONDONTWRITEBYTECODE=1 scripts/agent/verify.sh docs
python3 scripts/docs/validate.py
# 전용 빌드 환경에서는 Gradle 작업 목록도 대조한다.
# python3 scripts/quality/build_inputs/docs_gradle_validation_bridge.py --check-gradle-tasks
git diff --check
```

`verify-room-schemas.sh`는 저장소의 스키마 1–5를 검사하고 임시 디렉터리에 버전 5를 다시 생성해 원본과 바이트 단위로 비교한다. `compileDebugAndroidTestKotlin`은 `MigrationTestHelper`를 쓰는 테스트를 컴파일한다. `mergeDebugAndroidTestAssets`와 `cmp`는 테스트에 포함된 스키마 1–5가 원본과 일치하는지 확인한다. 기기가 없다면 여기까지의 결과와 `connectedDebugAndroidTest`를 실행하지 못한 이유를 따로 기록한다.

브랜치의 마지막 변경까지 반영한 뒤 `scripts/agent/verify.sh auto`를 실행한다. 2GiB 환경에서 벤치마크 병렬 실행 중 메모리 부족이 재현된 경우에만 해당 프로세스의 자원 사용량을 제한해 재시도한다. 저장소의 메모리 설정은 유지한다.

## Kotlin 및 convention 정책

컴파일러와 테스트, Roborazzi의 공통 설정을 바꿨다면 아래 명령으로 모듈 컴파일과 TestKit을 확인한다.

```bash
./gradlew :build-logic:convention:test --no-configuration-cache --warning-mode fail
./gradlew \
  :domain:station:compileKotlin \
  :domain:location:compileKotlin \
  :domain:settings:compileKotlin \
  :core:model:compileKotlin \
  :core:observability:compileKotlin \
  --warning-mode fail
```

같은 작업 트리에서 TestKit과 다른 Gradle 명령을 동시에 실행하지 않는다. TestKit이 `build-logic/convention/build/classes`를 읽는 동안 `verify-room-schemas.sh`가 이 디렉터리를 다시 만들면 테스트가 필요한 클래스를 찾지 못할 수 있다. 스키마 재생성과 앱 검증을 먼저 끝낸다.

[테스트 전략](test-strategy.md#build-input-integrity와-reproducibility-ownership)에 따라 단일 `Test` 작업에서 52개 클래스의 테스트 90건을 5개 프로세스로 실행한다. 내부 Gradle은 `--max-workers=2`를 사용한다. 필터와 재시도는 허용하지 않는다. 기존 27분과 35분 제한을 넘긴 사례가 있어 전체 검사는 구성 캐시를 끄고 최대 50분, 내부 TestKit 모듈의 `Test` 작업은 최대 15분까지 실행한다.

`gasstation.kotlinWarningsAsErrors`는 모듈에 따라 다르게 적용된다.

| 모듈 | 속성 생략 | `false` | `true` |
| --- | --- | --- | --- |
| `domain:*`, `core:model`, `core:observability` | 경고 시 실패 | 경고 시 실패 | 경고 시 실패 |
| 그 밖의 모듈 | 경고만 표시 | 경고만 표시 | 경고 시 실패 |

`gasstation.includeRoborazziInUnitTests`는 일반 단위 테스트에 스크린샷 비교를 포함할지 정한다.

| 실행 경로 | 속성 생략 / `false` | `true` |
| --- | --- | --- |
| 일반 단위 테스트 | `Roborazzi*Test` 제외 | `Roborazzi*Test` 포함 |
| 해당 모듈의 `recordRoborazzi*`, `verifyRoborazzi*`, `compareRoborazzi*`, `verifyAndRecordRoborazzi*` | `Roborazzi*Test` 포함 | `Roborazzi*Test` 포함 |

두 속성 모두 소문자 `true`와 `false`만 받는다. 앞뒤 공백이나 빈 값이 있으면 구성 단계에서 실패한다. 앱·라이브러리·JVM 모듈의 공통 설정은 `Test` 작업을 최대 15분간 한 번만 실행한다.

## Station-list 상태 동시성 집중 회귀

<!-- command-owner: station-state-concurrency -->

위치 요청 순서, 목록 관찰 복구, 마지막 북마크 선택, 명령 대기열, 새로고침 취소, 화면 상태 조합이나 ViewModel의 연결 방식을 바꿨다면 다음 검사를 실행한다.

```bash
./gradlew \
  :domain:station:test \
  :core:database:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  verifyRoborazziDebug \
  verifyModuleBoundaries \
  --warning-mode fail
```

이 명령은 개발 환경에서 코루틴 동시성, Room과 Robolectric, 두 앱의 의존성 연결, 화면 이미지와 모듈 경계를 검사한다. 기기나 에뮬레이터에서는 [기기 기반 UI 확인](#기기-기반-ui-확인)을 별도로 실행한다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

## 데모와 운영 앱 빌드

`demo`, `prod`와 데모 데이터 생성 도구를 함께 확인한다.

```bash
./gradlew \
  :tools:demo-seed:test \
  :tools:demo-seed:verifyDemoSeedAsset \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:assembleDemoDebug \
  :app:assembleProdDebug \
  :benchmark:assemble
```

`verifyDemoSeedAsset`은 API 키와 네트워크 없이 `app/src/demo/assets/demo-station-seed.json`을 검사한다. 반경과 유종의 15가지 조합, 기준 좌표와 버전, 가격 이력의 키·가격·시각, RTO·ETC 예시 주유소를 확인한다. `:tools:demo-seed:test`도 같은 파일을 읽는다. 실제 오피넷 데이터로 교체할 때만 키를 설정하고 `generateDemoSeed`를 별도로 실행한다.

### 런처와 정적 splash 물방울

```bash
./gradlew \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:assembleDemoDebug \
  :app:assembleProdDebug \
  :app:assembleDemoRelease \
  :app:assembleProdRelease \
  --warning-mode fail
```

API 30과 37 에뮬레이터에서 앱을 완전히 종료한 뒤 애니메이션 배율을 기본값과 0배로 바꿔 가며 시작 화면을 녹화한다.

1. `ic_splash_foreground`에 `ic_brand_drop`과 같은 화살표 모양의 물방울과 한글 로고가 보이는지 확인한다. API 37에서도 정적 이미지를 사용한다.
2. 기본 배율에서는 180ms 동안 시작 화면이 사라지고, 애니메이션을 끄면 잔상 없이 바로 사라져야 한다.
3. [API 24](design-assets/drive/evidence/platform/legacy.webp)와 [API 30·37](design-assets/drive/evidence/platform/launcher.webp)의 런처에서 아이콘이 중앙에 있는지, 단색 테마에서도 화살표가 잘리지 않는지 확인한다.

녹화 파일은 `app/build/reports/app-icon-refinement/app-icon-api{30,37}-scale{0,1}.mp4`에 둔다. 같은 이름의 모아보기 이미지와 연속 캡처, `launcher-api30.png`, `launcher-api37.png`, `launcher-api37-themed-home.png`도 함께 보관한다.

시작 시간은 API 37 에뮬레이터를 한 번 부팅한 상태에서 변경 전후를 각각 10회 측정한다. `startupToFirstContent`의 첫 표시와 전체 표시 중앙값 중 하나라도 10% 넘게 느려지면 실패다. [이번 디자인 변경의 측정 결과](design-assets/drive/PROGRESS.md)와 [실기기 측정값](performance.md)은 구분한다.

2026년 7월 28일 이전 아이콘을 비교했을 때 첫 표시는 529.93ms에서 432.01ms, 전체 표시는 721.12ms에서 595.50ms로 줄었다. 같은 부팅 환경에서 얻은 `/tmp/gasstation-app-icon-before.json`과 `/tmp/gasstation-app-icon-after.json`만 판정에 썼다. 호스트 부하와 부팅 환경이 달랐던 첫 측정은 진단용으로만 남겼다.

## Nearby 고밀도 UI 집중 회귀

주변 요약, 필터 선택 창, 가격 이력, 알뜰주유소 그룹 변환, 하단 탭을 바꿨을 때 실행한다.

```bash
./gradlew \
  verifyModuleBoundaries \
  :core:model:test \
  :core:designsystem:testDebugUnitTest \
  :data:settings:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:settings:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:compileDemoDebugAndroidTestKotlin
```

## Settings readiness와 persistence 집중 회귀

DataStore가 저장값을 처음 읽기 전에 검색이 시작되지 않는지 확인한다. 저장이 끝난 뒤에는 주변과 설정에서 같은 값이 보이고, 화면을 다시 만들어도 그 값이 유지돼야 한다.

```bash
./gradlew \
  :core:datastore:testDebugUnitTest \
  :domain:settings:test \
  :data:settings:testDebugUnitTest \
  :feature:settings:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:assembleDemoDebug \
  :app:assembleProdDebug \
  --warning-mode fail
```

연결된 데모 앱에서 `StationPortfolioFlowTest.demoSettingsAndNearby_sharePersistedPreferencesAcrossNavigationAndRecreation`으로 탭 이동과 화면 재생성 뒤의 값을 확인한다. `assembleProdDebug`는 키 없이도 빌드된다. 실제로 오피넷을 조회하려면 별도로 키를 넣고 직접 연결 모드로 실행해야 한다.

## Permission parity와 explicit-action 집중 회귀

`demo`와 `prod`에서 권한이 없을 때 먼저 안내가 표시되는지, 데모는 권한을 받은 뒤에만 고정 좌표를 쓰는지 확인한다. 위치 서비스가 꺼졌을 때는 권한 거부와 다른 안내가 나와야 한다.

```bash
./gradlew \
  :domain:location:test \
  :core:location:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:station-list:verifyRoborazziDebug \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:assembleDemoDebug \
  :app:assembleProdDebug \
  --warning-mode fail
```

연결된 기기나 에뮬레이터에서 아래 테스트를 실행한다. 처음 들어오면 [앱의 위치 안내](design-assets/drive/evidence/walkthrough/02.webp)가 보이고 요청 버튼을 눌러야 [Android 권한 창](design-assets/drive/evidence/walkthrough/03.webp)이 열린다. 거부하면 안내가 남고 허용하면 데모 목록이 보인다. 테스트는 Compose와 UI Automator를 함께 쓰며, Android Test Orchestrator가 각 실행 전에 앱 데이터를 지운다.

```bash
ANDROID_SERIAL=<connected-serial> ./gradlew :app:connectedDemoDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceLane=local-connected \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceAttemptId=local-manual \
  -Pandroid.testInstrumentationRunnerArguments.class=com.gasstation.DemoPermissionFlowTest \
  --warning-mode fail
```

기기를 연결할 수 없다면 로컬 테스트 결과와 기기 검사를 건너뛴 이유를 적는다. 권한을 수동으로 취소한 상황까지 보려면 정확한 위치와 대략적인 위치 권한을 모두 취소하고 앱을 강제 종료한 뒤 다시 연다. 주변 목록 대신 권한 안내가 표시되는지 확인하고 기기와 OS 버전을 기록한다. 이 검사만으로 운영 앱의 오피넷 조회, 제조사별 권한 창, 프로세스 재시작 후 거부 횟수 유지 여부까지 판단할 수는 없다.

## Watchlist 유종과 외부 지도 설정 집중 회귀

관심 목록이 선택한 유종의 캐시와 가격 이력만 사용하고, 가격이 없는 주유소도 유지하는지 확인한다. 기존 카카오맵 설정 변환과 지도별 패키지·URI, 앱이 없을 때의 처리도 검사한다.

```bash
./gradlew \
  :core:model:test \
  :core:datastore:testDebugUnitTest \
  :core:database:testDebugUnitTest \
  :domain:settings:test \
  :domain:station:test \
  :data:settings:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:settings:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  :app:assembleDemoDebug \
  :app:assembleProdDebug \
  --warning-mode fail
```

`StationPortfolioFlowTest`는 `ExternalMapModule`을 테스트용으로 교체한다. 관심 탭에 선택한 유종이 적용되는지, 주변 탭에서 설정한 지도 앱으로 목적지를 보냈는지 기록해 확인한다.

```bash
./gradlew :app:compileDemoDebugAndroidTestKotlin --warning-mode fail
ANDROID_SERIAL=<connected-serial> ./gradlew :app:connectedDemoDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceLane=local-connected \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceAttemptId=local-manual \
  -Pandroid.testInstrumentationRunnerArguments.class=com.gasstation.StationPortfolioFlowTest \
  --warning-mode fail
```

티맵에서 목적지가 실제로 열리는지 확인하려면 먼저 설치 여부를 조회한다.

```bash
ADB="$ANDROID_HOME/platform-tools/adb"
"$ADB" -s <connected-serial> shell pm list packages com.skt.tmap.ku
```

티맵이 없다면 설치하지 않고 실제 목적지 화면은 확인하지 못했다고 기록한다. 단위 테스트로는 지도 앱에서 Play 스토어 앱, 웹 스토어로 이어지는 순서와 패키지·URI를 검사한다. 데모 기기 테스트는 요청만 기록한다. `assembleProdDebug`만으로는 운영 앱에서의 지도 실행이나 오피넷 조회를 확인할 수 없다.

## 화면 이미지 비교

`verifyRoborazziDebug`는 하단 탭, 주변 목록의 주간·야간 화면과 상태별 안내, 반경·유종·브랜드 선택 창, 관심 다섯 행, 설정과 상세 화면을 비교한다. 320dp에서 선택 창이 화면 안에 들어오는지, 글자 크기 200%에서도 가격과 정보가 보이는지는 Compose 접근성 테스트로 확인한다.

기준 이미지를 바꿔야 할 때만 해당 모듈의 `record` 작업을 실행한다. 생성된 이미지를 직접 확인한 다음 같은 모듈에서 `verify`를 실행한다.

```bash
./gradlew \
  :core:designsystem:recordRoborazziDebug \
  :feature:station-list:recordRoborazziDebug \
  :feature:settings:recordRoborazziDebug \
  :feature:watchlist:recordRoborazziDebug

./gradlew \
  :core:designsystem:verifyRoborazziDebug \
  :feature:station-list:verifyRoborazziDebug \
  :feature:settings:verifyRoborazziDebug \
  :feature:watchlist:verifyRoborazziDebug
```

## 머지 전 권장 회귀 세트

공유 값과 주소 표시, 이벤트 기록, 설정 의존성, 가격 재시도와 캐시 정리, 주변 목록의 상태 처리를 여러 모듈에 걸쳐 확인한다.

```bash
./gradlew \
  spotlessCheck lint \
  :core:model:test \
  :core:network:test \
  :domain:location:test \
  :core:observability:test \
  :app:testDemoDebugUnitTest :app:testProdDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :feature:settings:testDebugUnitTest \
  verifyRoborazziDebug \
  coverageXmlReport verifyCoverageReport \
  -Pgasstation.coverageSourceCommit="$(git rev-parse HEAD)" \
  -Pgasstation.coverageEvent=local \
  :app:assembleProdRelease
```

## Android Lint 분리 경로

Android Lint는 앱 코드와 테스트를 포함한 코드로 나눠 실행한다. 두 명령 모두 앱의 두 빌드와 Android 라이브러리를 검사한다. `--continue`는 실패 후에도 다른 검사를 계속해 오류를 모은다. Gradle 경고는 `--warning-mode fail`, Lint 경고는 공통 설정의 `warningsAsErrors=true`로 실패 처리한다.

```bash
# production source: CI static-analysis와 동일
./gradlew \
  spotlessCheck \
  :app:lintDemoDebug \
  :app:lintProdDebug \
  lint \
  verifyModuleBoundaries \
  verifyNoDeprecatedComposeTestApis \
  verifyCiRobolectricRuntime \
  -Pgasstation.lintTestSources=false \
  --warning-mode fail \
  --continue

# unit/instrumented test source 포함: CI lint-tests와 동일
./gradlew \
  :app:lintDemoDebug \
  :app:lintProdDebug \
  lint \
  -Pgasstation.lintTestSources=true \
  --warning-mode fail \
  --continue
```

두 작업은 실패해도 `**/build/reports/lint-results-*`의 XML, 텍스트, HTML, SARIF를 각각 `lint-production-reports`와 `lint-test-source-reports`로 올리도록 설정돼 있다. JVM 전용 모듈과 `benchmark`는 이 검사 범위에서 빠진다.

## 선택 검사

테스트 코드까지 Lint로 검사하려면 `-Pgasstation.lintTestSources=true`를 지정한다. 값은 `true` 또는 `false`만 허용한다.

일반 단위 테스트에서는 Roborazzi를 제외한다. 스크린샷만 비교할 때는 `verifyRoborazziDebug`를 사용한다.

Compose 컴파일러 보고서와 측정값은 분석이 필요할 때만 켠다.

```bash
./gradlew :app:lintDemoDebug :app:lintProdDebug lint -Pgasstation.lintTestSources=true --warning-mode fail --continue
./gradlew :core:designsystem:testDebugUnitTest -Pgasstation.includeRoborazziInUnitTests=true
./gradlew :feature:station-list:compileDebugKotlin -Pgasstation.composeCompilerReports=true
```

## 변이 테스트와 의존성 관리

[JVM 변이 테스트](#봉인된-jvm-mutation-검증)는 지정된 스크립트에서만 실행할 수 있다. `pitest`를 직접 실행하면 실패한다. 태그 릴리스 전에 station 45, location 75 하한과 settings 결과의 무결성 및 미실행 코드를 검사한다.

로컬 `dependencyUpdates` 태스크는 최신 플러그인도 Gradle 10에서 제거될 `Task.project` API를 실행하므로 제거했습니다. Gradle Wrapper를 바꿀 때는 distribution URL, `distributionSha256Sum`, wrapper JAR, `config/quality/build-inputs.json`을 함께 검토합니다.

## Production dependency and public ABI verification

```text
:core:model:checkKotlinAbi
:core:observability:checkKotlinAbi
:domain:location:checkKotlinAbi
:domain:settings:checkKotlinAbi
:domain:station:checkKotlinAbi
verifyPublicApiBoundaries
verifyModuleBoundaries
productionDependencyInventory
```

CI의 `static-analysis`에서는 모듈 및 외부 의존성, 다섯 모듈의 공개 ABI, Compose v1 테스트 API 사용 여부, Java와 Robolectric의 호환성을 검사한다. `verifyPublicApiBoundaries`는 `config/quality/public-api-signatures.txt`의 서명과도 대조하고 정책의 SHA-256과 기대값을 보고서에 남긴다. 실제 의존성 그래프는 검토용으로 보관한다.

```bash
# 다섯 baseline과 compiled public surface, exact direct scope, resolved graph를 검증/기록한다.
./gradlew \
  :core:model:checkKotlinAbi \
  :core:observability:checkKotlinAbi \
  :domain:location:checkKotlinAbi \
  :domain:settings:checkKotlinAbi \
  :domain:station:checkKotlinAbi \
  verifyPublicApiBoundaries \
  verifyModuleBoundaries \
  productionDependencyInventory \
  --warning-mode fail

./gradlew verifyNoDeprecatedComposeTestApis
./gradlew verifyCiRobolectricRuntime
```

## Quality report upload paths

```text
build/reports/quality/module-boundaries.json
build/reports/quality/production-dependency-graph.json
build/reports/quality/public-api-boundaries.json
```

## ABI baseline operator mutation, not verification

```text
:core:model:updateKotlinAbi
:core:observability:updateKotlinAbi
:domain:location:updateKotlinAbi
:domain:settings:updateKotlinAbi
:domain:station:updateKotlinAbi
```

### ABI baseline 운영자 갱신 (검증 명령 아님)

공개 API 변경을 검토한 뒤에만 담당자가 아래 명령으로 기준을 갱신한다. 다섯 파일의 차이와 UTF-8/LF 기준 바이트 수, SHA-256을 확인한다. 각 `updateKotlinAbi` 작업을 명령줄에 직접 나열해야 한다. CI, `check`, 에이전트 스크립트나 다른 검증 작업에 연결하면 실패한다.

```bash
./gradlew \
  :core:model:updateKotlinAbi \
  :core:observability:updateKotlinAbi \
  :domain:location:updateKotlinAbi \
  :domain:settings:updateKotlinAbi \
  :domain:station:updateKotlinAbi \
  --warning-mode fail
```

## 코드 커버리지

`coverageXmlReport`는 JaCoCo 0.8.15로 `benchmark`를 제외한 17개 모듈을 측정한다. 앱은 데모와 운영 빌드를 별도로 측정해 보고서 18개와 입력 목록을 만든다. `verifyCoverageReport`는 매번 소스·테스트의 Git 객체, 클래스와 실행 기록 및 XML의 일대일 대응, Kotlin과 Python이 읽은 구조, 측정 대상 수와 20개 단위별 하한을 검사한다. 변경한 줄은 80%, 분기는 70% 이상 실행해야 한다. CI에서는 보고서 생성과 검사를 한 번에 실행한다. Gradle 10 호환성 문제로 Kover 0.9.8은 제거했다.

```bash
./gradlew coverageXmlReport verifyCoverageReport \
  -Pgasstation.coverageSourceCommit="$(git rev-parse HEAD)" \
  -Pgasstation.coverageEvent=local \
  --warning-mode fail
```

변경분까지 검사하려면 `-Pgasstation.coverageBaseRef=<40-hex-base>`를 추가한다. PR에서 기준 커밋이 없거나 잘못되면 실패한다. `main`의 이전 커밋을 알 수 없거나 값이 0인 경우, 태그나 로컬에서 기준을 생략한 경우에는 변경분만 `N/A`로 표시한다. 입력과 기존 하한, 기준 대비 회귀 검사는 계속한다. 결과는 루트의 색인과 요약, `**/build/reports/coverage/*/{manifest-entry.json,report.xml}`에 남는다.

측정 기준을 교체하려면 구조를 변경한 커밋의 전체 SHA로 새 보고서를 생성한 뒤 `verify_coverage.py capture --predecessor-commit <same HEAD>`를 실행한다. 첫 기준을 제외한 모든 기준에는 이전 기준과 정책 파일의 해시가 남는다. 커밋 순서와 정책 이력을 확인하며 하한을 낮추거나 한 번에 2%p 넘게 올릴 수 없다.

2026-10-28 보완의 baseline은 `729bbfb8fb79fc3ee1edb4773480734bb7acd679`에서 측정·capture했다. `ProdSecretsStartupHook`의 임시 누락 키 목록을 실제 선택된 network config 검사로 바꾸면서 `:app|assembly` 실행 가능 라인은 589→586, 분기는 126→130이 됐다. 이 코드 감소와 새 복구 경로의 측정값을 반영했으며 source 제외, coverage policy, 모든 line/branch floor는 변경하지 않았다. 이전 baseline과 policy의 hash는 predecessor로 보존한다.

Drive 변경 후 `dc31f6f`에서 18개 보고서와 20개 단위의 기준을 다시 측정했다. 공통 선택 행을 사용하고 설정 상태를 정리하면서 설정 UI의 실행 가능 줄은 389→257, 상태는 217→183으로 줄었다. 주변 목록 UI는 948→890줄이 됐고 관심 UI와 상태의 클래스는 각각 9→8개, 17→16개가 됐다. 기존 검사에서 실패한 항목은 측정 대상 수 감소뿐이었다. 제외 대상과 정책, 줄·분기 하한을 유지했으며 이전 기준과 정책의 해시는 새 기준에 보존했다.

## CI 연결

아래 표는 [Android CI](../.github/workflows/android.yml)가 활성화됐을 때 실행하는 작업이다. 현재 상태는 [CI 운영 상태](deployment.md#ci-운영-상태)에서 확인한다.

| 실행 시점 | 실행 범위 |
| --- | --- |
| PR | `agent-contracts`로 저장소 규칙 검사, `build-inputs`로 빌드 입력과 구성 캐시 및 APK 재현성 검사, `static-analysis`와 `lint-tests`로 앱·테스트 코드 분석 및 TestKit 실행, `unit-tests`와 `screenshot-tests`로 단위·화면 테스트 및 기기 테스트 컴파일, `assemble`로 디버그 앱과 벤치마크 빌드, `coverage`와 `mutation`으로 커버리지 및 변경된 도메인 모듈 검증 |
| `main` 푸시 | PR 검사에 `release-assemble`을 추가한다. 커버리지는 푸시 직전 커밋과 비교하고 변이 테스트는 도메인 모듈 세 개를 모두 검사한다. |
| `v*` 태그 푸시 | `main`과 같은 검사를 마치고 APK를 보관한다. 모든 선행 작업이 성공하면 `release-publish`가 데모 디버그 APK, 서명 전 운영 APK, `SHA256SUMS.txt`를 GitHub Release에 올린다. |

PR에서도 `build-inputs`가 `prodRelease`를 두 번 빌드한다. `release-assemble`은 이 APK와 소스 커밋의 검증 기록을 대조한다. 커버리지는 단위 테스트와 병렬로 검사한다.
`assemble`은 최대 메모리 사용량을 줄이기 위해 데모 앱, 운영 앱, 벤치마크를 각각 별도 Gradle 명령으로 빌드한다.
기본 권한은 읽기 전용이다. 태그를 게시하는 `release-publish`에만 `contents: write`를 부여한다. `scripts/agent/check-contracts.sh --ci`는 선행 작업 목록과 릴리스 노트, 파일 다운로드, GitHub CLI 인증, APK 게시 경로를 확인한다.

## 릴리스/배포 확인

새 버전을 발행할 때는 [배포 절차](deployment.md)에 따라 다음 검사를 실행한다.

```bash
git diff --check -- README.md CHANGELOG.md CONTRIBUTING.md app/build.gradle.kts .github/workflows/android.yml docs/deployment.md docs/test-strategy.md docs/verification-matrix.md docs/release-notes/*.md
scripts/agent/tests/check_contracts_test.sh
scripts/agent/check-contracts.sh
scripts/agent/verify.sh release
```

`scripts/agent/verify.sh release`가 생성하는 `prodRelease`는 코드와 리소스를 축소한 미서명 APK다. 같은 소스에서 `demoDebug`도 빌드하고 각 경로에 APK가 하나씩 있는지 확인한다.

```bash
./gradlew :app:assembleDemoDebug
find app/build/outputs/apk/demo/debug -maxdepth 1 -type f -name "*.apk" -print
find app/build/outputs/apk/prod/release -maxdepth 1 -type f -name "*.apk" -print
```

태그를 푸시한 뒤 워크플로와 GitHub Release가 같은 태그를 가리키는지, 파일 세 개가 모두 올라갔는지 확인한다.

```bash
gh run list --workflow android.yml --branch vX.Y.Z --limit 1
gh run watch <tag-run-id> --exit-status
gh release view vX.Y.Z --json tagName,url,assets
gh release download vX.Y.Z --pattern "GasStation-*.apk" --pattern SHA256SUMS.txt --dir <empty-directory>
(cd <empty-directory> && sha256sum -c SHA256SUMS.txt)
```

실기기 성능 수치를 갱신할 때는 [실기기 측정](#물리-기기-성능-증거)을 추가로 실행하고 [성능 문서](performance.md)와 릴리스 노트에 기기, 빌드 종류, 측정일을 남긴다.

## 기기 기반 UI 확인

기기나 에뮬레이터에서 데모 앱을 직접 실행한다.

```bash
ANDROID_SERIAL=<connected-serial> ./gradlew :app:connectedDemoDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceLane=local-connected \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceAttemptId=local-manual \
  --warning-mode fail
```

`local-connected`는 개발자가 연결한 기기에서 테스트를 실행한다. 실행 ID는 `local-`로 시작하며 ASCII 영문, 숫자, 점, 밑줄, 하이픈만 써서 80자 이내로 지정한다. 데이터베이스 검사에는 같은 인자 두 개와 `:core:database:connectedDebugAndroidTest`를 사용한다. 이 방식은 Gradle 관리 기기의 검증 기록을 생성하지 않으므로 API 24·28·36의 정규 테스트 결과는 따로 기록한다.

관심 목록을 확인할 때는 다음 순서로 진행한다.

- 데모 데이터를 불러온 뒤 주변 목록 확인
- `station-list-watch-toggle`로 관심 저장
- `bottom-nav-watchlist`로 관심 화면 이동 후 `watchlist-card` 확인

## 기기에서 주소 변환 확인

API 33 이상에서 Geocoder 콜백을 확인한다. 환경마다 주소 문자열이 달라질 수 있어 도메인에 최종 결과가 전달되는지만 검사한다.

```bash
ANDROID_SERIAL=<connected-serial> ./gradlew :core:location:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceLane=local-connected \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceAttemptId=local-manual \
  -Pandroid.testInstrumentationRunnerArguments.class=com.gasstation.core.location.AndroidAddressResolverDeviceTest
```

## 성능/프로파일 확인

앱의 성능을 측정하거나 기준 프로필을 수집할 때 사용한다.

```bash
./gradlew :app:assembleDemoBenchmark :benchmark:assembleBenchmark
ANDROID_SERIAL=<device serial> ./gradlew :benchmark:connectedBenchmarkAndroidTest
```

벤치마크는 다음 동작을 측정한다.

- 앱 시작부터 첫 주변 목록 표시까지의 시간
- 주변 목록 스크롤
- 데모 데이터 새로고침 후 다음 완료 번호와 성공 상태 확인
- 주유소 저장 후 관심 탭 열기
- 기준 프로필 수집 시 앱 시작, 새로고침, 스크롤, 관심 탭 열기

## 물리 기기 성능 증거

성능 표에는 실기기 측정값만 반영한다. 에뮬레이터에서는 측정 절차가 동작하는지 확인한다. `benchmark` 빌드는 `release`의 코드 축소 설정을 사용하며 디버그 키로 서명한다. `isDebuggable=false`, `isProfileable=true`로 설정해 별도의 서명 키 없이 설치하고 추적할 수 있다.

```bash
./gradlew :app:assembleDemoBenchmark :benchmark:assembleBenchmark
ANDROID_SERIAL=<device serial> ./gradlew :app:installDemoBenchmark :benchmark:connectedBenchmarkAndroidTest
```

위 명령은 먼저 `demoBenchmark` APK를 설치한다. 관심 탭 측정은 `com.gasstation.demo/com.gasstation.MainActivity`를 열고 리소스 ID로 노출한 `station-list-watch-toggle`, `bottom-nav-watchlist`, `watchlist-card`를 찾는다. 요소를 찾지 못하면 화면의 테스트 태그와 벤치마크의 선택자가 일치하는지 확인한다.

측정이 끝나면 JSON과 트레이스를 확인한다.

```bash
find benchmark/build/outputs/connected_android_test_additional_output -name '*benchmarkData.json' -print
find benchmark/build/outputs/connected_android_test_additional_output -name '*.perfetto-trace' -print
```

실기기가 필요한 검사이므로 기본 PR 검사에서 제외한다. 이전 측정값과 한계는 [성능 문서](performance.md)를 참고한다.

## 참고

- [빌드 시간](build-velocity.md)에서 Gradle 병렬 실행과 캐시 설정, 릴리스 빌드 시간을 확인할 수 있다.
- `./benchmark/run-demo-benchmark.sh`로 벤치마크 빌드를 빠르게 확인할 수 있다.
- 앱에서 지원하는 빌드와 작업은 `./gradlew :app:tasks --all`로 확인한다.

## 봉인된 JVM mutation 검증

변이 테스트는 아래 스크립트로 실행한다. 스크립트가 대상 모듈을 정하고 설정 검사, Gradle 실행, XML 분석, 판정과 결과 저장을 순서대로 처리한다. `verifyPitestConfiguration`에는 앞 단계에서 만든 실행 계획과 확인 기록이 필요하므로 단독으로 실행하지 않는다. `--capture-kind`는 기준을 갱신하는 수동 검토에서만 쓴다.

```bash
/usr/bin/env -i \
  GASSTATION_PITEST_BOOTSTRAP=sealed-v1 \
  LANG=C LC_ALL=C TZ=UTC TERM=dumb CI=true \
  /bin/bash --noprofile --norc \
  scripts/quality/run_pitest.sh \
  --event local-all --java-home "$JAVA_HOME"
```

릴리스 검증에는 `verify`와 `build/reports/pitest/verification-receipt.json`이 필요하다. 이 설정에서는 `observe`를 사용할 수 없다. PR에서는 `--event pull-request --base <immutable-base-sha>`로 변경된 도메인 모듈만 검사한다. `main`, 태그, 정기 실행, `local-all`에서는 세 모듈을 모두 검사한다.

실행 결과는 다음 경로에 남는다.

- `build/reports/pitest/route.json`, `route-receipt.json`, `attempt.json`, `completion.json`
- `build/reports/pitest/measurement.json`, `verification-summary.json`, 최종 판정 시 `verification-receipt.json`
- `domain/*/build/reports/quality/pitest-configuration.json`
- `domain/*/build/reports/pitest/mutations.xml`과 HTML 보고서
- `config/quality/mutation-baseline.json`과 `config/quality/mutation-captures/<candidate-sha256>.json`

구성 캐시를 켜고 구성 캐시 문제와 Gradle 경고는 실패로 처리한다. 빌드 캐시와 병렬 실행은 끄고 모든 작업을 다시 실행한다. 모듈은 차례로 검사하며 PIT만 모듈당 스레드 두 개를 쓴다. 워크플로 제한 시간은 60분이다. 재시도, `--continue`, 대상 제외, 이력 입출력, 모의 실행은 허용하지 않는다. 구성 캐시는 프로젝트와 사용자 캐시를 격리한 뒤 같은 명령을 두 번 실행해 첫 실행에서 저장되고 두 번째에 재사용되는지 확인한다.

일반 검사와 주간 검사 모두 `ubuntu-24.04`의 Linux x86_64 환경에서 실행한다. `ImageOS=ubuntu24`와 이미지 버전을 먼저 확인한다.

- 기준 이미지 `20260816.277.1`은 runner-images의 `ubuntu24/20260816.277` 태그, 커밋 `3b5f596ffecb076aa5f3c3ded95b145f6daeb016`에 해당한다. `internal.ubuntu24.json`의 SHA-256은 `35b3696018cc49cc1b307943091be1578a18771ee3e375632495d3a027216f19`다.
- [허용 목록](../config/quality/linux-runner-image-successors.json)에 있는 `20260823.283.1`, `20260907.300.1`, `20261129.29.1`도 기준을 다시 측정하지 않고 쓸 수 있다.
- 2026년 12월 13일 [변이 테스트 러너](https://github.com/beyondwin/GasStation/actions/runs/48993877505/job/150694405230)의 Ubuntu 24.04.5와 이미지 버전 `20261129.29.1`을 [공식 릴리스](https://github.com/actions/runner-images/releases/tag/ubuntu24%2F20261129.29)와 대조했다. 태그 커밋은 `869a8c5bac4db14fb1aa56a3a3aa28db5b23e253`, `internal.ubuntu24.json`의 SHA-256은 `61afc212989a8f7ab349192de48db474e644c6ee1d63148a84a10e9e077f9b26`이다. 목록에 기재된 Bash 5.2.21, Python 3.12.3, Git 2.56.1과 별도로 실행 시 도구를 검사한다.
- `/usr/bin/python3`가 `python3.12`를 가리키는지 확인한 뒤 `/usr/bin/python3.12`만 실행한다. Linux에서는 도구의 파일 권한과 내용·버전 해시를 실행할 때마다 기록한다. macOS에서는 별도로 검토한 고정 해시를 사용한다.

두 워크플로는 `CI_JAVA_TOOLCHAIN_VERSION: "17.0.20+8"`과 `CI_JAVA_VERSION: "21.0.12.1+1"`을 선언한다. `.github/actions/setup-build-inputs/action.yml`이 지정된 Temurin 압축 파일을 검증·설치하고 컴파일과 실행에 쓸 JDK 경로를 제공한다. `verifyCiRobolectricRuntime`은 Android CI에서 Java와 Robolectric의 호환성을 확인한다. 변이 테스트와 빌드 입력 검사기는 JDK 설치 절차도 확인한다.

검증한 `JAVA_HOME_21_X64` 경로는 `umask 077`과 `set -C`를 적용해 `build/quality/pitest-runtime/bootstrap/java-home.selector`에 한 번만 쓴다. 실행기는 이 파일이 심볼릭 링크가 아닌 한 줄짜리 일반 파일이고 권한이 0600 이하인지 확인한 뒤 삭제한다. 변이 테스트에서는 `/bin/bash --noprofile --norc -euo pipefail {0}`와 `exec /usr/bin/env -i`로 환경을 초기화한다. 초기화 표시, 검증된 JDK 경로, 제한된 PATH와 로캘만 전달한다. 기존 파일이나 경로 변경, 중복 지정, 허용되지 않은 JVM·Gradle·Git·Python 환경이 발견되면 검사를 중단한다.

GitHub 러너에서의 실행, 산출물 업로드, 이미지 가용성은 원격에서 따로 확인한다. 허용 목록에 없는 이미지로 바뀌면 실행을 멈추고 검토한 환경과 측정 기준을 갱신한다. 이미지 목록과 관측한 해시만으로 VM이나 바이너리의 서명을 확인할 수 없다. [빌드 입력 검증](runbooks/build-input-provenance.md)에 따라 출처와 버전을 점검한다.

## Build input provenance와 unsigned release 재현성

[빌드 입력 관리 절차](runbooks/build-input-provenance.md)에 따라 Linux x64에서 지정한 Temurin 17·21과 새 `GRADLE_USER_HOME`을 사용한다. 개발 환경에서 Gradle을 직접 실행하면 릴리스에 필요한 검증 기록이 생성되지 않는다.

빌드 정책과 참조하는 GitHub Actions, Gradle Wrapper, JDK, SDK, 동적 의존성 버전을 먼저 검사한다.

```bash
python3 scripts/quality/verify_build_inputs.py verify \
  --policy config/quality/build-inputs.json
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover \
  -s scripts/quality/tests -p 'test_build_inputs.py' -v
scripts/agent/check-contracts.sh --ci
```

별도의 의존성 검증 메타데이터는 관리하지 않는다. 같은 격리 환경에서 구성 캐시를 저장하고 다시 사용하는지 확인하며, 의존성 호환성은 빌드·테스트·Lint로 확인한다.

```bash
python3 scripts/quality/verify_build_inputs.py configuration-cache \
  --policy config/quality/build-inputs.json
```

로컬에서 문서와 링크를 검사할 때는 `python3 scripts/docs/validate.py`를 사용한다. Gradle 작업 목록까지 대조하려면 변경 사항이 없는 작업 트리와 전용 설치 절차로 준비한 JDK 17·21 및 Gradle 홈이 필요하다. 이 환경에서만 아래 명령을 실행한다.

```bash
python3 scripts/quality/build_inputs/docs_gradle_validation_bridge.py \
  --check-gradle-tasks
```

`evidence-session`에는 아래 네 명령만 허용한다. 명령 뒤에 인자를 추가해도 실패한다.

```bash
python3 scripts/quality/verify_build_inputs.py evidence-session --policy config/quality/build-inputs.json -- python3 scripts/quality/build_inputs/docs_gradle_validation_bridge.py --check-gradle-tasks
python3 scripts/quality/verify_build_inputs.py evidence-session --policy config/quality/build-inputs.json -- scripts/agent/verify-room-schemas.sh
python3 scripts/quality/verify_build_inputs.py evidence-session --policy config/quality/build-inputs.json -- scripts/agent/verify.sh auto
python3 scripts/quality/verify_build_inputs.py evidence-session --policy config/quality/build-inputs.json -- scripts/agent/verify.sh docs
```

변경 사항이 없는 작업 트리에서 미서명 운영 APK를 두 번 빌드하고 결과를 기록한다.

```bash
python3 scripts/quality/verify_build_inputs.py reproduce \
  --policy config/quality/build-inputs.json \
  --source-commit <source-commit> \
  --output build/reports/build-inputs/reproducible-build.json
python3 scripts/quality/verify_build_inputs.py capture \
  --policy config/quality/build-inputs.json \
  --source-commit <source-commit> \
  --evidence build/reports/build-inputs/reproducible-build.json \
  --output build/reports/build-inputs/build-input-receipt.json
```

`build-inputs`는 `ubuntu-24.04`에서 입력 검사, 구성 캐시 검증, 두 번의 빌드와 결과 기록을 수행한다. 하나라도 실패하면 릴리스를 중단한다.

`release-assemble`과 `release-publish`는 APK를 올리거나 체크섬과 릴리스를 만들기 전에 검사 기록의 소스 커밋과 APK를 다시 대조한다.

```bash
python3 scripts/quality/verify_build_inputs.py release-bind \
  --policy config/quality/build-inputs.json \
  --receipt <reproducible-prod-release-receipt.json> \
  --apk <GasStation-X.Y.Z-prod-release-unsigned.apk> \
  --source-commit <source-commit> \
  --artifact-name reproducible-prod-release-receipt-<source-commit>
```

같은 호스트의 서로 다른 작업 디렉터리에서 생성한 미서명 운영 APK의 크기와 SHA-256이 모두 같아야 통과한다. 데모 디버그 APK와 서명된 APK, 다른 OS나 러너에서의 재현성은 별도 확인이 필요하다. GitHub 빌드 검사와 기기 검증을 실행하지 못했다면 각각 `NOT RUN`으로 기록한다.

macOS arm64에서 Linux/amd64 검증 자료를 만들 때는 아래 명령 하나만 실행한다. 스크립트가 작업 트리, 기준 커밋과의 관계, 전용 VZ·Rosetta 환경, 마운트 없는 Git 번들 복제, Ubuntu·Android·JDK 버전과 `--data --force` 정리 순서를 확인한다.

`main`이 바뀌어도 임시 저장소의 두 참조는 검사할 `HEAD`와 정책에서 지정한 과거 기준 커밋을 가리킨다. 원본 저장소의 참조는 유지한다. 하위 작업을 직접 실행하거나 프로필, 컨텍스트, 실행 ID를 임의로 지정한 결과는 정식 검증에 쓸 수 없다.

프로필 생성 전 `sysctl`로 논리 CPU·물리 CPU·메모리가 각각 14개, 14개, 51,539,607,552바이트 이상인지 확인한다. 전용 프로필의 실행 인자와 저장 설정은 모두 14 vCPU와 32 GiB여야 한다. 기본 프로필은 사용하지 않는다. 과거 TestKit 시간 초과 자료에는 당시 프로세스 5개, 테스트 90건의 실행 시간과 실패 원인, 로그, 해시가 남아 있다. 이는 당시 문제를 조사할 때만 참고한다.

Docker 이미지와 컨테이너는 다음 순서로 검사한다.

1. Docker 29.2.1의 containerd 저장소에서 `image inspect` 결과의 `RepoDigests`가 `ubuntu@sha256:…` 하나인지 확인한다. 전체 레지스트리 이름으로 바꾸면 검사에 실패한다.
2. `manifest inspect --verbose`로 `linux/amd64` 매니페스트와 설정, 단일 레이어를 각각 확인한다. 매니페스트의 설정 식별자는 여기서 확인한다.
3. 인덱스 참조와 `--platform linux/amd64`로 컨테이너를 만든다. 시작 전에 `.Image`가 인덱스 다이제스트와 같은지, `.Config.Image`가 전체 인덱스 참조인지, `.Platform=linux`인지 확인한다.
4. 컨테이너에는 실행을 식별하는 라벨 6개와 Ubuntu에서 상속한 버전 라벨 1개가 있어야 한다. 볼륨에는 실행 라벨 6개만 허용한다. 시작 뒤에는 `uname` 결과가 `x86_64`인지, `dpkg`가 보고하는 아키텍처가 `amd64`인지 각각 확인한다.

```bash
python3 scripts/quality/build_inputs/local_colima_evidence.py \
  --policy config/quality/build-inputs.json \
  --source-commit "$(git rev-parse HEAD)"
```

성공하면 `build/reports/build-inputs/local-linux-host.json`과 `build/reports/build-inputs/local-linux-evidence-package.json`의 소스, 정책, 실행 ID가 일치해야 한다. 결과는 `local-colima-vz-rosetta-emulated-linux-amd64`로 기록한다. GitHub 러너, 네이티브 x64, 다른 호스트, 완전 격리 환경 또는 Android 기기의 결과와 구분한다.

과거 `4173dd05...` 실행은 상속된 `SSH_AUTH_SOCK` 때문에 시작 전에 종료 코드 2로 중단됐다. 당시 판정은 `INFRASTRUCTURE PREFLIGHT / NOT_MEASURED`이고 실행 횟수는 0회다. Linux 테스트 90건과 결과 묶음, 복구, 정리, 기본 Colima 환경에 미친 영향은 모두 미측정으로 남아 있다. 같은 코드로 재시도하지 않았다. [당시 소요 시간](build-velocity.md#convention-quality-gate-timing-snapshot)을 참고한다.

## Bounded Android device evidence

아래 명령은 기기 테스트를 실행할 준비가 됐는지 개발 환경에서 검사한다. 기기에서 실행한 결과는 다음 단계에서 별도로 확인한다.

```bash
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s scripts/quality/tests -v
scripts/agent/test.sh
scripts/agent/check-contracts.sh --ci
python3 scripts/docs/validate.py
# 전용 빌드 환경에서는 Gradle 작업 목록도 대조한다.
# python3 scripts/quality/build_inputs/docs_gradle_validation_bridge.py --check-gradle-tasks
./gradlew \
  :app:testDemoDebugUnitTest :app:testProdDebugUnitTest \
  :app:compileDemoDebugAndroidTestKotlin \
  :core:database:testDebugUnitTest :core:database:compileDebugAndroidTestKotlin \
  :core:location:testDebugUnitTest :core:location:compileDebugAndroidTestKotlin \
  verifyRoborazziDebug :benchmark:assemble \
  --warning-mode fail
./gradlew :app:tasks :core:database:tasks :core:location:tasks \
  --group verification --warning-mode fail
```

Linux x86_64에서 KVM을 사용할 수 있을 때만 아래 명령으로 정규 기기 검사를 실행한다.

```bash
scripts/quality/device/run_gmd_lane.sh --lane api28-pr-smoke
scripts/quality/device/run_api24_avd.sh --lane api24-scheduled
scripts/quality/device/run_gmd_lane.sh --lane api28-scheduled
scripts/quality/device/run_gmd_lane.sh --lane api36-scheduled
```

결과는 `build/device-evidence/<lane>/<run-id>-<attempt>/`, 각 모듈의 `build/outputs/androidTest-results/{managedDevice,connected}`, `build/reports/androidTests/{managedDevice,connected}`와 정책에 지정한 APK 경로에서 확인한다.

- `PASS`로 기록하려면 `verification.json`에서 테스트 이름과 수, API·이미지·시리얼·ABI·빌드 지문·언어·권한 패키지 버전, 정리 결과와 해시가 원본과 일치해야 한다.
- 테스트가 실패하면 JUnit 오류와 해당 화면의 PNG 및 진단 기록을 확인한다. 필요한 자료가 빠졌다면 수집 실패로 분류한다.
- 기기를 실행하지 못했다면 `NOT RUN`과 사유를 남긴다. 컴파일, 작업 목록 확인, 결과 분석기 테스트, 파일 업로드만으로는 통과로 처리하지 않는다.

실행과 환경 준비, 업로드, 요약까지 [기기 검증 절차](runbooks/device-verification.md)의 제한 시간을 적용한다.

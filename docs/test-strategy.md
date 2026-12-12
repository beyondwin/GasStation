# 테스트 전략

어떤 층이 무엇을 막는지 설명한다. 명령은 `docs/verification-matrix.md`다. 확인하는 것은 `demo`와 `prod`가 계속 성립하는가다.

## 원칙

- 복잡한 조합은 저장소와 상태 collaborator 테스트로 먼저 막는다.
- `demo`는 정식 경로다. startup, seed, UI를 따로 본다.
- `prod`는 실서버 대신 빌드, 그래프, 런타임 설정이 깨지지 않는지 본다.
- 문서가 약속한 흐름은 테스트 파일 이름으로도 따라갈 수 있게 한다.
- Android library 공통 test 의존은 `gasstation.android.library`가 맡는다.
- unit test SDK는 `config/robolectric/robolectric.properties`의 API 36이다. 앱 bytecode는 JVM 17, Robolectric은 Java 21이다.
- Compose UI 테스트는 v2 환경이다. v1 import는 `verifyNoDeprecatedComposeTestApis`가 막는다.
- selector는 ASCII `testTag`, 스크린 리더 문구는 `contentDescription`.
- station-list coroutine 테스트의 `Dispatchers.Main`은 `MainDispatcherRule`이다.

## Lint와 Kotlin

Android Lint error/warning은 build를 멈춘다. production `static-analysis`와 test-source `lint-tests`는 둘 다 blocking이다. JVM 모듈(`core:model`, `core:network`, `core:observability`, `domain:*`, `tools:demo-seed`)은 Android Lint 대상이 아니다.

다섯 JVM 계약 모듈은 Kotlin ABI baseline과 `verifyPublicApiBoundaries`로 Android/Compose/Room/Retrofit 타입 누수를 막는다. Roborazzi 테스트는 일반 unit-test task에서 빠진다. 명령은 [검증 매트릭스](verification-matrix.md#kotlin-및-convention-정책)다.

## 층

| 계층 | 대표 테스트 | 막는 것 |
| --- | --- | --- |
| `core:model` | `ValueObjectInvariantTest`, `BrandFilterTest` | 값 객체, 거리, `ALTEUL` 그룹, ETC-last |
| `domain:*` | `StationQueryCacheKeyTest`, `AddressLabelNormalizerTest`, `LocationUseCasesTest` | 순수 규칙, 주소 라벨, use case |
| `domain:settings` | `UpdateSettingsUseCasesTest` | 반경·유종·브랜드 한 번에 초기화, 정렬·지도 선택 유지 |
| `core:database` | `StationCacheDaoTest`, `GasStationDatabaseMigrationTest` | DAO, 원자 스냅샷, 불일치 legacy 캐시 무효화 후 실제 observer, schema 1–5. device migration은 기기가 있을 때만 주장 |
| `core:network` | `NetworkStationFetcherTest`, `ProxyStationFetcherTest` | 좌표 변환, direct/proxy 실패 분류, proxy URL, 누락 envelope와 명시적 빈 배열의 구분 |
| `core:location` | `DefaultLocationRepositoryTest`, `GeocoderAsyncLookupTest` | 위치 조회, 지오코더, demo override |
| `core:datastore` | `UserPreferencesSerializerTest` | 설정 DTO |
| `core:designsystem` | `GasStationThemeTokensTest`, `ChromeContractsTest`, `BrandIconTest`, Roborazzi | 주간·야간 토큰, 공통 컴포넌트, 브랜드 drawable |
| `data:settings` | `DefaultSettingsRepositoryTest` | domain 매핑, `KAKAO_NAVI` → `KAKAO_MAP` |
| `data:station` | `DefaultStationRepositoryTest`, `StationRetryPolicyTest`, `LatestWatchIntentGateTest` | 캐시 조합, 재시도, 최신 watch 의도 |
| `feature:station-list` | `StationListDecisionSummaryTest`, `StationListPreferencesTest`, `StationListScreenTest`, `StationListObservationRecoveryTest`, Roborazzi | 최저가·평균·공동 최저, 조건 초기화, 위치·관찰·새로고침·명령 대기열·화면 조합 |
| `feature:settings` | `SettingsViewModelTest`, `SettingsDetailRouteTest`, `SettingsDetailLifecycleTest`, `SettingsScreenTest`, Roborazzi | 읽기 재시도, 저장 중 중복 조작 차단, 성공 뒤 복귀와 실패 뒤 재선택 |
| `feature:watchlist` | `WatchlistSummaryUiModelTest`, `WatchlistViewModelTest`, `WatchlistScreenTest`, `WatchlistRouteFeedbackTest`, Roborazzi | 가격 없는 행 유지와 평균 제외, 제거 실패·재시도, 화면 재진입·STOP/START 동안 안내 유지와 표시 완료 후 확인, 5행, 200% 글꼴 |
| `app` | startup, backup, cleartext, 외부 지도, splash | flavor 조립, 권한, 리소스 |
| `demo` 경로 | `DemoPermissionFlowTest`, `StationPortfolioFlowTest` | seed, 권한 CTA, 관심 플로우 |
| `benchmark` | `StationListBenchmark` | startup, scroll, refresh, 관심 진입 |
| `tools:demo-seed` | `DemoSeedGeneratorTest` | seed 생성기 |

## 화면 비교

[화면 44종 대조표](design-assets/drive/PLAN.md#화면-44종-대조표)의 각 상태에 Compose 테스트 이름 또는 기기 재현 절차를 연결하고 비교 이미지와 결과를 남긴다. Roborazzi는 `core:designsystem`과 세 feature의 Android 화면을 기준으로 기록하고 별도로 검증한다. 시안의 브라우저 이미지는 나란히 비교할 때만 쓴다. [상태별 비교 결과](design-assets/drive/EVIDENCE.md)에서 기기 캡처와 테스트 이미지를 구분한다. [조작 기록](design-assets/drive/WALKTHROUGH.md)은 같은 상태의 전후 장면과 시스템 화면도 포함하므로 사진 수와 상태 수를 따로 센다.

- 360×800dp와 390×844dp에서 주간·야간, 글자 100%·200%를 대조한다. 기본 글자의 360×800dp에서는 관심 다섯 행이 하단 탐색 위에 보여야 한다.
- 320dp에서는 마지막 선택지까지 이동하고 430dp에서는 긴 주유소 이름과 여백을 확인한다. 한국어·영어의 가격과 단위, 48dp 터치 영역, TalkBack에서 행과 북마크의 독립된 동작 및 선택 창을 닫은 뒤 초점 복귀를 확인한다.
- 주변은 `station-list-filter-menu`, `station-list-filter-option-<enum>`, `station-list-sort`로 선택과 정렬을 찾는다. 설정은 `settings-row-<routeSegment>`, `settings-option-<enum>`으로 찾고 선택 상태는 semantics로 확인한다.

## 기기 증거

기기 테스트는 host 계약을 대체하지 않는다. API 24/28/36 매트릭스, artifact, 격리는 [기기 검증](runbooks/device-verification.md)이다. 지원 호스트 attempt가 없으면 `NOT RUN`이다.

### `demo`

seed 초기화 직후에는 거리순, 관심 0곳이다. 가격순과 관심 다섯 곳으로 시작하는 시안과 비교할 때는 앱에서 정렬을 바꾸고 같은 주유소를 저장해 조건을 맞춘다.

권한 허용 뒤 고정 좌표에서 `station-list-watch-toggle` → `bottom-nav-watchlist` → `watchlist-card`로 저장 결과를 확인한다. 설정의 유종이 관심 가격에 반영되고 주변 행을 누르면 선택한 지도 앱에 목적지가 전달되는지 본다.

### `prod`

실통신은 자동화하지 않는다. 대신 secret fail-fast, `prodDebug` assemble, Opinet-only cleartext, Android backup 꺼짐을 본다.

## 회귀가 큰 곳

- `DefaultStationRepository` — 마커, 행, 히스토리, pruning, 관심 fallback
- `StationRetryPolicy` — 한 번 재시도, cancellation·superseded

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](offline-strategy.md#기계-판독-정책-계약)

- `StationBucketSnapshotObserver` / `StationFreshnessTicker` / `LatestRefreshGate` — 원자 스냅샷, 시간 경과 stale, 늦은 persistence

<!-- station-data-policy-ref: freshness -->[구조화된 `freshness` 계약](offline-strategy.md#기계-판독-정책-계약)

- station-list owner tests — 요청 세대, 관찰 복구, 새로고침 신원, 명령 대기열, 순수 화면 조합
- 다섯 ViewModel integration suite — preferences, command, watch, location, refresh
- `LatestWatchIntentGateTest` / `WatchedStationDaoTest` — 마지막 의도, `INSERT IGNORE`, 안정적 순서

이 상태 계약의 증거는 host coroutine, Room/Robolectric, app graph다. 연결된 기기 실행을 이 범위의 증거로 주장하지 않는다. 명령은 [검증 매트릭스](verification-matrix.md#station-list-상태-동시성-집중-회귀)다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

주소 정규화는 `domain:location`, Android 변환은 `core:location`. 브랜드 아이콘은 `BrandIconTest`와 Roborazzi. 외부 지도는 `ExternalMapLauncherTest`. first usable content는 `StationListFirstContentPolicy`.

## 커버리지

`coverageXmlReport`는 JaCoCo 0.8.15로 18개 활성 모듈 보고서를 만든다. `benchmark`는 제외한다. `verifyCoverageReport`는 HEAD, 모듈 floor, baseline 대비 하락을 정수로 판정한다. 정책은 `config/quality/coverage-policy.json`, baseline은 `config/quality/coverage-baseline.json`이다.

```bash
./gradlew coverageXmlReport verifyCoverageReport \
  -Pgasstation.coverageSourceCommit="$(git rev-parse HEAD)" \
  -Pgasstation.coverageEvent=local \
  --warning-mode fail
```

결과는 `build/reports/coverage/verification-summary.json`이다.

## Mutation

PIT는 JVM-only `domain:station`, `domain:location`, `domain:settings`다. 실행기는 `scripts/quality/run_pitest.sh`만 쓴다. plugin `pitest` task를 직접 부르지 않는다.

| 모듈 | KILLED | SURVIVED | NO_COVERAGE | 점수 |
| --- | ---: | ---: | ---: | --- |
| station | 36/66 | 3 | 27 | blocking floor 45 |
| location | 53/68 | 12 | 3 | blocking floor 75 |
| settings | 8/13 | 5 | 0 | score report-only |

점수는 `killed * 100 >= floor * total`이다. settings는 점수 floor만 없고 malformed/status 위반은 막는다. CI mutation은 `v*` tag의 release 선행 조건이다.

## 약하게 보는 것

- 실제 Opinet 서버에 의존하는 e2e
- 제품에 없는 flavor
- 과거 앱 버전 호환

## 문서와 테스트

문서에 아래가 있으면 테스트가 간접적으로라도 막아야 한다.

- demo는 같은 시작 상태를 준다
- 주소는 행정동까지만
- stale 결과를 유지한다
- 캐시 있음은 `hasCachedSnapshot`
- 최신 refresh만 저장한다
- 관심은 가격이 없어도 저장 identity를 유지한다
- 관심 저장·제거 실패는 상태를 보존하고 재시도를 허용한다
- 같은 query의 관찰 실패도 화면의 새로고침으로 복구한다
- proxy의 누락 응답은 캐시를 비우지 않는다
- 설정은 첫 값 전에 default를 화면에 쓰지 않는다
- 권한 dialog는 CTA에서만 연다
- 외부 지도 실패는 사용자에게 알린다

## Build-input integrity와 reproducibility ownership

SHA-256은 검토한 bytes와의 integrity다. 같은 host에서 두 clean tree의 unsigned prod APK size/hash가 같을 때만 재현성 PASS다. 명령은 [검증 매트릭스](verification-matrix.md), 운영은 [Build Input Provenance](runbooks/build-input-provenance.md), 시간은 [Build Velocity](build-velocity.md)다.

convention suite는 52 test-class / 90 method, 50분 blocking timeout이다. nested TestKit timeout은 15분이다. outer `Test` task가 Gradle toolchain service로 Adoptium JDK 17/21을 선택하고 fixture에 명시적 home을 전달한다. fixture는 이 경로와 major version을 검사하며 `java.home`이나 사용자 캐시를 재귀 탐색해 다른 vendor의 JDK를 고르지 않는다.

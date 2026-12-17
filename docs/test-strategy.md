# 테스트 전략

저장소와 화면 상태를 다루는 테스트에서 검색 조건이나 요청 순서가 바뀌는 경우를 확인한다. 화면은 Compose와 Roborazzi로, 위치 권한과 화면 이동은 에뮬레이터에서 확인한다. 변경한 코드에 맞는 명령은 [검증 매트릭스](verification-matrix.md)에서 고른다.

## 원칙

- `demo`에서는 앱 시작, 데모 데이터 초기화, 화면 조작을 각각 확인한다. `prod`는 실제 서버에 접속하지 않고 빌드, 의존성 연결, 시작 설정을 확인한다.
- Android 라이브러리의 공통 테스트 의존성은 `gasstation.android.library`에 둔다. 앱은 JVM 17을 대상으로 컴파일하고, Robolectric은 Java 21과 [API 36](../config/robolectric/robolectric.properties)에서 실행한다.
- Compose UI 테스트에는 v2 API를 쓴다. `verifyNoDeprecatedComposeTestApis`가 v1 사용을 검사한다. 테스트가 요소를 찾을 때는 ASCII `testTag`, 스크린 리더에 동작을 설명할 때는 `contentDescription`을 쓴다.
- 주변 목록의 코루틴 테스트에서는 `MainDispatcherRule`로 `Dispatchers.Main`을 교체한다.

## Lint와 Kotlin

Android Lint는 경고가 하나라도 있으면 빌드를 중단한다. CI는 앱 코드(`static-analysis`)와 테스트 코드(`lint-tests`)를 따로 검사한다. JVM 모듈인 `core:model`, `core:network`, `core:observability`, `domain:*`, `tools:demo-seed`는 Android Lint 대상에서 제외한다.

공개 API를 관리하는 다섯 JVM 모듈은 Kotlin ABI 기준 파일과 대조한다. `verifyPublicApiBoundaries`는 Android·Compose·Room·Retrofit 타입이 외부에 노출되는지 검사한다. [Kotlin 검사 명령](verification-matrix.md#kotlin-및-convention-정책)을 참고한다.

## 층

| 모듈 | 대표 테스트 | 확인할 동작 |
| --- | --- | --- |
| `core:model` | `ValueObjectInvariantTest`, `BrandFilterTest` | 값 객체, 거리, `ALTEUL` 그룹, 기타 브랜드를 마지막에 표시 |
| `domain:*` | `StationQueryCacheKeyTest`, `AddressLabelNormalizerTest`, `LocationUseCasesTest` | 검색별 캐시 키, 주소 표시, 위치 조회 |
| `domain:settings` | `UpdateSettingsUseCasesTest` | 반경·유종·브랜드 한 번에 초기화, 정렬·지도 선택 유지 |
| `core:database` | `StationCacheDaoTest`, `GasStationDatabaseMigrationTest` | 검색 결과와 시각을 함께 읽기, 스키마 1~5 이전 과정에서 불일치하는 캐시만 제거 |
| `core:network` | `NetworkStationFetcherTest`, `ProxyStationFetcherTest` | 좌표 변환, 연결 방식별 오류, 프록시 주소, 응답 필드 누락과 빈 배열 구분 |
| `core:location` | `DefaultLocationRepositoryTest`, `GeocoderAsyncLookupTest` | 위치 조회, 주소 변환, 데모 좌표 적용 |
| `core:datastore` | `UserPreferencesSerializerTest` | 설정 직렬화와 복원 |
| `core:designsystem` | `GasStationThemeTokensTest`, `ChromeContractsTest`, `BrandIconTest`, Roborazzi | 주간·야간 토큰, 공통 컴포넌트, 정유사 로고 |
| `data:settings` | `DefaultSettingsRepositoryTest` | 설정값 변환, `KAKAO_NAVI` → `KAKAO_MAP` |
| `data:station` | `DefaultStationRepositoryTest`, `StationRetryPolicyTest`, `LatestWatchIntentGateTest` | 캐시 조합, 재시도, 마지막 북마크 조작 반영 |
| `feature:station-list` | `StationListDecisionSummaryTest`, `StationListPreferencesTest`, `StationListScreenTest`, `StationListObservationRecoveryTest`, Roborazzi | 최저가·평균·공동 최저, 조건 초기화, 위치·관찰·새로고침·명령 대기열·화면 조합 |
| `feature:settings` | `SettingsViewModelTest`, `SettingsDetailRouteTest`, `SettingsDetailLifecycleTest`, `SettingsScreenTest`, Roborazzi | 읽기 재시도, 저장 중 중복 조작 차단, 성공 뒤 복귀와 실패 뒤 재선택 |
| `feature:watchlist` | `WatchlistSummaryUiModelTest`, `WatchlistViewModelTest`, `WatchlistScreenTest`, `WatchlistRouteFeedbackTest`, Roborazzi | 가격이 없는 곳도 목록에 유지하고 평균에서 제외, 삭제 재시도, 화면 복귀 후 실패 안내, 큰 글씨 |
| `app` | `AppStartupGraphTest`, `SplashThemeResourceTest`, `ExternalMapLauncherTest`, `ProdSecretsStartupHookTest` | 시작 설정, 스플래시, 지도 실행, 운영 키 검사 |
| `demo` 경로 | `DemoPermissionFlowTest`, `StationPortfolioFlowTest` | 위치 권한 안내, 관심 저장, 설정 공유와 지도 선택 |
| `benchmark` | `StationListBenchmark` | 앱 시작, 스크롤, 새로고침, 관심 탭 열기 |
| `tools:demo-seed` | `DemoSeedGeneratorTest` | 데모 데이터 생성 |

## 화면 비교

[화면 44종 대조표](design-assets/drive/EVIDENCE.md#승인-당시-44종)의 각 상태에 Compose 테스트 이름 또는 기기 재현 절차를 연결하고 비교 이미지와 결과를 남긴다. Roborazzi는 일반 단위 테스트와 따로 실행한다. `core:designsystem`과 세 화면 모듈의 Android 렌더링 결과를 기준 이미지로 쓴다. 시안의 브라우저 이미지는 나란히 비교할 때만 쓴다. [상태별 재현 기록](design-assets/drive/EVIDENCE.md)에서 기기 캡처와 테스트 이미지를 구분한다. [조작 기록](https://gasstation-demo.vercel.app/reports)은 같은 상태의 전후 장면과 시스템 화면도 포함하므로 사진 수와 상태 수를 따로 센다. [오프라인 자료 검사](../scripts/docs/tests/test_design_assets.py)는 현재 20장과 이전 96장을 구분하고 웹의 반경·유종별 주유소 ID와 가격을 Android 데모 데이터와 대조한다.

- 360×800dp와 390×844dp에서 주간·야간, 글자 100%·200%를 대조한다. 기본 글자의 360×800dp에서는 관심 다섯 행이 하단 탐색 위에 보여야 한다.
- 320dp에서는 마지막 선택지까지 이동하고 430dp에서는 긴 주유소 이름과 여백을 확인한다. 한국어·영어의 가격과 단위, 48dp 터치 영역, TalkBack에서 행과 북마크의 독립된 동작 및 선택 창을 닫은 뒤 초점 복귀를 확인한다.
- 주변은 `station-list-filter-menu`, `station-list-filter-option-<enum>`, `station-list-sort`로 선택과 정렬을 찾는다. 설정은 `settings-row-<routeSegment>`, `settings-option-<enum>`으로 찾고 선택 상태는 semantics로 확인한다.

## 기기 증거

[기기 검증](runbooks/device-verification.md)에서 API 24·28·36의 필수 테스트, 결과 파일, 격리 절차를 확인한다. 지원 환경에서 실행하지 못한 검사는 `NOT RUN`으로 남긴다.

### `demo`

데모 데이터를 초기화하면 주변 목록은 거리순이고 관심 목록은 비어 있다. 가격순과 관심 다섯 곳으로 시작하는 시안과 비교할 때는 앱에서 정렬을 바꾸고 가격순 1·2·3·5·6번째 주유소를 차례로 저장해 조건을 맞춘다. [촬영 예시](design-assets/drive/evidence/current/watch.webp)의 휘발유 평균은 1,982원이다.

권한 허용 뒤 고정 좌표에서 `station-list-watch-toggle` → `bottom-nav-watchlist` → `watchlist-card`로 저장 결과를 확인한다. 설정의 유종이 관심 가격에 반영되고 주변 목록의 주유소를 누르면 선택한 지도 앱에 목적지가 전달되는지 본다.

### `prod`

`prodDebug`를 빌드하고 직접 연결 모드에서 키가 없을 때 앱 시작이 중단되는지 확인한다. 평문 통신이 Opinet에만 허용되는지, Android 백업이 꺼져 있는지도 검사한다.

## 회귀가 큰 곳

- `DefaultStationRepository` — 캐시와 가격 이력 저장, 오래된 데이터 정리, 관심 목록의 대체 가격 조회
- `StationRetryPolicy` — 재시도할 오류와 요청이 취소되거나 교체된 경우 구분

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](offline-strategy.md#기계-판독-정책-계약)

- `StationBucketSnapshotObserver` / `StationFreshnessTicker` / `LatestRefreshGate` — 한 번에 읽은 검색 결과, 시간 경과에 따른 표시, 늦게 끝난 요청의 저장 차단

<!-- station-data-policy-ref: freshness -->[구조화된 `freshness` 계약](offline-strategy.md#기계-판독-정책-계약)

- 주변 목록 — 새 조건으로 바꾼 뒤 이전 결과가 도착하거나 결과 관찰이 끊긴 경우
- ViewModel 통합 테스트 — 설정, 명령 전달, 관심 저장, 위치 조회, 새로고침이 겹치는 경우
- `LatestWatchIntentGateTest` / `WatchedStationDaoTest` — 마지막 조작 반영, `INSERT IGNORE`로 중복 저장 시 순서 유지

[동시성 회귀 검사](verification-matrix.md#station-list-상태-동시성-집중-회귀)는 코루틴 테스트와 Robolectric에서 실행하는 Room 테스트로 확인한다. 앱의 의존성 연결도 함께 점검한다. 연결 기기에서 실행한 결과는 별도로 기록한다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

주소 표시가 달라지면 `domain:location`의 정규화와 `core:location`의 Android 주소 변환을 함께 확인한다. 첫 화면 표시 시점은 `StationListFirstContentPolicy`에서 결정한다.

## 커버리지

`coverageXmlReport`는 JaCoCo 0.8.15로 18개 보고서를 만든다. 전체 18개 모듈에서 `benchmark`를 제외한 17개가 대상이고, 그중 `app`은 `demoDebug`와 `prodDebug`를 나눠 집계한다. `verifyCoverageReport`는 커밋이 일치하는지 확인하고 [최소 커버리지](../config/quality/coverage-policy.json)와 [기준값](../config/quality/coverage-baseline.json) 대비 하락 폭을 검사한다.

```bash
./gradlew coverageXmlReport verifyCoverageReport \
  -Pgasstation.coverageSourceCommit="$(git rev-parse HEAD)" \
  -Pgasstation.coverageEvent=local \
  --warning-mode fail
```

결과는 `build/reports/coverage/verification-summary.json`이다.

## Mutation

PIT는 `domain:station`, `domain:location`, `domain:settings`의 코드에 작은 변화를 주고 테스트가 이를 잡아내는지 검사한다. 실행은 `scripts/quality/run_pitest.sh`를 거친다. 아래 값은 [기준 파일](../config/quality/mutation-baseline.json)에 기록된 `00dbea83`의 결과다.

| 모듈 | KILLED | SURVIVED | NO_COVERAGE | 점수 |
| --- | ---: | ---: | ---: | --- |
| station | 36/66 | 3 | 27 | 45% 이상 |
| location | 53/68 | 12 | 3 | 75% 이상 |
| settings | 8/13 | 5 | 0 | 점수만 기록 |

통과 기준은 `killed * 100 >= floor * total`이다. `settings`도 결과 파일 형식이나 변이 상태가 잘못되면 실패한다. `v*` 태그로 릴리스를 발행하려면 변이 검사를 통과해야 한다.

## 약하게 보는 것

실제 Opinet 서버를 거치는 전체 시나리오와 과거 모든 앱 버전의 호환성은 자동화 범위에 포함하지 않는다. 저장 데이터의 호환성은 Room 스키마별 이전 테스트와 설정 복원 테스트로 확인한다.

## 문서와 테스트

사용자에게 안내하는 동작을 바꿀 때는 다음 사례를 테스트에 반영한다.

- 데모 앱을 새로 시작하면 같은 조건으로 돌아온다. 주소는 행정동까지만 표시한다.
- `hasCachedSnapshot`으로 캐시 유무를 판단한다. 오래된 결과도 유지하고 프록시 응답 필드가 빠져도 기존 캐시를 비우지 않는다.
- 같은 조건의 검색 결과를 관찰하다 실패해도 새로고침으로 복구한다. 겹친 요청 중 마지막 요청의 결과만 저장한다.
- 가격을 알 수 없는 관심 주유소도 목록에 남긴다. 저장이나 삭제에 실패하면 이전 상태를 유지하고 재시도할 수 있다.
- 반경을 넓혀도 휘발유 예시 두 곳의 가격과 위치를 유지한다. 예시 주유소는 안내만 표시하고 실제 주유소는 선택한 지도 앱으로 연결한다. 요청과 실행 결과를 따로 검사한다.
- 최신 결과의 정렬과 브랜드 변경에는 원격 요청이 없다. 현재 반경 안에서 최저가와 평균을 구하고 관심 목록에서는 가격 미확인 항목과 오래된 가격을 구분한다. 가격 누락 시 평균의 분모, 오래된 가격이 없을 때의 문구 생략, 경과 시간의 분·시간·날짜 전환과 공통 시각의 중복 생략을 검사한다. 데모에서는 예시를 불러온 시각을 생략한다. 위치 없이도 저장 목록을 읽고 해제 취소 직후 다시 해제할 수 있다. 실행 취소는 기본 글자와 야간 200%에서 이미지로도 비교한다.
- 설정을 읽기 전에는 기본값을 먼저 표시하지 않는다.
- 사용자가 권한 요청 버튼을 누른 뒤에만 Android 권한 창을 연다. 외부 지도를 열 수 없으면 사용자에게 알린다.

## Build-input integrity와 reproducibility ownership

SHA-256으로 파일이 검토 당시와 같은지 확인한다. 같은 호스트의 독립된 두 작업 디렉터리에서 만든 서명 전 운영 APK의 크기와 해시가 모두 같아야 재현성 검사를 통과한다. [검증 명령](verification-matrix.md), [빌드 입력 관리](runbooks/build-input-provenance.md), [소요 시간](build-velocity.md)을 참고한다.

Gradle 규칙 테스트는 하나의 `Test` 작업에서 다섯 프로세스로 실행한다. 새 테스트 클래스는 따로 등록하지 않아도 실행된다. 전체 제한 시간은 50분, 내부 TestKit 테스트는 15분이다. 바깥쪽 `Test` 작업이 Gradle 도구 모음에서 Adoptium JDK 17과 21을 골라 경로를 전달한다. 테스트 환경은 해당 경로와 주 버전을 확인하며 `java.home`이나 사용자 캐시에서 다른 JDK를 찾지 않는다.

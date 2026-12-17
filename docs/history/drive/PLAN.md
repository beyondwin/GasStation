# 주유주유소 Android 리디자인 실행 계획

> 2026년 12월 12일 승인한 계획이다. 이후 [주변과 관심의 동작](../../design/DESIGN.md)이 바뀌었다. 지금은 위치 없이도 관심 탭을 열 수 있고 관심에서도 길찾기와 가격순 정렬을 지원한다. [변경 전후 비교](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/reports/compare.html#original)에서 확인할 수 있다.

**한눈에 가격, 한 번에 길찾기.** 첫 화면에서 운전자가 가장 싼 곳과 가장 가까운 곳을 비교하고, 원하는 주유소를 한 번 눌러 지도로 보낼 수 있게 한다.

[디자인 기준](../../design/DESIGN.md) · [19쪽 시안](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/GasStation-Design.pdf) · [시안 체험](https://gasstation-demo.vercel.app/) · [README](../../../README.md) · [검증 매트릭스](../../verification-matrix.md)

- **결정됨** · 2026-12-12 승인한 디자인을 `demo`와 `prod`의 공통 Compose 화면에 적용한다. 이름은 주유주유소로 유지한다.
- **구현 기록** · 기준 코드는 `5c37a85`다. [8단계 작업 일지](PROGRESS.md), [시안과 구현 44쌍](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/reports/compare.html), [화면 크기와 접근성](LAYOUT.md)에서 결과와 검증 범위를 확인한다.
- **체크 표시** · 구현 항목 기준이다. 운영 API 통신과 외부 지도 실행 등 기기에서 확인할 수 없었던 범위는 일지에 따로 기록했다.

[1. 동작과 기본값](#1-현재-화면과-동작을-기록하고-조건-초기화를-준비한다) · [2. 디자인 시스템](#2-공통-디자인과-자산을-만든다) · [3. 시작과 탐색](#3-아이콘부터-첫-화면-탭까지-연결한다) · [4. 주변](#4-주변-화면에서-가격-비교부터-지도-실행까지-완성한다) · [5. 실패 복구](#5-위치조회저장-실패에서-다음-행동을-보장한다) · [6. 관심](#6-관심-탭에서-기록이-불완전한-주유소도-비교한다) · [7. 설정](#7-설정-요약과-상세-다섯-곳의-선택을-연결한다) · [8. 최종 검수](#8-전체-앱을-검수하고-readme를-실제-화면으로-교체한다)

## 어떤 동작을 유지하고 바꿀까

| 항목 | Android 적용 기준 |
| --- | --- |
| 첫 실행 | `UserPreferences.default()`의 휘발유·3km·전체 브랜드·거리순·티맵을 유지한다. 새 설치 시 관심은 비어 있다. 시안의 가격순·관심 5곳은 비교용 데이터다. |
| 검색 조건 | 유종·반경·브랜드를 하단 선택 창으로 바꾸고 정렬은 목록 개수 옆으로 옮긴다. 빈 결과의 ‘조건 초기화’는 세 필터만 기본값으로 한 번에 저장한다. 정렬·지도·관심은 유지한다. |
| 가격과 기록 | 기존 `StationListDecisionSummary`와 `WatchlistSummaryUiModel`을 쓴다. 첫 행을 최저가로 간주하지 않는다. 시간과 금액은 실제 결과에서 가져온다. |
| 저장과 길찾기 | 주변 행 본문은 외부 지도로 보내고 북마크는 저장만 한다. 관심은 저장 순서로 비교·해제한다. 위치 조회와 지도 실행은 주변에서 맡는다. |
| 플랫폼 | 주야간·글자 배율은 시스템 설정을 따른다. 런처와 시작 화면에는 새 물방울을 쓴다. 브라우저의 기기 프레임, 가짜 상태 표시줄, 체험 조작부, 시작 버튼은 앱에서 제외한다. |
| 데이터 | 현재 18개 모듈을 유지한다. `prod` 업데이트 시 기존 설정·관심·캐시를 보존한다. `demo`의 시작 시 초기화는 유지한다. Room 스키마, 네트워크, 위치 정책, 경로 인자, 데모 시드는 그대로 둔다. |

## 작업 순서

**1 → 2 → 3 → 4 → 5·6·7 → 8** 순서로 진행한다. 4단계에서 가격 행과 탭의 실제 크기가 정해지면 5·6·7단계는 서로 다른 파일에서 병행할 수 있다. 각 단계에서 코드, 영향받은 테스트, 확인한 이미지를 함께 검토한다.

### 1. 현재 화면과 동작을 기록하고 조건 초기화를 준비한다

- [x] `git status --short`, `git worktree list`, `scripts/agent/preflight.sh`로 시작한다. [모듈 계약](../../module-contracts.md)과 [상태 모델](../../state-model.md)을 확인한다. 기존 테스트와 골든 이미지를 먼저 읽고 변경 전 주변·관심·설정, 권한 안내, 시작 화면을 같은 기기 조건으로 남긴다.
- [x] 첫 골든 갱신 전에 [주변](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/originals/populated.png)·[관심](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/originals/watchlist-five-rows.png)·[설정](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/originals/settings-overview.png) 원본을 시안 폴더에 보존한다. [비교 화면](../../../web/demo/studio.js)의 `originals`가 이 사본을 가리키게 바꾼 뒤 세 화면의 좌우를 확인한다. 같은 빌드 조건으로 APK 크기와 성능 비교의 기준도 확보한다.
- [x] [기본값](../../../domain/settings/src/main/kotlin/com/gasstation/domain/settings/model/UserPreferences.kt)과 [설정 계약](../../../domain/settings/src/main/kotlin/com/gasstation/domain/settings/SettingsRepository.kt)을 기준으로 `domain:settings`에 `ResetSearchFiltersUseCase`를 추가한다. 기존 `updateUserPreferences` 한 번으로 세 필드만 교체한다. 쓰기 3회로 중간 검색 조건이 노출되는 일을 막는다.
- [x] `StationListAction`과 기존 설정 쓰기 경로를 연결한다. 중복 입력, 실패 시 기존 선택 유지, 지도·정렬 보존, 같은 조건에서 불필요한 재조회가 없는지 테스트한다. 이미 기본값인데 결과가 비었으면 ‘다시 시도’를 제공한다.
- [x] 공개 use case 추가에 따른 `domain/settings/api/settings.api` 변경만 검토한다. [ABI 변경 절차](../../runbooks/quality-baselines.md#공개-abi)를 따르고 검증과 기준 갱신을 분리한다.

**완료 기준** · `UserPreferencesTest`, `UpdateSettingsUseCasesTest`, `StationListPreferencesTest`에서 초기화 전후 값과 저장 횟수를 확인한다. `scripts/agent/verify.sh data`, `./gradlew :domain:settings:checkKotlinAbi verifyPublicApiBoundaries :feature:station-list:testDebugUnitTest`가 통과한다.

### 2. 공통 디자인과 자산을 만든다

- [x] [core:designsystem](../../../core/designsystem/src/main/kotlin/com/gasstation/core/designsystem)에서 `Color.kt`, `Typo.kt`, `GasStationThemeDefaults.kt`, `Theme.kt`, `component/UrbanSignal.kt`를 먼저 수정한다. [색·글자·간격 표](../../design/DESIGN.md#설계-원칙)에 맞춰 밝은 화면과 어두운 화면의 배경, 선택, 비활성, 오류, 상승·하락 색을 분리한다. 동적 색상은 계속 끈다.
- [x] Manrope 숫자와 Pretendard 한글의 Android용 글꼴 파일과 라이선스를 준비한다. 웹용 WOFF2는 앱에 복사하지 않는다. API 24에서 숫자·쉼표·원/L·한글 베이스라인과 대체 글꼴을 확인하고 앱 크기 차이를 기록한다.
- [x] `Chrome.kt`, `Rows.kt`, `Metric.kt`, `Guidance.kt`, `BrandIcon.kt`에 가격과 단위, 거리, 변동, 로고, 선택 행, 안내, 재시도, 배너, 하단 탐색을 맞춘다. 공통 컴포넌트는 문구와 동작을 인자로 받는다. 세 입체 삽화는 요약과 빈 화면에만 쓰고 설명이 중복되면 접근성 읽기에서 뺀다.
- [x] 기본 글자에서 주변 행 98dp, 관심 행 108~116dp를 목표로 한다. 높이는 내용에 맞춰 늘어난다. 원본 정유사 로고와 알뜰 그룹을 유지하고 로고 이름은 선택 목록과 접근성 설명에 제공한다.

**완료 기준** · `GasStationThemeTokensTest`, `UrbanSignalContractsTest`, `ChromeContractsTest`, `BrandIconTest`, `RoborazziDesignSystemTest`에서 주야간·선택·비활성·오류가 구별된다. 공통 색 변경으로 영향받은 세 화면도 함께 살핀다.

### 3. 아이콘부터 첫 화면, 탭까지 연결한다

- [x] [마크](../../../web/demo/assets/mark.svg)의 화살표가 비치는 물방울을 `app/src/main/res`의 컬러·단색 벡터, adaptive 아이콘, 5개 밀도의 레거시 PNG와 정적 splash에 일관되게 적용한다. 운영체제가 마스크를 붙일 수 있게 모서리를 중복으로 그리지 않는다.
- [x] `MainActivity`, `SplashExitAnimator`, `StartupDrawReporter`에서 기존 180ms 종료와 애니메이션 꺼짐을 유지한다. 첫 사용 가능 콘텐츠를 알리는 시점을 앞당기지 않는다. 운영체제 시작 화면에서 자동으로 주변 탭으로 이어진다.
- [x] [탐색](../../../app/src/main/java/com/gasstation/navigation)과 공통 하단 바에 주유기·북마크·설정 아이콘과 노란 선택 표시를 적용한다. 설정 상세에서만 탭을 숨긴다. 유효한 좌표가 없으면 관심은 비활성화한다. 상태 표시줄 대비, 제스처·3버튼 영역, 탭 복원과 기준 좌표 변경을 확인한다.

**완료 기준** · `AppIconSourceContractTest`의 기존 색상·실루엣 검사와 `SystemBarPolicyTest`를 새 기준으로 갱신한다. `AppIconResourceTest`, `SplashThemeResourceTest`, `SplashExitAnimatorTest`, `GasStationBottomNavigationTest`와 [런처 기기 검증](../../runbooks/device-verification.md#런처와-시작-화면)을 적용한다.

### 4. 주변 화면에서 가격 비교부터 지도 실행까지 완성한다

- [x] [feature:station-list](../../../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist)의 `StationListScreen`, `StationListQuerySummary`, `StationListCards`에 위치·새로고침, 유종별 최저가·평균·차액, 조건, 개수·정렬, 가격 행 순서로 배치한다. 거리순으로 바꿔도 같은 결과 집합의 최저가는 유지한다.
- [x] 0곳은 요약을 숨기고 1곳은 평균과 차액을 생략한다. 동률은 ‘공동 최저가’, 차액 0원은 절약 문구를 생략한다. 가격 이력 없음·변동 없음·상승·하락을 글자나 기호로도 구별한다.
- [x] `StationListFilterRail`과 `StationListFilterMenu`의 드롭다운을 하단 선택 창으로 교체한다. 보통 글자에서는 조건을 스크롤 상단에 고정한다. 큰 글자에서는 목록 공간을 확보한다. 닫기·바깥 터치·시스템 뒤로가기는 저장 없이 원래 버튼으로 초점을 돌린다.
- [x] 정렬을 옮기면서 `StationPortfolioFlowTest.assertNearbyFilters`의 기존 필터 내부 탐색도 고친다. 선택 창의 바깥 터치 검사는 실제 창 밖을 누르고 주변 탭과 값이 유지되는지 본다. 길찾기와 북마크는 각각 별도 터치·읽기 영역으로 만든다.

**완료 기준** · 강남역 데모의 휘발유·3km·전체 브랜드에서 36곳, 최저 1,968원, 평균 2,070원, 차액 102원을 대조한다. 이 값은 2026-04-18 시드의 확인 예시다. `StationListDecisionSummaryTest`, `StationListScreenTest`, `StationListCommandIntegrationTest`, `StationListWatchMutationTest`와 [주변 집중 회귀](../../verification-matrix.md#변경-유형별-추가-확인)를 통과한다.

### 5. 위치·조회·저장 실패에서 다음 행동을 보장한다

- [x] `StationListBodyState`, `StationListStates`, `StationListRoutePolicy`에서 최초 요청과 재요청, 앱 설정 이동, GPS 설정 이동을 구분한다. 사용자 조작으로만 권한 창을 연다. 설정 복귀와 정밀 → 대략 위치 변경 시 이전 좌표·주소를 노출하지 않는다.
- [x] `StationListBannerModel`과 `StationListStateAssembler`를 따라 대략 위치, 주소 없음, 최초 로딩, 재조회, 응답 지연, 실패, 이전 가격을 표현한다. `StationSearchResult.hasCachedSnapshot`으로 성공한 빈 결과를 보존한다. 저장된 결과가 있으면 갱신 실패에도 유지하고 관찰 실패는 재시도 가능한 배너로 알린다.
- [x] `StationListCommandQueue`의 처리 순서를 유지한다. 회전·백그라운드 복귀 시 지도와 알림이 중복되지 않고, 지도 실행 또는 관심 저장에 실패해도 목록과 기존 관심 상태가 남는다.

**완료 기준** · `StationListObservationRecoveryTest`, `StationListRoutePolicyTest`, `StationListCommandEffectTest`, `DemoPermissionFlowTest`에서 복구 행동을 확인한다. [권한 검증](../../verification-matrix.md#변경-유형별-추가-확인)과 상태 처리 변경 시 [동시성 회귀](../../verification-matrix.md#station-list-상태-동시성-집중-회귀)를 적용한다.

### 6. 관심 탭에서 기록이 불완전한 주유소도 비교한다

- [x] [feature:watchlist](../../../feature/watchlist/src/main/kotlin/com/gasstation/feature/watchlist)의 `WatchlistScreen`, `WatchlistStateScreens`, `WatchlistSummaryUiModel`에 저장 개수, 선택 유종 평균, 최근 확인 시각, 개별 가격·거리·기록 시각을 배치한다.
- [x] 모든 저장 항목을 유지하고 가격이 있는 항목만 평균에 넣는다. 가격이 전부 없으면 ‘가격 정보 없음’을 안내한다. 좌표는 탐색 인자와 `SavedStateHandle`에서 받는다. 주변 정렬·반경·브랜드로 항목을 거르지 않는다.
- [x] 빈 화면에서 주변으로 이동하고, 조회 실패 시 다시 시도한다. 관심 해제에 실패하면 행을 유지하고 복귀 후 동일 오류를 한 번만 안내한다.

**완료 기준** · `WatchlistSummaryUiModelTest`, `WatchlistScreenTest`, `WatchlistRouteFeedbackTest`, `GasStationRootWatchlistLayoutTest`에서 360×800dp 기본 글자 기준 다섯 번째 행이 하단 탐색 위에 온전히 보인다. 200%에서는 마지막 해제 버튼까지 스크롤할 수 있다.

### 7. 설정 요약과 상세 다섯 곳의 선택을 연결한다

- [x] [feature:settings](../../../feature/settings/src/main/kotlin/com/gasstation/feature/settings)의 `SettingsScreen`을 주변 검색·목록 표시·외부 지도로 묶는다. `SettingsDetailScreen`에서 반경 3개, 유종 5개, 브랜드 9개, 정렬 2개, 지도 3개의 설명과 현재 선택을 보여준다.
- [x] `SettingsUiState`와 `SettingsViewModel`의 읽기·저장·실패를 처리한다. 저장 중 누른 항목을 표시하려면 대기 중 선택과 저장된 값을 분리한다. 중복 입력과 뒤로가기를 막고 성공하면 해당 상세만 닫는다. 실패하면 이전 값을 복원하고 상세에서 다시 선택할 수 있게 한다.
- [x] 유종 변경은 주변과 관심, 정렬·브랜드·반경은 주변, 지도 변경은 다음 길찾기에 반영한다. `ExternalMapLauncher`의 설치 앱 호출과 스토어 대체 경로를 보존한다.

**완료 기준** · `SettingsViewModelTest`, `SettingsDetailRouteTest`, `SettingsScreenTest`, `ExternalMapLauncherTest`와 [설정 저장 회귀](../../verification-matrix.md#변경-유형별-추가-확인)를 통과한다. 화면 재생성과 탭 이동 후에도 선택이 일치한다.

### 8. 전체 앱을 검수하고 README를 실제 화면으로 교체한다

- [x] 아래 44개 상태마다 **Compose 테스트 이름 또는 기기 재현 절차**, 확인한 이미지와 결과를 남긴다. 네 모듈의 Roborazzi 기준을 바꿀 때는 변경 이유와 전후 이미지를 먼저 확인하고 [기록과 검증 절차](../../verification-matrix.md#변경-유형별-추가-확인)를 따른다. 브라우저 이미지를 Android 골든으로 쓰지 않는다.
- [x] `demo`의 실제 주간 주변·야간 관심·브랜드 선택·지도 설정과 큰 글자 화면을 캡처한다. README 표지와 상세 이미지를 새 캡처로 교체한 뒤 시안 표기를 정리한다. 디자인 원본과 비교 자료는 보존한다.
- [x] 구현과 맞춰 [디자인 지침](../../../.impeccable.md), [작업 절차](../../agent-workflow.md), [상태 모델](../../state-model.md), [테스트 전략](../../test-strategy.md), [변경 기록](../../../CHANGELOG.md)의 해당 부분을 갱신한다. 버전 변경·외부 게시·릴리스는 별도 작업이다.

## 화면 44종 대조표

[화면 모음](../../../web/demo/screens.js)의 키로 [주변](https://gasstation-demo.vercel.app/#try/near)이나 [야간 관심](https://gasstation-demo.vercel.app/#try/watch/night) 같은 시안을 바로 열 수 있다. 각 상태의 기기 조작 순서와 테스트 함수는 [재현 기록](EVIDENCE.md)에 있다.

| 단계 | 사용자에게 보이는 상황 | 시안 키 | 수 |
| --- | --- | --- | ---: |
| 3 | 앱 시작 | `splash` | 1 |
| 4 | 주변·거리순·유종·반경·브랜드 | `near` `distance` `fuelMenu` `radiusMenu` `brandMenu` | 5 |
| 4 | 결과 없음·한 곳·공동 최저 | `empty` `single` `tie` | 3 |
| 5 | 위치 허용·거부·GPS·대략 위치·지연·실패·주소 없음 | `permission` `denied` `gps` `approx` `locWait` `locFail` `noAddress` | 7 |
| 5 | 최초 조회·갱신·이전 가격·지연·조회 실패 | `loading` `refresh` `stale` `timeout` `failure` | 5 |
| 5 | 관찰 실패·저장된 빈 결과·저장 결과 없음·조건 오류 | `observe` `cachedEmpty` `lost` `readFail` | 4 |
| 5 | 지도 연결·관심 저장 실패 | `mapFail` `toggleFail` | 2 |
| 6 | 관심·빈 목록·일부 또는 전체 가격 없음 | `watch` `noSaved` `missing` `noPrice` | 4 |
| 6 | 관심 로딩·조회 실패·해제 실패 | `watchLoad` `watchFail` `removeFail` | 3 |
| 7 | 설정과 상세 다섯 곳 | `prefs` `radius` `fuel` `brand` `sort` `map` | 6 |
| 7 | 설정 로딩·읽기 실패·저장 중·저장 실패 | `prefLoad` `prefFail` `saving` `saveFail` | 4 |
| | **합계** | | **44** |

## 최종 검증과 인수 조건

1. **읽기와 조작** · 320dp에서는 선택 창 안의 마지막 항목까지 확인한다. 360×800dp와 390×844dp에서 세 탭·설정 상세·오류를 주야간과 100%·200%로 보고 430dp에서는 긴 역명과 여백을 확인한다. 한국어와 영어에서 단위·가격·선택이 잘리지 않아야 한다. 터치 영역은 48dp 이상이다. TalkBack으로 행과 북마크를 따로 읽고, 창을 닫은 뒤 초점이 돌아오는지 확인한다.
2. **자동화** · `station-list-watch-toggle`, `bottom-nav-watchlist`, `watchlist-card`, `station-list-filter-menu`와 옵션 태그를 유지한다. [벤치마크](../../../benchmark/src/main/kotlin/com/gasstation/benchmark/GasStationBenchmarkActions.kt)가 읽는 ‘새로고침’과 ‘가격 갱신 중’을 보존한다. 문구를 바꿀 때는 같은 변경에서 대기 조건과 회귀 검사를 고친다.
3. **로컬 검증** · `scripts/agent/verify.sh auto`로 실제 변경 범위를 확인한다. 분할 작업으로 누락된 범위는 `ui`, `data`, `app`으로 보충한다. `./gradlew :tools:demo-seed:verifyDemoSeedAsset :app:compileDemoDebugAndroidTestKotlin`과 [머지 전 회귀](../../verification-matrix.md#머지-전-확인)를 적용한다. 동일 소스에서 이미 통과한 검사는 중복하지 않는다.
4. **기기 검증** · [기기 런북](../../runbooks/device-verification.md)에 따라 권한 거부 → 허용 → 주변 → 필터 → 관심 저장 → 유종 변경 → 관심 확인 → 지도 선택 → 주변 행 실행을 검증한다. `StationPortfolioFlowTest`의 기록용 런처로 목적지 전달을 확인하고 실제 지도 앱 진입과 `prod` 실조회는 별도로 기록한다.
5. **성능** · [성능 기준](../../performance.md)에 따라 시작·목록 스크롤·갱신·관심 진입과 APK 크기를 같은 조건에서 전후 비교한다. 아이콘 변경은 API 30·37의 애니메이션 기본·꺼짐과 API 37 전후 각 10회 시작 측정을 포함한다. 초기·전체 표시 시간 중앙값 중 하나라도 10%를 초과해 느려지면 원인을 고치고 재측정한다. 실기기 수치와 에뮬레이터 확인을 구분한다.

각 단계는 검증한 커밋 또는 작업 트리, 실행 명령, 결과, 이미지 경로를 남겨야 닫는다. 실행할 수 없는 기기나 외부 앱 검증은 사유와 함께 미실행으로 기록한다. 마지막으로 현재 앱 화면과 README가 일치하는지 확인한다.

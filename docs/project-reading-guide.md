# 읽기 가이드

처음 실행한다면 [시작하기](onboarding/getting-started.md)를, 문제를 재현했다면 [증상별 테스트](onboarding/change-playbook.md)를 참고한다. 아래 표의 이름을 누르면 해당 소스 파일이 열린다.

## 앱 시작과 화면 이동

[`App`](../app/src/main/java/com/gasstation/App.kt)에서 실행 환경에 맞는 초기화를 마치면 [`MainActivity`](../app/src/main/java/com/gasstation/MainActivity.kt)가 화면을 연다. 탭 이동, 설정 상세 화면으로의 전환, 관심 탭에서 선택적으로 사용하는 출발점은 [`GasStationNavHost`](../app/src/main/java/com/gasstation/navigation/GasStationNavHost.kt)에서 확인한다.

| 확인할 동작 | 관련 코드 |
| --- | --- |
| 데모 시작 시 관심 목록과 설정 초기화 | [`DemoSeedStartupHook`](../app/src/demo/kotlin/com/gasstation/startup/DemoSeedStartupHook.kt), [`DemoSeedStartupHookTest`](../app/src/testDemo/java/com/gasstation/startup/DemoSeedStartupHookTest.kt) |
| 데모의 고정 위치와 가격 데이터 | [`DemoLocationModule`](../app/src/demo/kotlin/com/gasstation/DemoLocationModule.kt), [`DemoSeedStationRemoteDataSource`](../app/src/demo/kotlin/com/gasstation/demo/seed/DemoSeedStationRemoteDataSource.kt), [시드 파일](../app/src/demo/assets/demo-station-seed.json) |
| 데모 데이터 생성 | [`DemoSeedGenerator`](../tools/demo-seed/src/main/kotlin/com/gasstation/tools/demoseed/DemoSeedGenerator.kt), [`CommittedDemoSeedAssetTest`](../tools/demo-seed/src/test/kotlin/com/gasstation/tools/demoseed/CommittedDemoSeedAssetTest.kt) |
| 실제 서버 연결과 시작 시 키 확인 | [빌드 설정](../app/build.gradle.kts), [`ProdSecretsStartupHook`](../app/src/prod/kotlin/com/gasstation/startup/ProdSecretsStartupHook.kt) |
| 권한 변경 후 관심 탭의 위치 정보 처리 | [`WatchlistGrantLifecycleTest`](../app/src/test/java/com/gasstation/navigation/WatchlistGrantLifecycleTest.kt) |
| 주유소를 눌렀을 때 지도 앱 실행 | [`StationListAction`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListAction.kt)의 `StationClicked`, [`StationListCommandPayload`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListCommand.kt)의 `OpenExternalMap`, [`ExternalMapLauncher`](../app/src/main/java/com/gasstation/map/ExternalMapLauncher.kt) |

## 주변 검색

[`StationListRoute`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListRoute.kt)가 권한 요청과 화면 이벤트를 처리한다. [`StationListViewModel`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListViewModel.kt)에서 검색 조건을 만들고 각 작업을 연결하는 부분을 확인한 뒤, 문제가 생긴 단계로 이동한다.

| 단계 | 구현 | 관련 테스트 |
| --- | --- | --- |
| 위치 권한과 좌표 확인 | [`LocationStateMachine`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/LocationStateMachine.kt), [`DefaultLocationRepository`](../core/location/src/main/kotlin/com/gasstation/core/location/DefaultLocationRepository.kt) | [`LocationStateMachineTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/LocationStateMachineTest.kt), [`DemoPermissionFlowTest`](../app/src/demoAndroidTest/kotlin/com/gasstation/DemoPermissionFlowTest.kt) |
| 주소 표시 | [`AddressLabelNormalizer`](../domain/location/src/main/kotlin/com/gasstation/domain/location/AddressLabelNormalizer.kt) | [`AddressLabelNormalizerTest`](../domain/location/src/test/kotlin/com/gasstation/domain/location/AddressLabelNormalizerTest.kt) |
| 검색 조건 생성과 결과 구독 | [`StationQuery`](../domain/station/src/main/kotlin/com/gasstation/domain/station/model/StationQuery.kt), [`StationSearchOrchestrator`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationSearchOrchestrator.kt) | [`StationSearchOrchestratorTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/StationSearchOrchestratorTest.kt) |
| 새로고침 | [`RefreshCoordinator`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/RefreshCoordinator.kt) | [`StationListRefreshIntegrationTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/StationListRefreshIntegrationTest.kt) |
| 현재 좌표의 반경 재검사, 브랜드 필터와 정렬 | [`StationSearchResultAssembler`](../data/station/src/main/kotlin/com/gasstation/data/station/StationSearchResultAssembler.kt) | [`StationSearchResultAssemblerTest`](../data/station/src/test/kotlin/com/gasstation/data/station/StationSearchResultAssemblerTest.kt) |
| 캐시 저장과 만료 판단 | [`StationCacheDao`](../core/database/src/main/kotlin/com/gasstation/core/database/station/StationCacheDao.kt), [`StationCachePolicy`](../data/station/src/main/kotlin/com/gasstation/data/station/StationCachePolicy.kt) | [`StationCacheDaoTest`](../core/database/src/test/kotlin/com/gasstation/core/database/station/StationCacheDaoTest.kt), [`StationCachePolicyTest`](../data/station/src/test/kotlin/com/gasstation/data/station/StationCachePolicyTest.kt) |
| 조회 실패와 재시도 | [`DefaultStationRepository`](../data/station/src/main/kotlin/com/gasstation/data/station/DefaultStationRepository.kt), [`StationRetryPolicy`](../data/station/src/main/kotlin/com/gasstation/data/station/StationRetryPolicy.kt) | [`StationRetryPolicyTest`](../data/station/src/test/kotlin/com/gasstation/data/station/StationRetryPolicyTest.kt) |
| 화면 상태 조합 | [`StationListStateAssembler`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListStateAssembler.kt) | [`StationListStateAssemblerTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/StationListStateAssemblerTest.kt) |
| 목록, 주유소 행, 오류 화면 표시 | [`StationListScreen`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListScreen.kt), [`StationListCards`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListCards.kt), [`StationListStates`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListStates.kt) | [`RoborazziStationListScreenTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) |
| 지도 실행과 스낵바 처리 순서 | [`StationListCommandQueue`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListCommandQueue.kt) | [`StationListCommandEffectTest`](../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/StationListCommandEffectTest.kt) |

검색 기록을 재사용하는 조건은 [오프라인 전략](offline-strategy.md)에, 여러 요청이 겹칠 때의 처리 순서는 [상태 모델](state-model.md)에 정리했다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

## 관심과 설정

- **관심 가격**은 [`WatchlistViewModel`](../feature/watchlist/src/main/kotlin/com/gasstation/feature/watchlist/WatchlistViewModel.kt)에서 기준 좌표와 유종을 확인한 뒤 [`ObserveWatchlistUseCase`](../domain/station/src/main/kotlin/com/gasstation/domain/station/usecase/ObserveWatchlistUseCase.kt)를 따라간다. 위치가 없으면 거리와 출발점을 생략한다. 개별 주유소의 가격은 [`WatchlistSummaryAssembler.kt`](../data/station/src/main/kotlin/com/gasstation/data/station/WatchlistSummaryAssembler.kt)에서 선택하고, 평균은 [`WatchlistSummaryUiModel`](../feature/watchlist/src/main/kotlin/com/gasstation/feature/watchlist/WatchlistSummaryUiModel.kt)에서 계산한다.
- **북마크**를 빠르게 여러 번 눌렀을 때는 [`LatestWatchIntentGate`](../data/station/src/main/kotlin/com/gasstation/data/station/LatestWatchIntentGate.kt)를 확인한다. 관심 해제 실패 안내가 반복되거나 사라진다면 [`WatchlistRoute`](../feature/watchlist/src/main/kotlin/com/gasstation/feature/watchlist/WatchlistRoute.kt)와 [`WatchlistRouteFeedbackTest`](../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/WatchlistRouteFeedbackTest.kt)를 함께 읽는다.
- **설정**의 요약 화면인 [`SettingsRoute`](../feature/settings/src/main/kotlin/com/gasstation/feature/settings/SettingsRoute.kt)와 상세 화면인 [`SettingsDetailRoute`](../feature/settings/src/main/kotlin/com/gasstation/feature/settings/SettingsDetailRoute.kt)는 [`SettingsViewModel`](../feature/settings/src/main/kotlin/com/gasstation/feature/settings/SettingsViewModel.kt)을 공유한다. 저장 과정은 [`DefaultSettingsRepository`](../data/settings/src/main/kotlin/com/gasstation/data/settings/DefaultSettingsRepository.kt)와 [`AndroidUserPreferencesDataSource`](../core/datastore/src/main/kotlin/com/gasstation/core/datastore/AndroidUserPreferencesDataSource.kt)에서 확인한다.
- **조건 초기화**가 어떤 설정을 유지하는지는 [`ResetSearchFiltersUseCase`](../domain/settings/src/main/kotlin/com/gasstation/domain/settings/usecase/ResetSearchFiltersUseCase.kt)에서, 기본값은 [`UserPreferences`](../domain/settings/src/main/kotlin/com/gasstation/domain/settings/model/UserPreferences.kt)에서 확인한다.

## 공통 기능과 개발 환경

| 주제 | 참고할 곳 |
| --- | --- |
| 활성 모듈과 의존 방향 | [settings.gradle.kts](../settings.gradle.kts), [아키텍처](architecture.md), [모듈 계약](module-contracts.md) |
| 색상, 글꼴, 공통 컴포넌트 | [디자인 지침](../.impeccable.md), [디자인 시스템](../core/designsystem) |
| 이벤트와 오류 기록 | [`StationEvent`](../domain/station/src/main/kotlin/com/gasstation/domain/station/model/StationEvent.kt), [`StationEventLogger`](../domain/station/src/main/kotlin/com/gasstation/domain/station/StationEventLogger.kt), [`CrashReporter`](../core/observability/src/main/kotlin/com/gasstation/core/observability/CrashReporter.kt) |
| 첫 화면이 준비되는 시점 | [`StationListFirstContentPolicy`](../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListFirstContentPolicy.kt), [`StartupDrawReporter`](../app/src/main/java/com/gasstation/startup/StartupDrawReporter.kt) |
| 성능과 프로파일 | [`StationListBenchmark`](../benchmark/src/main/kotlin/com/gasstation/benchmark/StationListBenchmark.kt), [`BaselineProfileGenerator`](../benchmark/src/main/kotlin/com/gasstation/benchmark/BaselineProfileGenerator.kt), [성능 측정](performance.md) |
| 프록시 전환 | [보안](security-trade-offs.md), [결정 기록](adr/2026-05-18-backend-proxy-escalation.md) |
| 로컬 검사와 CI | [검증 매트릭스](verification-matrix.md), [Android 워크플로](../.github/workflows/android.yml), [기기 검증](runbooks/device-verification.md) |

수정 전에는 [작업 지침](../AGENTS.md)과 [작업 절차](agent-workflow.md)를 읽는다. 관련 문서는 [문서 목록](README.md)에서 찾을 수 있다.

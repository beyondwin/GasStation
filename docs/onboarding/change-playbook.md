# 변경 플레이북

버그를 고칠 때는 먼저 어떤 조건에서 문제가 생기는지 기록한다. 예를 들어 “주변 목록이 비었다”는 제보라면 유종과 반경, 브랜드, 이전 검색 결과, 새로고침 성공 여부가 단서가 된다.

[작업 절차](../agent-workflow.md)에 따라 기존 변경을 확인하고, [읽기 가이드](../project-reading-guide.md)에서 관련 코드를 찾는다. 아래 표는 증상별로 먼저 읽을 테스트다.

## 증상별로 찾는 테스트

| 증상 | 먼저 볼 테스트 |
| --- | --- |
| 위치를 허용했는데 목록이 열리지 않는다 | `DemoPermissionFlowTest`, `StationListLocationIntegrationTest` |
| 작은 화면에서 가격과 거리가 겹친다 | `RoborazziStationListScreenTest`, `StationListScreenTest` |
| 유종을 바꿨는데 이전 검색 결과가 보인다 | `StationSearchOrchestratorTest`, `StationListRefreshIntegrationTest` |
| 새로고침이 실패한 뒤 기존 결과가 사라진다 | `StationListObservationRecoveryTest`, `DefaultStationRepositoryTest`, `StationCacheDaoTest` |
| 조건을 초기화하니 정렬도 바뀐다 | `UpdateSettingsUseCasesTest`, `StationListPreferencesTest` |
| 설정 저장이 실패해도 상세 화면이 닫힌다 | `SettingsViewModelTest`, `SettingsDetailRouteTest` |
| 관심 주유소 개수나 평균이 맞지 않는다 | `WatchlistRepositoryTest`, `WatchlistSummaryUiModelTest` |
| 북마크를 연이어 누르면 저장 상태가 어긋난다 | `LatestWatchIntentGateTest`, `StationListWatchMutationTest` |
| 지도가 두 번 열리거나 실행되지 않는다 | `StationListCommandEffectTest`, `StationListCommandQueueTest`, `ExternalMapLauncherTest` |
| 데모 실행 시 이전 데이터가 남는다 | `DemoSeedStartupHookTest`, `CommittedDemoSeedAssetTest` |

## 버그 수정 예시

새로고침 실패 후 목록이 사라지는 문제라면 같은 조건으로 검색에 성공한 적이 있는지부터 확인한다.

1. `StationCacheDao`가 이전 검색 기록을 반환하는지 확인한다. 검색 결과가 0곳이어도 성공한 기록은 남는다.
2. `StationSearchResult.hasCachedSnapshot` 값을 확인한다. 주유소 개수만 보면 검색에 성공한 적이 없는 경우와 결과가 0곳인 경우를 구분할 수 없다.
3. `StationSearchOrchestrator`가 현재 조건의 결과를 유지하는지, `StationListStateAssembler`가 이를 화면에 반영하는지 확인한다.
4. 문제가 생긴 단계에 재현 테스트를 추가한다. 수정 전에는 실패하고 수정 후에는 통과하는지 확인한다.

지도나 스낵바가 반복되는 문제라면 화면이 중단되고 다시 열릴 때의 처리 순서를 확인한다. `StationListCommandQueue`는 처리한 명령의 ID가 대기열 맨 앞의 ID와 일치할 때만 그 명령을 지운다.

## 기능 추가 예시

설정을 하나 추가한다면 [모듈 계약](../module-contracts.md)을 참고해 다음 순서로 변경한다.

1. `domain:settings`의 `UserPreferences`에 기본값을 정하고 값을 변경하는 유스케이스를 추가한다.
2. `core:datastore`에서 기존 사용자의 저장값을 읽을 수 있는지 확인하고 `data:settings`에서 도메인 모델과 연결한다.
3. `feature:settings`에서 선택과 저장 실패를 처리한다. 검색에 영향을 주는 설정이면 `StationQuery`와 주변 목록 테스트도 갱신한다.
4. 화면 이동이 필요하면 `app`에 연결하고 `demo`와 `prod`에서 달라지는 동작을 확인한다.

## 관련 문서

화면 흐름이 바뀌면 [시작하기](getting-started.md)와 [디자인 지침](../../.impeccable.md)을 확인한다. 검색 상태는 [상태 모델](../state-model.md), 캐시와 재시도는 [오프라인 전략](../offline-strategy.md), 검증 명령은 [검증 매트릭스](../verification-matrix.md)에 반영한다. 다른 문서는 [문서 목록](../documentation-catalog.json)에서 담당 주제를 찾을 수 있다.

수정이 끝나면 [검증과 전달](verification-and-delivery.md)에 따라 결과를 정리한다.

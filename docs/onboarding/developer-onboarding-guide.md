# 개발자 온보딩

[시작하기](getting-started.md)에서 데모를 설치한 뒤, 주변 주유소를 관심 목록에 저장하고 유종을 바꿔 본다. 이 과정에서 위치 권한, 검색 조건, 가격 이력이 각 화면에 어떻게 반영되는지 확인할 수 있다.

코드를 고치기 전에는 [저장소 지침](../../AGENTS.md)과 [작업 절차](../agent-workflow.md)를 읽는다. 문서를 고칠 때는 [문서 작업 규칙](../AGENTS.md)도 확인한다.

## 앱이 시작될 때

[App.onCreate()](../../app/src/main/java/com/gasstation/App.kt)가 `AppStartupRunner`를 실행한다. 초기화를 마치면 `MainActivity`가 Compose 화면을 열고 [GasStationNavHost](../../app/src/main/java/com/gasstation/navigation/GasStationNavHost.kt)가 주변 탭을 표시한다.

- `demo`는 프로세스가 시작될 때마다 캐시와 가격 이력을 데모 데이터로 채우고 설정과 관심 목록을 초기화한다. 위치 권한을 허용하면 강남역의 고정 좌표를 쓴다.
- `prod`는 실제 위치와 네트워크를 사용한다. Opinet에 직접 연결할지 프록시를 거칠지는 앱을 빌드할 때 정한다. 직접 연결할 때는 앱 시작 시 API 키를 검사한다.

## 주변 목록이 표시되기까지

1. `LocationStateMachine`이 권한과 기기의 위치 서비스 상태를 확인하고 좌표와 주소를 받아 온다.
2. `StationListViewModel`이 설정을 읽고 사용 가능한 좌표를 받으면 반경·유종·브랜드·정렬 순서와 함께 `StationQuery`를 만든다.
3. `StationSearchOrchestrator`가 현재 조건에 맞는 결과를 구독한다. `RefreshCoordinator`는 새로고침을 조율한다. 조건이 바뀌면 이전 요청이 뒤늦게 끝나도 새 목록을 덮어쓰지 않는다.
4. `StationListStateAssembler`가 위치, 검색 결과, 갱신 상태를 조합해 화면에 표시할 값을 만든다. 지도 실행이나 스낵바 표시처럼 한 번씩 처리할 동작은 `StationListCommandQueue`에 담는다.

새로고침에 실패해도 같은 검색의 마지막 결과가 있으면 화면에 남긴다. 검색이 성공해 주유소가 0곳이었던 경우에도 `StationSearchResult.hasCachedSnapshot`은 참이다.

실제 주유소를 누르면 설정에서 고른 지도 앱으로 목적지를 보내고, 같은 행의 북마크를 누르면 관심 목록에 저장한다. 두 동작은 같은 화면에서 시작하지만 지도 실행은 `app`이, 관심 목록 저장은 `data:station`이 맡는다.

검색 결과가 언제 바뀌는지는 [상태 모델](../state-model.md), 저장한 결과를 언제 다시 쓸 수 있는지는 [오프라인 전략](../offline-strategy.md)에 있다. 다음 세 항목은 문서 검사 스크립트도 참조한다.

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](../offline-strategy.md#기계-판독-정책-계약)

<!-- station-data-policy-ref: freshness -->[오프라인 전략의 구조화된 `freshness` 계약](../offline-strategy.md#기계-판독-정책-계약)

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](../state-model.md#station-list-결정적-상태-계약)

## 관심 목록과 설정

**관심** 탭은 저장한 주유소를 기준으로 선택한 유종의 가격을 비교한다. `WatchlistSummaryAssembler.kt`는 캐시와 이력에서 같은 유종의 가장 최근 유효한 가격과 시각을 선택한다. 둘 다 없으면 ‘가격 정보 없음’을 표시한다. `WatchlistSummaryUiModel`은 이 주유소를 저장 개수에 포함하고 평균 계산에서는 제외한다.

**설정**의 요약과 상세 화면은 같은 `SettingsViewModel`을 쓴다. 사용자가 항목을 선택하면 `domain:settings`의 유스케이스를 거쳐 저장한다. 저장에 성공하면 요약 화면으로 돌아가고, 실패하면 상세 화면에서 오류를 알린다.

## 증상별로 찾는 테스트

버그를 고칠 때는 먼저 어떤 조건에서 문제가 생기는지 기록한다. “주변 목록이 비었다”는 제보라면 유종과 반경, 브랜드, 이전 검색 결과, 새로고침 성공 여부가 단서가 된다.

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

### 버그 수정 예시

새로고침 실패 후 목록이 사라지는 문제라면 같은 조건으로 검색에 성공한 적이 있는지부터 확인한다.

1. `StationCacheDao`가 이전 검색 기록을 반환하는지 확인한다. 검색 결과가 0곳이어도 성공한 기록은 남는다.
2. `StationSearchResult.hasCachedSnapshot` 값을 확인한다. 주유소 개수만 보면 검색에 성공한 적이 없는 경우와 결과가 0곳인 경우를 구분할 수 없다.
3. `StationSearchOrchestrator`가 현재 조건의 결과를 유지하는지, `StationListStateAssembler`가 이를 화면에 반영하는지 확인한다.
4. 문제가 생긴 단계에 재현 테스트를 추가한다. 수정 전에는 실패하고 수정 후에는 통과하는지 확인한다.

지도나 스낵바가 반복되는 문제라면 화면이 중단되고 다시 열릴 때의 처리 순서를 확인한다. `StationListCommandQueue`는 처리한 명령의 ID가 대기열 맨 앞의 ID와 일치할 때만 그 명령을 지운다.

### 기능 추가 예시

설정을 하나 추가한다면 [모듈 계약](../module-contracts.md)을 참고해 다음 순서로 변경한다.

1. `domain:settings`의 `UserPreferences`에 기본값을 정하고 값을 변경하는 유스케이스를 추가한다.
2. `core:datastore`에서 기존 사용자의 저장값을 읽을 수 있는지 확인하고 `data:settings`에서 도메인 모델과 연결한다.
3. `feature:settings`에서 선택과 저장 실패를 처리한다. 검색에 영향을 주는 설정이면 `StationQuery`와 주변 목록 테스트도 갱신한다.
4. 화면 이동이 필요하면 `app`에 연결하고 `demo`와 `prod`에서 달라지는 동작을 확인한다.

## 확인하고 공유하기

[검증 매트릭스](../verification-matrix.md)에서 검사를 고른다. 관심 목록의 평균 계산을 바꿨다면 가격이 없는 주유소를 포함한 단위 테스트부터 실행한다. 화면 표시까지 달라졌다면 해당 화면의 테스트와 실제 모습도 확인한다.

커밋 전 `git status --short`와 `git diff --cached`로 다른 작업의 변경이 섞이지 않았는지 확인한다. [기여 안내](../../CONTRIBUTING.md)에 따라 독립적으로 되돌릴 수 있는 단위로 커밋한다.

결과를 공유할 때는 다른 사람이 같은 조건에서 재현할 수 있도록 다음을 남긴다.

- 브랜치와 변경 전후 커밋, 주요 파일과 달라진 동작
- 실행한 명령과 결과, 실패 후 수정했다면 그 원인과 다시 확인한 범위
- 확인하지 못한 기기나 빌드, 원격 CI 등과 그 이유

PR에는 [템플릿](../../.github/PULL_REQUEST_TEMPLATE.md)에 따라 문서 영향과 수정 경로를 적고, 화면이 달라졌다면 스크린샷이나 영상을 첨부한다.

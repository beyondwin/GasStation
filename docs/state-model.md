# 상태 모델

주변과 관심은 같은 설정을 읽지만 검색 조건을 적용하는 방식이 다르다. 주변에서는 반경·유종·브랜드에 맞는 주유소를 찾는다. 관심에서는 저장한 주유소를 그대로 두고 선택한 유종의 가격을 비교한다.

## 층

| 상태 | 담당 | 유지 기간 |
| --- | --- | --- |
| 검색 조건, 정렬, 지도 앱 | `UserPreferences` | `prod`는 재시작 후에도 유지한다. `demo`는 프로세스를 시작할 때 초기화한다. |
| 검색 결과와 가격 이력, 관심 주유소 | Room | [오프라인 전략](offline-strategy.md)에 따라 보관한다. |
| 관심 탭의 기준 좌표와 위치 권한 수준 | `GasStationNavHost` | 화면을 복원할 때 현재 권한과 대조한다. |
| 위치, 검색 진행 상황, 새로고침, 대기 중인 명령 | `StationListViewModel`과 아래 담당 클래스 | ViewModel이 유지되는 동안 남는다. |
| 주변·관심·설정 화면 | `StationListUiState`, `WatchlistUiState`, `SettingsUiState` | 각 ViewModel이 최신 데이터로 다시 만든다. |
| 동작 기록과 오류 보고 | `StationEvent`, `CrashReporter` | 화면 복원에 사용하지 않는다. |

## 영속 선호

`UserPreferences`에는 반경(`searchRadius`), 유종(`fuelType`), 브랜드(`brandFilter`), 정렬(`sortOrder`), 지도 앱(`mapProvider`)이 들어 있다. `core:datastore`가 값을 저장하고 `data:settings`의 `DefaultSettingsRepository`가 저장 형식과 도메인 모델 사이를 변환한다.

새로 설치한 앱과 프로세스를 다시 시작한 `demo`의 기본값은 3km, 휘발유, 전체 브랜드, 거리순, 티맵이다. 주변과 설정 화면은 DataStore의 첫 값을 기다린다. 저장된 설정을 읽기도 전에 기본값으로 검색을 시작하면 사용자가 고른 조건과 다른 가격이 잠시 보일 수 있다.

이전 버전에서 저장한 `KAKAO_NAVI`는 `KAKAO_MAP`으로, 브랜드 필터 `RTO`·`RTX`·`NHO`는 `ALTEUL`로 읽는다. 다음에 설정을 저장할 때는 현재 이름을 쓴다.

## 목록 런타임

| 담당 | 하는 일 |
| --- | --- |
| `LocationStateMachine` | 권한, GPS, 위치 조회, 주소 조회에 각각 번호를 붙여 늦게 도착한 응답을 걸러 낸다. |
| `StationSearchOrchestrator` | 현재 검색 조건에 맞는 결과를 구독하고 오류가 나면 기존 결과를 보여줄 수 있는지 확인한다. |
| `RefreshCoordinator` | 위치 조회와 새로고침을 조율한다. 새 요청으로 교체된 작업은 결과를 전달하지 않는다. |
| `StationListCommandQueue` | 화면에서 실행할 명령을 접수 순서대로 보관한다. |
| `StationListStateAssembler` | 저장소를 읽거나 네트워크를 호출하지 않고 전달받은 값으로 화면 상태를 만든다. |
| `StationListViewModel` | 사용자 동작을 담당 클래스에 전달하고 설정 읽기와 쓰기를 관리한다. 조합한 상태를 화면에 전달한다. |

### 권한과 위치

앱이 그리는 위치 안내 화면에서 사용자가 권한 요청 버튼을 누르면 Android가 시스템 권한 창을 띄운다. 대략적인 위치만 허용해도 검색할 수 있다. 정밀 위치에서 대략적인 위치로 바꾸면 이전 좌표와 주소를 지운다. 권한이 없으면 주변 화면은 데모 좌표나 캐시를 사용하지 않는다. 기기 위치가 꺼져 있을 때는 위치 설정으로 안내한다.

관심 탭을 복원하거나 앱으로 돌아올 때 위치 권한 수준이 달라졌으면 기준 좌표와 이전 관심 화면의 탐색 기록을 지운다. 저장한 주유소는 유지한다. 대기 중인 길찾기 명령은 실행 시점에도 위치를 사용할 수 있고 좌표가 일치할 때만 출발점을 전달한다. 목적지와 선택한 지도 앱은 그대로 둔다.

### 검색 결과와 가격 요약

위치 권한, GPS, 좌표, 설정이 모두 준비되면 `StationQuery`를 만든다. 새 위치를 받거나 반경·유종을 바꾸면 갱신한다. 브랜드·정렬만 바뀌면 [같은 캐시](offline-strategy.md#캐시-키)를 새 조건으로 다시 읽는다. 정확한 좌표·반경·유종이 같은 요청이 진행 중이면 합류한다. 아니면 첫 관찰 결과를 기다려 캐시가 없거나 오래됐을 때만 갱신한다. 최신 빈 결과도 재사용한다. 화면은 현재 조건과 일치하는 결과만 표시한다.

| `StationSearchResult` 필드 | 의미 |
| --- | --- |
| `stations` | 필터와 정렬을 적용한 목록 |
| `freshness` | 마지막 갱신 이후 경과 시간에 따른 `Fresh` 또는 `Stale` |
| `fetchedAt` | 마지막으로 검색에 성공한 시각 |
| `hasCachedSnapshot` | 해당 검색의 성공 기록이 있는지 여부. 결과가 0건이어도 기록이 있으면 참이다. |

`StationListDecisionSummary`는 거리순에서도 **검색 결과 전체의 최저가**를 표시한다. 결과가 없으면 요약을 숨기고 한 곳이면 평균과 차액을 생략한다. 두 곳 이상이면 평균을 원 단위로 반올림하고 최저가보다 높을 때만 차액을 표시한다. 최저가가 같은 곳이 여럿이면 **공동 최저가**로 표시하고 미터 단위 거리와 ID 오름차순으로 이동할 곳을 정한다. 요약을 누르면 조건이 유지되는 동안 해당 행으로 이동한다. 주유량은 20·40·60L 중 선택한다. 화면의 기본값은 40L이며 저장하지 않는다. 예상 차액은 반올림한 평균과 최저가의 차이에 주유량을 곱한 값이다. 이동 비용은 제외한다.

### 빈 목록과 조건 초기화

반경·유종·브랜드 중 하나라도 기본값과 다르면 빈 목록에 **조건 초기화**를 표시한다. 모두 기본값이면 **다시 시도**를 표시한다.

`ResetSearchFiltersRequested`를 받으면 `ResetSearchFiltersUseCase`가 3km·휘발유·전체 브랜드를 한 번에 저장한다. 정렬·지도 앱·관심 목록은 유지한다. 아직 설정을 읽지 못했거나 이미 기본 조건이면 저장을 건너뛴다. 저장 중에는 `pendingPreferenceWrite`로 조건과 정렬의 중복 변경을 막는다. 저장에 실패하면 기존 조건을 유지하고 오류를 알린다.

## 전면 실패

주변 화면은 위치 권한, 기기 위치, 설정 읽기, 검색 결과 순으로 확인한다. 앞 단계에서 사용자 조치가 필요하면 그 안내부터 표시한다.

- **위치 조회나 새로고침 실패** — 표시할 결과가 있으면 목록을 유지하고 스낵바로 알린다. 결과가 없을 때만 `LocationTimedOut`, `LocationFailed`, `RefreshTimedOut`, `RefreshFailed` 중 해당 오류를 화면 전체에 표시한다.
- **검색 결과 구독 중단** — 저장소가 예외를 던지거나 예기치 않게 구독을 종료하면 `observationFailed`를 설정한다. 기존 결과가 있으면 목록 위에 오류 배너를 표시한다. 없으면 다시 시도할 수 있는 오류 화면을 연다.

**다시 시도**(`RetryClicked`)는 실패한 단계부터 시작한다. 설정을 읽지 못했다면 설정을 다시 읽고, 검색 결과 구독이 끊겼다면 원격 조회 없이 같은 조건으로 다시 구독한다. 그 밖에는 위치부터 확인한다. 상단 버튼이나 당겨서 새로고침을 사용하면 끊긴 구독을 복구한 뒤 위치와 가격도 갱신한다.

## 관심

`WatchlistViewModel`은 `SavedStateHandle`에서 기준 좌표를 읽되 좌표가 없으면 거리와 지도 출발점을 생략한다. 설정에서 유종을 받아 `WatchlistQuery`를 만든다. 저장 시각이 최근인 순서로 보여주고, 같은 시각이면 주유소 ID 오름차순으로 정렬한다. 설정이나 관심 목록을 읽지 못하면 `RetryLoad`로 다시 구독한다.

`WatchlistSummaryUiModel`은 저장한 주유소 수와 가격을 확인한 주유소 수를 구분한다. 예를 들어 5곳을 저장하고 4곳에서만 경유 가격을 확인했다면 제목 옆에는 **5**를 표시하고 평균은 4곳의 가격으로 계산한다. 화면 읽기 프로그램에는 **저장한 5곳**이라고 안내한다. 요약은 **5곳 중 4곳 기준**으로 표시한다. 모든 곳에 가격이 있으면 **5곳 기준**으로 줄인다. 나머지 행에는 **가격 정보 없음**만 표시하고 시각과 변동은 생략한다.

가격순으로 바꾸면 가격 없는 곳을 마지막에 둔다. 저장순으로 돌아가면 원래 순서를 복구한다. 오래된 가격은 [캐시 정책](offline-strategy.md)에 따라 평균에 포함하고 한 곳 이상일 때만 **오래된 가격 1곳**처럼 수를 표시한다. 모든 가격이 비어 있으면 요약에도 **가격 정보 없음**을 표시한다. 최근 확인 시각은 가격이 있는 곳 중 가장 늦은 시각이다.

- 운영 앱은 요약에 **최근 확인 3분 전**처럼 표시한다. [주유소마다 확인 시점이 다른 예시](../feature/watchlist/src/test/snapshots/watchlist-check-ages.png)처럼 요약과 다른 값만 이름 아래에 표시한다. 가격은 있지만 시각이 없으면 **확인 시각 없음**으로 표시한다.
- 1분 미만은 **방금 전**, 1시간 미만은 분, 24시간 미만은 시간으로 표시한다. 이후에는 기기 날짜를 기준으로 **어제**, **2일 전**부터 **6일 전**까지, 그보다 오래되면 **4/18**처럼 표시한다. 해가 다르면 연도도 붙인다.
- 관심 탭이 보일 때만 경과 시간을 분 단위로 갱신한다. 이때 가격을 새로 조회하지 않으며 5분 초과 판단은 기존 캐시 정책을 따른다.
- 데모의 관심 탭에는 **데모 가격**만 표시하고 예시를 불러온 시각과 경과 시간, 오래된 가격 수는 생략한다.

주변에서 저장하고 관심에서 바로 해제하는 등 요청이 겹치면 `LatestWatchIntentGate`가 같은 주유소에 대한 마지막 요청만 반영한다. 이미 저장한 곳을 다시 저장해도 처음 기록한 `watchedAt`은 바뀌지 않는다. `WatchMutationResult.Committed`일 때만 `WatchToggled`를 기록한다.

해제 직후 스낵바에서 취소하면 원래 저장 시각으로 복원한다. 저장·해제·취소는 같은 주유소 ID로 순서를 관리한다. 저장이나 해제가 실패하면 이전 상태를 유지하고 다시 시도할 수 있도록 안내한다. 관심 화면의 해제 실패 메시지는 화면이 다시 활성화될 때까지 ViewModel에 남는다. 스낵바 표시를 마친 뒤 메시지 ID가 일치할 때만 지운다. 코루틴 취소는 오류로 표시하지 않는다.

## 설정

요약과 상세 화면 다섯 개는 같은 `SettingsViewModel`을 쓴다. 첫 설정값을 기다리는 동안은 `Loading`, 읽기에 실패하면 `LoadFailed` 상태가 된다. `RetryLoad`로 설정을 다시 구독할 수 있다.

`Ready.preferences`는 저장된 값이고 `pendingSelection`은 사용자가 방금 선택한 값이다. 선택한 행에만 **저장 중**을 표시하고 중복 선택과 뒤로 가기를 막는다. 저장 중 설정 구독이 끊기면 쓰기가 끝난 뒤 다시 구독한다.

- 저장에 성공하면 새 값을 반영한다. `SelectionSaved(section, id)`를 받은 상세 화면이 요약으로 돌아간다.
- 저장에 실패하면 대기 중인 선택을 지우고 최근에 읽은 설정을 유지한다. `SaveFailed(section, id)`를 받은 상세 화면에서 오류를 확인하고 다시 선택할 수 있다.

## UI command

화면이 잠시 보이지 않아도 실행해야 할 명령은 ViewModel의 `StationListCommandQueue`에서 순서대로 처리한다. 스낵바 표시(`ShowSnackbar`), 위치 설정 열기(`OpenLocationSettings`), 지도 앱 열기(`OpenExternalMap`)가 여기에 해당한다.

맨 앞 명령이 정상적으로 끝나고 코루틴이 여전히 활성 상태일 때만 해당 ID를 확인해 대기열에서 제거한다. 처리 중 오류가 나거나 취소되면 다음 `ON_START` 또는 화면이 다시 연결될 때 재시도한다. 따라서 외부 앱이 두 번 열릴 수 있다. 프로세스를 다시 시작하면 대기열은 복원되지 않는다.

## 이벤트

| 이벤트 | 기록 시점 |
| --- | --- |
| `WatchToggled` | 관심 주유소 저장 또는 해제가 확정됐을 때 |
| `SearchRefreshed` | 새 검색 결과를 저장했을 때 |
| `CompareViewed` | 관심 ViewModel이 첫 결과를 받았을 때 한 번. 빈 목록도 포함한다. |
| `ExternalMapRequested` | 주변 명령을 등록하거나 관심에서 길찾기를 요청한 시점 |
| `ExternalMapFinished` | 지도 실행, 스토어 실행, 실패, 데모 안내 중 하나. 주변 명령 재전달은 같은 ID로 중복 집계하지 않는다. 로그에 좌표와 이름은 남기지 않는다. |
| `RefreshFailed`, `LocationFailed`, `RetryAttempted` | 새로고침 실패, 위치 조회 실패, 재시도 결과를 기록할 때 |

## Station-list 결정적 상태 계약

아래 JSON은 [station-list-state-contract.json](station-list-state-contract.json)과 같은 값으로 유지한다. 테스트 수와 기기별 실행 결과는 이 계약에 포함하지 않는다.

<!-- station-list-state-contract:start -->
```json
{
  "schemaVersion": 1,
  "contractId": "station-list-state-concurrency-v1",
  "location": {
    "owner": "LocationStateMachine",
    "generations": ["permission", "gps", "locationRequest", "addressRequest"],
    "providerBoundary": "suspend_outside_lock_then_active_check_and_atomic_commit",
    "precisionDowngrade": "clear_coordinates_address_and_recovery",
    "superseded": "normal_silent"
  },
  "observation": {
    "owner": "StationSearchOrchestrator",
    "failureBoundary": "inside_active_query_session",
    "normalCompletion": "observation_failed",
    "cancellation": "rethrow",
    "sameQueryRetry": "resubscribe_without_remote_refresh",
    "queryChange": "project_only_matching_query_and_clear_old_failures",
    "cacheEvidence": "hasCachedSnapshot"
  },
  "watch": {
    "owner": "LatestWatchIntentGate",
    "domainResult": "WatchMutationResult",
    "key": "stationId",
    "sharedOperations": ["updateWatchState", "removeWatchedStation", "restoreWatchedStation"],
    "onConflict": "insert_ignore_preserves_original_watchedAt",
    "ordering": ["watchedAtEpochMillis DESC", "stationId ASC"],
    "superseded": "normal_silent"
  },
  "command": {
    "owner": "StationListCommandQueue",
    "stateField": "StationListUiState.pendingCommands",
    "delivery": "viewmodel_lifetime_fifo",
    "acknowledgement": "exact_head_after_normal_handler_completion_and_active_check",
    "handlerFailure": "retain_head_for_next_start_or_attachment",
    "externalSideEffect": "at_least_once",
    "processDeathPersistence": "not_promised"
  },
  "refresh": {
    "owner": "RefreshCoordinator",
    "work": "single_exact_identity_job",
    "displayChange": "join_active_or_wait_for_snapshot_refresh_only_missing_or_stale",
    "completion": "registered_before_start_and_identity_guarded",
    "query": "revalidate_exact_coordinates_radius_fuel_and_deliver_latest_display",
    "address": "caller_scope_nonblocking_after_successful_acquisition",
    "resultDelivery": "inline_suspending_callback",
    "superseded": "normal_silent"
  },
  "projection": {
    "owner": "StationListStateAssembler",
    "input": "StationListStateInputs",
    "purity": ["no_io", "no_coroutines", "no_clock", "no_logging", "no_mutation"],
    "cacheMarker": "hasCachedSnapshot",
    "listIdentityOwner": "projectStationSearchResult"
  },
  "viewModel": {
    "owner": "StationListViewModel",
    "responsibilities": [
      "viewmodel_lifetime_collection",
      "preference_read_write_admission",
      "action_routing",
      "typed_result_translation",
      "assembler_publication",
      "foreground_gps_suspend_bridge"
    ],
    "forbiddenResponsibilities": [
      "location_or_address_generation",
      "refresh_job_or_work_identity",
      "search_session_retry_or_cache_failure_policy",
      "ui_field_projection_or_body_precedence",
      "command_retention_or_acknowledgement_policy",
      "watch_latest_intent_serialization",
      "one_shot_effect_stream"
    ]
  },
  "verification": {
    "primary": "host_coroutine_room_robolectric_and_app_graph",
    "connectedDeviceRequired": false,
    "connectedDeviceEvidence": "not_claimed"
  }
}
```
<!-- station-list-state-contract:end -->

다른 문서에서는 [참조 목록](station-list-state-contract-consumers.json)에 따라 이 절에 링크한다.

## 한 줄

주변 화면에서 동작을 추적하려면 `StationListViewModel.onAction`에서 시작해 [해당 동작을 처리하는 클래스](#목록-런타임)를 거쳐 `StationListStateAssembler`가 만든 화면 상태를 확인한다.

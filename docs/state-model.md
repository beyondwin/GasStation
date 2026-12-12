# 상태 모델

상태가 어디서 생기고 얼마나 사는지 설명한다. 요청 세대, 명령 대기열, 화면 조합은 [아키텍처 쉬운 말](architecture.md#쉬운-말)을 본다.

## 층

| 층 | 대표 타입 | 유지 | 역할 |
| --- | --- | --- | --- |
| 영속 선호 | `UserPreferences` | `prod`는 재시작 후에도 유지, `demo`는 프로세스 시작 시 초기화 | 반경, 유종, 브랜드, 정렬, 지도 앱 |
| 목록 위치 | `LocationStateMachine` | ViewModel 동안 | 권한, GPS, 좌표, 주소 |
| navigation 좌표 | `GasStationNavHost` | navigation graph 동안 | 관심 탭, 거리 기준 |
| 목록 검색 | `StationSearchOrchestrator` | ViewModel 동안 | query, 캐시, 관찰 결과, 전면 실패 |
| 목록 refresh | `RefreshCoordinator` | ViewModel 동안 | 한 번에 하나의 refresh |
| 목록 UI 조합 | `StationListStateAssembler` | 조합 결과는 ViewModel 동안 | 최종 `StationListUiState` |
| 목록 연결 | `StationListViewModel` | ViewModel 동안 | 수집, action, 게시 |
| 저장소 읽기 | `StationSearchResult`, `WatchedStationSummary` | 다시 계산 가능 | 화면에 그릴 데이터 |
| 설정 화면 | `SettingsUiState` | 선호값에서 재생성 | 라벨과 옵션 |
| UI command | `StationListCommandQueue` | ViewModel 동안 | snackbar, 위치 설정, 외부 지도 FIFO |
| 이벤트 | `StationEvent` | 저장하지 않음 | 관찰/진단 |
| 비치명 보고 | `CrashReporter` | 저장하지 않음 | nonfatal 예외 |

## 영속 선호

원천은 `UserPreferences` 하나다. 저장은 `core:datastore`, 매핑은 `data:settings`. Nearby와 Settings는 DataStore 첫 값이 오기 전에 `UserPreferences.default()`를 쓰지 않는다. 기본값은 새 저장소와 demo 초기화에 쓰고, 설정을 읽은 뒤에는 검색 조건의 변경 여부를 판단하거나 사용자가 조건을 초기화할 때도 쓴다.

포함하는 값: `searchRadius`, `fuelType`, `brandFilter`, `sortOrder`, `mapProvider`.

`demo`는 시작 때 default로 덮어 같은 검토 상태를 만든다. Kakao 이름은 `KAKAO_MAP`이다. 옛 `KAKAO_NAVI`는 읽을 때 복원한다.

## 목록 런타임

한 reducer가 아니다.

- `LocationStateMachine` — 권한, GPS, 좌표, 주소, 네 요청 세대
- `StationSearchOrchestrator` — 검색, 캐시, 관찰, 전면 실패
- `RefreshCoordinator` — 위치 획득과 한 번에 하나인 새로고침
- `StationListCommandQueue` — 들어온 순서 대기열과 맨 앞 항목만 승인
- assembler — 한 시점 입력을 화면으로 모은다. 저장·네트워크 없음
- ViewModel — 연결만. 요청 세대, 새로고침 신원, 재시도, 화면 조합, 대기열 정책을 다시 구현하지 않는다

이 값은 저장되지 않는다. 화면을 떠나면 사라진다.

권한 dialog는 CTA에서만 연다. 거부는 demo 좌표나 캐시보다 먼저다. 정밀 권한이 대략으로 낮아지면 좌표와 주소를 지운다. GPS 꺼짐은 권한 거부와 다른 안내다.

앱은 관심 탭의 기준 좌표와 함께 위치 권한 수준을 보관한다. 탭 복원과 앱 복귀 시 권한이 달라지면 좌표와 이전 관심 경로를 지운다. 이미 저장된 관심 주유소는 유지된다. 대기하던 지도 명령의 출발점은 실행 당시에도 위치를 사용할 수 있고 좌표가 일치할 때만 전달한다. 목적지와 지도 앱 선택은 유지한다.

저장소 예외나 예기치 않은 관찰 종료는 현재 session의 `observationFailed`가 된다. 캐시가 있으면 기존 결과와 오류 배너를 함께 보여주고, 없으면 다시 시도할 수 있는 실패 화면을 보여준다. `RetryClicked`는 설정 읽기가 실패했으면 설정을 다시 읽고, 검색 관찰이 실패했으면 같은 query를 다시 구독한다. 그 밖에는 위치부터 새로고침한다. 상단·당겨서 새로고침은 실패한 관찰을 다시 구독한 뒤 위치와 원격 refresh를 진행한다. 캐시 의미는 `hasCachedSnapshot`만 쓴다.

Nearby는 권한, GPS, 좌표, 설정이 준비된 뒤에만 `StationQuery`를 만든다. 좌표가 있는 상태에서 반경·유종·브랜드·정렬이 바뀌면 refresh를 다시 요청한다. 브랜드·정렬은 캐시 키가 아니지만 읽기 모델에는 들어간다.

`StationListDecisionSummary`는 현재 조건에 맞는 모든 결과에서 최저가를 찾는다. 거리순에서도 같은 최저가를 보여준다. 결과가 없으면 요약을 숨기고, 한 곳이면 평균과 차액을 생략한다. 두 곳 이상이면 평균을 원 단위로 반올림하고 최저가와의 차액이 양수일 때만 표시한다. 최저가가 같은 곳이 여럿이면 `공동 최저가`라고 표시한다.

빈 결과에서 반경·유종·브랜드 중 하나라도 기본값과 다르면 `조건 초기화`, 같으면 다시 시도를 제공한다. `ResetSearchFiltersRequested`는 `ResetSearchFiltersUseCase`로 3km·휘발유·전체 브랜드를 한 번에 저장한다. 정렬·길찾기 앱·관심 목록은 유지한다. 설정을 읽기 전이거나 이미 기본 조건이면 초기화를 건너뛴다. 주변에서 설정을 쓰는 동안 `pendingPreferenceWrite`로 조건과 정렬의 중복 변경을 막고, 실패하면 저장된 조건을 유지한 채 안내한다.

`StationSearchResult`:

| 필드 | 의미 |
| --- | --- |
| `stations` | 목록에 그릴 항목 |
| `freshness` | `Fresh` 또는 `Stale` |
| `fetchedAt` | 마지막 성공 시각 |
| `hasCachedSnapshot` | 이 버킷에 스냅샷 마커가 있는지 |

빈 성공과 캐시 없음은 다르다. body 순서는 permission → GPS → 설정 실패/로딩 → 스냅샷 없는 실패/로딩 → 결과다.

## 전면 실패

캐시가 있으면 위치·refresh 실패에도 목록을 유지하고 snackbar를 보여준다. 관찰 실패는 목록 위의 오류 배너로 계속 알린다. 캐시가 없을 때만 `LocationTimedOut`, `LocationFailed`, `RefreshTimedOut`, `RefreshFailed`가 전면 실패가 된다. orchestrator는 캐시가 정말 없는지 확인한 뒤에만 확정한다.

## 관심

좌표는 `SavedStateHandle`에서 읽고 유종은 설정 첫 값을 기다린다. 저장 시각이 최신인 순서로, 같은 시각이면 주유소 ID 오름차순으로 보여준다. 반경·브랜드·주변 정렬은 포함 여부와 순서를 바꾸지 않는다.

`WatchlistSummaryUiModel`은 저장한 모든 곳을 세고 선택 유종의 가격이 있는 곳만 평균에 넣는다. 가격이 없는 행은 `가격 정보 없음`으로 남기고 모두 없으면 평균을 0원으로 표시하지 않는다. 최근 확인 시각은 각 행의 확인 시각 중 가장 늦은 값이다. 모두 없으면 `아직 확인한 기록이 없어요`를 보여준다.

watch 변경은 station ID별 마지막 의도만 Room에 들어간다. 반복 ON은 처음 `watchedAt`을 지킨다. `WatchToggled`는 `Committed`만 기록한다. 저장·해제 실패는 이전 관심 상태를 유지하고 다시 시도 안내를 보여준다. cancellation은 사용자 오류로 바꾸지 않는다. 관심 화면의 제거 실패 안내는 ViewModel에 ID로 남겨, 화면이 다시 활성화되어 snackbar 표시를 마친 뒤 같은 ID를 확인했을 때만 지운다.

## 설정

요약과 상세 다섯 곳은 같은 `SettingsViewModel`을 쓴다. 첫 설정값을 기다리는 동안 `Loading`, 읽기에 실패하면 `LoadFailed`를 보여준다. `RetryLoad`는 설정을 다시 구독한다.

`Ready.preferences`는 저장된 값이고 `pendingSelection`은 저장을 요청한 선택지다. 해당 행에만 `저장 중`을 표시하고 중복 선택과 뒤로 가기를 막는다. 저장 중 설정 관찰이 끊기면 쓰기가 끝난 뒤 다시 구독한다.

- 성공하면 저장 결과를 반영하고 `SelectionSaved(section, id)`을 받은 해당 상세에서 요약으로 돌아간다.
- 실패하면 대기 중인 선택을 지우고 최근에 읽은 설정을 유지한다. `SaveFailed(section, id)`을 받은 해당 상세에서 안내를 보고 다시 선택할 수 있다.

## UI command

프로세스 재시작 후 복원하지 않지만, collector가 잠시 없어도 잃으면 안 되는 반응은 ViewModel FIFO에 둔다.

- `ShowSnackbar`
- `OpenLocationSettings`
- `OpenExternalMap`

head의 handler가 정상 끝나고 coroutine이 살아 있을 때만 그 ID를 승인한다. 실패·취소한 head는 다음 START에서 다시 시도한다. 외부 실행은 at-least-once다. 정확히 한 번이나 process-death 복원은 약속하지 않는다.

## 이벤트

화면 복원용이 아니다.

- `WatchToggled` — 저장/해제 성공
- `SearchRefreshed` — 스냅샷 저장 성공
- `CompareViewed` — 관심 비교가 처음 보일 때 한 번
- `ExternalMapOpened` — 지도 앱 요청. 실제 실행 성공이 아님
- `RefreshFailed`, `LocationFailed`, `RetryAttempted`

## Station-list 결정적 상태 계약

아래 JSON은 구조화 source와 같아야 한다. 테스트 수나 기기 상태는 넣지 않는다.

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
    "queryChange": "clear_old_unkeyed_result_and_failures",
    "cacheEvidence": "hasCachedSnapshot"
  },
  "watch": {
    "owner": "LatestWatchIntentGate",
    "domainResult": "WatchMutationResult",
    "key": "stationId",
    "sharedOperations": ["updateWatchState", "removeWatchedStation"],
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
    "completion": "registered_before_start_and_identity_guarded",
    "query": "revalidate_before_refresh_and_terminal_delivery",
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

이 계약을 바꾸면 JSON source와 이 block을 같이 고친다. 여덟 consumer는 정책을 다시 쓰지 말고 이 heading만 가리킨다.

## 한 줄

- 오래 남는 선택: `UserPreferences`
- 실행 중 위치: `LocationStateMachine`
- 검색/캐시/실패: `StationSearchOrchestrator`
- 새로고침: `RefreshCoordinator`
- 명령 대기열: `StationListCommandQueue`
- 연결: `StationListViewModel`
- 최종 화면: `StationListStateAssembler`

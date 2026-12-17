# 오프라인 전략

주변 검색이 실패해도 같은 조건으로 마지막에 받아 둔 결과는 그대로 보여준다. 검색에 성공했지만 주유소가 한 곳도 없었다면 그 사실도 저장한다. `StationSearchResult.hasCachedSnapshot`으로 이전에 검색에 성공한 적이 있는지 확인한다.

## 새로고침이 실패하면

| 마지막 검색 결과 | 새로고침 실패 시 화면 |
| --- | --- |
| 아직 성공한 적이 없거나 캐시가 만료되어 삭제됨 | 오류 화면에서 다시 시도할 수 있다. |
| 검색에 성공했지만 결과가 0건 | 빈 목록을 유지하고 갱신 실패를 알린다. |
| 주유소를 한 곳 이상 찾음 | 이전 목록에 현재 브랜드 필터와 정렬을 적용하고 갱신 실패를 알린다. |

위치 권한이 없거나 기기 위치가 꺼져 있으면 먼저 [위치 안내](state-model.md#목록-런타임)를 표시한다.

## 저장

| Room 테이블 | 저장하는 내용 |
| --- | --- |
| `station_cache` | 검색 조건별로 마지막에 받은 주유소 목록 |
| `station_cache_snapshot` | 검색에 성공한 시각. 결과가 0건이어도 이 기록을 남긴다. |
| `station_price_history` | 주유소와 유종별로 최근에 확인한 가격 10건 |
| `watched_station` | 관심 주유소의 ID, 이름, 브랜드, 좌표, 저장 시각 |

## 캐시 키

`StationQueryCacheKey`는 위치를 250m 단위로 나눈 구역(버킷), 검색 반경, 유종으로 구성한다. 예를 들어 같은 위치에서 휘발유를 검색할 때 거리순을 가격순으로 바꾸더라도 같은 캐시를 쓴다. 현재 좌표로 거리를 다시 계산한 뒤 반경 이하인 행만 필터·정렬·요약에 사용한다. 전부 제외돼도 원래 마커와 확인 시각을 유지한다. 이동으로 새로 들어온 주유소가 캐시에 없으면 다음 조회가 성공해야 보인다.

브랜드나 정렬만 바꾸면 `StationSearchResultAssembler`가 캐시 원본에 새 조건을 적용한다. 최신 스냅샷이 있으면 빈 결과도 다시 요청하지 않는다. 첫 관찰로 캐시 상태를 확인한 뒤 오래됐거나 없을 때만 갱신한다. 정확한 좌표·반경·유종이 같은 갱신이 진행 중이면 그 결과를 기다린다. 같은 버킷 안에서 이동해도 거리는 현재 좌표에서 다시 계산하고 반경 밖의 행은 요약에서도 제외한다. 길찾기 앱 선택은 검색에 영향을 주지 않는다.

## 관찰

캐시가 바뀔 때마다 `RoomStationBucketSnapshotObserver`는 성공 시각을 담은 마커와 주유소 행을 하나의 Room transaction 안에서 읽는다. 두 시점의 데이터가 섞이지 않도록 `StationBucketSnapshot` 하나로 전달한다.

- 마커가 없으면 관찰자는 행을 빈 목록으로 정규화한다. 남아 있는 행은 화면에 표시하지 않는다. 이때 `hasCachedSnapshot`은 `false`다.
- 마커만 있으면 `hasCachedSnapshot`이 `true`인 빈 목록을 반환한다.
- 마커와 행이 모두 있으면 주유소 ID 오름차순(`stationId ASC`)으로 읽고 관심 여부와 가격 변동을 덧붙인다. 좌표나 가격이 유효하지 않은 행은 제외한다.

## 가격을 마지막으로 확인한 시각

`StationCachePolicy`는 마지막 갱신 후 5분까지는 `Fresh`로, 5분이 넘으면 `Stale`로 분류한다. 오래된 결과도 화면에 남기고 마지막 갱신 시각을 함께 표시한다.

`StationFreshnessTicker`가 스냅샷마다 경과 시간을 확인하므로 데이터베이스에 변화가 없어도 표시가 바뀐다. 결과가 0건이어도 마찬가지다. 이때 관심 목록이나 가격 이력을 다시 구독할 필요는 없다.

## 성공한 새로고침

같은 캐시 키로 요청이 겹치면 `LatestRefreshGate`가 가장 최근 요청에만 저장을 허용한다. `fetchedAt`은 guarded write 안에서, 즉 저장이 허용된 뒤 데이터베이스에 쓸 행을 만들기 직전에 기록한다. 서로 다른 키의 요청은 독립적으로 처리한다.

`DefaultStationRepository`는 다음 작업을 한 트랜잭션으로 처리한다.

1. 해당 키의 기존 주유소 행을 새 결과로 교체하고 성공 시각을 갱신한다.
2. 가격 이력을 추가하고 주유소·유종별로 최근 10건만 남긴다.
3. 7일보다 오래된 캐시 행과 마커를 삭제한다.

저장이 끝나면 `StationEvent.SearchRefreshed`를 기록한다. 같은 키의 요청이 모두 끝날 때까지는 종료 표시(tombstone)를 남겨 둔다. 나중에 같은 번호를 다시 발급했을 때 이전 요청과 새 요청을 혼동하는 문제(ABA)를 막기 위해 번호를 발급한 객체까지 대조한다.

## 실패한 새로고침

`StationRetryPolicy`는 시간 초과(`Timeout`), 통신 오류(`Network`), HTTP 408·429·500~599 응답에 한해 500ms 뒤 한 번 더 요청한다. 잘못된 응답(`InvalidPayload`)이나 알 수 없는 오류(`Unknown`)에는 자동으로 재시도하지 않는다. 같은 캐시 키로 새 요청이 시작되면 이전 요청은 재시도나 오류 보고 없이 종료한다.

프록시가 `stations: []`를 반환하면 검색에 성공한 것으로 보고 이전 목록을 비운다. 반대로 `stations`가 없거나 `null`이면 이전 목록을 유지한다. 요청 유종과 같지 않은 proxy 행은 거부한다. 유종이 다르거나 필수 값이 잘못된 항목을 제외한 뒤 한 건도 남지 않으면 `InvalidPayload`로 처리한다.

## 기계 판독 정책 계약

아래 JSON은 [station-data-policy.json](station-data-policy.json)과 같은 값으로 유지한다. 문서 검사는 재시도, 오래된 가격의 기준 시간, 데이터베이스 버전과 마이그레이션 시작 버전을 Kotlin 코드와 대조한다.

<!-- station-data-policy:start -->
```json
{
  "schemaVersion": 1,
  "contractId": "station-data-correctness-v1",
  "retry": {
    "maxRetries": 1,
    "delayMs": 500,
    "retryableReasons": ["Timeout", "Network"],
    "retryableHttpStatuses": [408, 429],
    "retryableHttpRanges": [
      {"minInclusive": 500, "maxInclusive": 599}
    ],
    "nonRetryableReasons": ["InvalidPayload", "Unknown", "Cancellation", "Superseded"],
    "nonRetryableHttpRanges": [
      {"minInclusive": 400, "maxInclusive": 407},
      {"minInclusive": 409, "maxInclusive": 428},
      {"minInclusive": 430, "maxInclusive": 499}
    ],
    "unlistedHttpRetryable": false
  },
  "freshness": {
    "storagePrecisionMs": 1,
    "fresh": {"operator": "<=", "ageMs": 300000},
    "stale": {"operator": ">", "ageMs": 300000},
    "firstStaleAgeMs": 300001,
    "timeCrossingWithoutRoomMutation": true,
    "tickerOwnership": "one_cancellable_ticker_per_atomic_snapshot",
    "metadataSubscriptionsRestartOnTimeCrossing": false
  },
  "superseded": {
    "completion": "normal_silent",
    "forbiddenSideEffects": [
      "Retry",
      "FailureReport",
      "SnapshotWrite",
      "HistoryWrite",
      "Prune",
      "SearchRefreshed",
      "RetryAttempted"
    ]
  },
  "schema": {
    "exportedVersions": [
      {"version": 1, "introducingCommit": "e64634f", "room": "2.6.1", "ksp": "1.9.23-1.0.20"},
      {"version": 2, "introducingCommit": "a705fdb", "room": "2.8.4", "ksp": "2.3.6"},
      {"version": 3, "introducingCommit": "9b070ab", "room": "2.8.4", "ksp": "2.3.6"},
      {"version": 4, "introducingCommit": "014127f", "room": "2.8.4", "ksp": "2.3.6"},
      {"version": 5, "introducingCommit": "da96a5f", "room": "2.8.4", "ksp": "2.3.7"}
    ],
    "currentVersion": 5,
    "currentV5MatchesHistorical": true,
    "supportedMigrationStarts": [1, 2, 3, 4],
    "v2ToV3PriceHistory": "intentional_disposable_reset",
    "v4SuccessfulEmptyMarkerPreserved": true,
    "migrationVerificationOwner": "docs/offline-strategy.md#마이그레이션-검증-기록"
  }
}
```
<!-- station-data-policy:end -->

## 마이그레이션 검증 기록

2026-10-28에 API 37 / arm64-v8a 에뮬레이터에서 [로컬 기기 모드](runbooks/device-verification.md#로컬-연결-기기에서-개발-테스트)로 `:core:database:connectedDebugAndroidTest`를 실행했다. `GasStationDatabaseMigrationInstrumentedTest` 7개가 모두 통과했다. 결과 경로는 `core/database/build/outputs/androidTest-results/connected/debug/`다.

Robolectric 마이그레이션 테스트 6개와 기기 테스트 코드 컴파일도 통과했고, 패키지에 포함된 스키마 1~5를 원본과 대조했다. 정규 API 24·28·36 환경과 실기기는 이 기록의 범위에서 제외한다.

3→4 마이그레이션은 같은 버킷의 갱신 시각이 모두 일치할 때만 마커를 복원한다. 시각이 섞여 있으면 해당 버킷의 캐시만 비우고 관심 주유소와 가격 이력은 보존한다.

## 관심 fallback

관심 목록은 `watched_station`에서 시작한다. 저장 시각이 최근인 순서로 읽고, 같은 시각에 저장한 곳은 주유소 ID 오름차순(`stationId ASC`)으로 표시한다. 주변 검색의 반경·브랜드·정렬은 적용하지 않는다.

1. 같은 주유소와 유종의 최신 캐시 가격과 유효한 이력 가격 가운데 확인 시각이 가장 늦은 기록을 쓴다. 동시각이면 캐시가 우선이다. 가격과 확인 시각은 같은 기록에서 가져온다.
2. 변동액은 선택한 시각보다 앞선 직전 이력과 비교한다. 직전 값이 없거나 무효이면 표시하지 않는다.
3. 둘 다 없으면 이름과 **가격 정보 없음**을 표시하고 확인 시각과 변동을 생략한다. 이 주유소는 평균 계산에서 제외한다.

거리 계산에는 유효한 캐시 좌표를 우선 사용하고, 없으면 관심 목록에 저장한 좌표를 쓴다. 저장한 좌표 자체가 잘못된 행은 제외한다.

## demo / prod

두 빌드 모두 같은 캐시와 가격 비교 규칙을 쓴다. `demo`는 앱 프로세스를 시작할 때마다 캐시와 가격 이력을 시드 파일로 다시 채우고 관심 목록과 설정을 초기화한다. `prod`는 이전에 저장한 데이터를 유지하고 오피넷이나 프록시 서버에서 새 가격을 가져온다.

## 운영

- 오피넷 직접 연결과 데모 시드 생성에는 `opinet.apikey`가 필요하다. 프록시를 쓸 때는 [API 키 관리 방법](security-trade-offs.md#api-키)을 따른다.
- `CrashReporter.recordNonFatalSafely`는 보고 중에 예외가 나도 원래 오류를 유지한다. 코루틴 취소와 치명적인 `Error`는 호출자에게 전달한다.
- Room은 `exportSchema = true`로 스키마를 내보낸다. 버전별 정보는 위 JSON의 `schema` 항목에 있다.

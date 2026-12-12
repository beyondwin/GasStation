# 아키텍처

주변 화면은 좌표와 설정으로 주유소를 검색하고, 관심 화면은 저장한 주유소의 가격을 비교한다. 두 화면 모두 `domain:station`의 계약을 통해 같은 저장소를 사용한다.

[앱 실행 방법](../README.md#실행) · [모듈별 책임](module-contracts.md) · [검증 명령](verification-matrix.md)

## 쉬운 말

| 용어 | 코드 | 의미 |
| --- | --- | --- |
| 관심 | `watchlist` | 사용자가 북마크로 저장한 주유소 목록 |
| 버킷 | `StationQueryCacheKey` | 같은 위치 구역·검색 반경·유종으로 묶은 캐시 단위 |
| 스냅샷 | `StationBucketSnapshot` | 한 버킷에서 마지막으로 검색에 성공한 시각과 그때 받은 주유소 목록 |
| 스냅샷 마커 | `station_cache_snapshot` | 결과가 0건이어도 남는 검색 성공 기록 |
| 오래된 결과 | `StationFreshness.Stale` | 마지막 갱신 후 일정 시간이 지나 안내가 필요한 결과 |
| 주소 | `currentAddressLabel` | 현재 위치를 설명하는 화면 문구. 검색에는 좌표를 사용한다. |
| 요청 세대 | `generation` | 요청마다 붙이는 번호. 늦게 도착한 이전 응답을 구분한다. |
| 명령 대기열 | `StationListCommandQueue` | 스낵바 표시나 지도 열기처럼 화면에서 실행할 명령을 순서대로 보관하는 곳 |
| 화면 상태 조합 | `StationListStateAssembler` | 위치·설정·검색 결과 등을 화면에서 사용할 하나의 상태로 만드는 과정 |

캐시 유무는 `StationSearchResult.hasCachedSnapshot`으로 확인한다. 목록이 비어 있어도 검색에 성공한 기록이 있을 수 있다.

## 한눈에

`feature:*`는 사용자 입력과 화면 표시를 맡고, `data:*`는 데이터를 가져와 저장한다. 양쪽이 사용하는 계약은 `domain:*`에 두고 `app`에서 구현을 연결한다.

```mermaid
flowchart LR
    User[운전자] --> App["app<br/>시작 · 이동 · flavor"]
    App --> Feature["feature<br/>화면 · 상태"]
    App --> Data["data<br/>캐시 · 원격 조합"]
    Feature --> Domain["domain<br/>계약 · use case"]
    Data --> Domain
    Feature --> Core["core<br/>공유 기반"]
    Data --> Core
```

`feature:station-list`는 `domain:location`의 유스케이스로 위치를 요청한다. `core:location`이 이 계약을 구현하고 `app`이 Hilt로 연결한다.

주변 목록에서 주유소 행을 누르면 선택한 지도 앱으로 목적지를 보낸다. 북마크를 누르면 관심 목록에 저장한다. 관심 탭에서도 같은 지도 실행 정책을 사용한다. 데모의 가상 목적지는 앱에서 안내하고 외부 앱에 전달하지 않는다. 해제 취소는 원래 저장 시각을 복원한다.

## 데이터가 흐르는 길

주변 화면은 저장된 검색 결과를 구독하면서 새 가격을 요청한다. 응답이 도착해 저장소가 갱신되면 같은 구독을 통해 화면도 바뀐다.

```mermaid
sequenceDiagram
    actor User as 운전자
    participant List as 주변 목록
    participant Location as 위치 상태
    participant Search as 검색 결과 구독
    participant Refresh as 새로고침
    participant Store as 저장소
    User->>List: 앱을 연다
    List->>Location: 권한 · GPS · 좌표
    Location-->>List: 사용 가능한 좌표
    List->>List: 설정과 좌표로 StationQuery 생성
    List->>Search: 현재 조건 전달
    Search->>Store: 스냅샷 구독
    List->>Refresh: 새로고침 요청
    Refresh->>Store: 현재 검색 조건으로 갱신
    Store-->>Search: 스냅샷 전달
    Search-->>List: 주유소 목록과 갱신 시각
    User->>List: 관심 저장
    List->>Store: 관심 주유소 저장
```

검색 결과 구독과 새로고침은 [서로 다른 클래스](state-model.md#목록-런타임)가 맡는다. 덕분에 새 가격을 받아오지 못해도 이전 결과를 계속 표시할 수 있다.

## 모듈 그래프

```mermaid
flowchart LR
    app["app"] --> fstation["feature:station-list"]
    app --> fsettings["feature:settings"]
    app --> fwatch["feature:watchlist"]
    app --> dstation["data:station"]
    app --> dsettings["data:settings"]
    app --> cdesign["core:designsystem"]
    app --> clocation["core:location"]
    app --> cnetwork["core:network"]
    app --> cdatabase["core:database"]
    app --> cmodel["core:model"]
    app --> cobserve["core:observability"]
    app --> domSettings["domain:settings"]
    app --> domStation["domain:station"]

    fstation --> domSettings
    fstation --> domStation
    fstation --> domLocation["domain:location"]
    fstation --> cdesign
    fstation --> cmodel

    fsettings --> domSettings
    fsettings --> cdesign
    fsettings --> cmodel

    fwatch --> domStation
    fwatch --> domSettings
    fwatch --> cmodel
    fwatch --> cdesign
    cdesign --> cmodel

    dstation --> domStation
    dstation --> cnetwork
    dstation --> cdatabase
    dstation --> cmodel
    dstation --> cobserve

    dsettings --> domSettings
    dsettings --> cstore["core:datastore"]

    cnetwork --> cmodel

    clocation --> domLocation
    clocation --> cmodel
    clocation --> cobserve
    domSettings --> cmodel
    domLocation --> cmodel
    domStation --> cmodel

    tools["tools:demo-seed"] --> cnetwork
    tools --> domStation
    tools --> cmodel
    benchmark["benchmark"] --> app
```

화살표는 Gradle의 `implementation(project(...))`, `api(project(...))`와 benchmark의 `targetProjectPath`를 따른다. `feature:station-list`와 `core:location`이 모두 `domain:location`에 의존한다. `data:station`은 위치 구현을 참조하지 않고 `StationQuery`로 좌표를 받는다.

`domain:location`이 권한 상태(`LocationPermissionState`)와 조회 결과(`LocationLookupResult`)를 정의한다. `core:location`은 Android 위치 객체를 `Coordinates`로 변환해 전달한다.

## 모듈 책임

| 모듈 | 맡는 일 |
| --- | --- |
| `app` | 앱 시작, 화면 이동, 빌드별 구현 연결, 지도 앱 실행 |
| `feature:station-list` | 위치 요청, 주변 검색과 새로고침, 가격 비교, 관심 저장 |
| `feature:settings` | 설정 요약과 상세 화면, 저장 결과 표시 |
| `feature:watchlist` | 저장한 주유소 비교와 관심 해제 |
| `domain:location` | 위치 조회·권한·주소에 관한 계약 |
| `domain:settings` | `UserPreferences`와 설정을 읽고 바꾸는 유스케이스 |
| `domain:station` | 검색과 관심 비교에 관한 계약, `StationEvent` |
| `data:settings` | 저장 형식과 도메인 모델 사이의 변환 |
| `data:station` | 원격 조회, 캐시와 가격 이력 관리, 관심 목록 조합, 재시도 |
| `core:model` | 좌표, 금액 등 값 객체와 공통 열거형 |
| `core:observability` | 특정 SDK에 의존하지 않는 오류 보고 인터페이스 |
| `core:designsystem` | 주간·야간 테마, 가격·선택·상태 컴포넌트, 브랜드 이미지 |
| `core:location` | 기기 위치 조회, 좌표를 주소로 변환, 데모 위치 적용 |
| `core:network` | 오피넷·프록시 통신과 좌표 변환 |
| `core:database` | Room 데이터베이스, DAO, 마이그레이션 |
| `core:datastore` | 사용자 설정 직렬화와 저장 |
| `tools:demo-seed` | 데모용 JSON 생성과 검증 |
| `benchmark` | 데모 앱 성능 측정과 Baseline Profile 생성 |

허용된 의존성과 코드를 배치할 때 주의할 점은 [모듈 계약](module-contracts.md)에 정리했다.

## UI

[디자인 기준](design-assets/drive/DESIGN.md)에 맞춰 `core:designsystem`이 강조색 `#FFDC00`, 주간·야간 테마와 서체를 제공한다. 숫자에는 Manrope를, 본문에는 Pretendard를 사용한다. `DrivePrice`는 금액과 단위를 한 묶음으로 읽히게 하고, 주변 화면의 하단 선택 창과 설정 상세 화면은 `DriveChoice`를 함께 쓴다. `feature:*`가 각 화면의 상태 분기와 문구를 맡는다.

- 주변은 현재 조건의 최저가를 49sp, 주유소별 가격을 29sp 기준으로 표시한다. 선택한 정렬은 행 순서에만 영향을 준다.
- 관심은 저장한 주유소의 가격을 28sp 기준으로 표시한다. 좁은 화면과 큰 글자에서는 가격과 단위에 공간을 먼저 내주고 행 높이를 늘린다.
- 설정은 주변 검색·목록 표시·외부 지도 세 그룹으로 나뉜다. 각 항목을 누르면 해당 설정의 상세 화면이 열린다.
- `app`은 주변·관심·설정 하단 탐색을 제공하고 설정 상세에서만 숨긴다.

주유소 행에는 로고만, 브랜드 선택 목록에는 로고와 이름을 함께 표시한다. RTO/RTX/NHO는 `ic_rtx`, ETC는 `ic_etc`를 쓴다. RTO/RTX/NHO의 개별 브랜드 값은 유지하고 필터에서만 `알뜰`로 묶는다.

런처 아이콘(`ic_brand_drop`), 단색 아이콘(`ic_brand_drop_monochrome`), 시작 화면(`ic_splash_foreground`)에는 같은 물방울과 화살표 모양을 쓴다.

`installSplashScreen()`은 `super.onCreate()` 전에 호출한다. 첫 프레임이 준비되면 180ms 동안 아이콘을 1.06배로 키우며 시작 화면을 투명하게 만든다. 시스템 애니메이션이 꺼져 있으면 바로 제거한다. `demo`의 시드 초기화는 `App.onCreate()`에서 끝난다. 시작 화면을 닫기 위해 별도로 권한이나 네트워크 응답을 기다리지 않는다.

## 런타임

### 목록

1. `GasStationNavHost`가 주변 화면을 연다. 위치 권한이 없으면 앱이 먼저 이유를 설명하고, 사용자가 버튼을 누를 때 Android 권한 창을 요청한다. 사용자가 두 번 이상 거부하고 Android가 권한 설명을 더 이상 요구하지 않으면 버튼이 앱 설정으로 연결된다.
2. 주변 화면은 설정 유스케이스가 첫 값을 전달할 때까지 기다린다. 위치 권한과 GPS를 확인하고 좌표와 설정이 준비되면 `StationQuery`를 만든다.
3. `StationSearchOrchestrator`가 현재 조건의 검색 결과를 구독한다. 저장소는 성공 시각과 주유소 목록을 같은 트랜잭션에서 읽어 `StationSearchResult`를 만든다.
4. `StationListStateAssembler`가 위치, 설정, 검색 결과 등을 `StationListUiState`로 조합한다. 어떤 내용을 먼저 보여줄지는 `toBodyState()`가 결정한다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

주변 화면에 첫 검색 결과나 오류 화면이 그려지면 `StartupDrawReporter`가 `reportFullyDrawn()`을 한 번 호출한다. 위치 권한 안내, GPS 안내, 첫 로딩 화면은 이 측정에서 제외한다.

### 새로고침

`RefreshCoordinator`는 한 번에 하나의 새로고침을 관리한다. 사용자가 직접 새로고침하면 위치부터 확인하고, 같은 위치에서 검색 조건만 바꾸면 기존 좌표로 다시 조회한다. 주소를 찾는 동안에도 가격을 조회할 수 있다.

같은 캐시 키로 요청이 겹치면 저장소는 가장 최근 요청의 결과로만 스냅샷과 가격 이력을 갱신한다. 실패했을 때 보여줄 결과와 재시도 기준은 [오프라인 전략](offline-strategy.md)에 있다.

### 설정

요약과 상세 화면은 같은 `SettingsViewModel`을 사용한다. [방금 선택한 값과 저장된 값](state-model.md#설정)을 구분해 표시하고, 저장에 성공하면 상세 화면에서 요약으로 돌아간다. 주변에서 조건을 초기화할 때도 `domain:settings`를 거쳐 반경·유종·브랜드를 한 번에 바꾼다.

### 관심

관심 탭은 위치 없이도 사용할 수 있다. 기준 좌표가 없으면 거리와 길찾기 출발점을 생략한다. 기준 좌표가 바뀌면 이전 관심 화면을 다시 사용하지 않는다. 저장한 주유소는 그대로 두고 현재 위치에서 거리를 다시 계산한다. 가격을 찾는 순서는 [관심 목록의 가격 표시 기준](offline-strategy.md#관심-fallback)을 따른다.

### 외부 지도

`IntentExternalMapLauncher`가 사용자가 선택한 티맵·카카오맵·네이버지도의 패키지를 지정해 목적지를 전달한다. 카카오맵에는 유효한 출발점도 함께 보낸다. 지도 앱을 열 수 없으면 먼저 Play 스토어 앱을 열고, 실패하면 웹 페이지를 연다. 둘 다 열 수 없으면 스낵바로 알린다.

## 데모와 운영 앱의 차이

| 빌드 | 시작 시 실행하는 코드 | 위치와 가격 조회 |
| --- | --- | --- |
| `demo` | `DemoSeedStartupHook`이 캐시와 가격 이력을 시드로 채우고 관심 목록과 설정을 초기화한다. | 위치 권한 허용 후 강남역 2번 출구 좌표와 앱에 포함된 데이터를 사용한다. |
| `prod` | `ProdSecretsStartupHook`이 직접 연결의 키 또는 프록시의 기본 주소를 확인한다. | 기기 위치를 받아 오피넷 또는 프록시 서버에 조회한다. |

## 기억할 규칙

- `AppConfigModule`이 `NetworkRuntimeConfig`로 연결 방식을 지정한다. 오피넷에 직접 연결할 때는 앱에서 WGS84 좌표를 KATEC으로 바꾼다. 프록시에는 위도와 경도를 보낸다. 키와 서버 주소 설정은 [보안](security-trade-offs.md)을 따른다.
- `UserPreferencesSerializer`는 설정을 한 줄에 한 항목씩 `키=값` 형식으로 저장한다. 앱은 Android 클라우드 백업을 사용하지 않는다.
- `StationEvent` 기록 중 예외가 나도 사용자가 요청한 검색이나 저장은 계속 처리한다.
- [앱 빌드 설정](../app/build.gradle.kts)에서 `release`는 코드와 리소스 축소를 모두 켠다. `benchmark`는 이 설정을 상속하고 디버그 키로 서명한다.

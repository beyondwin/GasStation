# 아키텍처

어디가 무엇을 맡고, 데이터가 어떻게 흐르는지 설명한다. 제품 소개는 `README.md`, 검증 명령은 `docs/verification-matrix.md`다.

## 쉬운 말

코드 이름은 그대로 두고, 뜻만 풀어 둔다.

| 쉬운 말 | 코드·문서에서 | 뜻 |
| --- | --- | --- |
| 관심 | `watchlist` | 저장한 주유소를 다시 비교하는 화면 |
| 스냅샷 | 캐시 목록 | 한 검색 칸의 마지막 성공 결과. 실패해도 버리지 않는다 |
| 스냅샷 마커 | `station_cache_snapshot` | 그 칸이 한 번이라도 성공했는지 표시. 0건 성공도 남긴다 |
| 오래됨 | `stale` | 신선도 기준을 넘긴 상태. 목록은 유지하고 안내만 한다 |
| 주소 라벨 | 표시용 주소 | 검색 입력이 아니다. 목록에는 행정동까지만 보여준다 |
| 요청 세대 | `generation` | 같은 종류의 요청 번호. 늦게 온 이전 결과는 버린다 |
| 명령 대기열 | FIFO `StationListCommandQueue` | 스낵바, 위치 설정, 외부 지도를 들어온 순서대로 처리 |
| 화면 조합 | `projection`, assembler | 여러 입력을 최종 화면 상태로 모은다. 저장·네트워크는 하지 않는다 |
| 지금 문서 | live 문서 | 현재 동작을 설명한다. 이력 폴더는 그때의 기록이다 |

캐시가 있는지는 `fetchedAt != null`이 아니라 `hasCachedSnapshot`으로 본다.

## 한눈에

화면은 저장 구현을 모르고, 계약은 화면을 모른다. `app`이 둘을 이어 준다.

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

주변 목록에서 주유소 행을 누르면 선택한 지도 앱으로 목적지를 보낸다. 북마크를 누르면 관심 목록에 저장한다. 관심 탭에서는 저장한 곳의 가격을 비교하고 저장을 해제할 수 있다.

## 데이터가 흐르는 길

주변 목록이 중심이다. 권한·GPS·좌표와 저장된 설정이 준비된 뒤에만 검색이 시작된다.

```mermaid
sequenceDiagram
    actor User as 운전자
    participant List as 주변 목록
    participant Location as 위치 상태
    participant Search as 검색 관찰
    participant Refresh as 새로고침
    participant Store as 저장소
    User->>List: 앱을 연다
    List->>Location: 권한 · GPS · 좌표
    Location-->>List: 사용 가능한 좌표
    List->>List: 설정과 좌표로 StationQuery 생성
    List->>Search: 현재 조건으로 관찰
    Search->>Store: 스냅샷 구독
    List->>Refresh: 새로고침 요청
    Refresh->>Store: 현재 검색 조건으로 갱신
    Store-->>Search: 스냅샷 전달
    Search-->>List: 관찰한 결과
    User->>List: 관심 저장
    List->>Store: 주유소별 마지막 탭만 반영
```

`StationSearchOrchestrator`가 검색 결과를 관찰하고 `RefreshCoordinator`가 위치 획득과 새로고침을 조율한다. `StationListStateAssembler`가 최종 화면 상태를 만든다.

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

위치 권한과 조회 결과는 `domain:location`의 `LocationPermissionState`, `LocationLookupResult`를 공통 계약으로 쓴다. `core:location` provider와 repository도 이 타입을 직접 사용하고, Android 위치 객체는 구현 경계에서 좌표 값 객체로 바꾼다.

## 모듈 책임

| 모듈 | 맡는 일 |
| --- | --- |
| `app` | 시작, 화면 이동, flavor, 외부 지도, 이벤트 로거 연결. 정책을 두지 않는다 |
| `feature:station-list` | 위치 요청 세대, 검색 관찰, 새로고침, 명령 대기열, 화면 조합, 얇은 ViewModel |
| `feature:settings` | 설정 요약/상세. 같은 ViewModel을 공유한다 |
| `feature:watchlist` | 저장한 주유소 비교 |
| `domain:location` | 위치 계약과 use case |
| `domain:settings` | 설정 계약과 `UserPreferences` |
| `domain:station` | 검색/비교 계약, `StationEvent` |
| `data:settings` | DataStore → domain 매핑 |
| `data:station` | Room 스냅샷/히스토리/관심과 원격 조회 조합, 재시도, 캐시 정리 |
| `core:model` | 값 객체와 공유 enum |
| `core:observability` | SDK에 묶이지 않은 관찰 계약 |
| `core:designsystem` | 주간·야간 토큰, 가격·선택·상태 컴포넌트, 브랜드 그림 |
| `core:location` | 위치 provider, 지오코더, demo 고정 좌표 |
| `core:network` | Opinet/proxy 조회. 모드 선택은 `app` |
| `core:database` | Room DB, DAO, migration |
| `core:datastore` | 설정 DTO 저장 |
| `tools:demo-seed` | demo seed JSON 생성 |
| `benchmark` | demo 성능 측정, baseline profile |

어디에 두지 말지는 [모듈 계약](module-contracts.md)이다.

## UI

[디자인 기준](design-assets/drive/DESIGN.md)에 맞춰 `core:designsystem`이 노랑 `#FFDC00`, 주간·야간 색, Manrope 숫자와 Pretendard 본문을 제공한다. `DrivePrice`는 금액과 단위를 한 묶음으로 읽히게 하고, `DriveChoice`는 주변 하단 선택 창과 설정 상세가 공유한다. `feature:*`가 각 화면의 상태 분기와 문구를 맡는다.

- 주변은 현재 조건의 최저가를 49sp, 주유소별 가격을 29sp 기준으로 표시한다. 선택한 정렬은 행 순서에만 영향을 준다.
- 관심은 저장한 주유소의 가격을 28sp 기준으로 표시한다. 좁은 화면과 큰 글자에서는 가격과 단위에 공간을 먼저 내주고 행 높이를 늘린다.
- 설정은 주변 검색·목록 표시·외부 지도 세 그룹에서 다섯 상세 화면으로 이어진다.
- `app`은 주변·관심·설정 하단 탐색을 제공하고 설정 상세에서만 숨긴다.

주유소 행에는 로고만, 브랜드 선택 목록에는 로고와 이름을 함께 표시한다. RTO/RTX/NHO는 `ic_rtx`, ETC는 `ic_etc`를 쓴다. RTO/RTX/NHO의 개별 브랜드 값은 유지하고 필터에서만 `알뜰`로 묶는다.

런처, 단색 아이콘, 시작 화면은 길찾기 화살표를 품은 물방울을 각각 `ic_brand_drop`, `ic_brand_drop_monochrome`, `ic_splash_foreground`로 그린다. `installSplashScreen()`은 `super.onCreate()` 전에 호출한다. 첫 프레임이 준비되면 180ms 동안 아이콘을 1.06배로 키우며 시작 화면을 투명하게 만든다. 시스템 애니메이션이 꺼져 있으면 바로 제거한다. `demo`의 시드 초기화는 `App.onCreate()`에서 끝난다. 시작 화면을 닫기 위해 별도로 권한이나 네트워크 응답을 기다리지 않는다.

## 런타임

### 목록

1. `GasStationNavHost`가 주변 목록을 연다. 입장만으로 권한 창을 열지 않는다. 버튼이 요청하고, 거부가 반복되면 앱 설정으로 바뀐다.
2. DataStore 첫 설정값이 오기 전에는 Nearby가 `UserPreferences.default()`를 쓰지 않는다.
3. 권한, GPS, 좌표, 설정이 준비되면 `StationQuery`가 생긴다. 권한 거부는 demo 좌표나 캐시보다 먼저다.
4. `StationSearchOrchestrator`가 현재 조건의 결과를 관찰하고 `RefreshCoordinator`는 한 번에 하나의 새로고침을 관리한다.
5. 저장소는 마커와 행을 한 트랜잭션으로 읽어 `StationSearchResult`를 만든다. 캐시 정책은 [오프라인 전략](offline-strategy.md)이다.
6. `StationListStateAssembler`가 최종 `StationListUiState`를 만든다. 본문 순서는 권한 → GPS → 설정 실패/로딩 → 스냅샷 없는 실패/로딩 → 결과다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

첫 쓸 수 있는 내용이 그려지면 `app`이 `reportFullyDrawn()`을 한 번 호출한다. 검색 정책은 이 신호와 무관하다.

### 새로고침

위치를 얻고, `demo`는 seed 원격, `prod`는 실제 provider다. 재시도는 `StationRetryPolicy`가 한 번만 한다. 성공하면 최신 요청 세대만 스냅샷과 히스토리를 바꾸고 7일보다 오래된 캐시를 정리한다. 실패해도 기존 스냅샷은 남는다. 캐시 있음은 `hasCachedSnapshot`이다.

### 설정

요약과 상세가 같은 `SettingsViewModel`을 쓴다. 저장 요청은 [확정된 설정과 분리](state-model.md#설정)하고 저장 성공 뒤에만 상세에서 돌아간다. 주변의 조건 초기화도 `domain:settings`를 거쳐 반경·유종·브랜드를 한 번에 갱신한다. Kakao 저장 이름은 `KAKAO_MAP`이다. 옛 `KAKAO_NAVI`는 읽을 때 복원하고 다음 쓰기부터 현재 이름을 쓴다.

### 관심

목록이 넘긴 좌표가 없으면 관심 탭은 비활성이다. 좌표가 바뀌면 이전 화면을 버린다. 저장 항목은 선택 유종의 캐시·히스토리로 비교하고, 가격이 없어도 행을 지우지 않는다. 관심 변경은 주유소 ID별 마지막 의도만 Room에 들어간다.

### 외부 지도

TMAP, 카카오맵, 네이버 지도 패키지를 명시한다. 앱이 없으면 Play Store 앱 URI → HTTPS Store 순이다. 전부 실패하면 화면 안내다.

## flavor

| flavor | 시작 | 동작 |
| --- | --- | --- |
| `demo` | `DemoSeedStartupHook` | DB를 비우고 seed를 넣으며, 설정을 기본값으로 돌린다 |
| `prod` | `ProdSecretsStartupHook` | 주입된 endpoint 모드가 direct일 때만 `opinet.apikey`를 확인한다 |

`demo`는 권한 허용 뒤 강남역 2번 출구 고정 좌표와 seed 원격 조회를 붙인다.

## 기억할 규칙

- 빈 성공을 남기려고 `station_cache`와 `station_cache_snapshot`을 나눈다.
- 캐시 키는 위치 칸(250m), 반경, 유종이다. 브랜드·정렬은 읽은 뒤에 적용한다.
- 좌표는 앱 안에서 WGS84 → KATEC으로 바꾼다.
- Opinet HTTP는 `www.opinet.co.kr`에만 연다.
- direct `prod` 키는 `BuildConfig`라서 APK에서 숨기지 못한다. proxy 모드는 앱에 Opinet 키 없이 시작한다. proxy 승격은 ADR을 본다.
- endpoint 모드는 `app`이 `NetworkRuntimeConfig`로 주입한다. proxy URL은 절대 http(s)여야 한다. host만 있는 URL은 `/`로 정규화되며, 경로가 있으면 `/`로 끝나야 한다.
- Room/DataStore는 Android backup을 끈다.
- 주소는 검색 입력이 아니라 표시용이다. 행정동까지만 보여준다.
- `UserPreferences`는 Proto가 아니라 key-value DataStore다.
- `StationEvent`는 새로고침, 관심, 비교, 지도, 실패, 재시도다. 로깅 예외가 사용자 흐름을 실패로 바꾸지 않는다.
- [앱 빌드 설정](../app/build.gradle.kts)에서 `release`는 코드와 리소스 축소를 모두 켠다. `benchmark`는 이 설정을 상속하고 디버그 키로 서명한다.

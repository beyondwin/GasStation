# 아키텍처 둘러보기

주변 또는 관심에서 실제 주유소를 누르면 설정에서 고른 지도 앱으로 목적지를 보낸다. 같은 행의 북마크를 누르면 관심 목록에 저장한다. 두 동작은 같은 화면에서 시작하지만 지도 실행은 `app`이, 관심 목록 저장은 `data:station`이 맡는다.

## 앱이 시작될 때

[App.onCreate()](../../app/src/main/java/com/gasstation/App.kt)가 `AppStartupRunner`를 실행한다. 초기화를 마치면 `MainActivity`가 Compose 화면을 열고 [GasStationNavHost](../../app/src/main/java/com/gasstation/navigation/GasStationNavHost.kt)가 주변 탭을 표시한다.

- `demo`는 프로세스가 시작될 때마다 캐시와 가격 이력을 데모 데이터로 채우고 설정과 관심 목록을 초기화한다. 위치 권한을 허용하면 강남역의 고정 좌표를 쓴다.
- `prod`는 실제 위치와 네트워크를 사용한다. Opinet에 직접 연결할지 프록시를 거칠지는 앱을 빌드할 때 정한다. 직접 연결할 때는 앱 시작 시 API 키를 검사한다.

두 환경의 설치 방법과 첫 화면은 [시작하기](getting-started.md)에서 확인할 수 있다.

## 주변 목록이 표시되기까지

1. `LocationStateMachine`이 권한과 기기의 위치 서비스 상태를 확인하고 좌표와 주소를 받아 온다.
2. `StationListViewModel`이 설정을 읽고 사용 가능한 좌표를 받으면 반경·유종·브랜드·정렬 순서와 함께 `StationQuery`를 만든다.
3. `StationSearchOrchestrator`가 현재 조건에 맞는 결과를 구독한다. `RefreshCoordinator`는 새로고침을 조율한다. 조건이 바뀌면 이전 요청이 뒤늦게 끝나도 새 목록을 덮어쓰지 않는다.
4. `StationListStateAssembler`가 위치, 검색 결과, 갱신 상태를 조합해 화면에 표시할 값을 만든다. 지도 실행이나 스낵바 표시처럼 한 번씩 처리할 동작은 `StationListCommandQueue`에 담는다.

새로고침에 실패해도 같은 검색의 마지막 결과가 있으면 화면에 남긴다. 검색이 성공해 주유소가 0곳이었던 경우에도 `StationSearchResult.hasCachedSnapshot`은 참이다. 이 구분이 [오프라인 전략](../offline-strategy.md)과 [화면 상태](../state-model.md)를 이해하는 데 중요하다.

## 관심 목록과 설정

**관심** 탭은 저장한 주유소를 기준으로 선택한 유종의 가격을 비교한다. `WatchlistSummaryAssembler.kt`는 캐시와 이력에서 같은 유종의 가장 최근 유효한 가격과 시각을 선택한다. 둘 다 없으면 해당 주유소에 ‘가격 정보 없음’을 표시한다. `WatchlistSummaryUiModel`은 이 주유소를 저장 개수에 포함하고 평균 계산에서는 제외한다.

**설정**의 요약과 상세 화면은 같은 `SettingsViewModel`을 쓴다. 사용자가 항목을 선택하면 `domain:settings`의 유스케이스를 거쳐 저장한다. 저장에 성공하면 요약 화면으로 돌아가고, 실패하면 상세 화면에서 오류를 알린다.

## 모듈별 역할

| 모듈 | 담당 |
| --- | --- |
| `app` | 앱 시작, 의존성 주입, 화면 이동, 실행 환경별 설정, 외부 지도 실행 |
| `feature:*` | 화면별 상태, 사용자 입력, Compose UI |
| `domain:*` | 저장소 인터페이스, 유스케이스, 도메인 모델 |
| `data:*` | 저장소 구현, 원격 응답과 로컬 데이터 조합 |
| `core:*` | 공통 값 객체와 UI, 위치·네트워크·저장소 등 기반 기능 |
| `tools:demo-seed` | 데모 데이터 생성과 검증 |
| `benchmark` | 성능 측정과 Baseline Profile 생성 |

[모듈 그래프](../architecture.md#모듈-그래프)에서 의존 방향을, [모듈 계약](../module-contracts.md)에서 구현 위치를 확인한다. 화면을 수정할 때는 [공통 색상](../../core/designsystem/src/main/kotlin/com/gasstation/core/designsystem/Color.kt)과 [디자인 지침](../../.impeccable.md)을 참고한다. 주변 목록에서는 리터당 가격과 거리를 한눈에 비교할 수 있어야 한다.

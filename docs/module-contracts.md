# 모듈 계약

새 코드를 어디에 둘지 정할 때는 아래 표에서 담당 모듈과 허용된 의존성을 확인한다. 실행 흐름은 [아키텍처](architecture.md), 기능별 진입점과 테스트는 [읽기 가이드](project-reading-guide.md)에 정리했다.

## 공통

- `app`은 앱을 시작하고 각 기능에 필요한 구현을 연결한다. 검색이나 캐시 정책은 담당 모듈에 둔다.
- `feature:*`는 화면 상태를 만들고 사용자 입력을 처리한다. Room, Retrofit, DataStore를 직접 호출하지 않는다. 설정 변경은 `domain:settings`의 유스케이스를 거친다.
- `domain:*`는 모델, 저장소 인터페이스, 유스케이스를 정의한다. 공개 API에 Android나 UI 타입을 노출하지 않는다.
- `data:*`는 저장소를 구현하고 데이터를 조합한다. 화면 상태나 문구는 `feature:*`가 결정한다.
- `core:*`에는 여러 기능이 공유하는 값 객체, UI, 인프라를 둔다.

CI의 `static-analysis`에서 `verifyModuleBoundaries`가 18개 모듈의 직접 의존성을 [허용 목록](../config/quality/production-dependency-policy.txt)과 대조한다. 이 목록은 와일드카드 없이 의존성을 하나씩 명시한다. `core:*`에서 `domain:*`으로 가는 의존성은 위치 계약을 구현하는 `core:location → domain:location` 하나다.

아래 다섯 모듈은 공개 ABI를 파일로 관리한다. `verifyPublicApiBoundaries`는 공개 API에 `android.*`, `androidx.*`, `com.google.android.gms.*`, `retrofit2.*`, `okhttp3.*`, `com.google.gson.*` 타입이 포함되는지 검사한다.

## Exact public ABI mappings

```text
:core:model|core/model/api/model.api
:core:observability|core/observability/api/observability.api
:domain:location|domain/location/api/location.api
:domain:settings|domain/settings/api/settings.api
:domain:station|domain/station/api/station.api
```

## 인벤토리

아래 표의 의존성은 프로젝트 내부 모듈을 기준으로 적었다. `app`이 직접 참조하는 전체 목록은 [모듈 그래프](architecture.md#모듈-그래프)에서 확인할 수 있다.

| 모듈 | 담당 | 직접 의존 | 두지 말 것 |
| --- | --- | --- | --- |
| `app` | 시작, 화면 이동, 빌드별 구현 연결, 지도 앱 실행, 서버 선택 | `feature:*`, `data:*`, 일부 `core:*`와 `domain:*` | 캐시 정책, 검색 규칙 |
| `feature:station-list` | 위치 요청, 검색 결과 구독, 새로고침, 명령 대기열, 화면 상태 | `domain:location`, `domain:station`, `domain:settings`, `core:designsystem`, `core:model` | Room·Retrofit·`core:location` 직접 호출 |
| `feature:settings` | 설정 요약과 상세 화면 | `core:model`, `domain:settings`, `core:designsystem` | 저장 구현, 네트워크 |
| `feature:watchlist` | 관심 목록 비교·정렬, 해제·취소와 길찾기 요청 | `domain:station`, `domain:settings`, `core:model`, `core:designsystem` | 위치 조회, 주변 목록 새로고침 |
| `domain:location` | 위치 권한과 조회 결과 타입, 위치 유스케이스 | `core:model` | Android 위치 API |
| `domain:settings` | `UserPreferences`, 설정 조회·변경 유스케이스 | `core:model` | DataStore, Android 타입 |
| `domain:station` | 검색과 관심 비교, `WatchMutationResult`, `StationEvent` | `core:model` | Room 엔티티, Retrofit DTO, SDK |
| `data:settings` | `SettingsRepository` 구현, 설정 형식 변환 | `domain:settings`, `core:datastore` | Compose 상태 |
| `data:station` | 캐시·이력·관심 조합, 재시도, 요청 순서 관리 | `domain:station`, `core:observability`, `core:database`, `core:network`, `core:model` | 화면 명령, 위치 조회 |
| `core:model` | 값 객체와 공통 열거형 | 없음 | 앱 정책 |
| `core:observability` | `CrashReporter` 인터페이스 | 없음 | 화면 상태, SDK 구현 |
| `core:designsystem` | 테마, 디자인 토큰, 공통 UI, 브랜드 아이콘 | `core:model` | 화면별 문구, 검색 정책 |
| `core:location` | 기기 위치 조회, 주소 변환, 데모 좌표 적용 | `domain:location`, `core:observability`, `core:model` | 권한·결과 타입 중복 정의, 빌드별 구현 선택 |
| `core:network` | 오피넷·프록시 통신, 좌표 변환 | `core:model` | 캐시 조합, 연결 방식 선택 |
| `core:database` | Room, DAO, 마이그레이션, 중복 저장 방지 | 없음 | 요청 우선순위 결정, 분석 이벤트 |
| `core:datastore` | 설정값 직렬화와 저장 | 없음 | 화면 상태, 도메인 모델 |
| `tools:demo-seed` | 데모 데이터 생성과 검증 | `core:network`, `domain:station`, `core:model` | 앱 실행 중 쓰는 코드 |
| `benchmark` | 주요 사용 흐름의 성능 측정, Baseline Profile 생성 | `app`을 측정 대상으로 지정 | 앱 기능 구현 |

어떤 동작을 어느 클래스가 정하는지 헷갈리면 [읽기 가이드](project-reading-guide.md#바꾸려는-동작에서-찾기)를 본다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

## 전제

`demo`와 `prod`는 같은 도메인 계약과 화면을 사용한다. 데이터 출처나 시작 시 초기화 방식이 달라지면 `app`의 빌드별 구현에서 처리한다. 이전 버전의 설정 이름을 읽는 규칙은 [설정 저장 형식](state-model.md#영속-선호)에 정리했다.

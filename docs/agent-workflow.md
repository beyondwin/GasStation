# 작업 절차

## 시작 전

1. `git status --short`로 기존 변경을 확인한다. 이어서 작업한다면 `git worktree list`에서 작업 공간을 찾고 해당 브랜치의 변경 내역과 진행 기록을 읽는다. 다른 작업의 파일은 그대로 둔다.
2. 단순 문구 수정 외에는 `scripts/agent/preflight.sh`로 브랜치, 작업 트리, Java, Android SDK를 확인한다.
3. [코드 읽기](project-reading-guide.md)에서 관련 테스트를 찾아 현재 동작을 확인한다. 모듈을 추가하거나 의존성을 바꿀 때는 [활성 모듈](../settings.gradle.kts)과 [모듈 계약](module-contracts.md)을 함께 확인한다.

## 어디에 두나

검색 조건 하나를 추가한다고 가정하자. 서버에 보낼 값인지, 받은 결과를 화면에 표시할 때만 쓰는 값인지에 따라 수정할 곳이 달라진다. 예를 들어 반경은 캐시 키에 들어가지만 정렬 순서는 목록을 읽을 때 적용한다.

| 바꾸려는 동작 | 먼저 읽을 코드 |
| --- | --- |
| 검색 조건과 결과 정렬 | `StationQuery`, `StationSearchResultAssembler.kt` |
| 캐시 만료와 재시도 | `StationCachePolicy`, `StationRetryPolicy`, `core:database` |
| 위치와 주소 표시 | `domain:location`, `core:location`, `AddressLabelNormalizer` |
| 설정 저장과 초기화 | `domain:settings`, `DefaultSettingsRepository`, `core:datastore` |
| 관심 목록과 가격 이력 | `DefaultStationRepository`, `feature:watchlist` |
| 외부 지도 실행 | `ExternalMapLauncher` |
| 오류와 이벤트 기록 | `CrashReporter`, `StationEvent` |

새 동작에 필요한 규칙을 `domain`에서 정하고, 데이터 조회와 저장은 `data`에서 구현한다. 공용 인프라는 `core`에 둔다. `feature`에서 상태와 사용자 동작을 화면에 연결한 뒤 새 화면으로 이동하거나 구현을 교체해야 할 때 `app`의 탐색과 Hilt 설정을 수정한다.

## UI

[디자인 기준](design-assets/drive/DESIGN.md)과 [상태별 재현 방법](design-assets/drive/EVIDENCE.md)에서 바뀔 화면을 찾는다. 공통 색상·글꼴·컴포넌트는 `core:designsystem`을 먼저 확인한다.

- 같은 유종·반경·브랜드·정렬을 적용한 시안과 앱을 나란히 놓고 가격, 단위, 거리를 확인한다. 주간과 야간, 320–430dp 폭과 글자 크기 200%에서도 읽을 수 있어야 한다.
- 주변과 관심에서 실제 주유소 행을 누르면 외부 지도가 열리고 북마크를 누르면 관심 상태만 바뀌어야 한다. 각 터치 영역은 48dp 이상으로 잡는다. 정유사 이름은 브랜드 선택 창에서 로고와 함께 보여준다.
- 위치 권한과 GPS 안내, 대기, 빈 목록, 오류 화면에서 사용자가 다음에 할 수 있는 일을 확인한다. 앱의 권한 안내와 Android가 띄우는 권한 창은 [서로 다른 화면](https://gasstation-demo.vercel.app/reports#s0)이다.
- 하단의 주변·관심·설정 탭은 아이콘으로 표시하고 설정 상세에서 숨긴다. 스크린 리더 설명과 자동화용 ASCII `testTag`를 따로 둔다. 접근성 정보나 선택자를 바꿨다면 UI 테스트와 벤치마크에서도 새 동작을 확인한다.

## 설정

`feature:settings`와 `feature:station-list`는 `domain:settings`의 유스케이스를 통해 설정을 읽고 쓴다. `DefaultSettingsRepository`가 `UserPreferences`와 저장용 DTO를 변환하고 `core:datastore`가 저장한다.

`ResetSearchFiltersUseCase`는 반경·유종·브랜드만 한 번에 초기화한다. 주변과 설정에 같은 값이 보이는지, 정렬·길찾기 앱·관심 목록은 유지되는지 확인한다. 유종을 바꿨다면 관심 목록의 가격과 평균도 비교한다.

## 위치

`feature:station-list`와 `core:location`은 각각 `domain:location`에 의존한다. `app`이 Hilt로 위치 구현을 연결한다.

권한 상태는 화면 진입부에서 도메인 타입으로 변환한다. 앱이 화면에 떠 있는 동안에는 `ObserveLocationAvailabilityUseCase`로 위치 서비스 상태를 관찰하고 새로고침할 때 `GetCurrentLocationUseCase`로 좌표를 얻는다. 주소는 화면 표시용이다.

## 검색과 캐시

새 위치를 받거나 반경·유종을 바꾸면 갱신한다. 브랜드·정렬만 바뀌면 [같은 캐시](offline-strategy.md#캐시-키)를 새 조건으로 다시 읽는다. 정확한 좌표·반경·유종이 같은 요청이 진행 중이면 합류한다. 아니면 첫 관찰 결과를 기다려 캐시가 없거나 오래됐을 때만 갱신한다. 최신 빈 결과도 재사용한다. 화면은 현재 조건과 일치하는 결과만 표시한다.

갱신이 실패해도 이전에 성공한 결과는 남겨 둔다. 검색 결과가 0건이었던 경우도 포함한다. 전면 오류를 표시할지 결정할 때는 `hasCachedSnapshot`을 확인한다. 재시도 여부는 `StationRetryPolicy`가 정하고 시도한 내역은 `StationEvent.RetryAttempted`에 남긴다.

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](offline-strategy.md#기계-판독-정책-계약)

요청 순서나 취소 처리를 바꿨다면 [동시성 테스트](verification-matrix.md#station-list-상태-동시성-집중-회귀)로 이전 검색 결과가 새 목록을 덮지 않는지 확인한다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

## 관심

위치가 없어도 관심 탭을 열 수 있다. 권한을 철회하면 거리와 길찾기 출발점을 지운다. 화면 이동 시 전달한 좌표와 `SavedStateHandle`에 보존한 값을 확인한다. 선택한 유종의 가격이 없는 주유소도 목록과 저장 개수에는 포함하고 평균에서만 뺀다.

360×800dp에서 기본 글자 크기로 다섯 행이 보이고, 200%에서는 끝까지 스크롤할 수 있어야 한다. 벤치마크는 `station-list-watch-toggle`, `bottom-nav-watchlist`, `watchlist-card` 순으로 화면을 찾는다.

## demo / prod

[시작하기](onboarding/getting-started.md)에 따라 `demo`에서 동작을 재현한다. 새 프로세스가 시작되면 `DemoSeedStartupHook`이 설정과 관심 목록을 초기화하므로 저장값 복원을 시험할 때는 화면 재생성과 프로세스 재시작을 구분한다. `prod`는 실제 위치를 사용하며 오피넷에 직접 연결하거나 프록시를 거친다. 자동화 테스트는 실서버에 의존하지 않는다.

## 테스트 선택

먼저 수정한 모듈의 테스트를 실행한다. 화면을 바꿨다면 Roborazzi 이미지도 살펴보고, 앱 조립을 바꿨다면 `demo`와 `prod`를 모두 빌드한다. 추가 검사는 [검증 매트릭스](verification-matrix.md)에서 고른다.

## 문서

사용자가 겪는 변화는 [README](../README.md)와 [시작하기](onboarding/getting-started.md)에, 구현 규칙은 [문서 목록](documentation-catalog.json)에 나온 해당 문서에 반영한다. 저장소 전체에 적용되는 규칙만 `AGENTS.md`에 둔다.

## 끝내기 전

이력 문구만 고쳤다면 해당 파일에 `git diff --check`를 실행한다. 그 외에는 `scripts/agent/verify.sh auto`로 변경 범위에 맞는 검사를 실행한다. 마지막으로 diff와 작업 트리를 확인하고 실행한 검사, 남은 검사와 이유, 로컬 및 원격 반영 여부를 기록한다.

# 주유주유소 화면 44종 대조

[승인 시안](index.html) · [디자인 기준](DESIGN.md) · [상태 목록](PLAN.md#화면-44종-대조표) · [화면 폭·글자 크기](LAYOUT.md) · [구현·검증 일지](PROGRESS.md)

**AVD 19개** · **Compose 25개**

각 묶음의 왼쪽은 360×800 시안, 오른쪽은 Android 화면이다. 표의 시안과 Android 링크로 원본 PNG를 열 수 있다. 경유 가격 누락 화면은 양쪽 모두 야간이다. 시안 키는 웹에서 `#try/키`로도 열린다.

- **AVD**는 API 37 에뮬레이터의 캡처다. 17개는 demo에서, 위치 서비스 꺼짐과 조회 실패 2개는 로컬 HTTPS 프록시 주소를 지정한 prod에서 촬영했다. 앱 초기값은 거리순과 관심 0곳이다. 시안은 가격순과 관심 5곳으로 시작한다.
- **Compose**는 Roborazzi에서 해당 상태를 직접 그린 화면이다. 앱 하단 탐색과 시스템 표시줄은 포함하지 않을 수 있다. 주변의 테스트용 주유소 수·가격·이력은 데모와 다르다. 원본은 360×800dp 또는 390×844dp이며 비교 이미지에서는 화면 비율을 유지했다.
- 표는 이미지 출처와 비교 지점을 기록한다. 권한 대화상자, 실제 지도 실행, 저장 결과와 접근성 동작은 [검증 일지](PROGRESS.md)에서 따로 확인한다.

## 대조 결과

- **주변**에서 거리순과 가격순 모두 36곳의 최저가 1,968원, 평균 2,070원, 차액 102원이 같다. 정렬을 바꾸면 첫 행이 1,987원에서 1,968원으로 바뀐다. 실제 앱은 주소와 가격 이력을 데이터에서 읽어 시안과 다른 위치 문구와 변동 값을 표시한다.
- **위치와 가격 조회**에서 위치 관련 실패에는 지도 그림을, 응답 지연과 조회 실패에는 시계와 오류 기호를 쓴다. 마지막 결과가 있는 관찰 오류는 기존 목록을 유지하고, 이전 기록이 없으면 전면 안내를 표시한다.
- **관심**의 다섯 곳을 담은 [주간 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-five-rows.png)는 시안과 같은 휘발유 평균 1,988원을 표시한다. [경유 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-missing.png)는 한 곳의 가격이 비어 있어도 다섯 행이 남고 나머지 네 곳의 평균은 1,993원이다.
- **설정**의 다섯 상세 화면은 노란 강조색과 체크 표시로 선택을 구분한다. 저장 중에는 새로 선택한 경유에 진행 표시가 있고 실패하면 휘발유에 다시 체크가 보인다.

## 비교 이미지

| 묶음 | 화면 |
| --- | --- |
| [01 · 시작과 주변 검색](evidence/pairs/01.webp) | `splash` · `near` · `distance` · `fuelMenu` · `radiusMenu` · `brandMenu` |
| [02 · 결과 수와 위치 정보](evidence/pairs/02.webp) | `empty` · `single` · `tie` · `approx` · `noAddress` · `refresh` |
| [03 · 위치와 검색 조건 확인](evidence/pairs/03.webp) | `permission` · `denied` · `gps` · `locWait` · `locFail` · `readFail` |
| [04 · 가격 조회와 복구](evidence/pairs/04.webp) | `loading` · `stale` · `timeout` · `failure` · `observe` · `cachedEmpty` |
| [05 · 저장 기록과 연결 오류](evidence/pairs/05.webp) | `lost` · `mapFail` · `toggleFail` · `removeFail` |
| [06 · 관심 주유소 비교](evidence/pairs/06.webp) | `watch` · `noSaved` · `missing` · `noPrice` · `watchLoad` · `watchFail` |
| [07 · 설정과 선택 목록](evidence/pairs/07.webp) | `prefs` · `radius` · `fuel` · `brand` · `sort` · `map` |
| [08 · 설정 읽기와 저장 결과](evidence/pairs/08.webp) | `prefLoad` · `prefFail` · `saving` · `saveFail` |

## 상태별 원본과 재현 방법

함수 이름을 누르면 해당 Compose 테스트 코드를 열 수 있다. 주변·관심·설정의 골든 대조 명령은 [검증 매트릭스](../../verification-matrix.md)에서 확인할 수 있다.

| 비교 | 시안 | Android | 기기 재현 또는 Compose 테스트 | 대조 지점 |
| --- | --- | --- | --- | --- |
| [01](evidence/pairs/01.webp) | [`splash`](evidence/reference/splash.png) | [AVD](evidence/device/splash.png) | 강제 종료 후 MAIN·LAUNCHER 인텐트로 시작 | 노란 바탕과 화살표가 뚫린 물방울 |
| [01](evidence/pairs/01.webp) | [`near`](evidence/reference/near.png) | [AVD](evidence/device/near.png) | 위치 허용 → 거리순을 가격순으로 변경 | 가격순 첫 행과 최저가 일치, 평균·차액 병기 |
| [01](evidence/pairs/01.webp) | [`distance`](evidence/reference/distance.png) | [AVD](evidence/device/distance.png) | 위치 허용 → 기본 주변 목록 | 거리순에서도 최저가와 평균 유지 |
| [01](evidence/pairs/01.webp) | [`fuelMenu`](evidence/reference/fuelMenu.png) | [AVD](evidence/device/fuelMenu.png) | 주변 → 유종 | 다섯 유종과 현재 선택 |
| [01](evidence/pairs/01.webp) | [`radiusMenu`](evidence/reference/radiusMenu.png) | [AVD](evidence/device/radiusMenu.png) | 주변 → 반경 | 세 반경과 현재 선택 |
| [01](evidence/pairs/01.webp) | [`brandMenu`](evidence/reference/brandMenu.png) | [AVD](evidence/device/brandMenu.png) | 주변 → 브랜드 | 전체·정유사 로고·알뜰 묶음·자가상표 |
| [02](evidence/pairs/02.webp) | [`empty`](evidence/reference/empty.png) | [Compose](../../../feature/station-list/src/test/snapshots/empty.png) | [`empty_state`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 변경한 조건과 초기화 버튼 |
| [02](evidence/pairs/02.webp) | [`single`](evidence/reference/single.png) | [Compose](../../../feature/station-list/src/test/snapshots/single.png) | [`single`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 한 곳일 때 평균·차액 생략 · 시안 LPG, 테스트 휘발유 |
| [02](evidence/pairs/02.webp) | [`tie`](evidence/reference/tie.png) | [Compose](../../../feature/station-list/src/test/snapshots/tie.png) | [`tie`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 같은 최저가에 공동 최저가 표시 · 테스트에서는 두 곳의 가격이 같아 차액 생략 |
| [02](evidence/pairs/02.webp) | [`approx`](evidence/reference/approx.png) | [Compose](../../../feature/station-list/src/test/snapshots/approx.png) | [`approx`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 대략 위치 안내와 가격 목록 동시 표시 |
| [02](evidence/pairs/02.webp) | [`noAddress`](evidence/reference/noAddress.png) | [Compose](../../../feature/station-list/src/test/snapshots/noAddress.png) | [`noAddress`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 주소 대신 현재 위치 주변 표시 |
| [02](evidence/pairs/02.webp) | [`refresh`](evidence/reference/refresh.png) | [Compose](../../../feature/station-list/src/test/snapshots/refresh.png) | [`refresh`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 새로고침 중 가격과 행 유지 |
| [03](evidence/pairs/03.webp) | [`permission`](evidence/reference/permission.png) | [AVD](evidence/device/permission.png) | 위치 권한 없이 첫 진입 | 위치 설명과 권한 요청 버튼 |
| [03](evidence/pairs/03.webp) | [`denied`](evidence/reference/denied.png) | [AVD](evidence/device/denied.png) | 위치 권한 반복 거부 | 다시 요청할 수 없을 때 앱 설정 안내 |
| [03](evidence/pairs/03.webp) | [`gps`](evidence/reference/gps.png) | [AVD](evidence/device/gps.png) | prod 프록시 모드에서 권한 허용 후 기기 위치 서비스 끄기 | 위치 서비스 안내와 기기 설정 버튼 |
| [03](evidence/pairs/03.webp) | [`locWait`](evidence/reference/locWait.png) | [Compose](../../../feature/station-list/src/test/snapshots/locWait.png) | [`locWait`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 지연과 재시도 |
| [03](evidence/pairs/03.webp) | [`locFail`](evidence/reference/locFail.png) | [Compose](../../../feature/station-list/src/test/snapshots/locFail.png) | [`locFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 실패와 재시도 |
| [03](evidence/pairs/03.webp) | [`readFail`](evidence/reference/readFail.png) | [Compose](../../../feature/station-list/src/test/snapshots/readFail.png) | [`readFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 검색 조건을 다시 읽는 버튼 |
| [04](evidence/pairs/04.webp) | [`loading`](evidence/reference/loading.png) | [AVD](evidence/device/loading.png) | demo에 위치 권한 허용 후 앱을 다시 시작해 첫 조회 촬영 | 첫 조회 안내와 로딩 자리표시자 |
| [04](evidence/pairs/04.webp) | [`stale`](evidence/reference/stale.png) | [Compose](../../../feature/station-list/src/test/snapshots/stale.png) | [`stale_state`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격과 마지막 갱신 시각 |
| [04](evidence/pairs/04.webp) | [`timeout`](evidence/reference/timeout.png) | [Compose](../../../feature/station-list/src/test/snapshots/timeout.png) | [`timeout`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 시간 초과 안내와 재시도 |
| [04](evidence/pairs/04.webp) | [`failure`](evidence/reference/failure.png) | [AVD](evidence/device/failure.png) | prod에서 위치를 수신하고 연결할 수 없는 로컬 프록시로 조회 | 네트워크 안내와 재시도 |
| [04](evidence/pairs/04.webp) | [`observe`](evidence/reference/observe.png) | [Compose](../../../feature/station-list/src/test/snapshots/observe.png) | [`observe`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격 위에 관찰 실패와 재시도 |
| [04](evidence/pairs/04.webp) | [`cachedEmpty`](evidence/reference/cachedEmpty.png) | [Compose](../../../feature/station-list/src/test/snapshots/cachedEmpty.png) | [`cachedEmpty`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과 0곳과 관찰 오류 함께 표시 · Android 기본 조건 |
| [05](evidence/pairs/05.webp) | [`lost`](evidence/reference/lost.png) | [Compose](../../../feature/station-list/src/test/snapshots/lost.png) | [`lost`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과가 없을 때 전면 실패 |
| [05](evidence/pairs/05.webp) | [`mapFail`](evidence/reference/mapFail.png) | [Compose](../../../feature/station-list/src/test/snapshots/mapFail.png) | [`mapFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 지도 실행 실패 안내와 기존 목록 |
| [05](evidence/pairs/05.webp) | [`toggleFail`](evidence/reference/toggleFail.png) | [Compose](../../../feature/station-list/src/test/snapshots/toggleFail.png) | [`toggleFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 관심 저장 실패 안내와 기존 북마크 |
| [05](evidence/pairs/05.webp) | [`removeFail`](evidence/reference/removeFail.png) | [Compose](../../../feature/watchlist/src/test/snapshots/watchlist-remove-failure.png) | [`remove_failure_keeps_all_rows`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 해제 실패 안내와 저장한 행 유지 |
| [06](evidence/pairs/06.webp) | [`watch`](evidence/reference/watch.png) | [AVD](evidence/device/watch.png) | 북마크로 다섯 곳 저장 → 관심 | 저장 수·평균·최근 확인 시각과 다섯 행 |
| [06](evidence/pairs/06.webp) | [`noSaved`](evidence/reference/noSaved.png) | [AVD](evidence/device/noSaved.png) | 저장 전 관심 탭 | 빈 관심 목록에서 주변으로 이동 |
| [06](evidence/pairs/06.webp) | [`missing`](evidence/reference/missing.png) | [Compose](../../../feature/watchlist/src/test/snapshots/watchlist-missing.png) | [`missing_diesel_record`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 경유 가격이 빠진 행도 보존 · Android 야간 |
| [06](evidence/pairs/06.webp) | [`noPrice`](evidence/reference/noPrice.png) | [Compose](../../../feature/watchlist/src/test/snapshots/watchlist-no-price.png) | [`no_price_for_selected_fuel`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 가격과 확인 기록이 모두 없을 때의 문구 |
| [06](evidence/pairs/06.webp) | [`watchLoad`](evidence/reference/watchLoad.png) | [Compose](../../../feature/watchlist/src/test/snapshots/watchlist-loading.png) | [`loading`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 조회 대기 안내 |
| [06](evidence/pairs/06.webp) | [`watchFail`](evidence/reference/watchFail.png) | [Compose](../../../feature/watchlist/src/test/snapshots/watchlist-load-failure.png) | [`load_failure`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 목록 재시도 |
| [07](evidence/pairs/07.webp) | [`prefs`](evidence/reference/prefs.png) | [AVD](evidence/device/prefs.png) | 설정 탭 | 세 그룹, 다섯 설정값과 브랜드 표기 |
| [07](evidence/pairs/07.webp) | [`radius`](evidence/reference/radius.png) | [AVD](evidence/device/radius.png) | 설정 → 검색 반경 | 현재 반경과 세 선택지 |
| [07](evidence/pairs/07.webp) | [`fuel`](evidence/reference/fuel.png) | [AVD](evidence/device/fuel.png) | 설정 → 유종 | 현재 유종과 다섯 선택지 |
| [07](evidence/pairs/07.webp) | [`brand`](evidence/reference/brand.png) | [AVD](evidence/device/brand.png) | 설정 → 주유소 브랜드 | 전체와 여덟 브랜드 선택지, 개별 로고 |
| [07](evidence/pairs/07.webp) | [`sort`](evidence/reference/sort.png) | [AVD](evidence/device/sort.png) | 설정 → 정렬 기준 | 거리순·가격순 중 현재 선택 |
| [07](evidence/pairs/07.webp) | [`map`](evidence/reference/map.png) | [AVD](evidence/device/map.png) | 설정 → 길찾기 앱 | 세 지도 앱 중 현재 선택 |
| [08](evidence/pairs/08.webp) | [`prefLoad`](evidence/reference/prefLoad.png) | [Compose](../../../feature/settings/src/test/snapshots/settings-loading.png) | [`settings_loading`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 첫 설정값 대기 안내 |
| [08](evidence/pairs/08.webp) | [`prefFail`](evidence/reference/prefFail.png) | [Compose](../../../feature/settings/src/test/snapshots/settings-load-failure.png) | [`settings_load_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 읽기 실패와 재시도 |
| [08](evidence/pairs/08.webp) | [`saving`](evidence/reference/saving.png) | [Compose](../../../feature/settings/src/test/snapshots/settings-saving.png) | [`settings_saving`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 저장하는 유종에 진행 표시 |
| [08](evidence/pairs/08.webp) | [`saveFail`](evidence/reference/saveFail.png) | [Compose](../../../feature/settings/src/test/snapshots/settings-save-failure.png) | [`settings_save_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 기존 선택 복원과 재선택 안내 |

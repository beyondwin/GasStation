# 화면 상태 44종

화면을 바꿀 때 영향을 받는 상태를 찾고, 기기나 테스트에서 같은 상태를 만드는 방법을 확인한다. 시안 키는 [웹 시안의 화면 모음](../../web/demo/screens.js)과 같고, 자동 검사가 두 목록과 테스트 함수의 존재를 대조한다.

**기기 번호**는 2026년 12월 12일 [조작 기록](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)의 사진 번호다. `gps`와 `failure`는 `prod` 로컬 프록시에서, 나머지는 `demo`에서 재현한다. **테스트**로 표시한 18개 상태는 Roborazzi가 그리며 하단 탭과 시스템 표시줄이 없을 수 있다. 실행 방법은 [검증 매트릭스](../verification-matrix.md)에 있다.

## 시작과 주변 검색

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `splash` | 기기 01 · 앱을 완전히 종료한 뒤 다시 시작 | 노란 바탕과 화살표가 뚫린 물방울 |
| `near` | 기기 11 · 위치 허용 → 거리순을 가격순으로 변경 | 가격순 첫 행과 최저가 일치, 평균·차액 병기 |
| `distance` | 기기 09 · 위치 허용 → 기본 주변 목록 | 거리순에서도 최저가와 평균 유지 |
| `fuelMenu` | 기기 15 · 주변 → 유종 | 다섯 유종과 현재 선택 |
| `radiusMenu` | 기기 23 · 주변 → 반경 | 세 반경과 현재 선택 |
| `brandMenu` | 기기 20 · 주변 → 브랜드 | 전체·정유사 로고·알뜰 묶음·자가상표 |

## 결과 수와 위치 정보

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `empty` | 기기 21 · 3km에서 LPG와 GS칼텍스 선택 | 변경한 조건과 초기화 버튼 |
| `single` | 기기 18 · 3km·전체 브랜드에서 LPG 선택 | 한 곳일 때 평균·차액 생략 |
| `tie` | 기기 35 · 5km·휘발유·GS칼텍스 선택 | 공동 최저가 1,994원과 평균 표시 |
| `approx` | 기기 63 · 대략적인 위치만 허용하고 주변 열기 | 대략 위치 안내와 가격 목록 동시 표시 |
| `noAddress` | 테스트 [`noAddress`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 주소 대신 현재 위치 주변 표시 |
| `refresh` | 기기 41 · 주변 오른쪽 위 새로고침 선택 | 새로고침 중 가격과 행 유지 |

## 위치와 검색 조건

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `permission` | 기기 02 · 위치 권한 없이 첫 진입 | 위치 설명과 권한 요청 버튼 |
| `denied` | 기기 05 · 위치 권한 반복 거부 | 다시 요청할 수 없을 때 앱 설정 안내 |
| `gps` | 기기 66 · 기기 위치 서비스를 끈 뒤 prod에서 위치 권한 허용 | 위치 서비스 안내와 기기 설정 버튼 |
| `locWait` | 테스트 [`locWait`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 지연과 재시도 |
| `locFail` | 테스트 [`locFail`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 실패와 재시도 |
| `readFail` | 테스트 [`readFail`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 검색 조건을 다시 읽는 버튼 |

## 가격 조회와 복구

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `loading` | 기기 37 · demo에 위치 권한 허용 후 앱을 다시 시작해 첫 조회 촬영 | 첫 조회 안내와 로딩 자리표시자 |
| `stale` | 테스트 [`stale_state`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격과 마지막 갱신 시각 |
| `timeout` | 테스트 [`timeout`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 시간 초과 안내와 재시도 |
| `failure` | 기기 72 · 위치 확인 후 로컬 프록시 조회 실패 → 다시 시도 | 네트워크 안내와 재시도 |
| `observe` | 테스트 [`observe`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격 위에 관찰 실패와 재시도 |
| `cachedEmpty` | 테스트 [`cachedEmpty`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과 0곳과 관찰 오류 함께 표시 · Android 기본 조건 |

## 저장과 지도 연결

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `lost` | 테스트 [`lost`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과가 없을 때 전면 실패 |
| `mapFail` | 테스트 [`mapFail`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 지도 실행 실패 안내와 기존 목록 |
| `toggleFail` | 테스트 [`toggleFail`](../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 관심 저장 실패 안내와 기존 북마크 |
| `removeFail` | 테스트 [`remove_failure_keeps_all_rows`](../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 해제 실패 안내와 저장한 행 유지 |

## 관심 주유소 비교

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `watch` | 기기 14 · 북마크로 다섯 곳 저장 → 관심 | 휘발유 5곳 평균 1,982원과 최근 확인 시각 |
| `noSaved` | 기기 10 · 저장 전 관심 탭 | 빈 관심 목록에서 주변으로 이동 |
| `missing` | 기기 17 · 휘발유 5곳 저장 후 경유로 변경하고 관심 열기 | 가격이 없는 한 곳도 유지 · 시안 야간, 촬영 주간 |
| `noPrice` | 기기 19 · 같은 5곳을 유지하고 LPG로 변경 후 관심 열기 | LPG 가격이 없는 5곳과 평균 자리의 안내 |
| `watchLoad` | 테스트 [`loading`](../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 조회 대기 안내 |
| `watchFail` | 테스트 [`load_failure`](../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 목록 재시도 |

## 설정과 선택 목록

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `prefs` | 기기 27 · 설정 탭 | 세 그룹, 다섯 설정값과 브랜드 표기 |
| `radius` | 기기 28 · 설정 → 검색 반경 | 현재 반경과 세 선택지 |
| `fuel` | 기기 30 · 설정 → 유종 | 현재 유종과 다섯 선택지 |
| `brand` | 기기 31 · 설정 → 주유소 브랜드 | 전체와 여덟 브랜드 선택지, 개별 로고 |
| `sort` | 기기 32 · 설정 → 정렬 기준 | 거리순·가격순 중 현재 선택 |
| `map` | 기기 33 · 설정 → 길찾기 앱 | 세 지도 앱 중 현재 선택 |

## 설정 읽기와 저장 결과

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `prefLoad` | 테스트 [`settings_loading`](../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 첫 설정값 대기 안내 |
| `prefFail` | 테스트 [`settings_load_failure`](../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 읽기 실패와 재시도 |
| `saving` | 테스트 [`settings_saving`](../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 저장하는 유종에 진행 표시 |
| `saveFail` | 테스트 [`settings_save_failure`](../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 기존 선택 복원과 재선택 안내 |

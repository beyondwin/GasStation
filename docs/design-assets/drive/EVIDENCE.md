# Android 화면 재현 기록

[시안과 Android 화면 나란히 보기](https://gasstation-demo.vercel.app/reports/compare.html) · [최신 화면 20장과 이전 기록 96장](https://gasstation-demo.vercel.app/reports) · [화면 폭과 글자 크기](LAYOUT.md) · [검증 일지와 오프라인 자료](PROGRESS.md)

## 12월 13일 · Android 17 데모

[현재 화면 20장](reports/index.html)과 [영상](evidence/current/demo.mp4)은 `demoDebug`를 한국어 360×800dp에서 실행해 촬영했다. 기본 화면은 `2ec8949`, 큰 글자의 주변 화면은 `1005102`, 관심 목록과 영상은 `c8c92d3` 기준이다. [변경 전후 6쌍](reports/compare.html)과 [5쪽 안내서](GasStation-Guide.pdf)도 같은 촬영본을 사용한다.

- 거리순에서 휘발유 3km의 최저가 1,968원을 누르면 행복드림 알뜰주유소로 이동한다. 평균과의 차이는 40L에서 4,080원, 60L에서 6,120원이다. 이동 비용은 제외한다.
- 영상에서는 이동한 행부터 세 곳을 저장한다. 다섯 곳을 비교한 사진은 가격순 1·2·3·5·6번째를 저장한 별도 기록이다. [경유](evidence/current/diesel.webp)로 바꾸면 **5곳 중 4곳 기준**으로 표시하고 LPG에서는 저장한 다섯 곳 모두 가격 없이 남는다.
- 위치 권한을 요청하기 전에도 [빈 관심 탭](evidence/current/emptywatch.webp)을 열 수 있다. [관심 해제 직후](evidence/current/undo.webp)에는 실행 취소를 누를 수 있다.
- [가격 확인 시점이 다른 경우](../../../feature/watchlist/src/test/snapshots/watchlist-check-ages.png)는 운영 앱의 표시 방식을 재현한 Compose 테스트다. 데모에서는 가격을 불러온 시각을 생략한다.

## 승인 당시 44종

2026년 12월 12일 `2d9b72e`에서 [시안 키](PLAN.md#화면-44종-대조표)별로 확인한 결과다. 에뮬레이터에서 **26개 상태**를 촬영했다. 표의 기기 번호는 조작 기록의 사진 번호다. `gps`와 `failure`는 `prod` 로컬 프록시에서, 나머지는 `demo`에서 촬영했다.

기기에서 재현하지 못한 **18개 상태**는 Roborazzi로 그렸다. 함수 이름을 누르면 해당 Compose 테스트 파일이 열린다. 테스트 이미지에는 하단 탭과 시스템 표시줄이 없을 수 있다. [검증 명령](../../verification-matrix.md)에서 실행 방법을 확인할 수 있다.

## 대조 결과

- **주변**에서 거리순과 가격순 모두 36곳의 최저가 1,968원, 평균 2,070원, 차액 102원이 같다. 정렬을 바꾸면 첫 행이 1,987원에서 1,968원으로 바뀐다. 실제 앱은 주소와 가격 이력을 데이터에서 읽어 시안과 다른 위치 문구와 변동 값을 표시한다.
- **위치와 가격 조회**에서 위치 관련 실패에는 지도 그림을, 응답 지연과 조회 실패에는 시계와 오류 기호를 쓴다. 마지막 결과가 있는 관찰 오류는 기존 목록을 유지하고, 이전 기록이 없으면 전면 안내를 표시한다.
- **관심**에서 촬영한 다섯 곳의 휘발유 평균은 1,982원이다. 경유는 기록이 있는 네 곳만 계산해 1,988원이며, LPG는 모두 가격이 없어 평균을 표시하지 않는다. 별도 데이터로 그린 [주간 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-five-rows.png)는 승인 시안과 같은 휘발유 평균 1,988원을 표시한다. [경유 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-missing.png)는 한 곳의 가격이 비어 있어도 다섯 행이 남고 나머지 네 곳의 평균은 1,993원이다.
- **설정**의 다섯 상세 화면은 노란 강조색과 체크 표시로 선택을 구분한다. 저장 중에는 새로 선택한 경유에 진행 표시가 있고 실패하면 휘발유에 다시 체크가 보인다.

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
| `noAddress` | 테스트 [`noAddress`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 주소 대신 현재 위치 주변 표시 |
| `refresh` | 기기 41 · 주변 오른쪽 위 새로고침 선택 | 새로고침 중 가격과 행 유지 |

## 위치와 검색 조건

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `permission` | 기기 02 · 위치 권한 없이 첫 진입 | 위치 설명과 권한 요청 버튼 |
| `denied` | 기기 05 · 위치 권한 반복 거부 | 다시 요청할 수 없을 때 앱 설정 안내 |
| `gps` | 기기 66 · 기기 위치 서비스를 끈 뒤 prod에서 위치 권한 허용 | 위치 서비스 안내와 기기 설정 버튼 |
| `locWait` | 테스트 [`locWait`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 지연과 재시도 |
| `locFail` | 테스트 [`locFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 실패와 재시도 |
| `readFail` | 테스트 [`readFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 검색 조건을 다시 읽는 버튼 |

## 가격 조회와 복구

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `loading` | 기기 37 · demo에 위치 권한 허용 후 앱을 다시 시작해 첫 조회 촬영 | 첫 조회 안내와 로딩 자리표시자 |
| `stale` | 테스트 [`stale_state`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격과 마지막 갱신 시각 |
| `timeout` | 테스트 [`timeout`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 시간 초과 안내와 재시도 |
| `failure` | 기기 72 · 위치 확인 후 로컬 프록시 조회 실패 → 다시 시도 | 네트워크 안내와 재시도 |
| `observe` | 테스트 [`observe`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격 위에 관찰 실패와 재시도 |
| `cachedEmpty` | 테스트 [`cachedEmpty`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과 0곳과 관찰 오류 함께 표시 · Android 기본 조건 |

## 저장과 지도 연결

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `lost` | 테스트 [`lost`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과가 없을 때 전면 실패 |
| `mapFail` | 테스트 [`mapFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 지도 실행 실패 안내와 기존 목록 |
| `toggleFail` | 테스트 [`toggleFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 관심 저장 실패 안내와 기존 북마크 |
| `removeFail` | 테스트 [`remove_failure_keeps_all_rows`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 해제 실패 안내와 저장한 행 유지 |

## 관심 주유소 비교

| 시안 키 | 확인 방법 | 확인할 내용 |
| --- | --- | --- |
| `watch` | 기기 14 · 북마크로 다섯 곳 저장 → 관심 | 휘발유 5곳 평균 1,982원과 최근 확인 시각 |
| `noSaved` | 기기 10 · 저장 전 관심 탭 | 빈 관심 목록에서 주변으로 이동 |
| `missing` | 기기 17 · 휘발유 5곳 저장 후 경유로 변경하고 관심 열기 | 가격이 없는 한 곳도 유지 · 시안 야간, 촬영 주간 |
| `noPrice` | 기기 19 · 같은 5곳을 유지하고 LPG로 변경 후 관심 열기 | LPG 가격이 없는 5곳과 평균 자리의 안내 |
| `watchLoad` | 테스트 [`loading`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 조회 대기 안내 |
| `watchFail` | 테스트 [`load_failure`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 목록 재시도 |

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
| `prefLoad` | 테스트 [`settings_loading`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 첫 설정값 대기 안내 |
| `prefFail` | 테스트 [`settings_load_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 읽기 실패와 재시도 |
| `saving` | 테스트 [`settings_saving`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 저장하는 유종에 진행 표시 |
| `saveFail` | 테스트 [`settings_save_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 기존 선택 복원과 재선택 안내 |

## 첫 검수 자료

첫 검수의 [기기 캡처](evidence/device/)와 비교 이미지 8개를 보존했다. 당시에는 기기에서 19개 상태를 촬영하고 Compose 테스트로 25개를 확인했다. 이후 결과 없음·한 곳·공동 최저가·대략적인 위치·갱신 중·관심 가격 일부 누락·전체 누락을 기기에서 추가로 재현해 위 표에 반영했다.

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

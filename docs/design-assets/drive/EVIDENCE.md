# 주유주유소 화면 44종 대조

[승인 시안](index.html) · [디자인 기준](DESIGN.md) · [상태 목록](PLAN.md#화면-44종-대조표) · [화면 폭·글자 크기](LAYOUT.md) · [구현·검증 일지](PROGRESS.md)

**에뮬레이터 26개 · Compose 테스트 18개**　[브라우저에서 44쌍 비교하기](https://gasstation-demo.vercel.app/reports/compare.html) · [조작 기록 96장과 영상](WALKTHROUGH.md)

저장소를 내려받았다면 [비교 페이지](reports/compare.html)를 브라우저에서 열어 오프라인으로 볼 수 있다.

2026년 12월 12일 `2d9b72e` 기준이다. 왼쪽은 승인 시안, 오른쪽은 같은 상태의 Android 화면이다. 이미지를 누르면 확대할 수 있다. 시안과 앱은 저장 순서, 가격 이력, 선택한 조건과 확인 시각이 다를 수 있다.

- **기기** 번호는 API 37 조작 기록의 사진 번호다. 24개는 demo, 위치 서비스 꺼짐과 조회 실패 2개는 prod 로컬 프록시에서 촬영했다. 권한 안내는 앱 화면으로 비교하며 Android 권한 창은 별도로 기록했다.
- **Compose**는 조작 중 재현하지 못한 상태를 Roborazzi로 그린 결과다. 앱 하단 탐색과 시스템 표시줄이 생략될 수 있다. 함수 이름을 누르면 해당 테스트가 열린다. [검증 명령](../../verification-matrix.md)은 별도 문서에 있다.

## 대조 결과

- **주변**에서 거리순과 가격순 모두 36곳의 최저가 1,968원, 평균 2,070원, 차액 102원이 같다. 정렬을 바꾸면 첫 행이 1,987원에서 1,968원으로 바뀐다. 실제 앱은 주소와 가격 이력을 데이터에서 읽어 시안과 다른 위치 문구와 변동 값을 표시한다.
- **위치와 가격 조회**에서 위치 관련 실패에는 지도 그림을, 응답 지연과 조회 실패에는 시계와 오류 기호를 쓴다. 마지막 결과가 있는 관찰 오류는 기존 목록을 유지하고, 이전 기록이 없으면 전면 안내를 표시한다.
- **관심**에서 촬영한 다섯 곳의 휘발유 평균은 1,982원이다. 경유는 기록이 있는 네 곳만 계산해 1,988원이며, LPG는 모두 가격이 없어 평균을 표시하지 않는다. 별도 데이터로 그린 [주간 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-five-rows.png)는 시안과 같은 휘발유 평균 1,988원을 표시한다. [경유 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-missing.png)는 한 곳의 가격이 비어 있어도 다섯 행이 남고 나머지 네 곳의 평균은 1,993원이다.
- **설정**의 다섯 상세 화면은 노란 강조색과 체크 표시로 선택을 구분한다. 저장 중에는 새로 선택한 경유에 진행 표시가 있고 실패하면 휘발유에 다시 체크가 보인다.

<details>
<summary>01 · 시작과 주변 검색 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/splash.png"><img src="evidence/reference/splash.png" width="185" alt="splash 시안"></a> | <a href="evidence/walkthrough/01.webp"><img src="evidence/walkthrough/01.webp" width="185" alt="splash 기기 01"></a> | `splash` · **기기 01**<br>앱을 완전히 종료한 뒤 다시 시작 | 노란 바탕과 화살표가 뚫린 물방울 |
| <a href="evidence/reference/near.png"><img src="evidence/reference/near.png" width="185" alt="near 시안"></a> | <a href="evidence/walkthrough/11.webp"><img src="evidence/walkthrough/11.webp" width="185" alt="near 기기 11"></a> | `near` · **기기 11**<br>위치 허용 → 거리순을 가격순으로 변경 | 가격순 첫 행과 최저가 일치, 평균·차액 병기 |
| <a href="evidence/reference/distance.png"><img src="evidence/reference/distance.png" width="185" alt="distance 시안"></a> | <a href="evidence/walkthrough/09.webp"><img src="evidence/walkthrough/09.webp" width="185" alt="distance 기기 09"></a> | `distance` · **기기 09**<br>위치 허용 → 기본 주변 목록 | 거리순에서도 최저가와 평균 유지 |
| <a href="evidence/reference/fuelMenu.png"><img src="evidence/reference/fuelMenu.png" width="185" alt="fuelMenu 시안"></a> | <a href="evidence/walkthrough/15.webp"><img src="evidence/walkthrough/15.webp" width="185" alt="fuelMenu 기기 15"></a> | `fuelMenu` · **기기 15**<br>주변 → 유종 | 다섯 유종과 현재 선택 |
| <a href="evidence/reference/radiusMenu.png"><img src="evidence/reference/radiusMenu.png" width="185" alt="radiusMenu 시안"></a> | <a href="evidence/walkthrough/23.webp"><img src="evidence/walkthrough/23.webp" width="185" alt="radiusMenu 기기 23"></a> | `radiusMenu` · **기기 23**<br>주변 → 반경 | 세 반경과 현재 선택 |
| <a href="evidence/reference/brandMenu.png"><img src="evidence/reference/brandMenu.png" width="185" alt="brandMenu 시안"></a> | <a href="evidence/walkthrough/20.webp"><img src="evidence/walkthrough/20.webp" width="185" alt="brandMenu 기기 20"></a> | `brandMenu` · **기기 20**<br>주변 → 브랜드 | 전체·정유사 로고·알뜰 묶음·자가상표 |

</details>

<details>
<summary>02 · 결과 수와 위치 정보 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/empty.png"><img src="evidence/reference/empty.png" width="185" alt="empty 시안"></a> | <a href="evidence/walkthrough/21.webp"><img src="evidence/walkthrough/21.webp" width="185" alt="empty 기기 21"></a> | `empty` · **기기 21**<br>3km에서 LPG와 GS칼텍스 선택 | 변경한 조건과 초기화 버튼 |
| <a href="evidence/reference/single.png"><img src="evidence/reference/single.png" width="185" alt="single 시안"></a> | <a href="evidence/walkthrough/18.webp"><img src="evidence/walkthrough/18.webp" width="185" alt="single 기기 18"></a> | `single` · **기기 18**<br>3km·전체 브랜드에서 LPG 선택 | 한 곳일 때 평균·차액 생략 |
| <a href="evidence/reference/tie.png"><img src="evidence/reference/tie.png" width="185" alt="tie 시안"></a> | <a href="evidence/walkthrough/35.webp"><img src="evidence/walkthrough/35.webp" width="185" alt="tie 기기 35"></a> | `tie` · **기기 35**<br>5km·휘발유·GS칼텍스 선택 | 공동 최저가 1,994원과 평균 표시 |
| <a href="evidence/reference/approx.png"><img src="evidence/reference/approx.png" width="185" alt="approx 시안"></a> | <a href="evidence/walkthrough/63.webp"><img src="evidence/walkthrough/63.webp" width="185" alt="approx 기기 63"></a> | `approx` · **기기 63**<br>대략적인 위치만 허용하고 주변 열기 | 대략 위치 안내와 가격 목록 동시 표시 |
| <a href="evidence/reference/noAddress.png"><img src="evidence/reference/noAddress.png" width="185" alt="noAddress 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/noAddress.png"><img src="../../../feature/station-list/src/test/snapshots/noAddress.png" width="185" alt="noAddress Compose"></a> | `noAddress` · **Compose**<br>[`noAddress`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 주소 대신 현재 위치 주변 표시 |
| <a href="evidence/reference/refresh.png"><img src="evidence/reference/refresh.png" width="185" alt="refresh 시안"></a> | <a href="evidence/walkthrough/41.webp"><img src="evidence/walkthrough/41.webp" width="185" alt="refresh 기기 41"></a> | `refresh` · **기기 41**<br>주변 오른쪽 위 새로고침 선택 | 새로고침 중 가격과 행 유지 |

</details>

<details>
<summary>03 · 위치와 검색 조건 확인 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/permission.png"><img src="evidence/reference/permission.png" width="185" alt="permission 시안"></a> | <a href="evidence/walkthrough/02.webp"><img src="evidence/walkthrough/02.webp" width="185" alt="permission 기기 02"></a> | `permission` · **기기 02**<br>위치 권한 없이 첫 진입 | 위치 설명과 권한 요청 버튼 |
| <a href="evidence/reference/denied.png"><img src="evidence/reference/denied.png" width="185" alt="denied 시안"></a> | <a href="evidence/walkthrough/05.webp"><img src="evidence/walkthrough/05.webp" width="185" alt="denied 기기 05"></a> | `denied` · **기기 05**<br>위치 권한 반복 거부 | 다시 요청할 수 없을 때 앱 설정 안내 |
| <a href="evidence/reference/gps.png"><img src="evidence/reference/gps.png" width="185" alt="gps 시안"></a> | <a href="evidence/walkthrough/66.webp"><img src="evidence/walkthrough/66.webp" width="185" alt="gps 기기 66"></a> | `gps` · **기기 66**<br>기기 위치 서비스를 끈 뒤 prod에서 위치 권한 허용 | 위치 서비스 안내와 기기 설정 버튼 |
| <a href="evidence/reference/locWait.png"><img src="evidence/reference/locWait.png" width="185" alt="locWait 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/locWait.png"><img src="../../../feature/station-list/src/test/snapshots/locWait.png" width="185" alt="locWait Compose"></a> | `locWait` · **Compose**<br>[`locWait`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 지연과 재시도 |
| <a href="evidence/reference/locFail.png"><img src="evidence/reference/locFail.png" width="185" alt="locFail 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/locFail.png"><img src="../../../feature/station-list/src/test/snapshots/locFail.png" width="185" alt="locFail Compose"></a> | `locFail` · **Compose**<br>[`locFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 위치 확인 실패와 재시도 |
| <a href="evidence/reference/readFail.png"><img src="evidence/reference/readFail.png" width="185" alt="readFail 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/readFail.png"><img src="../../../feature/station-list/src/test/snapshots/readFail.png" width="185" alt="readFail Compose"></a> | `readFail` · **Compose**<br>[`readFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 검색 조건을 다시 읽는 버튼 |

</details>

<details>
<summary>04 · 가격 조회와 복구 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/loading.png"><img src="evidence/reference/loading.png" width="185" alt="loading 시안"></a> | <a href="evidence/walkthrough/37.webp"><img src="evidence/walkthrough/37.webp" width="185" alt="loading 기기 37"></a> | `loading` · **기기 37**<br>demo에 위치 권한 허용 후 앱을 다시 시작해 첫 조회 촬영 | 첫 조회 안내와 로딩 자리표시자 |
| <a href="evidence/reference/stale.png"><img src="evidence/reference/stale.png" width="185" alt="stale 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/stale.png"><img src="../../../feature/station-list/src/test/snapshots/stale.png" width="185" alt="stale Compose"></a> | `stale` · **Compose**<br>[`stale_state`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격과 마지막 갱신 시각 |
| <a href="evidence/reference/timeout.png"><img src="evidence/reference/timeout.png" width="185" alt="timeout 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/timeout.png"><img src="../../../feature/station-list/src/test/snapshots/timeout.png" width="185" alt="timeout Compose"></a> | `timeout` · **Compose**<br>[`timeout`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 시간 초과 안내와 재시도 |
| <a href="evidence/reference/failure.png"><img src="evidence/reference/failure.png" width="185" alt="failure 시안"></a> | <a href="evidence/walkthrough/72.webp"><img src="evidence/walkthrough/72.webp" width="185" alt="failure 기기 72"></a> | `failure` · **기기 72**<br>위치 확인 후 로컬 프록시 조회 실패 → 다시 시도 | 네트워크 안내와 재시도 |
| <a href="evidence/reference/observe.png"><img src="evidence/reference/observe.png" width="185" alt="observe 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/observe.png"><img src="../../../feature/station-list/src/test/snapshots/observe.png" width="185" alt="observe Compose"></a> | `observe` · **Compose**<br>[`observe`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 이전 가격 위에 관찰 실패와 재시도 |
| <a href="evidence/reference/cachedEmpty.png"><img src="evidence/reference/cachedEmpty.png" width="185" alt="cachedEmpty 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/cachedEmpty.png"><img src="../../../feature/station-list/src/test/snapshots/cachedEmpty.png" width="185" alt="cachedEmpty Compose"></a> | `cachedEmpty` · **Compose**<br>[`cachedEmpty`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과 0곳과 관찰 오류 함께 표시 · Android 기본 조건 |

</details>

<details>
<summary>05 · 저장 기록과 연결 오류 (4개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/lost.png"><img src="evidence/reference/lost.png" width="185" alt="lost 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/lost.png"><img src="../../../feature/station-list/src/test/snapshots/lost.png" width="185" alt="lost Compose"></a> | `lost` · **Compose**<br>[`lost`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 저장된 결과가 없을 때 전면 실패 |
| <a href="evidence/reference/mapFail.png"><img src="evidence/reference/mapFail.png" width="185" alt="mapFail 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/mapFail.png"><img src="../../../feature/station-list/src/test/snapshots/mapFail.png" width="185" alt="mapFail Compose"></a> | `mapFail` · **Compose**<br>[`mapFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 지도 실행 실패 안내와 기존 목록 |
| <a href="evidence/reference/toggleFail.png"><img src="evidence/reference/toggleFail.png" width="185" alt="toggleFail 시안"></a> | <a href="../../../feature/station-list/src/test/snapshots/toggleFail.png"><img src="../../../feature/station-list/src/test/snapshots/toggleFail.png" width="185" alt="toggleFail Compose"></a> | `toggleFail` · **Compose**<br>[`toggleFail`](../../../feature/station-list/src/test/kotlin/com/gasstation/feature/stationlist/RoborazziStationListScreenTest.kt) | 관심 저장 실패 안내와 기존 북마크 |
| <a href="evidence/reference/removeFail.png"><img src="evidence/reference/removeFail.png" width="185" alt="removeFail 시안"></a> | <a href="../../../feature/watchlist/src/test/snapshots/watchlist-remove-failure.png"><img src="../../../feature/watchlist/src/test/snapshots/watchlist-remove-failure.png" width="185" alt="removeFail Compose"></a> | `removeFail` · **Compose**<br>[`remove_failure_keeps_all_rows`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 해제 실패 안내와 저장한 행 유지 |

</details>

<details>
<summary>06 · 관심 주유소 비교 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/watch.png"><img src="evidence/reference/watch.png" width="185" alt="watch 시안"></a> | <a href="evidence/walkthrough/14.webp"><img src="evidence/walkthrough/14.webp" width="185" alt="watch 기기 14"></a> | `watch` · **기기 14**<br>북마크로 다섯 곳 저장 → 관심 | 휘발유 5곳 평균 1,982원과 최근 확인 시각 |
| <a href="evidence/reference/noSaved.png"><img src="evidence/reference/noSaved.png" width="185" alt="noSaved 시안"></a> | <a href="evidence/walkthrough/10.webp"><img src="evidence/walkthrough/10.webp" width="185" alt="noSaved 기기 10"></a> | `noSaved` · **기기 10**<br>저장 전 관심 탭 | 빈 관심 목록에서 주변으로 이동 |
| <a href="evidence/reference/missing.png"><img src="evidence/reference/missing.png" width="185" alt="missing 시안"></a> | <a href="evidence/walkthrough/17.webp"><img src="evidence/walkthrough/17.webp" width="185" alt="missing 기기 17"></a> | `missing` · **기기 17**<br>휘발유 5곳 저장 후 경유로 변경하고 관심 열기 | 가격이 없는 한 곳도 유지 · 시안 야간, 촬영 주간 |
| <a href="evidence/reference/noPrice.png"><img src="evidence/reference/noPrice.png" width="185" alt="noPrice 시안"></a> | <a href="evidence/walkthrough/19.webp"><img src="evidence/walkthrough/19.webp" width="185" alt="noPrice 기기 19"></a> | `noPrice` · **기기 19**<br>같은 5곳을 유지하고 LPG로 변경 후 관심 열기 | LPG 가격이 없는 5곳과 평균 자리의 안내 |
| <a href="evidence/reference/watchLoad.png"><img src="evidence/reference/watchLoad.png" width="185" alt="watchLoad 시안"></a> | <a href="../../../feature/watchlist/src/test/snapshots/watchlist-loading.png"><img src="../../../feature/watchlist/src/test/snapshots/watchlist-loading.png" width="185" alt="watchLoad Compose"></a> | `watchLoad` · **Compose**<br>[`loading`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 조회 대기 안내 |
| <a href="evidence/reference/watchFail.png"><img src="evidence/reference/watchFail.png" width="185" alt="watchFail 시안"></a> | <a href="../../../feature/watchlist/src/test/snapshots/watchlist-load-failure.png"><img src="../../../feature/watchlist/src/test/snapshots/watchlist-load-failure.png" width="185" alt="watchFail Compose"></a> | `watchFail` · **Compose**<br>[`load_failure`](../../../feature/watchlist/src/test/kotlin/com/gasstation/feature/watchlist/RoborazziWatchlistScreenTest.kt) | 관심 목록 재시도 |

</details>

<details>
<summary>07 · 설정과 선택 목록 (6개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/prefs.png"><img src="evidence/reference/prefs.png" width="185" alt="prefs 시안"></a> | <a href="evidence/walkthrough/27.webp"><img src="evidence/walkthrough/27.webp" width="185" alt="prefs 기기 27"></a> | `prefs` · **기기 27**<br>설정 탭 | 세 그룹, 다섯 설정값과 브랜드 표기 |
| <a href="evidence/reference/radius.png"><img src="evidence/reference/radius.png" width="185" alt="radius 시안"></a> | <a href="evidence/walkthrough/28.webp"><img src="evidence/walkthrough/28.webp" width="185" alt="radius 기기 28"></a> | `radius` · **기기 28**<br>설정 → 검색 반경 | 현재 반경과 세 선택지 |
| <a href="evidence/reference/fuel.png"><img src="evidence/reference/fuel.png" width="185" alt="fuel 시안"></a> | <a href="evidence/walkthrough/30.webp"><img src="evidence/walkthrough/30.webp" width="185" alt="fuel 기기 30"></a> | `fuel` · **기기 30**<br>설정 → 유종 | 현재 유종과 다섯 선택지 |
| <a href="evidence/reference/brand.png"><img src="evidence/reference/brand.png" width="185" alt="brand 시안"></a> | <a href="evidence/walkthrough/31.webp"><img src="evidence/walkthrough/31.webp" width="185" alt="brand 기기 31"></a> | `brand` · **기기 31**<br>설정 → 주유소 브랜드 | 전체와 여덟 브랜드 선택지, 개별 로고 |
| <a href="evidence/reference/sort.png"><img src="evidence/reference/sort.png" width="185" alt="sort 시안"></a> | <a href="evidence/walkthrough/32.webp"><img src="evidence/walkthrough/32.webp" width="185" alt="sort 기기 32"></a> | `sort` · **기기 32**<br>설정 → 정렬 기준 | 거리순·가격순 중 현재 선택 |
| <a href="evidence/reference/map.png"><img src="evidence/reference/map.png" width="185" alt="map 시안"></a> | <a href="evidence/walkthrough/33.webp"><img src="evidence/walkthrough/33.webp" width="185" alt="map 기기 33"></a> | `map` · **기기 33**<br>설정 → 길찾기 앱 | 세 지도 앱 중 현재 선택 |

</details>

<details>
<summary>08 · 설정 읽기와 저장 결과 (4개)</summary>

| 시안 | Android | 상태와 재현 방법 | 대조 지점 |
| --- | --- | --- | --- |
| <a href="evidence/reference/prefLoad.png"><img src="evidence/reference/prefLoad.png" width="185" alt="prefLoad 시안"></a> | <a href="../../../feature/settings/src/test/snapshots/settings-loading.png"><img src="../../../feature/settings/src/test/snapshots/settings-loading.png" width="185" alt="prefLoad Compose"></a> | `prefLoad` · **Compose**<br>[`settings_loading`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 첫 설정값 대기 안내 |
| <a href="evidence/reference/prefFail.png"><img src="evidence/reference/prefFail.png" width="185" alt="prefFail 시안"></a> | <a href="../../../feature/settings/src/test/snapshots/settings-load-failure.png"><img src="../../../feature/settings/src/test/snapshots/settings-load-failure.png" width="185" alt="prefFail Compose"></a> | `prefFail` · **Compose**<br>[`settings_load_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 읽기 실패와 재시도 |
| <a href="evidence/reference/saving.png"><img src="evidence/reference/saving.png" width="185" alt="saving 시안"></a> | <a href="../../../feature/settings/src/test/snapshots/settings-saving.png"><img src="../../../feature/settings/src/test/snapshots/settings-saving.png" width="185" alt="saving Compose"></a> | `saving` · **Compose**<br>[`settings_saving`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 저장하는 유종에 진행 표시 |
| <a href="evidence/reference/saveFail.png"><img src="evidence/reference/saveFail.png" width="185" alt="saveFail 시안"></a> | <a href="../../../feature/settings/src/test/snapshots/settings-save-failure.png"><img src="../../../feature/settings/src/test/snapshots/settings-save-failure.png" width="185" alt="saveFail Compose"></a> | `saveFail` · **Compose**<br>[`settings_save_failure`](../../../feature/settings/src/test/kotlin/com/gasstation/feature/settings/RoborazziSettingsScreenTest.kt) | 기존 선택 복원과 재선택 안내 |

</details>

## 첫 검수 자료

아래 8개 파일은 첫 검수 당시의 비교 이미지다. 당시에는 기기 19개와 Compose 25개를 사용했다. 이후 결과 없음·한 곳·공동 최저가·대략적인 위치·갱신 중·관심 가격 일부 누락·전체 누락을 기기에서 추가로 재현해 위 표에 반영했다.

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

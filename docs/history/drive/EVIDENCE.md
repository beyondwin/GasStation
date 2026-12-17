# Android 화면 재현 기록

[시안과 Android 화면 나란히 보기](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/reports/compare.html) · [최신 화면 20장과 이전 기록 96장](https://gasstation-demo.vercel.app/reports) · [화면 폭과 글자 크기](LAYOUT.md) · [검증 일지와 오프라인 자료](PROGRESS.md)

## 12월 13일 · Android 17 데모

[현재 화면 20장](../../../web/demo/reports/index.html)과 [영상](../../../web/demo/evidence/current/demo.mp4)은 `demoDebug`를 한국어 360×800dp에서 실행해 촬영했다. 기본 화면은 `2ec8949`, 큰 글자의 주변 화면은 `1005102`, 관심 목록과 영상은 `c8c92d3` 기준이다. [변경 전후 6쌍](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/reports/compare.html)과 [5쪽 안내서](../../../web/demo/GasStation-Guide.pdf)도 같은 촬영본을 사용한다.

- 거리순에서 휘발유 3km의 최저가 1,968원을 누르면 행복드림 알뜰주유소로 이동한다. 평균과의 차이는 40L에서 4,080원, 60L에서 6,120원이다. 이동 비용은 제외한다.
- 영상에서는 이동한 행부터 세 곳을 저장한다. 다섯 곳을 비교한 사진은 가격순 1·2·3·5·6번째를 저장한 별도 기록이다. [경유](../../../web/demo/evidence/current/diesel.webp)로 바꾸면 **5곳 중 4곳 기준**으로 표시하고 LPG에서는 저장한 다섯 곳 모두 가격 없이 남는다.
- 위치 권한을 요청하기 전에도 [빈 관심 탭](../../../web/demo/evidence/current/emptywatch.webp)을 열 수 있다. [관심 해제 직후](../../../web/demo/evidence/current/undo.webp)에는 실행 취소를 누를 수 있다.
- [가격 확인 시점이 다른 경우](../../../feature/watchlist/src/test/snapshots/watchlist-check-ages.png)는 운영 앱의 표시 방식을 재현한 Compose 테스트다. 데모에서는 가격을 불러온 시각을 생략한다.

## 승인 당시 44종

2026년 12월 12일 `2d9b72e`에서 [시안 키](PLAN.md#화면-44종-대조표)별로 확인한 결과다. 에뮬레이터에서 **26개 상태**를 촬영했다. 표의 기기 번호는 조작 기록의 사진 번호다. `gps`와 `failure`는 `prod` 로컬 프록시에서, 나머지는 `demo`에서 촬영했다.

기기에서 재현하지 못한 **18개 상태**는 Roborazzi로 그렸다. 함수 이름을 누르면 해당 Compose 테스트 파일이 열린다. 테스트 이미지에는 하단 탭과 시스템 표시줄이 없을 수 있다. [검증 명령](../../verification-matrix.md)에서 실행 방법을 확인할 수 있다.

## 대조 결과

- **주변**에서 거리순과 가격순 모두 36곳의 최저가 1,968원, 평균 2,070원, 차액 102원이 같다. 정렬을 바꾸면 첫 행이 1,987원에서 1,968원으로 바뀐다. 실제 앱은 주소와 가격 이력을 데이터에서 읽어 시안과 다른 위치 문구와 변동 값을 표시한다.
- **위치와 가격 조회**에서 위치 관련 실패에는 지도 그림을, 응답 지연과 조회 실패에는 시계와 오류 기호를 쓴다. 마지막 결과가 있는 관찰 오류는 기존 목록을 유지하고, 이전 기록이 없으면 전면 안내를 표시한다.
- **관심**에서 촬영한 다섯 곳의 휘발유 평균은 1,982원이다. 경유는 기록이 있는 네 곳만 계산해 1,988원이며, LPG는 모두 가격이 없어 평균을 표시하지 않는다. 별도 데이터로 그린 [주간 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-five-rows.png)는 승인 시안과 같은 휘발유 평균 1,988원을 표시한다. [경유 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-missing.png)는 한 곳의 가격이 비어 있어도 다섯 행이 남고 나머지 네 곳의 평균은 1,993원이다.
- **설정**의 다섯 상세 화면은 노란 강조색과 체크 표시로 선택을 구분한다. 저장 중에는 새로 선택한 경유에 진행 표시가 있고 실패하면 휘발유에 다시 체크가 보인다.

상태별 재현 방법과 테스트는 [화면 상태표](../../design/STATES.md)로 옮겼다.

## 첫 검수 자료

첫 검수의 [기기 캡처](https://github.com/beyondwin/GasStation/tree/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/device)와 비교 이미지 8개를 보존했다. 당시에는 기기에서 19개 상태를 촬영하고 Compose 테스트로 25개를 확인했다. 이후 결과 없음·한 곳·공동 최저가·대략적인 위치·갱신 중·관심 가격 일부 누락·전체 누락을 기기에서 추가로 재현해 위 표에 반영했다.

| 묶음 | 화면 |
| --- | --- |
| [01 · 시작과 주변 검색](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/01.webp) | `splash` · `near` · `distance` · `fuelMenu` · `radiusMenu` · `brandMenu` |
| [02 · 결과 수와 위치 정보](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/02.webp) | `empty` · `single` · `tie` · `approx` · `noAddress` · `refresh` |
| [03 · 위치와 검색 조건 확인](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/03.webp) | `permission` · `denied` · `gps` · `locWait` · `locFail` · `readFail` |
| [04 · 가격 조회와 복구](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/04.webp) | `loading` · `stale` · `timeout` · `failure` · `observe` · `cachedEmpty` |
| [05 · 저장 기록과 연결 오류](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/05.webp) | `lost` · `mapFail` · `toggleFail` · `removeFail` |
| [06 · 관심 주유소 비교](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/06.webp) | `watch` · `noSaved` · `missing` · `noPrice` · `watchLoad` · `watchFail` |
| [07 · 설정과 선택 목록](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/07.webp) | `prefs` · `radius` · `fuel` · `brand` · `sort` · `map` |
| [08 · 설정 읽기와 저장 결과](https://github.com/beyondwin/GasStation/blob/bd9a55d1925ad2a04847dcdd625920f8ba54f068/docs/design-assets/drive/evidence/pairs/08.webp) | `prefLoad` · `prefFail` · `saving` · `saveFail` |

# 화면 폭과 글자 크기별 대조

[변경 전후 6쌍과 승인 당시 44종](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/reports/compare.html) · [검증 일지](PROGRESS.md) · [디자인 기준](../../design/DESIGN.md)

## 2026년 12월 13일 · Android 17

360×800dp에서 [거리순 요약](../../../web/demo/evidence/current/near.webp), [가격순 관심 다섯 곳](../../../web/demo/evidence/current/sorted.webp), [야간](../../../web/demo/evidence/current/night.webp)을 촬영했다. [글자 200%](../../../web/demo/evidence/current/large.webp)에서는 주유소 그림을 숨기고 최저가 행 이동과 주유량을 표시하며 브랜드를 다음 줄에 둔다. 관심 요약은 작은 화면에서도 위아래 8dp를 비운다. [기본 실행 취소](../../../feature/watchlist/src/test/snapshots/watchlist-undo.png)와 [야간 200%](../../../feature/watchlist/src/test/snapshots/watchlist-undo-large-dark.png)에서 안내와 버튼 배치를 비교할 수 있다.

## 12월 12일 개편 당시 자료

Android API 37 에뮬레이터에서 demo 앱을 실행해 캡처한 43개 화면을 모았다. 한국어 화면은 왼쪽부터 **주간 100%, 야간 100%, 주간 200%, 야간 200%** 순서다. 각 이미지를 열어 같은 행을 가로로 비교할 수 있다.

| 비교 이미지 | 조건 | 화면 | 캡처 수 |
| --- | --- | --- | ---: |
| [01 · 360×800dp](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/layout/demo-360.webp) | demo · 한국어 | 주변, 관심, 설정, 설정 상세 | 16 |
| [02 · 390×844dp](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/layout/demo-390.webp) | demo · 한국어 | 주변, 관심, 설정, 검색 반경 | 16 |
| [03 · 위치 권한 거부](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/layout/demo-permission.webp) | demo · 한국어 | 위쪽 360×800dp, 아래쪽 390×844dp | 8 |
| [04 · 320dp와 430dp](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/layout/demo-en.webp) | demo · 영어 · 주간 | 320dp 주변 200%, 430dp 주변, 설정 100% | 3 |

## 작은 화면에서 조작하기

위 43장과 별도로 [조작 기록](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)의 53–62번은 한국어 320dp·글자 200%에서 촬영했다. [주변](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/57.webp)에서 브랜드가 둘째 줄로 이동하고 [스크롤한 목록](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/62.webp)에서는 이름 아래에 거리가 보인다. [브랜드 선택 창](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/59.webp)은 자가상표까지 표시된다. [94–96번](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)은 영어 430dp에서 주변·관심·설정을 차례로 연 장면이다.

## 한국어 화면

- **주변**에서 최저가 1,968원/L, 평균 2,070원, 차액 102원이 주간과 야간에 보인다. 200%에서는 주유소 그림을 숨기고 브랜드 선택을 다음 줄로 옮긴다. 주유소 행의 거리도 이름 아래로 내려간다. 360dp 주간 기본 화면은 관심 저장 전, 다른 주변 화면은 다섯 곳을 저장한 뒤의 모습이다.
- **관심**은 기본 글자에서 두 폭 모두 다섯 번째 주유소와 해제 버튼이 하단 탐색 위에 보인다. 이 캡처는 주변 가격순의 첫 다섯 곳을 저장한 예시로 평균은 1,981원/L이다. [승인 시안과 같은 다섯 곳을 저장한 Compose 화면](../../../feature/watchlist/src/test/snapshots/watchlist-five-rows.png)의 평균은 1,988원/L이다. 200%에서는 요약과 행 높이가 늘어나 나머지 항목은 스크롤해서 본다.
- **설정**은 200%에서 저장값을 항목 이름 아래에 둔다. 360dp 상세 행은 길찾기 앱 두 장, 검색 반경, 주유소 브랜드 순서다. 390dp에서는 같은 검색 반경 화면을 네 조건으로 비교한다. 선택 항목은 배경색과 체크 표시로 구분한다.
- **위치 권한 거부**는 앱 설정에서 권한을 다시 허용해야 하는 상태로 재현했다. 두 폭 모두 200%에서 입체 지도 그림과 설명, `앱 설정 열기` 버튼이 한 화면에 보인다.
- **GPS 꺼짐**은 demo의 고정 위치 경로와 분리해 [prod 프록시 모드](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/device/gps.png)와 [Compose](../../../feature/station-list/src/test/snapshots/gps.png)에서 각각 확인했다. 이 조건은 글자 크기별 비교 수에 포함하지 않았다.

## 영어 화면

320dp에서는 글자 200%로 최저가와 `won/L` 단위, 평균과 차액, 필터 세 개가 표시된다. 첫 행의 거리까지 보려면 아래로 스크롤한다. 430dp에서 글자 100%로 보면 가격·변동·거리·북마크가 한 줄에 놓인다. 설정 요약에서는 영어 메뉴명과 현재 값을 나란히 표시한다. 주소와 주유소 이름은 원본 데이터의 한글을 유지한다.

## 캡처 조건

시스템의 화면 크기, 언어, 주야간 모드와 글자 배율을 바꿔 촬영했다. 360dp와 390dp의 원본 크기는 1080×2400px와 1170×2532px다. 영어 화면은 960×2133px와 1290×2730px다. 상태 표시줄과 하단 시스템 영역을 포함한 전체 화면을 가로·세로 각각 3분의 1로 줄여 같은 비율로 배치했다. 스크롤과 화면 읽기 같은 동작의 검증 범위는 [검증 일지](PROGRESS.md)에서 확인한다.

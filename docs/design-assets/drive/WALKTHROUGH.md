# 에뮬레이터에서 따라가는 주유주유소

[브라우저에서 96장 보기](https://gasstation-demo.vercel.app/reports) · [데모 조작 영상 · 39초](evidence/walkthrough/demo.mp4) · [시안과 Android 44종 비교](EVIDENCE.md) · [검증 일지](PROGRESS.md)

저장소를 내려받았다면 [조작 기록](reports/index.html)을 브라우저에서 열어 오프라인으로 볼 수 있다.

2026년 12월 12일 `2d9b72e`에서 Android 17(API 37) 에뮬레이터를 직접 조작해 촬영했다. 03번은 Android 14(API 34)에서 화면 폭을 411dp로 설정하고 노란색 시스템 테마로 다시 촬영했다. **96장은 조작 순서에 따른 기록**이다. 같은 화면의 전후 모습과 Android 설정, Google Play도 포함한다. 기본 조건은 한국어·360×800dp·글자 100%다. 64–81번은 `prodDebug` 로컬 프록시, 나머지는 `demoDebug` 실행 중에 촬영했다.

| 앱의 위치 안내 · 02 | Android 14 권한 창 · 03 | 권한 허용 후 주변 · 09 |
| --- | --- | --- |
| <a href="evidence/walkthrough/02.webp"><img src="evidence/walkthrough/02.webp" width="240" alt="앱에서 위치 권한을 요청하는 이유"></a> | <a href="evidence/walkthrough/03.webp"><img src="evidence/walkthrough/03.webp" width="240" alt="Android에서 정확한 위치와 대략적인 위치 선택"></a> | <a href="evidence/walkthrough/09.webp"><img src="evidence/walkthrough/09.webp" width="240" alt="권한 허용 후 거리순 36곳"></a> |

[앱의 요청 코드](../../../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListRoute.kt)는 정확한 위치와 대략적인 위치 권한을 함께 요청한다. 03번과 65번의 지도 예시와 허용 버튼은 [Android 시스템 권한 창](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime?hl=ko)이 표시한다. 시안의 `permission`과 대조할 화면은 02번이다.

## 조작 순서

아래 묶음을 펼치고 이미지를 누르면 전체 크기로 볼 수 있다. 영상은 별도로 녹화한 짧은 경로로, 가격순 상위 3곳을 저장한다.

<details>
<summary>01–08 · 시작과 위치 권한</summary>

앱이 위치를 쓰는 이유를 안내한 뒤 사용자가 요청 버튼을 누르면 Android가 권한 창을 연다. 이 기기에서는 두 번 거부한 뒤 ‘앱 설정 열기’로 이동해 권한을 다시 허용했다.

| 01 · 스플래시 | 02 · 위치가 필요한 이유 | 03 · Android 시스템 권한 창 | 04 · 첫 거부 후 재요청 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/01.webp"><img src="evidence/walkthrough/01.webp" width="185" alt="스플래시"></a> | <a href="evidence/walkthrough/02.webp"><img src="evidence/walkthrough/02.webp" width="185" alt="위치가 필요한 이유"></a> | <a href="evidence/walkthrough/03.webp"><img src="evidence/walkthrough/03.webp" width="185" alt="Android 시스템 권한 창"></a> | <a href="evidence/walkthrough/04.webp"><img src="evidence/walkthrough/04.webp" width="185" alt="첫 거부 후 재요청"></a> |

| 05 · 반복 거부 후 설정 안내 | 06 · Android 앱 정보 | 07 · Android 앱 권한 목록 | 08 · Android 위치 권한 허용 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/05.webp"><img src="evidence/walkthrough/05.webp" width="185" alt="반복 거부 후 설정 안내"></a> | <a href="evidence/walkthrough/06.webp"><img src="evidence/walkthrough/06.webp" width="185" alt="Android 앱 정보"></a> | <a href="evidence/walkthrough/07.webp"><img src="evidence/walkthrough/07.webp" width="185" alt="Android 앱 권한 목록"></a> | <a href="evidence/walkthrough/08.webp"><img src="evidence/walkthrough/08.webp" width="185" alt="Android 위치 권한 허용"></a> |

</details>

<details>
<summary>09–26 · 주변과 관심</summary>

휘발유 3km에서 거리순을 가격순으로 바꾸고 1·2·3·5·6번째 주유소를 저장했다. 경유는 4곳에만 가격이 있고 LPG는 5곳 모두 기록이 없었다. 저장 목록에는 두 경우 모두 5곳이 남았다. LPG와 GS칼텍스를 함께 선택하면 결과가 사라지고, 조건을 초기화하면 36곳이 돌아온다.

| 09 · 설정에서 복귀 · 거리순 36곳 | 10 · 관심 0곳 | 11 · 주변으로 복귀 · 가격순 | 12 · 상위 3곳 저장 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/09.webp"><img src="evidence/walkthrough/09.webp" width="185" alt="설정에서 복귀 · 거리순 36곳"></a> | <a href="evidence/walkthrough/10.webp"><img src="evidence/walkthrough/10.webp" width="185" alt="관심 0곳"></a> | <a href="evidence/walkthrough/11.webp"><img src="evidence/walkthrough/11.webp" width="185" alt="주변으로 복귀 · 가격순"></a> | <a href="evidence/walkthrough/12.webp"><img src="evidence/walkthrough/12.webp" width="185" alt="상위 3곳 저장"></a> |

| 13 · 목록 스크롤과 고정 필터 | 14 · 5곳 저장 · 평균 1,982원 | 15 · 유종 메뉴 | 16 · 경유 34곳 · 최저 1,979원 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/13.webp"><img src="evidence/walkthrough/13.webp" width="185" alt="목록 스크롤과 고정 필터"></a> | <a href="evidence/walkthrough/14.webp"><img src="evidence/walkthrough/14.webp" width="185" alt="5곳 저장 · 평균 1,982원"></a> | <a href="evidence/walkthrough/15.webp"><img src="evidence/walkthrough/15.webp" width="185" alt="유종 메뉴"></a> | <a href="evidence/walkthrough/16.webp"><img src="evidence/walkthrough/16.webp" width="185" alt="경유 34곳 · 최저 1,979원"></a> |

| 17 · 경유 4곳만 평균에 반영 | 18 · LPG 1곳 · 1,101원 | 19 · 5곳 모두 LPG 가격 없음 | 20 · 브랜드 메뉴 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/17.webp"><img src="evidence/walkthrough/17.webp" width="185" alt="경유 4곳만 평균에 반영"></a> | <a href="evidence/walkthrough/18.webp"><img src="evidence/walkthrough/18.webp" width="185" alt="LPG 1곳 · 1,101원"></a> | <a href="evidence/walkthrough/19.webp"><img src="evidence/walkthrough/19.webp" width="185" alt="5곳 모두 LPG 가격 없음"></a> | <a href="evidence/walkthrough/20.webp"><img src="evidence/walkthrough/20.webp" width="185" alt="브랜드 메뉴"></a> |

| 21 · LPG와 GS칼텍스 · 0곳 | 22 · 조건 초기화 · 가격순 유지 | 23 · 반경 메뉴 | 24 · 4km 휘발유 44곳 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/21.webp"><img src="evidence/walkthrough/21.webp" width="185" alt="LPG와 GS칼텍스 · 0곳"></a> | <a href="evidence/walkthrough/22.webp"><img src="evidence/walkthrough/22.webp" width="185" alt="조건 초기화 · 가격순 유지"></a> | <a href="evidence/walkthrough/23.webp"><img src="evidence/walkthrough/23.webp" width="185" alt="반경 메뉴"></a> | <a href="evidence/walkthrough/24.webp"><img src="evidence/walkthrough/24.webp" width="185" alt="4km 휘발유 44곳"></a> |

| 25 · 고급휘발유 43곳 | 26 · 등유 9곳 |
| --- | --- |
| <a href="evidence/walkthrough/25.webp"><img src="evidence/walkthrough/25.webp" width="185" alt="고급휘발유 43곳"></a> | <a href="evidence/walkthrough/26.webp"><img src="evidence/walkthrough/26.webp" width="185" alt="등유 9곳"></a> |

</details>

<details>
<summary>27–36 · 설정과 길찾기</summary>

검색 반경·유종·브랜드·정렬 기준·길찾기 앱을 각각 바꿨다. 5km 안의 GS칼텍스 16곳에서 공동 최저가는 1,994원이었다. 네이버지도가 설치되지 않아 주유소 행을 누르면 Google Play가 열렸다.

| 27 · 주변에서 바꾼 설정 확인 | 28 · 검색 반경 선택 | 29 · 5km 저장 | 30 · 유종 선택 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/27.webp"><img src="evidence/walkthrough/27.webp" width="185" alt="주변에서 바꾼 설정 확인"></a> | <a href="evidence/walkthrough/28.webp"><img src="evidence/walkthrough/28.webp" width="185" alt="검색 반경 선택"></a> | <a href="evidence/walkthrough/29.webp"><img src="evidence/walkthrough/29.webp" width="185" alt="5km 저장"></a> | <a href="evidence/walkthrough/30.webp"><img src="evidence/walkthrough/30.webp" width="185" alt="유종 선택"></a> |

| 31 · 브랜드 선택 | 32 · 정렬 기준 선택 | 33 · 길찾기 앱 선택 | 34 · 설정 5개 변경 완료 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/31.webp"><img src="evidence/walkthrough/31.webp" width="185" alt="브랜드 선택"></a> | <a href="evidence/walkthrough/32.webp"><img src="evidence/walkthrough/32.webp" width="185" alt="정렬 기준 선택"></a> | <a href="evidence/walkthrough/33.webp"><img src="evidence/walkthrough/33.webp" width="185" alt="길찾기 앱 선택"></a> | <a href="evidence/walkthrough/34.webp"><img src="evidence/walkthrough/34.webp" width="185" alt="설정 5개 변경 완료"></a> |

| 35 · GS칼텍스 16곳 · 공동 최저가 | 36 · Google Play 로그인 화면 |
| --- | --- |
| <a href="evidence/walkthrough/35.webp"><img src="evidence/walkthrough/35.webp" width="185" alt="GS칼텍스 16곳 · 공동 최저가"></a> | <a href="evidence/walkthrough/36.webp"><img src="evidence/walkthrough/36.webp" width="185" alt="Google Play 로그인 화면"></a> |

</details>

<details>
<summary>37–46 · 데모 재시작과 갱신</summary>

데모 프로세스를 완전히 종료하고 다시 시작했다. [시작 코드](../../../app/src/demo/kotlin/com/gasstation/startup/DemoSeedStartupHook.kt)가 기본 설정과 빈 관심 목록을 복원한다. 새로고침 버튼과 아래로 당기는 동작은 같은 진행 화면을 표시했다.

| 37 · 데모 재시작 · 첫 조회 | 38 · 기본 조건으로 재시작 | 39 · 데모 설정 초기화 | 40 · 데모 관심 0곳 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/37.webp"><img src="evidence/walkthrough/37.webp" width="185" alt="데모 재시작 · 첫 조회"></a> | <a href="evidence/walkthrough/38.webp"><img src="evidence/walkthrough/38.webp" width="185" alt="기본 조건으로 재시작"></a> | <a href="evidence/walkthrough/39.webp"><img src="evidence/walkthrough/39.webp" width="185" alt="데모 설정 초기화"></a> | <a href="evidence/walkthrough/40.webp"><img src="evidence/walkthrough/40.webp" width="185" alt="데모 관심 0곳"></a> |

| 41 · 새로고침 버튼 누름 | 42 · 36곳 다시 표시 | 43 · 끌어 내려 새로고침 | 44 · 관심 2곳 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/41.webp"><img src="evidence/walkthrough/41.webp" width="185" alt="새로고침 버튼 누름"></a> | <a href="evidence/walkthrough/42.webp"><img src="evidence/walkthrough/42.webp" width="185" alt="36곳 다시 표시"></a> | <a href="evidence/walkthrough/43.webp"><img src="evidence/walkthrough/43.webp" width="185" alt="끌어 내려 새로고침"></a> | <a href="evidence/walkthrough/44.webp"><img src="evidence/walkthrough/44.webp" width="185" alt="관심 2곳"></a> |

| 45 · 1곳 해제 · 평균 변경 | 46 · 주변에서도 해제 확인 |
| --- | --- |
| <a href="evidence/walkthrough/45.webp"><img src="evidence/walkthrough/45.webp" width="185" alt="1곳 해제 · 평균 변경"></a> | <a href="evidence/walkthrough/46.webp"><img src="evidence/walkthrough/46.webp" width="185" alt="주변에서도 해제 확인"></a> |

</details>

<details>
<summary>47–52 · 다크 모드</summary>

관심 주유소 3곳 중 경유 가격이 있는 한 곳만 평균에 반영됐다. 길찾기 앱을 티맵에서 카카오맵으로 바꿨다.

| 47 · 주변과 북마크 | 48 · 유종 메뉴 | 49 · 경유 기록 1곳 · 나머지 유지 | 50 · 설정 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/47.webp"><img src="evidence/walkthrough/47.webp" width="185" alt="주변과 북마크"></a> | <a href="evidence/walkthrough/48.webp"><img src="evidence/walkthrough/48.webp" width="185" alt="유종 메뉴"></a> | <a href="evidence/walkthrough/49.webp"><img src="evidence/walkthrough/49.webp" width="185" alt="경유 기록 1곳 · 나머지 유지"></a> | <a href="evidence/walkthrough/50.webp"><img src="evidence/walkthrough/50.webp" width="185" alt="설정"></a> |

| 51 · 길찾기 앱 | 52 · 카카오맵 저장 |
| --- | --- |
| <a href="evidence/walkthrough/51.webp"><img src="evidence/walkthrough/51.webp" width="185" alt="길찾기 앱"></a> | <a href="evidence/walkthrough/52.webp"><img src="evidence/walkthrough/52.webp" width="185" alt="카카오맵 저장"></a> |

</details>

<details>
<summary>53–62 · 320dp · 글자 200%</summary>

브랜드 필터가 둘째 줄로 이동했다. 관심과 설정은 위아래로 스크롤해 마지막 항목을 확인했다. [360dp·390dp 비교](LAYOUT.md)도 볼 수 있다.

| 53 · 설정 위쪽 | 54 · 설정 아래쪽 | 55 · 관심 평균과 첫 행 | 56 · 관심 마지막 행 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/53.webp"><img src="evidence/walkthrough/53.webp" width="185" alt="설정 위쪽"></a> | <a href="evidence/walkthrough/54.webp"><img src="evidence/walkthrough/54.webp" width="185" alt="설정 아래쪽"></a> | <a href="evidence/walkthrough/55.webp"><img src="evidence/walkthrough/55.webp" width="185" alt="관심 평균과 첫 행"></a> | <a href="evidence/walkthrough/56.webp"><img src="evidence/walkthrough/56.webp" width="185" alt="관심 마지막 행"></a> |

| 57 · 주변과 두 줄 필터 | 58 · 브랜드 열기 | 59 · 마지막 자가상표까지 확인 | 60 · 밝은 화면으로 전환 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/57.webp"><img src="evidence/walkthrough/57.webp" width="185" alt="주변과 두 줄 필터"></a> | <a href="evidence/walkthrough/58.webp"><img src="evidence/walkthrough/58.webp" width="185" alt="브랜드 열기"></a> | <a href="evidence/walkthrough/59.webp"><img src="evidence/walkthrough/59.webp" width="185" alt="마지막 자가상표까지 확인"></a> | <a href="evidence/walkthrough/60.webp"><img src="evidence/walkthrough/60.webp" width="185" alt="밝은 화면으로 전환"></a> |

| 61 · 뒤로가기로 메뉴 닫기 | 62 · 스크롤 후 거리와 가격 |
| --- | --- |
| <a href="evidence/walkthrough/61.webp"><img src="evidence/walkthrough/61.webp" width="185" alt="뒤로가기로 메뉴 닫기"></a> | <a href="evidence/walkthrough/62.webp"><img src="evidence/walkthrough/62.webp" width="185" alt="스크롤 후 거리와 가격"></a> |

</details>

<details>
<summary>63 · 대략적인 위치</summary>

정확한 위치 권한을 해제한 뒤 주변 가격 위에 대략적인 위치라는 안내가 표시됐다.

| 63 · 정확한 위치 권한 해제 후 안내 |
| --- |
| <a href="evidence/walkthrough/63.webp"><img src="evidence/walkthrough/63.webp" width="185" alt="정확한 위치 권한 해제 후 안내"></a> |

</details>

<details>
<summary>64–81 · prod · 로컬 프록시</summary>

위치 서비스를 끄고 시작한 뒤 앱의 버튼으로 기기 설정을 열어 다시 켰다. 응답할 서버가 없는 로컬 프록시로 조회와 재시도 실패를 확인했다. 73번과 74번은 각각 앱 강제 종료 전후다. 반경 5km·경유·네이버지도가 유지됐다. 주변에서 위치를 확인한 뒤 관심 탭을 열 수 있었다.

| 64 · 첫 실행 | 65 · Android 시스템 권한 창 | 66 · 기기 위치 꺼짐 | 67 · Android 위치 설정 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/64.webp"><img src="evidence/walkthrough/64.webp" width="185" alt="첫 실행"></a> | <a href="evidence/walkthrough/65.webp"><img src="evidence/walkthrough/65.webp" width="185" alt="Android 시스템 권한 창"></a> | <a href="evidence/walkthrough/66.webp"><img src="evidence/walkthrough/66.webp" width="185" alt="기기 위치 꺼짐"></a> | <a href="evidence/walkthrough/67.webp"><img src="evidence/walkthrough/67.webp" width="185" alt="Android 위치 설정"></a> |

| 68 · Android 위치 서비스 켜기 | 69 · 주변 복귀 · 조회 중 | 70 · 주변 조회 진행 중 | 71 · 가격 조회 실패 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/68.webp"><img src="evidence/walkthrough/68.webp" width="185" alt="Android 위치 서비스 켜기"></a> | <a href="evidence/walkthrough/69.webp"><img src="evidence/walkthrough/69.webp" width="185" alt="주변 복귀 · 조회 중"></a> | <a href="evidence/walkthrough/70.webp"><img src="evidence/walkthrough/70.webp" width="185" alt="주변 조회 진행 중"></a> | <a href="evidence/walkthrough/71.webp"><img src="evidence/walkthrough/71.webp" width="185" alt="가격 조회 실패"></a> |

| 72 · 재시도 후 실패 안내 | 73 · 5km · 경유 · 네이버지도 저장 | 74 · 강제 종료 후 설정 유지 | 75 · 관심 탭 비활성 상태 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/72.webp"><img src="evidence/walkthrough/72.webp" width="185" alt="재시도 후 실패 안내"></a> | <a href="evidence/walkthrough/73.webp"><img src="evidence/walkthrough/73.webp" width="185" alt="5km · 경유 · 네이버지도 저장"></a> | <a href="evidence/walkthrough/74.webp"><img src="evidence/walkthrough/74.webp" width="185" alt="강제 종료 후 설정 유지"></a> | <a href="evidence/walkthrough/75.webp"><img src="evidence/walkthrough/75.webp" width="185" alt="관심 탭 비활성 상태"></a> |

| 76 · 길찾기 앱 선택 유지 | 77 · 설정 상세로 복귀 | 78 · 주변 재진입 · 실패 안내 | 79 · 알림이 사라진 뒤 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/76.webp"><img src="evidence/walkthrough/76.webp" width="185" alt="길찾기 앱 선택 유지"></a> | <a href="evidence/walkthrough/77.webp"><img src="evidence/walkthrough/77.webp" width="185" alt="설정 상세로 복귀"></a> | <a href="evidence/walkthrough/78.webp"><img src="evidence/walkthrough/78.webp" width="185" alt="주변 재진입 · 실패 안내"></a> | <a href="evidence/walkthrough/79.webp"><img src="evidence/walkthrough/79.webp" width="185" alt="알림이 사라진 뒤"></a> |

| 80 · 위치 확보 후 관심 0곳 | 81 · 주변 보기로 복귀 |
| --- | --- |
| <a href="evidence/walkthrough/80.webp"><img src="evidence/walkthrough/80.webp" width="185" alt="위치 확보 후 관심 0곳"></a> | <a href="evidence/walkthrough/81.webp"><img src="evidence/walkthrough/81.webp" width="185" alt="주변 보기로 복귀"></a> |

</details>

<details>
<summary>82–93 · 브랜드별 검색과 초기화</summary>

휘발유 5km에서 브랜드를 바꿨다. E1은 LPG로 바꾸자 한 곳이 나왔다. 자가상표와 LPG를 선택한 뒤 조건을 초기화하자 휘발유·3km·전체 브랜드로 돌아왔고 가격순·네이버지도·관심 3곳은 유지됐다.

| 82 · 5km · 휘발유 57곳 | 83 · SK에너지 15곳 | 84 · 현대오일뱅크 16곳 | 85 · S-OIL 8곳 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/82.webp"><img src="evidence/walkthrough/82.webp" width="185" alt="5km · 휘발유 57곳"></a> | <a href="evidence/walkthrough/83.webp"><img src="evidence/walkthrough/83.webp" width="185" alt="SK에너지 15곳"></a> | <a href="evidence/walkthrough/84.webp"><img src="evidence/walkthrough/84.webp" width="185" alt="현대오일뱅크 16곳"></a> | <a href="evidence/walkthrough/85.webp"><img src="evidence/walkthrough/85.webp" width="185" alt="S-OIL 8곳"></a> |

| 86 · 알뜰 2곳 | 87 · E1 휘발유 0곳 | 88 · E1 LPG 1곳 | 89 · SK가스 LPG 0곳 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/86.webp"><img src="evidence/walkthrough/86.webp" width="185" alt="알뜰 2곳"></a> | <a href="evidence/walkthrough/87.webp"><img src="evidence/walkthrough/87.webp" width="185" alt="E1 휘발유 0곳"></a> | <a href="evidence/walkthrough/88.webp"><img src="evidence/walkthrough/88.webp" width="185" alt="E1 LPG 1곳"></a> | <a href="evidence/walkthrough/89.webp"><img src="evidence/walkthrough/89.webp" width="185" alt="SK가스 LPG 0곳"></a> |

| 90 · 자가상표 LPG 0곳 | 91 · 초기화 후 가격순 유지 | 92 · 초기화 후 지도 앱 확인 | 93 · 초기화 후 관심 확인 |
| --- | --- | --- | --- |
| <a href="evidence/walkthrough/90.webp"><img src="evidence/walkthrough/90.webp" width="185" alt="자가상표 LPG 0곳"></a> | <a href="evidence/walkthrough/91.webp"><img src="evidence/walkthrough/91.webp" width="185" alt="초기화 후 가격순 유지"></a> | <a href="evidence/walkthrough/92.webp"><img src="evidence/walkthrough/92.webp" width="185" alt="초기화 후 지도 앱 확인"></a> | <a href="evidence/walkthrough/93.webp"><img src="evidence/walkthrough/93.webp" width="185" alt="초기화 후 관심 확인"></a> |

</details>

<details>
<summary>94–96 · 430dp · 영어 환경</summary>

영어로 전환한 뒤 주변·관심·설정 탭을 차례로 열었다. 주소와 주유소 이름은 원본 데이터의 한글을 유지한다.

| 94 · 주변 | 95 · 관심 | 96 · 설정 |
| --- | --- | --- |
| <a href="evidence/walkthrough/94.webp"><img src="evidence/walkthrough/94.webp" width="185" alt="주변"></a> | <a href="evidence/walkthrough/95.webp"><img src="evidence/walkthrough/95.webp" width="185" alt="관심"></a> | <a href="evidence/walkthrough/96.webp"><img src="evidence/walkthrough/96.webp" width="185" alt="설정"></a> |

</details>

## 확인 범위

- 데모는 강남역 고정 좌표와 저장소의 [가격 데이터](../../../app/src/demo/assets/demo-station-seed.json)를 사용했다. 운영 가격과 실제 길안내는 확인하지 못했다.
- [기기에서 재현하지 못한 18개 상태](EVIDENCE.md)는 Compose 테스트로 확인했다. 36번의 스토어 이동과 지도 연결 자체가 실패한 `mapFail`은 서로 다른 경로다.
- 무손실 WebP 96장과 데모 영상만 문서에 포함했다. 전체 검증 명령과 실기기·접근성 검증의 한계는 [검증 일지](PROGRESS.md)에 있다.

# Drive 구현 일지

## 2026년 12월 13일 · 화면 갱신

[Android 17 촬영본 20장](../../../web/demo/reports/index.html)과 [24초 영상](../../../web/demo/evidence/current/demo.mp4), [화면 안내서](../../../web/demo/GasStation-Guide.pdf), README의 모바일·데스크톱 미리보기를 갱신했다. [비교 페이지](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/reports/compare.html#original) 상단에는 변경 전후 여섯 쌍을 실었다. 개편 당시와 달라진 테스트 이미지 16장은 이전 버전을 별도 보존했다. 가격 변동과 실행 취소를 정렬하고 관심 요약과 설정·권한·오류 안내를 줄인 화면으로 교체했다. 데모의 관심 목록에서 불러온 시각을 뺐다. [운영 화면 테스트](../../../feature/watchlist/src/test/snapshots/watchlist-check-ages.png)에서는 3분 전부터 3일 전까지의 가격을 비교할 수 있다. 촬영 조건과 재현 순서는 [재현 기록](EVIDENCE.md)에 있다.

## 2026년 12월 12일 · 승인과 구현

기준은 main fc90dbe, 전용 브랜치는 redesign/drive. 승인 원본은 20a6d52에 보존했다. 각 단계의 구현과 검증 결과는 구분해 기록한다.

[에뮬레이터 조작 기록 96장](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough) · [시안과 Android 화면 44쌍](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/reports/compare.html) · [상태별 재현 방법](EVIDENCE.md)

오프라인에서는 저장소를 내려받아 [조작 기록](../../../web/demo/reports/index.html)이나 [비교 화면](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/reports/compare.html#original)을 브라우저에서 연다. [39초 데모 영상](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/demo.mp4)은 가격순 상위 세 곳을 저장하는 과정을 별도로 녹화했다.

## 1. 기준과 조건 초기화

- preflight, 18개 모듈, 상태·영속 계약 확인. 기존 골든 3장 사본은 [originals](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/originals), API 37 에뮬레이터 화면은 [before](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/before).
- `./gradlew :app:assembleDemoDebug :app:assembleDemoBenchmark :benchmark:assembleBenchmark` 성공. 변경 전 각각 22,907,573 B와 2,222,558 B (앱 APK).
- 초기화는 저장된 선호값 중 반경·유종·브랜드만 한 번에 쓴다. 이미 기본이면 다시 시도한다. 설정이 준비되지 않았거나 쓰기가 진행 중이면 중복 저장을 차단한다.
- abc8cfb 기준 `scripts/agent/verify.sh data`, `./gradlew :domain:settings:checkKotlinAbi verifyPublicApiBoundaries :feature:station-list:testDebugUnitTest` 통과. 주변 254개. ABI 변경은 domain/settings/api/settings.api 한 곳이다.

## 2. 글꼴과 공통 요소

- 시안 WebP 3개와 원본 아이콘 경로를 사용한다. Pretendard Regular/Bold와 Manrope Bold/ExtraBold는 API 24용 정적 TTF로 변환했다. Pretendard는 KS X 1001 한글과 기호 위주로 줄여 그 외 글자는 시스템 대체 글꼴을 사용한다. 라이선스는 디자인 시스템 assets/licenses에 동봉했다.
- 주야간 표면, 단위 정렬, 안내, 선택·진행·비활성 표시를 변경했다. `./gradlew :core:designsystem:testDebugUnitTest` 통과. 화면별 골든은 통합 후 별도 대조한다.

## 3. 시작과 탐색

- 물방울과 방향 화살표, 다섯 밀도 PNG, 정적 시작 화면, 주야간 시스템 바와 아이콘 탭을 적용했다. 경로와 첫 표시 보고, 180ms 종료 로직은 유지했다.
- 기준 측정에서 두 번째 관심 진입이 이전 탭에서 시작해 실패했다. 측정 구간 밖 setup에서 데모 프로세스를 종료해 빈 관심에서 반복한다. 같은 측정 APK로 비교한다. 첫 측정의 시작 표본 9개는 제외하고 10개를 다시 확보했다.
- fc90dbe 앱으로 시작 표본 10개를 확인했다. 다른 작업이 같은 에뮬레이터를 사용해 최종 비교는 별도 API 37 세션에서 변경 전후를 모두 다시 측정한다.
- 시작·아이콘·시스템 바·탐색·관심 루트 집중 검사 8개 클래스 28개 성공. API 30에서 3버튼 대비와 최초 동기화 전 권한 안내가 잠시 보이는 문제를 발견해 추가 수정한다.

## 4. 주변 검색

- API 37 360×800에서 거리순과 가격순, 브랜드 시트와 뒤로가기를 확인했다. 첫 행 1,987원 → 1,968원, 두 순서의 요약은 36곳, 1,968원, 평균 2,070원, 차액 102원으로 동일하다. 실제 주소와 변동은 원래 데이터 경로를 사용한다.
- 승인 HTML과 대조해 채운 아이콘, 거리 화살표 순서, 브랜드 문구, 평균 구분선을 조정했다. 선택 창은 시스템 ModalBottomSheet의 동작과 모션 설정을 따른다. 320dp 200% 메뉴는 실제 글꼴 측정을 위해 native graphics 검사로 변경했다. StationListScreenTest 61개 통과 후 독립 리뷰의 접근성 설명 보강을 추가했다.

## 5. 권한과 실패 복구

- OS 권한이 변경되는 프레임에서는 이전 좌표와 주소를 가리고 동기화 후에만 위치를 요청한다. API 30 시작 녹화에서 확인한 허용 후 권한 안내 깜박임과 3버튼 대비 문제를 수정했다.
- 관찰 오류 배너에 관찰만 재개하는 다시 시도 버튼을 추가했다. 빈 캐시와 가격이 있는 캐시를 구분한다. 큰 글자에서 위치 안내와 실패 동작이 잘리지 않도록 스크롤을 지원한다.
- `./gradlew :feature:station-list:testDebugUnitTest :app:assembleDemoDebug :app:assembleDemoDebugAndroidTest` 통과. 후속으로 권한 동기화 키를 추가했다. 기기 검사는 local-connected 인수를 붙여 재검증한다.

## 6. 관심

- 저장 순서, 가격이 있는 항목의 평균과 확인 시각, 선택 유종의 가격이 빠진 항목을 함께 표시한다. 조회·해제 실패와 빈 화면까지 7종을 확인했다.
- `./gradlew :feature:watchlist:recordRoborazziDebug` 59개 통과(골든 15개). API 30 3버튼 환경에서 마지막 행 여백이 3dp 잘려 작은 제목 높이를 48dp로 줄이고 360×800 xxhdpi 회귀 검사를 추가했다. 200% 마지막 해제 동작도 확인했다.

## 7. 설정

- 요약과 상세 다섯 화면, 로딩·읽기 실패·저장 중·저장 실패를 구현했다. 선택을 저장하는 동안 중복 동작을 막고, 중지된 화면이 복귀할 때 같은 요청의 결과만 한 번 처리한다.
- `./gradlew :feature:settings:testDebugUnitTest :feature:settings:verifyRoborazziDebug :feature:settings:spotlessCheck` 통과. 일반 테스트 33개와 별도 골든 13개. 골든은 `feature/settings/src/test/snapshots/`에서 확인할 수 있다.

## 8. 통합 검수

- [첫 검수 자료](EVIDENCE.md#첫-검수-자료)와 [글자 크기·기기 폭·언어별 실화면](LAYOUT.md)을 분리했다. API 37에서 demo 17개와 prod 프록시 모드 2개를 직접 촬영했다. 나머지 25개는 데이터와 오류 상태를 재현하는 실제 Compose 테스트의 결과다. 가격·주소·저장 순서·갱신 시각은 각 데이터 경로를 유지한다.
- 독립 디자인 검수에서 위치 동기화 전 권한 안내 노출, 3버튼 대비, 다섯 번째 관심 행 잘림, 빈 캐시 재시도 중복, 오류 안내 모양, 영문 단위, 야간 텍스트 대비를 수정했다. 단위와 가격의 영어 표기 및 전체 브랜드 선택 항목을 보완했다. 빈 결과에서 조건 초기화와 재시도가 서로 다른 동작이면 둘 다 유지한다.
- 독립 코드 검수에서 설정 화면이 멈춘 동안 도착하는 저장 결과를 보존했다. 위치 접근이 바뀌면 전환 애니메이션에서 이전 주소를 제거한다. 85a5526에서 저장된 관심 원점과 외부 지도 명령의 출발점을 다시 검증한다. 목적지는 유지한다.
- API 37에서 고정 여백이 있는 스플래시가 배경색만 남기는 현상을 재현했다. 승인 벡터 두 개를 하나의 뷰포트에 배치해 크기가 줄어도 함께 표시한다. 위치 전환 테스트에서 스냅샷 변경을 전달한 뒤 종료 애니메이션이 끝나기 전인 32ms에 기존 주소가 사라졌는지 확인한다.
- Lint가 지적한 창 크기 계산을 실제 Compose 창 기준으로 고쳤고 가격 상승·하락은 Android 수량 리소스를 쓴다. 골든 기록은 모듈별로 분리했다. 변경 전 기준은 fc90dbe와 1단계 원본에 보존했다. [교체 전 오류 화면](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/originals/obsolete-error.png)도 별도로 보관했다.

### 구현 이력

| 단계 | 로컬 커밋 | 확인할 위치 |
| --- | --- | --- |
| 승인 자료 보존 | 20a6d52 | [시안](../../../web/demo/index.html)과 [PDF](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/GasStation-Design.pdf) |
| 1 | abc8cfb | [변경 전 기기 화면](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/before), [골든 원본](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/originals), domain/settings |
| 2 | 44db6b4 | core/designsystem의 테마, Drive 컴포넌트, 라이선스, drawable·font 리소스 |
| 3 | e84f96f | app 리소스·탐색과 benchmark 진입 준비 |
| 4 | 90d4646 | [주변과 필터](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/01.webp) |
| 5 | 8fe8f61 | [위치](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/03.webp)와 [조회](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/04.webp) |
| 6 | 8c7e1c6 | [관심](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/06.webp) |
| 7 | abbc944 | [설정](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/07.webp)과 [저장](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/pairs/08.webp) |
| 8 | 85a5526, 0927c41 및 이후 검증 커밋 | [전체 대조표](EVIDENCE.md), [화면별 검수](LAYOUT.md), [README](../../../README.md) |

기존 테마와 정유사 로고를 연결하는 코드는 유지했다. 공통 가격 표시는 `DrivePrice`가 맡고 `DriveChoice`는 필터와 설정의 선택 행을 그린다. 시안의 상태 표시줄은 앱에서 시스템 표시줄로 대체했다. 승인본의 5개 관심 데이터와 가격 이력은 앱에 삽입하지 않았다.

### Android 기기 재현

- API 24·30·37 모두 arm64 에뮬레이터에서 실행했다. [API 24 런처, 스플래시, 100%와 200%](../../design/images/launcher-api24.webp), [API 30·37 런처와 API 37 단색 테마](../../design/images/launcher-api30-37.webp)를 대조했다.
- [API 30](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/platform/startup-30.webp)과 [API 37](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/platform/startup-37.webp)의 시작 연속 캡처는 왼쪽이 애니메이션 기본, 오른쪽이 0배다. 각 기기에서 프로세스를 종료하고 MAIN·LAUNCHER로 실행했다. 녹화 원본은 로컬 `app/build/reports/app-icon-refinement/`의 MP4에 있다.
- [320dp 영어와 360dp 3버튼](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/platform/small.webp)에서 글자 200%의 마지막 브랜드와 기본 글자의 관심 다섯 번째 행을 확인했다. API 30의 1080×2400px 화면에서 다섯 행은 각각 324px이며 마지막 행 하단 2061px이 탭 시작 2072px 위에 있다.
- [TalkBack 초점 이동](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/platform/talkback.webp)에서 가격을 누르면 행 전체, 북마크를 누르면 별도 버튼이 선택된다. 브랜드 버튼에서 선택 창 제목으로 이동한 뒤 시스템 뒤로가기로 같은 버튼에 초점이 돌아온다. 처음에는 가격에 별도 초점이 잡혀 행 안에서만 가격과 단위의 독립 읽기를 해제했다. API 37에서 TalkBack 서비스를 켜고 확인 후 원복했다. 오디오를 끈 에뮬레이터이므로 실제 발화 품질은 확인하지 못했다.
- `prodDebug` 기본 direct 구성은 키가 없어 설치 후 `ProdSecretsStartupHook`에서 중단됐다. 이 검사는 유지했다. 별도로 `./gradlew :app:assembleProdDebug -Pgasstation.stationEndpointMode=proxy -Pgasstation.proxyBaseUrl=https://127.0.0.1:18443/`로 빌드한 뒤 같은 에뮬레이터에서 권한 안내, [위치 서비스 꺼짐](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/device/gps.png), [조회 실패와 재시도](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/device/failure.png)를 확인했다. 로컬 주소에 서버를 두지 않아 외부 전송 없이 실패 경로를 재현했다. 발급 키와 운영 프록시 주소가 없어 실가격 응답은 확인하지 못했다.
- 지도 앱 미설치 대상이므로 실제 목적지 화면은 확인하지 못했다. 기기 테스트는 기록용 런처를 사용하며 외부 지도 단위 테스트에서 패키지, 목적지, 스토어 대체 경로를 검증한다. macOS arm64에서는 Linux KVM 전용 API 24·28·36 정규 CI 경로를 실행하지 않았다.

### 최종 검증

앱·테스트 소스는 `24aa882`까지 반영했다. `fb600d5`에서 스플래시의 기본 크기를 192dp로 지정하고 시스템이 배치하는 288dp 뷰포트 안에 로고를 유지했다. API 24·30에서 로고 중앙 영역의 RGB 값이 변경 전과 일치했고 API 37에서도 기본·0배 모두 로고에서 목록으로 전환됐다. 144·192·288px에서 물방울과 글자 모두 마스크 안에 있는지 테스트한다.

- `scripts/agent/verify.sh auto`의 최종 대상은 `f44d5be`이다. docs, release, app, tooling, data, ui를 포함한다. 18개 보고서의 테스트 XML 합계는 858건이며 그중 71건이 네 모듈의 Roborazzi 검사다. 건너뜀·오류·실패가 없다.
- `./gradlew :app:lintDemoDebug :app:lintProdDebug lint`를 `-Pgasstation.lintTestSources=false`와 `true` 각각 실행했다. 두 경우 모두 `--warning-mode fail --continue`로 통과했다. 모듈 경계, Compose 테스트 API, Robolectric 환경과 Spotless 검사도 통과했다.
- 설정의 선택 행을 공통화하고 상태 모델을 줄이면서 일부 클래스와 실행 가능 줄 수가 감소했다. 이전 커버리지 검사에서 하한 미달 없이 대상 수 감소 8건이 남았다. `24aa882`의 보고서로 [기준 재측정 절차](../../verification-matrix.md)를 적용한 커밋이 `f44d5be`이다. 측정 대상 분류와 하한은 유지했다.
- `./gradlew :app:assembleDemoDebug :app:assembleProdDebug :app:assembleDemoRelease :app:assembleProdRelease :app:assembleDemoBenchmark :benchmark:assembleBenchmark :tools:demo-seed:verifyDemoSeedAsset :app:compileDemoDebugAndroidTestKotlin`을 통과했다. release 두 종류는 로컬 unsigned 빌드다.
- API 37에서 `./gradlew :app:connectedDemoDebugAndroidTest :core:database:connectedDebugAndroidTest :core:location:connectedDebugAndroidTest`를 `local-connected`로 실행했다. 앱 10건, Room 7건, 위치 1건이 통과했다. 앱에는 권한 거부·허용부터 조건 변경, 관심 저장과 유종 변경, 선택한 지도로 목적지 전달까지 이어지는 `StationPortfolioFlowTest`가 포함된다.
- demo 디버그 APK는 22,907,573 → 24,305,085바이트, 축소된 benchmark APK는 2,222,558 → 3,277,431바이트다. 직접 포함한 글꼴과 이미지가 용량 증가의 주된 원인이다.
- 커버리지 18개 보고서·20개 단위에 위반이 없다. 변경 줄과 분기 하한은 각각 80%, 70%다. 두 app 변형은 79/95줄과 49/62분기, 디자인 시스템은 213/213줄과 102/112분기를 실행했다. 자동 검증에 포함된 도구 테스트는 정책 21건, 문서 93건, 품질 251건이 통과했다.
- API 37 같은 부팅 세션에서 fc90dbe와 최종 demoBenchmark를 동일한 테스트 APK로 비교했다. `StationListBenchmark`를 각 앱에서 실행해 콜드 스타트 10회, 스크롤·갱신·관심 진입 각 5회의 Perfetto 트레이스를 확인했다. 첫 표시와 전체 표시 중앙값 모두 10% 회귀 기준을 통과했다. 스크롤 CPU 중앙값은 조금 늘었고 P95와 프레임 초과 시간은 줄었다. 변경 전 시작 시간의 편차가 커서 실제 기기 성능 개선으로 해석하지 않는다.
- 로컬 보고서는 `app/build/reports/app-icon-refinement/performance/REPORT.md`에 있다. 개별 측정값, APK 크기, 환경과 SHA-256을 원본 JSON과 함께 보관했다. 물리 기기가 연결되지 않아 저장소의 실기기 성능 표는 유지했다. 성능 보고서와 아이콘 검사용 원본 영상은 로컬 빌드 산출물로 보관한다.
- [44종 대조표](EVIDENCE.md), [기기별 검수](LAYOUT.md), README의 로컬 이미지와 링크를 점검했다. 상태 키 44개와 시안 PNG 44개는 일대일로 일치한다. `git diff --check fc90dbe`와 `scripts/agent/verify.sh docs`를 실행했다.

## 추가 실사용 검수 · 2026년 12월 12일

[03번 위치 권한 창](../../design/images/permission-dialog.webp)은 같은 데모 APK로 Android 14(API 34) 에뮬레이터에서 다시 촬영했다. 화면 폭은 411dp이고 노란색 시스템 테마를 적용했다. [65번](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/65.webp)은 Android 17에서 촬영한 원본이다.

커밋 `d64f8c8`를 Android 17(API 37) 에뮬레이터에서 실행했다. 기본 조건은 한국어·360×800dp·글자 100%다. [53–62번](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)은 한국어 320dp·글자 200%, [94–96번](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)은 영어 430dp에서 촬영했다. [64–81번](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)은 `prodDebug` 로컬 프록시를 사용했고 나머지는 강남역 고정 좌표와 [데모 가격](../../../app/src/demo/assets/demo-station-seed.json)을 쓰는 `demoDebug`다.

- `scripts/agent/verify.sh auto`가 통과했고 이 세션의 Android 충돌 로그는 비어 있었다.
- [위치 권한 요청](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)에서 시안의 `permission`에 대응하는 화면은 앱 안내(02번)다. [앱 코드](../../../feature/station-list/src/main/kotlin/com/gasstation/feature/stationlist/StationListRoute.kt)가 정확한 위치와 대략적인 위치 권한을 함께 요청하면 [Android 권한 창](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime?hl=ko)이 열린다(03·65번). 두 번 거부한 뒤 앱 설정에서 다시 허용했다.
- 첫 검수에서 테스트로 비교했던 7개 상태를 기기에서 더 확인했다. [44종 대조](EVIDENCE.md)는 demo 24개, prod 로컬 프록시 2개, Roborazzi 18개로 구성된다. Android의 위치 권한 창과 Google Play 화면은 앱 디자인 상태 수에서 제외했다.
- [관심 목록](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)에는 가격순 1·2·3·5·6번째 주유소를 저장했다. 경유 가격이 한 곳에 없고 LPG 가격이 다섯 곳 모두 없어도 목록에는 다섯 곳이 남았다.
- demo에서 유종 5개, 반경 3개, 브랜드 전체와 개별 항목 8개를 선택했다. 91–93번에서 조건 초기화 후 가격순·네이버지도·관심 3곳이 유지됐다. [데모 프로세스를 다시 시작](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)하면 [시작 코드](../../../app/src/demo/kotlin/com/gasstation/startup/DemoSeedStartupHook.kt)가 기본 설정과 빈 관심 목록을 복원한다. 새로고침 버튼을 누르거나 목록을 아래로 당기면 같은 진행 화면이 나타났다.
- prod에서는 위치 서비스를 다시 켜고 조회 실패 후 재시도를 눌렀다. 강제 종료 [전](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/73.webp)과 [후](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/74.webp)에 반경 5km·경유·네이버지도가 같았다. 운영 API 응답과 prod 관심 목록의 재시작 후 복원은 이 세션에서 확인하지 못했다.
- 네이버지도 미설치 시 [Google Play로 이동](https://github.com/beyondwin/GasStation/blob/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough/36.webp)했다. 실제 길안내는 확인하지 못했다. 지도 연결 실패 안내(`mapFail`)는 [Compose 테스트](EVIDENCE.md#저장과-지도-연결)에서 확인했다.

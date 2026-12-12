# Drive 구현 일지

기준은 main 5c37a85, 전용 브랜치는 redesign/drive. 승인 원본은 4716bbd에 보존했다. 각 단계의 구현과 검증 결과는 구분해 기록한다.

## 1. 기준과 조건 초기화

- preflight, 18개 모듈, 상태·영속 계약 확인. 기존 골든 3장 사본은 [originals](originals/), API 37 에뮬레이터 화면은 [before](evidence/before/).
- `./gradlew :app:assembleDemoDebug :app:assembleDemoBenchmark :benchmark:assembleBenchmark` 성공. 변경 전 각각 22,907,573 B와 2,222,558 B (앱 APK).
- 초기화는 저장된 선호값 중 반경·유종·브랜드만 한 번에 쓴다. 이미 기본이면 다시 시도한다. 설정이 준비되지 않았거나 쓰기가 진행 중이면 중복 저장을 차단한다.
- f283709 기준 `scripts/agent/verify.sh data`, `./gradlew :domain:settings:checkKotlinAbi verifyPublicApiBoundaries :feature:station-list:testDebugUnitTest` 통과. 주변 254개. ABI 변경은 domain/settings/api/settings.api 한 곳이다.

## 2. 글꼴과 공통 요소

- 시안 WebP 3개와 원본 아이콘 경로를 사용한다. Pretendard Regular/Bold와 Manrope Bold/ExtraBold는 API 24용 정적 TTF로 변환했다. Pretendard는 KS X 1001 한글과 기호 위주로 줄여 그 외 글자는 시스템 대체 글꼴을 사용한다. 라이선스는 디자인 시스템 assets/licenses에 동봉했다.
- 주야간 표면, 단위 정렬, 안내, 선택·진행·비활성 표시를 변경했다. `./gradlew :core:designsystem:testDebugUnitTest` 통과. 화면별 골든은 통합 후 별도 대조한다.

## 3. 시작과 탐색

- 물방울과 방향 화살표, 다섯 밀도 PNG, 정적 시작 화면, 주야간 시스템 바와 아이콘 탭을 적용했다. 경로와 첫 표시 보고, 180ms 종료 로직은 유지했다.
- 기준 측정에서 두 번째 관심 진입이 이전 탭에서 시작해 실패했다. 측정 구간 밖 setup에서 데모 프로세스를 종료해 빈 관심에서 반복한다. 같은 측정 APK로 비교한다. 첫 측정의 시작 표본 9개는 제외하고 10개를 다시 확보했다.
- 5c37a85 앱으로 시작 표본 10개를 확인했다. 다른 작업이 같은 에뮬레이터를 사용해 최종 비교는 별도 API 37 세션에서 변경 전후를 모두 다시 측정한다.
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

- [시안과 Android 44쌍](EVIDENCE.md)과 [글자 크기·기기 폭·언어별 실화면](LAYOUT.md)을 분리했다. 17개는 API 37 demo에서 직접 촬영했다. 나머지 27개는 데이터와 오류 상태를 재현하는 실제 Compose 테스트의 결과다. 가격·주소·저장 순서·갱신 시각은 각 데이터 경로를 유지한다.
- 독립 디자인 검수에서 위치 동기화 전 권한 안내 노출, 3버튼 대비, 다섯 번째 관심 행 잘림, 빈 캐시 재시도 중복, 오류 안내 모양, 영문 단위, 야간 텍스트 대비를 수정했다. 단위와 가격의 영어 표기 및 전체 브랜드 선택 항목을 보완했다. 빈 결과에서 조건 초기화와 재시도가 서로 다른 동작이면 둘 다 유지한다.
- 독립 코드 검수에서 설정 화면이 멈춘 동안 도착하는 저장 결과를 보존했다. 위치 접근이 바뀌면 전환 애니메이션에서 이전 주소를 제거한다. 48a3082에서 저장된 관심 원점과 외부 지도 명령의 출발점을 다시 검증한다. 목적지는 유지한다.
- API 37에서 고정 여백이 있는 스플래시가 배경색만 남기는 현상을 재현했다. 승인 벡터 두 개를 하나의 뷰포트에 배치해 크기가 줄어도 함께 표시한다. 위치 전환 테스트에서 스냅샷 변경을 전달한 뒤 종료 애니메이션이 끝나기 전인 32ms에 기존 주소가 사라졌는지 확인한다.
- Lint가 지적한 창 크기 계산을 실제 Compose 창 기준으로 고쳤고 가격 상승·하락은 Android 수량 리소스를 쓴다. 골든 기록은 모듈별로 분리했다. 변경 전 기준은 5c37a85와 1단계 원본에 보존했다.

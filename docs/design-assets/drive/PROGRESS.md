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

# 저장소 정리와 관리 체계 개선 계획

- **상태:** 진행 중. 2026-12-17에 소유자가 [결정 네 가지](#결정한-것)를 모두 추천안으로 정했다. 진행 상황은 각 단계의 체크 표시와 [진행 기록](#진행-기록)에 적는다.
- **기준:** 2026-12-17, 커밋 `cfb1fe3`(`v1.6.0`)과 커밋 전인 웹 데모 변경 20개 파일
- **계획을 쓸 때 확인한 방법:** 정적 검색, Git 이력, GitHub Actions 기록. Gradle 빌드와 삭제 시험은 실행 단계에서 한다.
- **검토:** [Codex 리뷰](#codex-리뷰-반영)를 두 번 받았다. 1차는 반려, 2차는 조건부 승인이며 조건 여섯 가지를 반영했다.

## 결론

Drive 화면 전환은 잘 끝났다. 모듈 경계 위반, 생성 테스트가 없는 기준 이미지, TODO는 찾지 못했다. 문서가 언급하는 클래스와 테스트도 모두 실제로 있다. 문제는 **새것을 추가한 뒤 옛것을 치우는 단계가 없다는 것**이다.

| 영역 | 지금 상태 | 바꿀 방향 |
| --- | --- | --- |
| 앱 코드 | 이전 디자인의 컴포넌트와 색을 테스트만 사용한다. | 테스트, 기준 이미지와 함께 삭제한다. |
| 품질 도구 | `scripts/`가 약 3.8만 줄로 앱 코드 1.2만 줄의 세 배다. 끝난 작업용 도구가 남아 있다. | 끝난 도구를 지우고 남은 검사를 단순하게 만든다. |
| 원격 검사 | 워크플로 세 개가 모두 수동 중지 상태다. PR과 `main`에서 자동으로 도는 검사가 없다. | 가벼운 PR 검사부터 켜고 무거운 검사는 나눈 뒤 켠다. |
| 문서 | 완료된 계획을 현재 기준으로 안내한다. 문서 하나를 추가하려면 다섯 곳을 고친다. | 목록을 하나로 합치고 현재 문서와 기록을 구분한다. |
| 디자인 폴더 | 디자인 기준, 배포하는 웹 데모, 작업 일지, 증거 이미지 27MB가 한곳에 있다. | 용도별로 나누고 큰 이미지는 태그에서 찾는다. |

## 결정한 것

추천안으로 확정했다. 다른 선택은 비교할 수 있게 남긴다.

| 번호 | 질문 | 추천 | 다른 선택 |
| --- | --- | --- | --- |
| D1 | 품질 도구를 얼마나 줄일까? | **실무 수준.** 회귀, 커버리지 하한, 공개 API, 모듈 경계, 화면 비교, 재현 빌드, 변이 검사의 회귀 판정은 남긴다. 과거 기준을 잇는 증거 사슬, 스크립트 자체 해시, Colima 전용 환경은 없앤다. | 공급망 검증을 보여 주는 것이 이 저장소의 목적이라면 3B를 건너뛴다. |
| D2 | CI를 다시 켤까? | **두 번에 나눠 켠다.** 1단계에서 가벼운 PR 검사를 새로 켜고, 기존 워크플로는 6단계에서 나눈 뒤 켠다. 지금 그대로 켜면 `static-analysis` 하나에 41~43분이 걸린다. | 계속 끄고 `verify.sh`만 쓴다. |
| D3 | 지난 기록을 `main`에서 뺄까? | **큰 이미지와 승인 당시 PDF만 뺀다.** 작업 일지, 분석, 측정 기록은 용량이 작고 검색할 가치가 있으므로 `record`로 남긴다. | 모두 남기거나 본문까지 모두 뺀다. |
| D4 | 웹 데모를 어디에 둘까? | **`web/demo/`.** 문서가 아니라 따로 조립하고 배포하는 제품이다. | 지금 위치를 유지하고 작업 일지와 증거만 옮긴다. |

D1은 3B, D2는 1B와 6단계, D3과 D4는 5단계에 영향을 준다. 푸시, PR, 태그, 워크플로 활성화는 이 결정에 포함되지 않으므로 실행할 때 따로 승인을 받는다.

## 목표 구조

```text
app · core · data · domain · feature · tools · benchmark   18개 모듈 유지
web/demo/                  웹 데모 소스, 조립 스크립트, 공개하는 현재 화면
docs/
  README.md                문서 지도
  documentation-catalog.json   유일한 문서 목록
  (계약)                   architecture · module-contracts · state-model · offline-strategy · security-trade-offs
  (절차)                   project-reading-guide · agent-workflow · test-strategy · verification-matrix
                           deployment · performance · build-velocity
  design/                  DESIGN.md · STATES.md · app-icon/
  onboarding/              시작하기 · 개발자 안내서
  runbooks/                기기 · 빌드 입력 · 품질 기준 갱신 · 웹 데모 배포
  adr/                     되돌리기 어려운 결정
  improvements/            진행 중인 계획
  history/                 끝난 계획, 작업 일지, 분석과 측정 기록
```

네 가지 원칙으로 관리한다.

1. **사실 하나에 원문 하나.** 다른 문서는 링크한다.
2. **문서마다 상태 하나.** `live`는 현재 동작, `active`는 진행 중인 계획, `record`는 지난 기록이다.
3. **검사는 동작을 지킨다.** 문장이나 스크립트 해시를 고정하지 않는다.
4. **교체와 삭제는 같은 작업이다.** 새 구현을 합칠 때 이전 구현도 지운다.

모듈은 합치지 않는다. `data:settings`(69줄)는 도메인과 DataStore를 분리하고 `core:observability`(18줄)는 두 모듈이 함께 쓴다. 합쳐서 얻는 이득보다 경계를 잃는 손해가 크다.

## 실행 순서

```mermaid
flowchart LR
    P0["0. 기준선"] --> P1["1. 검사 보완과 가벼운 CI"]
    P1 --> P2["2. 앱 잔재 제거"]
    P1 --> P3["3. 도구 정리"]
    P3 --> P4["4. 문서 체계"]
    P4 --> P5["5. 웹 데모와 증거 분리"]
    P3 --> P6["6. 전체 CI와 릴리스 검사 재가동"]
    P2 --> P6
    P5 --> P7["7. 구조 개선과 유지 규칙"]
    P6 --> P7
```

3단계를 4단계보다 먼저 하는 이유는 문서 이름과 문구가 Python 검사에 고정돼 있기 때문이다. 3B를 건너뛰더라도 4단계에 필요한 문서 검사는 4단계에서 함께 바꾼다. 각 항목은 따로 되돌릴 수 있게 커밋을 나눈다.

해시로 고정된 파일(`verify.sh`, 컨벤션 빌드 파일과 테스트, `build_inputs/*` 등 25개)을 고치면 같은 커밋에서 `build-inputs.json`을 갱신하고 아래 검사를 실행한다.

```bash
python3 scripts/quality/verify_build_inputs.py verify --policy config/quality/build-inputs.json
```

### 0. 기준선을 확보한다

- [x] 진행 중인 웹 데모를 먼저 커밋한다. `DESIGN.md`와 `index.html`이 미추적 파일 6개(`build_site.py`, `calculator.css`, `calculator.js`, `experience.js`, `showcase.css`, `showcase.js`)를 참조하므로 함께 넣는다. 이 커밋을 지난 기록의 보존 지점으로 쓴다.
- [ ] 정리 전 커버리지, 릴리스 APK 크기, `:build-logic:convention:test` 시간과 JUnit 테스트 목록을 기록한다.
- [x] 현재 동작과 다른 설명을 고친다.

| 위치 | 고칠 내용 |
| --- | --- |
| [.impeccable.md](../../.impeccable.md) 13행 | 완료된 `PLAN.md`를 "따른다"고 안내한다. 이 계획은 좌표가 없으면 관심 탭을 끄고 지도 실행은 주변에서만 맡는다고 적어 현재 앱과 반대다. `DESIGN.md`만 남긴다. |
| `.impeccable.md` 28행 | 공개 사이트의 비교 화면으로 연결한다. 작업 중인 `build_site.py`를 배포하면 이 주소가 현재 화면 안내로 넘어간다. |
| [test-strategy.md](../test-strategy.md) 42행 | 상태 대조표의 기준을 `PLAN.md`에서 `EVIDENCE.md`로 바꾼다. |
| [DESIGN.md](../design-assets/drive/DESIGN.md) 34행 | 선택 창 230ms는 웹의 값이다. 앱은 `ModalBottomSheet`의 기본 동작을 쓴다. |
| `DESIGN.md` 29행 | 관심 행은 340dp 이하에서 24sp다. |

**완료 기준:** 작업 트리가 깨끗하고 새로 받은 저장소에서 `scripts/agent/verify.sh docs`와 `python3 -m unittest scripts.docs.tests.test_design_assets`가 통과한다.

### 1. 검사의 빈틈을 메운다

#### 1A. 로컬 검사

[verify.sh](../../scripts/agent/verify.sh)의 `auto`는 지금 아래 변경을 놓친다.

| 바꾼 곳 | 빠진 검사 | 추가할 것 |
| --- | --- | --- |
| `feature/*`, `core/designsystem/*` | 모듈 경계, 포맷, Lint | `verifyModuleBoundaries`, `spotlessCheck`, 해당 모듈 `lint` |
| `domain/*`, `core/model`, `core/observability` | 공개 ABI와 API | 다섯 모듈의 `checkKotlinAbi`, `verifyPublicApiBoundaries` |
| `core/database/*`, `app`의 탐색 | Room 스키마 이력, 기기 테스트 컴파일 | `scripts/agent/verify-room-schemas.sh`, 해당 모듈의 AndroidTest 컴파일 |
| 웹 데모와 디자인 자산 | 오프라인 자료 검사, 앱 아이콘 원본 대조 | `test_design_assets.py`, `AppIconSourceContractTest` |

- [x] 검사를 추가하고 `scripts/agent/tests/verify_test.sh`에서 경로별 선택을 확인한다.
- [x] `AppIconSourceContractTest`가 읽는 `mark.svg`를 Gradle 테스트 입력으로 선언한다. 선언하지 않으면 SVG만 바꿨을 때 이전 성공 결과를 다시 쓸 수 있다.

**완료 기준:** 각 경로의 `--dry-run` 결과에 위 검사가 나온다. 일부러 만든 ABI 변경과 금지 의존성이 실패한다. 테스트를 한 번 통과시킨 뒤 SVG만 바꿔도 실패한다.

#### 1B. 가벼운 PR 검사 (D2)

- [x] 기존 `android.yml`은 그대로 두고 새 워크플로를 추가한다. 기존 파일은 작업 이름과 단계까지 검사에 고정돼 있어 6단계에서 한꺼번에 바꾼다.
- [x] 포맷, 모듈 경계, 단위 테스트, 화면 비교, 문서 검사만 실행한다. 이미 승인된 액션과 공통 설정 순서를 따라야 `verify_build_inputs.py`가 통과한다.

**완료 기준:** 일부러 깨뜨린 포맷, 경계, 테스트, 화면이 PR에서 각각 실패한다.

### 2. 앱에 남은 이전 구현을 지운다

| 묶음 | 지울 것 | 주의할 점 |
| --- | --- | --- |
| 이전 컴포넌트 | `Metric.kt` 전체, `Rows.kt`에서 `GasStationRowDivider`를 뺀 나머지, `GasStationCard`, `GasStationSectionHeading`, `GasStationSummaryStrip` | 관련 테스트와 기준 이미지 4장(`metric-block-price`, `row-with-body`, `supporting-info`, `urban-signal-summary-strip`)도 지운다. |
| 테스트만 읽는 모델 | `ChromeCardStructure`처럼 화면에 쓰이지 않는 구조 설명 | `Chrome.kt`와 `Guidance.kt`의 일부 모델은 화면을 그릴 때 쓴다. 하나씩 확인하고 남긴다. |
| 이전 색과 글자 | `ColorPrimary*`, `ColorGray`·`3`·`4`·`Light`, `ColorSupportSuccessContainer`, `ColorSupportInfoContainer`, `legacyYellow`·`legacyBlack`, `compactPriceHero`, 쓰지 않는 `stroke`·`iconSize`, `gasStationWonLabel` | **`ColorSupportErrorContainer`는 밝은 테마가 쓰므로 남긴다.** `ColorWhite`와 `ColorGray2`는 먼저 다른 토큰으로 바꾼다. `GasStationThemeTokensTest`와 `GasStationThemeSurfaceTest`가 리플렉션으로 값을 찾는다. |
| 항상 켜진 분기 | `watchlistEnabled`(항상 `true`), 비활성 문구와 테스트, 호출되지 않는 `dynamicColor` | 관심 탭의 이동과 상태 복원 테스트는 유지한다. |
| 쓰지 않는 의존성 | `material-icons-extended` 3곳, `ui-tooling-preview` 4개 모듈과 app 컨벤션, `feature:watchlist`의 `turbine` | [의존성 정책](../../config/quality/production-dependency-policy.txt)을 함께 고친다. **`domain:station`의 `turbine`은 변이 검사 기준에 포함돼 있어 3B로 미룬다.** |
| 테스트만 부르는 데이터 코드 | `StationRetryPolicy.withRetry`, `NetworkModule.provideOpinetApiKey`, `StationCacheDao.observeLatestStationsByIds` | HTTP 408 재시도 테스트는 `execute`로 옮겨 남긴다. `NetworkRuntimeConfigTest`는 공개 함수 목록도 검사한다. 마이그레이션 테스트가 쓰는 나머지 DAO 조회는 지우지 않는다. |

`KAKAO_NAVI`와 `RTO/RTX/NHO` 변환은 기존 사용자의 설정을 읽는 코드이므로 지우지 않는다. 벤치마크와 기기 테스트가 쓰는 `"watchlist-card"` 태그 값도 유지한다.

커버리지 검사는 파일, 클래스, 실행 줄, 분기 수가 줄면 실패한다. 기준은 마지막에 한 번만 아래 순서로 갱신한다.

1. 삭제 작업을 모두 커밋한다.
2. 그 커밋의 전체 SHA로 측정하고 모듈별 비율을 정리 전과 비교한다. 하한은 낮추지 않는다.
3. [검증 매트릭스의 절차](../runbooks/quality-baselines.md#커버리지)로 새 기준을 만들어 **별도 커밋**으로 남긴다.
4. `main`에 합칠 때 squash하지 않는다. 기준에 적힌 측정 커밋이 이력에서 사라지면 검사가 실패한다.

**완료 기준:** `verify.sh ui`, `data`, `app`, `release`와 `:build-logic:convention:test`가 통과한다. app 컨벤션을 고치면 변이 검사의 입력도 바뀌므로 [`run_pitest.sh`의 `local-all`](../runbooks/quality-baselines.md#변이-테스트)까지 통과해야 한다. 지운 4장을 제외한 기준 이미지는 그대로다.

### 3. 품질 도구를 정리한다

#### 3A. 할 일을 마친 도구를 지운다

| 도구 | 지워도 되는 근거 | 먼저 할 일 |
| --- | --- | --- |
| `capture_baseline.py`, `quality-baseline.json`(476줄) | 자체 테스트 외에 사용하는 곳이 없다. | 없음. 전용 테스트 자료도 함께 지운다. |
| `test_class_decomposition.py`(2,720줄)와 JSON | 8월에 끝난 테스트 재배치를 클래스 52개, 메서드 90개의 해시로 고정한다. | 전후 JUnit 결과의 클래스와 메서드 집합이 같은지 비교한다. 이후에는 실패·건너뜀이 없는지와 핵심 계약 테스트의 실행을 확인한다. |
| `docs_gradle_validation_bridge.py`(378줄) | CI, 훅, 기본 `verify.sh`에서 실행되지 않는다. | `validate.py`가 직접 작업 목록을 대조하게 만들고 없는 작업을 잡는지 확인한다. 지금은 이 옵션을 일부러 막아 두었다. 3B 전까지 남는 `local_colima_evidence.py`도 브리지를 호출하므로 이 호출과 전용 테스트, 허용 명령 네 개를 새 명령으로 함께 바꾼다. |

- [x] 도구마다 커밋을 나눈다. `generate_policy.py`, `contracts.py`, `verify_build_inputs.py`, `check_contracts.py`, 각 테스트, `build-inputs.json`, 관련 문서를 함께 고친다.
- [x] 컨벤션 테스트의 수동 배치 목록을 지우되 병렬 실행 수 5는 유지한다. 시간은 전후를 측정하고 따로 조정한다.
- [ ] ktlint 버전을 한 곳에서 읽게 하는 작업은 테스트용 프로젝트에도 카탈로그가 필요하므로 이 단계 뒤에 한다. 효과가 작아 생략해도 된다.

**완료 기준:** `scripts/agent/test.sh`, `check-contracts.sh --ci`, `:build-logic:convention:test`, 빌드 입력 검사가 통과한다. 문서에 없는 Gradle 작업을 적으면 실패한다.

#### 3B. 남길 검사를 단순하게 만든다 (D1)

| 검사 | 남길 보호 | 없앨 것 |
| --- | --- | --- |
| 빌드 입력 | JDK·래퍼·액션 고정, 두 번 빌드해 APK가 같은지 확인, 릴리스 APK 대조 | 파일 25개의 자체 해시. Git 이력과 리뷰로 대신한다. |
| Colima 환경 | 필요하면 SDK 출처 검사만 CI로 옮긴다. | 전용 실행 환경 3,615줄. **세 번째 독립 빌드와 SDK 설치본 대조가 사라진다**는 점을 받아들일 때만 지운다. |
| 변이 테스트 | location 75%·station 45% 하한, 세 도메인의 실행 여부와 대상 클래스 누락, 패키지별 `NO_COVERAGE` 증가, 같은 입력에서 변이 결과가 달라졌는지 비교, 도메인 변경 PR에서 선택 실행. 비교에 쓸 **현재 기준 한 벌**은 남긴다. | 과거 기준을 잇는 파일 사슬 1.9MB와 그 검증 코드 |
| 기기 검증 | API 24·28·36 실행과 JUnit 결과 | 자체 영수증 형식. **한 번 성공한 뒤에** 줄인다. |
| 러너 이미지 | 실행한 버전 기록 | 새 버전이라는 이유만으로 실패하는 허용 목록 |

- [x] 변이 테스트는 새 검증을 먼저 넣고 일부러 만든 실패를 잡는지 확인한 다음 이전 이력을 지운다. settings 모듈은 점수 하한이 없으므로 `NO_COVERAGE` 검사를 반드시 남긴다.
- [x] 새 변이 기준을 만들 때 `domain:station`의 `turbine`도 지운다.
- [ ] 기기 검증은 먼저 실제로 실행해 본다. 기록상 PR 26건은 `continue-on-error` 때문에 성공으로 보이고 예약 실행 8건은 모두 실패했다. 감사에서는 기기 테스트까지 도달한 실행을 찾지 못했다.

**완료 기준:** 하한 미달, `NO_COVERAGE` 증가, 같은 입력의 변이 결과 변경, 미승인 액션, 재현되지 않는 APK를 일부러 만들면 각각 실패한다.

### 4. 문서를 하나의 목록으로 관리한다

지금은 문서 하나를 추가할 때 카탈로그, `validate.py`, 검사 테스트 두 곳, 문서 지도를 고친다. 카탈로그에 없는 문서가 있어도 알려 주지 않는다.

- [x] `documentation-catalog.json`을 유일한 목록으로 쓴다. `validate.py`의 `EXPECTED_LIVE_PATHS`, `check_contracts.py`의 필수 문서 목록, 테스트의 사본을 없앤다.
- [x] 항목을 `path`, `status`, `owner`, `sources`로 줄인다. `reviewTriggers`와 `verificationScope`는 형식만 검사하고 내용은 쓰지 않으므로 검사 코드와 함께 지운다.
- [x] 추적 중인 `.md`가 목록이나 명시한 제외 경로에 없으면 실패하게 한다. `live` 문서는 `docs/README.md`에서 두 번 안에 찾을 수 있어야 한다.
- [x] 링크, 앵커, 경로, 모듈, 버전, 비밀값 검사는 유지한다. `tombstone`, `ABA`처럼 문장에 특정 단어를 요구하는 검사는 없앤다.
- [x] `station-data-policy.json`은 실제 Kotlin 상수와 대조한다. 지금은 JSON과 문서, Python끼리만 비교한다.
- [x] 호출되지 않는 `check_live_links`를 지운다.

검사를 바꾼 뒤 중복을 줄인다. `check_contracts.py`가 검증 매트릭스의 명령 블록 세 개를 글자 그대로 비교하므로, 명령을 옮기는 커밋에서 이 검사의 위치도 함께 바꾼다.

| 주제 | 원문 | 정리할 곳 |
| --- | --- | --- |
| 모듈 책임 | `module-contracts.md` | `architecture.md`와 `architecture-tour.md`의 책임표를 링크로 바꾼다. `AGENTS.md`에는 짧은 경계표만 둔다. |
| 코드 찾기 | `project-reading-guide.md` | `agent-workflow.md`와 `module-contracts.md`의 표를 합친다. |
| 검증 명령 | `verification-matrix.md` | 833줄 문서에 변경 유형별 선택표만 남긴다. 기기, 빌드 입력, 성능, 릴리스 절차는 각 런북으로 옮긴다. |
| 커버리지·변이·ABI 기준 갱신 | 새 `runbooks/quality-baselines.md` | `verification-matrix.md`의 운영자용 절차를 옮긴다. |
| 온보딩 | `getting-started.md`, `developer-onboarding-guide.md` | 나머지 세 문서를 안내서에 합친다. |
| 화면 수치 | `DESIGN.md` | `.impeccable.md`와 `architecture.md`의 크기와 색을 링크로 바꾼다. |

ADR은 이번에 품질 도구를 줄이는 이유 한 건을 먼저 쓴다. 성공한 빈 결과 저장, 명령 대기열, 위치 없는 관심 탭처럼 이미 내린 결정은 관련 코드를 고칠 때 하나씩 추가한다.

**완료 기준:** 새 문서를 추가할 때 목록과 연결하는 문서, 두 곳만 고치면 된다. 목록에 없는 `.md`와 끊어진 링크가 실패한다. `check-contracts.sh --ci`가 통과한다.

### 5. 웹 데모와 지난 증거를 분리한다 (D3, D4)

| 지금 위치(`docs/design-assets/drive/`) | 옮길 곳 |
| --- | --- |
| `*.js`, `*.css`, `index.html`, `build_site.py`, `assets/`, `reports/index.html`, `reports/reports.css`, `evidence/current/`, `preview.png`, `GasStation-Guide.pdf` | `web/demo/` |
| `DESIGN.md`, `PRODUCT.md` | `docs/design/DESIGN.md`로 합친다. |
| `EVIDENCE.md`의 상태 44종과 테스트 연결표 | `docs/design/STATES.md`. 지금은 비교 화면의 이미지와 대조해 44종의 누락을 찾는다. 비교 화면을 빼기 전에 웹 데모의 상태 목록(`screens.js`)과 대조하게 바꾸고, 테스트 함수의 존재 검사도 유지한다. |
| `PLAN.md`, `PROGRESS.md`, `LAYOUT.md`, `EVIDENCE.md`의 지난 기록 | `docs/history/drive/` |
| `reports/compare.html`과 **비교에만 쓰는** 이미지, `originals/`, `GasStation-Design.pdf`, 나머지 `evidence/` | 태그에만 남긴다. 비교 화면은 `evidence/current/` 이미지 6장도 쓰지만 이 이미지는 공개 화면이므로 지우지 않는다. |
| `docs/compose-metrics/`, 끝난 `improvements/` 문서 | `docs/history/` |

- [x] [문서 작업 규칙](../AGENTS.md)은 지난 기록을 보존하라고 한다. 큰 이미지는 태그에 보존한다고 규칙을 먼저 고친다.
- [ ] 0단계 커밋에 보존용 태그를 만든다. `v1.6.0`에는 그 이후의 문서 수정이 없다. 태그 푸시는 실행할 때 승인을 받는다.
- [x] 이동과 내용 수정은 커밋을 나눈다.
- [x] 현재 문서가 쓰는 이미지를 먼저 남긴다. `getting-started.md`와 `verification-matrix.md`가 `walkthrough/02`·`03`과 `platform/`을 쓴다.
- [x] 공개 사이트의 이전 기록 96장은 빼는 것을 추천한다. 유지한다면 `walkthrough/` 12MB를 `web/demo/`로 옮긴다.
- [x] `AppIconSourceContractTest`와 1A에서 선언한 Gradle 입력 경로, `test_design_assets.py`, 카탈로그, README, `build_site.py`의 상대 경로와 `verify.sh`의 경로 분류를 함께 고친다.
- [x] `runbooks/web-demo.md`에 빌드, 미리보기, 배포, 되돌리기 절차를 쓴다. 현재 배포 절차는 저장소에 없고, 찾은 Vercel 연결 정보는 `build/` 아래 임시 폴더에 있어 정리하면 사라진다.
- [x] 웹 계산 로직과 데모 APK 주소의 버전을 검사하는 작은 테스트를 추가한다. `showcase.js`에는 `v1.6.0` 주소가 직접 적혀 있다.

Git 이력은 다시 쓰지 않는다. 공개 저장소의 태그와 링크가 깨지는 손해가 더 크다. 전체 이력의 용량(약 112MB)은 줄지 않고 작업 트리와 얕은 복제만 가벼워진다.

**완료 기준:** 빈 출력 폴더에서 조립한 사이트의 모든 링크와 이미지가 열린다. Android 데모 가격 대조와 상태별 테스트 연결 검사가 통과한다. 태그 링크에서 지난 이미지를 볼 수 있다.

### 6. 전체 CI와 릴리스 검사를 다시 켠다 (D2)

최근 `main` 실행에서 `static-analysis` 41분 중 37분을 컨벤션 플러그인 테스트가 썼다. 이 테스트를 나누면 아래처럼 실행할 수 있다.

| 검사 | 일반 PR | 빌드 설정 PR | `main` | `v*` 태그 |
| --- | --- | --- | --- | --- |
| 포맷·Lint·경계·ABI, 단위 테스트, 화면, 조립, 문서 | ✓ | ✓ | ✓ | ✓ |
| 변이 테스트 | 도메인 변경 시 | ✓ | ✓ | ✓ |
| 컨벤션 플러그인 테스트 | | ✓ | ✓ | ✓ |
| 재현 빌드 | | ✓ | ✓ | ✓ |
| 커버리지(전체 기준·하한, 변경 줄 80%·분기 70%) | ✓ | ✓ | ✓ | ✓ |
| 기기 테스트 | 수동 | 수동 | 수동 | 성공 기록이 쌓인 뒤 결정 |

- [x] 작업을 나누는 커밋에서 `check_contracts.py`, `build_inputs/workflow.py`, `generate_policy.py`, 릴리스의 선행 작업 목록을 함께 바꾼다. 새 작업을 선행 목록에 넣지 않으면 컨벤션 테스트가 실패해도 릴리스될 수 있다.
- [x] 커버리지 작업이 단위 테스트를 다시 실행하지 않게 합칠 수 있는지 확인한다. 검사 기준은 줄이지 않는다.
- [x] 기기 테스트를 수동으로 바꾸는 커밋에서 `device-evidence.yml`, `device_workflow.py`, `test_device_workflow.py`, 정책과 런북을 함께 고친다. 지금 검사는 PR과 주간 예약 실행을 요구한다.
- [ ] 태그 흐름에서 컨벤션 테스트 실패, APK 불일치, 필수 작업 누락이 각각 발행을 막는지 발행 없이 시험한다.
- [ ] 1B의 가벼운 워크플로를 합치거나 없애 같은 검사가 두 번 돌지 않게 한다.
- [ ] 최근 실행 10회의 중앙값과 느린 쪽 10%를 기록한다. 러너 환경 때문에 생긴 실패가 없으면 `main`의 필수 검사로 지정한다.
- [ ] 의존성 업데이트 PR을 월 1회 묶음으로 다시 받는다. 10월 26일에 Dependabot 설정을 지우며 닫은 묶음에는 32건이 있었다.

**완료 기준:** 위 표대로 실행되고 세 가지 릴리스 차단 시험이 통과한다. 일반 PR 시간은 15분 안팎을 목표로 하되 측정값을 보고 조정한다.

### 7. 구조를 다듬고 다시 쌓이지 않게 한다

앞 단계와 달리 동작이나 화면이 바뀔 수 있으므로 하나씩 검토한다.

| 순서 | 개선 | 이유 |
| --- | --- | --- |
| 1 | `GasStationNavHost.kt`의 데모 주유소 ID를 `demo` 소스로 옮긴다. | 운영 코드에 데모 정책이 있다. |
| 2 | 지도 실행 요청을 `app`의 타입으로 만들고 결과 타입을 하나로 합친다. | 관심 화면이 주변 화면의 명령 타입을 빌려 쓴다. |
| 3 | 캐시 구역 크기 250m를 한 곳에서 정한다. | 저장소와 데모 초기화에 따로 있어 한쪽만 바꾸면 데모 캐시를 찾지 못한다. |
| 4 | 가격 변동과 거리 표시처럼 같은 규칙을 쓰는 부분만 공통화한다. | 주변과 관심이 따로 바뀌면 표시가 달라질 수 있다. 주유소 행 전체는 배치와 동작이 달라 합치지 않는다. |
| 5 | `StationListScreenTest`(1,903줄)를 필터, 요약, 행, 상태로 나눈다. | 실패 원인을 좁히기 쉽다. |

`Chrome.kt`와 `UrbanSignalTokens`의 이름, 큰 화면 파일 분리, 큰 글자 기준(1.15~1.4)은 해당 파일을 고칠 때 함께 정리한다. `WatchlistScreen.kt`를 나누면 커버리지 정책의 파일 목록도 바꿔야 한다. `LatestRefreshGate`와 `LatestWatchIntentGate`의 통합은 줄어드는 코드보다 동시성 동작을 깨뜨릴 위험이 커서 하지 않는다.

**다시 쌓이지 않게 하는 규칙**

- **교체 작업의 완료 조건:** 이전 구현, 테스트, 기준 이미지, 문구, 의존성을 같은 작업에서 지운다. 바로 지울 수 없으면 `improvements/`의 진행 중인 계획에 삭제 조건을 적는다.
- **계획의 수명:** 끝난 계획은 결정만 원문이나 ADR에 옮기고 `history/`로 보낸다. 현재 문서는 `history/`를 기준으로 삼지 않는다.
- **큰 파일:** 새 영상이나 캡처 묶음에는 쓰는 곳과 배포 경로가 있어야 한다. 근거로만 쓰는 묶음은 GitHub Release에 둔다.
- **새 검사 도입 조건:** 막으려는 실제 사고와 폐기 조건을 한 줄씩 적는다.
- **릴리스마다 점검:** 쓰지 않는 리소스와 의존성, 테스트만 쓰는 공개 코드를 확인한다.

이 규칙은 `AGENTS.md`와 `docs/AGENTS.md`에 짧게 넣는다. 규칙을 지키려고 새 도구를 만들지는 않는다.

## 하지 않을 것

- Git 이력 재작성, 모듈 통합, 앱 기능 추가, Room 스키마 변경
- `app/src/main/java`를 `kotlin`으로 옮기는 작업. 이득에 비해 커버리지 정책과 문서에서 고칠 경로가 많다.
- 저장소 밖 개인 작업 파일의 자동 삭제. 무시된 `.codex/plans/`가 653MB지만 이전 작업 기록이므로 소유자가 확인하고 지운다.

## 위험과 대응

| 위험 | 대응 |
| --- | --- |
| 쓰지 않는다고 본 코드가 실제로는 필요하다. | 정적 검색 결과일 뿐이다. 묶음마다 컴파일, 화면 비교, `prod` 릴리스 조립으로 확인한다. |
| 도구를 지우며 실제 보호도 잃는다. | 지우기 전에 남길 검사가 일부러 만든 실패를 잡는지 확인한다. |
| 진행 중인 웹 데모와 이동이 충돌한다. | 0단계 커밋 전에는 `docs/design-assets/drive/`를 옮기지 않는다. |
| 문서 이동으로 외부 링크가 끊긴다. | README와 릴리스 노트가 쓰는 주소를 확인하고 지난 이미지는 태그 주소로 바꾼다. 그 밖의 외부 링크는 깨질 수 있다. |
| 큰 정리가 중간에 멈춘다. | 단계마다 검사가 통과하는 상태로 끝낸다. 0단계, 1A, 2단계, 3A만 해도 효과가 남는다. |

## 시작할 작업

1. 웹 데모 변경을 커밋하고 문서 오류 다섯 건을 고친다.
2. `verify.sh`의 빈틈을 메운다.
3. 앱의 이전 컴포넌트, 색, 분기, 의존성을 지운다.
4. 끝난 도구 세 묶음을 지운다.

## 진행 기록

브랜치 `chore/repository-cleanup`에서 작업한다.

| 단계 | 상태 | 확인한 것과 남은 것 |
| --- | --- | --- |
| 0 | 일부 남음 | 웹 데모를 커밋하고 다른 설명 다섯 건을 고쳤다. 정리 전 릴리스 APK는 3,282,196바이트다. 컨벤션 테스트는 정리 전 코드에서도 실패해 시간과 테스트 목록의 기준을 얻지 못했다. |
| 1A | 완료 | 경로별 검사 선택을 확인했다. ABI 변경, 금지 의존성, SVG만 바꾼 경우가 각각 실패했다. |
| 1B | 푸시 대기 | `pr-checks.yml`을 추가했다. PR에서 실패하는지는 푸시한 뒤 확인한다. |
| 2 | 최종 검사 대기 | 이전 컴포넌트, 색, 분기, 의존성, 테스트만 부르는 코드를 지웠다. |
| 3A | 최종 검사 대기 | 도구 세 묶음을 지웠다. 없는 Gradle 작업을 문서에 적으면 실패한다. ktlint 버전 통합은 효과가 작아 생략했다. |
| 3B | 기기 검증 남음 | 새 변이 검사는 결과 변경, 클래스 누락, 실행하지 않은 모듈, 테스트 없는 코드, 하한 미달에서 각각 실패했다. 정리 전후의 변이 결과 153개가 모두 같다. 기기 영수증은 실제 성공 기록이 없어 줄이지 않았다. |
| 4 | 완료 | 문서 목록을 하나로 줄이고 절차를 런북으로 옮겼다. 검증 매트릭스는 831줄에서 114줄이 됐다. |
| 5 | 푸시·배포 대기 | 웹 데모를 옮기고 지난 이미지를 지웠다. 태그 `drive-design-archive`는 로컬에만 있어 푸시하기 전에는 지난 이미지 링크가 열리지 않는다. 공개 사이트도 다시 배포해야 한다. |
| 6 | 원격 설정 대기 | 긴 작업을 나누고 단위 테스트 중복을 없앴다. 선행 작업 누락과 APK 불일치는 로컬 테스트에서 막힌다. 실제 태그 흐름, 실행 시간, 필수 검사 지정, 의존성 업데이트는 CI를 켠 뒤 확인한다. 그때 `pr-checks.yml`을 지운다. |
| 7 | 최종 검사 대기 | 다섯 항목과 재발 방지 규칙을 반영했다. |

계획과 다르게 한 것은 다음과 같다.

- 커버리지 기준은 2단계 끝이 아니라 리뷰까지 반영한 마지막 커밋에서 한 번만 갱신한다. 그 뒤에 코드를 고치면 다시 측정해야 하기 때문이다.
- 변이 테스트의 격리 실행기와 도구 해시도 없앴다. macOS가 갱신되면 정리 전 코드에서도 시작하지 못했다.
- 빌드 입력 검사에서 Gradle을 부르는 지점의 목록과 SDK 설치본 대조를 뺐다. 이유는 [품질 도구 결정](../adr/2026-12-17-quality-tooling-scope.md)에 적었다.
- 컨벤션 테스트가 실행할 때마다 159MB 파일을 다시 받아 Maven Central이 요청을 거절했다(HTTP 429). 받은 파일을 다시 쓰게 했다.

## Codex 리뷰 반영

2026-12-17에 Codex CLI 0.177.4가 읽기 전용으로 두 번 검토했다. 지적은 저장소에서 확인한 뒤 반영했다.

### 1차 · 반려

정리 방향에는 동의했지만 순서와 삭제 대상에 오류가 있었다.

| 지적 | 반영 |
| --- | --- |
| `domain:station`의 `turbine`이 변이 검사 기준에 들어 있어 2단계에서 지우면 검사가 실패한다. | 3B로 옮겼다. |
| `ColorSupportErrorContainer`를 밝은 테마가 쓴다. | 삭제 목록에서 뺐다. |
| 브리지를 지우기 전에 대체 검사가 필요하다. | 3A에서 대체 검사를 먼저 만들게 했다. |
| 커버리지 기준을 바꾸는 커밋 순서가 빠졌다. | 2단계에 네 단계 절차와 squash 금지를 넣었다. |
| Colima 도구는 CI와 완전히 겹치지 않는다. | 3B로 옮기고 잃는 검사를 적었다. |
| 테스트 개수만으로는 테스트 유실을 막지 못한다. | 클래스와 메서드 집합을 비교하게 했다. |
| SVG만 바꾸면 Gradle이 이전 결과를 쓸 수 있다. | 1A에 테스트 입력 선언과 실패 시험을 넣었다. |
| 문서 이동, 웹 데모 이동, CI 분리가 다른 검사와 묶여 있다. | 4~6단계에 함께 바꿀 파일과 빠진 자산을 추가했다. |
| 변이 점수만 남기면 settings 보호가 사라진다. | `NO_COVERAGE`와 실행 누락 검사를 남겼다. |
| 가벼운 CI는 먼저 켜는 편이 낫다. | 1B를 추가했다. |
| 글로 된 기록까지 지우는 것은 지나치다. | D3을 큰 이미지만 빼는 안으로 바꿨다. |
| 줄 수 목표, ADR 일괄 작성, 이름 일괄 변경은 효과가 작다. | 완료 기준과 필수 작업에서 뺐다. |

### 2차 · 조건부 승인

1차 지적 15건 가운데 11건은 해결, 4건은 일부 해결로 판정했다. 실행 전 조건 여섯 가지는 다음과 같이 반영했다. 반영한 뒤 다시 리뷰를 받지는 않았다.

| 조건 | 반영 |
| --- | --- |
| 브리지를 지우면 아직 남아 있는 Colima 도구가 깨진다. | 3A에서 호출과 테스트를 함께 바꾼다. |
| 2단계에서 변이 검사 입력은 바뀔 수밖에 없다. | 입력 불변 대신 `local-all` 통과를 요구한다. |
| 일반 PR의 커버리지 검사를 줄이면 전체 회귀를 놓친다. | 전체 기준과 변경 줄·분기 검사를 모두 유지한다. |
| 기기 테스트를 수동으로 바꾸면 기존 검사가 실패한다. | 6단계에 함께 고칠 파일을 적었다. |
| 비교 화면의 이미지를 모두 지우면 현재 화면도 사라진다. | 비교 전용 이미지만 지우고 상태 44종의 대조 기준을 바꾼다. |
| 변이 결과의 변화를 비교하는 검사가 빠졌다. | 현재 기준 한 벌과 비교 검사를 남긴다. |

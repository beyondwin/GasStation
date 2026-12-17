# 검증 매트릭스

변경한 파일에 맞는 검사를 고르는 문서다. 대부분 `scripts/agent/verify.sh auto` 하나로 충분하고, 아래 표에는 추가로 확인할 것을 적었다. 각 테스트가 어떤 오류를 잡는지는 [테스트 전략](test-strategy.md)에 있다.

## 전제

- Gradle과 Robolectric은 Java 21 이상으로 실행한다. 앱의 JVM 타깃은 17이다.
- `demo`와 `prod` 모두 키 없이 빌드할 수 있다. `prod`를 직접 연결 모드로 실행할 때만 `opinet.apikey`가 필요하다.
- 같은 작업 트리에서 Gradle 규칙 테스트(`convention`)와 다른 Gradle 명령을 동시에 실행하지 않는다.

## 자동 선택

<!-- command-owner: verification.fast -->

```bash
scripts/agent/verify.sh auto --dry-run
scripts/agent/verify.sh auto
```

`auto`는 기준 브랜치와의 차이, 스테이징한 변경, 작업 트리 변경, 미추적 파일을 합쳐 범위를 고른다. 다른 작업이 섞여 있으면 `--dry-run`으로 먼저 확인한다. 경로별 규칙은 [verify.sh](../scripts/agent/verify.sh)에 있다. 범위를 직접 정하려면 `scripts/agent/verify.sh data`처럼 하나씩 실행한다.

| 범위 | 확인하는 내용 |
| --- | --- |
| `docs` | 문서의 링크와 경로, 개발 도구 버전, 모듈 구성 |
| `design` | 웹 데모와 오프라인 보고서의 링크·이미지, Android 데모 가격과의 일치 |
| `tooling` | 개발 도구와 문서·품질 검사 스크립트, 로컬 훅의 테스트(`scripts/agent/test.sh`) |
| `convention` | Gradle 공통 설정의 TestKit 전체 |
| `seed` | 데모 생성 도구의 단위 테스트와 저장된 데이터의 오프라인 검사 |
| `fast` | 주요 단위 테스트와 데모 빌드 |
| `ui` | 디자인 시스템과 화면 모듈의 테스트, 화면 이미지 비교, Lint, 포맷과 모듈 경계 |
| `data` | 모델·도메인·데이터·인프라 테스트, 다섯 모듈의 공개 ABI, 포맷과 모듈 경계 |
| `room` | Room 스키마 이력과 재생성 결과 비교, 마이그레이션 기기 테스트 컴파일 |
| `app` | 두 앱의 테스트와 디버그 빌드, 기기 테스트 컴파일, 벤치마크 빌드, 포맷과 모듈 경계 |
| `release` | 포맷, 전체 Lint, 주요 테스트, 화면 이미지 비교, 커버리지, 서명하지 않은 `prodRelease` 빌드 |

모든 범위는 Gradle 없이 끝나는 `scripts/agent/check-contracts.sh`를 먼저 실행한다. 변이 테스트와 기기 검사는 `auto`에 들어 있지 않다.

## 변경 유형별 추가 확인

| 바꾼 것 | 범위 | 더 확인할 것 |
| --- | --- | --- |
| 이력 문서의 문구 | 없음 | `git diff --check -- <변경한 파일>`만 실행한다. |
| 현재 문서 | `docs` | [문서 변경](#문서-변경) |
| 화면, 공통 컴포넌트 | `ui` | 바뀐 화면 이미지를 직접 본다. 기준 이미지를 바꿀 때는 [기준 갱신](runbooks/quality-baselines.md#화면-기준-이미지)을 따른다. |
| 위치 요청, 검색 구독, 새로고침, 명령 순서 | `ui data app` | [동시성 회귀](#station-list-상태-동시성-집중-회귀) |
| 캐시, 재시도, 통신, Room | `data room` | 마이그레이션을 바꿨으면 기기에서 [Room 테스트](runbooks/device-verification.md#로컬-연결-기기에서-개발-테스트)를 실행한다. |
| 설정 저장과 초기화 | `data ui app` | 기기에서 `StationPortfolioFlowTest` |
| 위치 권한 안내 | `data ui app` | 기기에서 `DemoPermissionFlowTest` |
| 관심 목록, 외부 지도 | `data ui app` | 기기에서 `StationPortfolioFlowTest`와 [지도 실행](runbooks/device-verification.md#지도-앱-실행) |
| 주소 변환 | `data` | API 33 이상 기기에서 `AndroidAddressResolverDeviceTest` |
| `domain:*`의 코드나 테스트 | `data` | [변이 테스트](runbooks/quality-baselines.md#변이-테스트) |
| 공개 API | `data` | [공개 ABI 기준 갱신](runbooks/quality-baselines.md#공개-abi) |
| 앱 아이콘, 시작 화면 | `app` | [런처와 시작 화면](runbooks/device-verification.md#런처와-시작-화면) |
| 데모 데이터 | `seed app design` | 실제 오피넷 데이터로 교체할 때만 키를 넣고 `generateDemoSeed`를 따로 실행한다. |
| 컴파일러, 테스트, Roborazzi 공통 설정 | `convention app` | [Kotlin과 테스트 설정](test-strategy.md#lint와-kotlin) |
| Gradle, JDK, SDK, 의존성, GitHub Actions | `app` | [빌드 입력과 재현성](runbooks/build-input-provenance.md) |
| `scripts/quality`, `config/quality` | `tooling data app release` | [품질 기준](runbooks/quality-baselines.md) |
| 시작 시간, 스크롤 | `app` | 실기기에서 [성능 측정](performance.md#명령) |
| 버전, 릴리스 | `docs release` | [배포](deployment.md#필수-검증) |

기기를 연결할 수 없다면 로컬 결과와 함께 실행하지 못한 검사와 이유를 적는다.

## 문서 변경

앱 코드가 그대로여도 링크와 명령이 유효한지 확인한다. 모듈, 경로, CI 작업을 언급했다면 실제 정의와 대조한다.

```bash
git diff --check
scripts/agent/verify.sh docs
```

문서에 적은 Gradle 작업 이름을 바꿨다면 실제 작업 목록과 대조한다. Gradle을 실행하므로 기본 검사에는 포함하지 않는다.

```bash
python3 scripts/docs/validate.py --check-gradle-tasks
```

실행 결과나 측정값을 인용할 때는 명령을 다시 실행하거나 당시 보고서를 연결한다.

## Station-list 상태 동시성 집중 회귀

<!-- command-owner: station-state-concurrency -->

위치 요청 순서, 목록 관찰 복구, 마지막 북마크 선택, 명령 대기열, 새로고침 취소, 화면 상태 조합을 바꿨다면 한 번에 실행한다.

```bash
./gradlew \
  :domain:station:test \
  :core:database:testDebugUnitTest \
  :data:station:testDebugUnitTest \
  :feature:station-list:testDebugUnitTest \
  :feature:watchlist:testDebugUnitTest \
  :app:testDemoDebugUnitTest \
  :app:testProdDebugUnitTest \
  verifyRoborazziDebug \
  verifyModuleBoundaries \
  --warning-mode fail
```

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](state-model.md#station-list-결정적-상태-계약)

## 머지 전 확인

브랜치의 마지막 커밋까지 반영한 뒤 `auto`를 실행한다. 여러 모듈에 걸친 변경이라면 `release`로 커버리지와 축소 빌드까지 확인한다. 테스트 코드의 Lint는 어느 범위에도 들어 있지 않으므로 테스트를 많이 바꿨다면 따로 실행한다.

```bash
scripts/agent/verify.sh release
./gradlew :app:lintDemoDebug :app:lintProdDebug lint \
  -Pgasstation.lintTestSources=true \
  --warning-mode fail \
  --continue
```

CI에서 언제 어떤 검사가 실행되는지는 [배포](deployment.md#경계)에, 지금 켜져 있는지는 [CI 운영 상태](deployment.md#ci-운영-상태)에 있다.

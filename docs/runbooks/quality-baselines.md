# 품질 기준 확인과 갱신

공개 ABI, 커버리지, 변이 테스트, 화면 이미지는 저장소에 넣어 둔 기준과 비교한다. 검사가 실패하면 먼저 코드를 확인하고, 의도한 변경일 때만 아래 절차로 기준을 바꾼다. 기준 갱신은 이유를 적어 별도 커밋으로 남긴다.

## 공개 ABI

다섯 모듈의 ABI 파일 위치는 [모듈 계약](../module-contracts.md#exact-public-abi-mappings)에 있다. `verifyPublicApiBoundaries`는 [서명 목록](../../config/quality/public-api-signatures.txt)과도 대조한다.

## Production dependency and public ABI verification

```text
:core:model:checkKotlinAbi
:core:observability:checkKotlinAbi
:domain:location:checkKotlinAbi
:domain:settings:checkKotlinAbi
:domain:station:checkKotlinAbi
verifyPublicApiBoundaries
verifyModuleBoundaries
productionDependencyInventory
```

`verify.sh data`는 `productionDependencyInventory`를 뺀 나머지를 실행한다. 실제 의존성 그래프가 필요할 때만 이 작업을 따로 실행한다.

```bash
./gradlew productionDependencyInventory --warning-mode fail
```

## Quality report upload paths

```text
build/reports/quality/module-boundaries.json
build/reports/quality/production-dependency-graph.json
build/reports/quality/public-api-boundaries.json
```

## ABI baseline operator mutation, not verification

```text
:core:model:updateKotlinAbi
:core:observability:updateKotlinAbi
:domain:location:updateKotlinAbi
:domain:settings:updateKotlinAbi
:domain:station:updateKotlinAbi
```

공개 API 변경을 검토한 사람이 위에서 바뀐 모듈의 작업만 명령줄에 직접 적어 실행한다. CI, `check`, 에이전트 스크립트나 다른 검증 작업에 연결하면 검사가 실패한다.

```bash
./gradlew :domain:station:updateKotlinAbi --warning-mode fail
git diff -- '*/api/*.api' config/quality/public-api-signatures.txt
```

## 커버리지

`coverageXmlReport`는 JaCoCo 0.8.15로 `benchmark`를 제외한 17개 모듈을 측정한다. 앱은 데모와 운영 빌드를 나눠 보고서 18개를 만든다. `verifyCoverageReport`는 20개 단위별 [하한](../../config/quality/coverage-policy.json)과 [기준](../../config/quality/coverage-baseline.json) 대비 하락, 측정 대상 수 감소를 검사한다.

```bash
./gradlew coverageXmlReport verifyCoverageReport \
  -Pgasstation.coverageSourceCommit="$(git rev-parse HEAD)" \
  -Pgasstation.coverageEvent=local \
  --warning-mode fail
```

변경한 줄 80%, 분기 70% 기준까지 보려면 `-Pgasstation.coverageBaseRef=<40자리 커밋>`을 더한다. 생략하면 변경분만 `N/A`로 표시한다. 결과는 `build/reports/coverage/verification-summary.json`에 남는다.

코드를 지워 측정 대상이 줄면 검사가 실패한다. 이때는 다음 순서로 기준을 바꾼다.

1. 코드 변경을 모두 커밋한다. 이후에는 이 커밋을 amend, rebase, squash 하지 않는다. 측정 커밋이 이력에서 사라지면 검사가 실패한다.
2. 위 명령으로 보고서를 만들고 모듈별 비율을 이전 기준과 비교한다.
3. 새 기준을 만들고 별도로 커밋한다.

```bash
python3 scripts/quality/verify_coverage.py capture \
  --manifest build/reports/coverage/report-manifest.json \
  --policy config/quality/coverage-policy.json \
  --source-commit "$(git rev-parse HEAD)" \
  --predecessor-commit "$(git rev-parse HEAD)" \
  --output config/quality/coverage-baseline.json
```

하한은 낮출 수 없고 한 번에 2%p 넘게 올릴 수 없다. 새 기준에는 이전 기준과 정책의 해시가 남는다.

| 측정 커밋 | 이유 |
| --- | --- |
| `10bfe7f1` | 2026-10-28. 누락 키 목록을 네트워크 설정 검사로 바꿔 앱 조립 코드의 줄과 분기 수가 달라졌다. |
| `24aa882` | 화면 개편에서 공통 선택 행을 쓰면서 설정·주변·관심 화면의 실행 가능 줄이 줄었다. |
| `d488889` | 2026-12-18. 이전 화면 컴포넌트, 쓰지 않는 색과 테스트만 부르던 코드를 지워 디자인 시스템과 데이터 모듈의 측정 대상이 줄었다. 하한은 그대로다. |

## 변이 테스트

PIT는 `domain:station`, `domain:location`, `domain:settings`의 코드를 조금씩 바꿔 보고 테스트가 알아채는지 확인한다. JDK 17과 21이 필요하다. macOS에서는 설치된 JDK를 찾고, Linux에서는 `JAVA_HOME_17_X64`와 `JAVA_HOME_21_X64`에 경로를 지정한다. `pitest` 작업을 직접 부르면 실패하므로 스크립트로 실행한다.

```bash
scripts/quality/run_pitest.sh
scripts/quality/run_pitest.sh --base "$(git rev-parse origin/main)"
```

`--base`를 주면 그 커밋 이후 바뀐 모듈만 검사하고(커밋하지 않은 변경 포함), 공통 입력이 바뀌었으면 세 모듈을 모두 검사한다. 다음 중 하나라도 해당하면 실패한다.

- 점수가 하한(location 75%, station 45%)보다 낮다. settings에는 점수 하한이 없다.
- 패키지별로 테스트가 실행하지 않은 변이(`NO_COVERAGE`)가 기준보다 많다.
- 기준에 있던 클래스가 컴파일됐는데도 보고서에 없다.
- 대상 모듈이 실행되지 않았거나 시간 초과처럼 판정할 수 없는 결과가 있다. `RUN_ERROR`는 PIT의 실행 프로세스가 죽은 것이다. 컴퓨터 부하나 메모리 부족이 흔한 원인이므로 여유가 있을 때 다시 실행한다.
- 소스, 테스트, 관련 버전과 설정이 기준과 같은데 변이 결과가 다르다.

결과는 `build/reports/pitest/verification.json`과 `domain/*/build/reports/pitest/`에 남는다. 테스트나 코드를 의도적으로 바꿔 기준을 갱신할 때는 실패한 이유를 먼저 설명할 수 있어야 한다.

```bash
scripts/quality/run_pitest.sh --capture
git diff -- config/quality/mutation-baseline.json
```

## 화면 기준 이미지

`verifyRoborazziDebug`는 디자인 시스템과 세 화면 모듈의 이미지를 비교한다. 기준 이미지를 바꿔야 할 때만 해당 모듈의 `record` 작업을 실행하고, 생성된 이미지를 직접 본 다음 `verify`를 실행한다.

```bash
./gradlew :feature:station-list:recordRoborazziDebug
./gradlew :feature:station-list:verifyRoborazziDebug
```

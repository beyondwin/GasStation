# 기여하기

버그 제보와 기능 제안, 코드와 문서 수정을 환영합니다. 문제를 제보할 때는 재현 순서와 기대한 결과, 실제로 나타난 증상을 함께 적어 주세요.

## 개발 환경

Java 21 이상과 Android SDK 37이 필요합니다. 앱의 JVM 타깃은 17입니다. 저장소의 점검 스크립트와 에이전트 훅은 Python 3.9 이상에서 표준 라이브러리만 사용합니다.

처음에는 키 없이 실행할 수 있는 `demo`로 빌드와 단위 테스트를 확인하세요.

```bash
./gradlew :app:assembleDemoDebug
./gradlew :app:testDemoDebugUnitTest
```

설치 방법과 첫 실행은 [시작하기](docs/onboarding/getting-started.md)에 있습니다. Opinet에 직접 연결하는 `prod`를 실행하거나 실제 데이터로 데모 시드를 다시 만들 때만 `opinet.apikey`가 필요합니다. 프록시를 이용할 때는 앱에 키를 넣지 마세요.

## 수정과 검증

1. [작업 지침](AGENTS.md)과 수정할 디렉터리의 지침을 읽어 주세요. [작업 절차](docs/agent-workflow.md)에서 변경 순서를, [모듈 계약](docs/module-contracts.md)에서 의존 방향을 확인할 수 있습니다.
2. 버그를 고칠 때는 가능한 한 재현 테스트부터 추가해 주세요. [개발자 안내서](docs/onboarding/developer-onboarding-guide.md#증상별로-찾는-테스트)에 증상별 테스트를 정리했습니다.
3. Kotlin 코드를 수정했다면 커밋 전에 `./gradlew spotlessApply`를 실행해 주세요. Spotless가 ktlint를 호출합니다.
4. [검증 매트릭스](docs/verification-matrix.md#변경-유형별-추가-확인)에서 변경에 맞는 검사를 골라 주세요. 문서만 수정했다면 [문서 변경](docs/verification-matrix.md#문서-변경)을 참고하세요. 검증 명령을 바꿀 때도 이 문서부터 갱신합니다.

### 추가 검사

- 커버리지는 보고서와 기존 기준 대비 하락 여부를 함께 확인합니다. 판정 결과는 `build/reports/coverage/verification-summary.json`에 있습니다.
- [변이 테스트](docs/runbooks/quality-baselines.md#변이-테스트)는 `scripts/quality/run_pitest.sh`로 실행합니다. Gradle의 `pitest` 작업을 직접 부르면 실패합니다.
- Gradle Wrapper, GitHub Actions, JDK, Android SDK, Maven 의존성이나 플러그인을 변경한다면 [빌드 입력 검증](docs/runbooks/build-input-provenance.md)과 검증 매트릭스의 `strict` 및 `cold-home` 절차를 따릅니다.
- 에이전트 훅을 수정할 때는 [PreToolUse 정책](scripts/agent/pre_tool_policy.py)이 `tool_input`과 `toolInput`을 동일하게 처리하는지 확인합니다.

## 커밋과 PR

[Conventional Commits](https://www.conventionalcommits.org/) 형식을 사용합니다. 기능은 `feat`, 버그 수정은 `fix`, 동작을 유지하는 구조 변경은 `refactor`로 시작합니다. 빌드와 도구는 `chore`, 문서는 `docs`, 테스트는 `test`를 사용합니다.

[PR 템플릿](.github/PULL_REQUEST_TEMPLATE.md)에 변경 이유와 검증 결과를 적어 주세요. 사용자 데이터나 위치 처리 방식이 달라진다면 보안에 미치는 영향도 설명해 주세요. 리뷰에서는 서로 존중하며 구체적인 동작과 근거를 중심으로 논의합니다.

## 릴리스

릴리스 PR에서는 `versionCode`와 `versionName`, `CHANGELOG.md`, `README.md`, `docs/release-notes/`를 함께 갱신합니다. 먼저 [CI 운영 상태](docs/deployment.md#ci-운영-상태)를 확인하세요. 자동으로 배포하려면 워크플로가 활성화돼 있어야 하고, 같은 커밋의 `main` 검증과 `vX.Y.Z` 태그 검증이 모두 성공해야 합니다. 게시할 APK와 체크섬은 [배포 절차](docs/deployment.md)를 따릅니다.

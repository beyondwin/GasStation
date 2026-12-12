# 기여하기

외부 기여를 환영한다.

## 시작

1. Java 21 이상, Android SDK 37. 앱 bytecode target은 JVM 17이다.
2. agent script와 Codex/Claude/Grok hook은 Python 3.9 이상 표준 라이브러리만 쓴다. PreToolUse는 `tool_input`과 `toolInput`을 같은 정책으로 본다.
3. `demo` 실행과 기존 시드 검증에는 키가 필요 없다. Opinet에 직접 연결하는 `prod`를 실행하거나 실제 데이터로 시드를 다시 생성할 때만 [실행 안내](README.md#실행)에 따라 `opinet.apikey`를 제공한다. 프록시 모드는 키 없이 시작한다.
4. 처음에는 `demo`로 확인한다.

```bash
./gradlew :app:assembleDemoDebug
./gradlew :app:testDemoDebugUnitTest
```

## 규칙

- [작업 지침](AGENTS.md)과 수정할 디렉터리의 지침을 먼저 읽는다.
- [작업 절차](docs/agent-workflow.md)에서 변경 순서를, [모듈 계약](docs/module-contracts.md)에서 의존 방향을 확인한다.

## 머지 전

명령은 [검증 매트릭스의 머지 전 회귀](docs/verification-matrix.md#머지-전-권장-회귀-세트)가 맞는다. 문서만 바꿨으면 같은 문서의 문서 변경 절을 본다.

Coverage는 report와 ratchet을 함께 본다. 결과는 `build/reports/coverage/verification-summary.json`이다.

JVM mutation은 [검증 매트릭스의 봉인된 JVM mutation 검증](docs/verification-matrix.md#봉인된-jvm-mutation-검증)을 따른다. `verifyPitestConfiguration`은 runner가 만든 route와 receipt를 요구하므로 독립 실행하지 않는다.

명령을 바꾸면 `docs/verification-matrix.md`를 먼저 고친다.

## 릴리스

발행은 [`docs/deployment.md`](docs/deployment.md)를 따른다. 릴리스 PR은 `versionCode`/`versionName`, `CHANGELOG.md`, `README.md`, `docs/release-notes/`를 같이 고친다. 먼저 [CI 운영 상태](docs/deployment.md#ci-운영-상태)를 확인한다. 활성 workflow에서 `main`의 같은 SHA 검증과 `vX.Y.Z` 태그 검증이 모두 성공해야 demo APK, unsigned prod APK, checksum을 GitHub Release에 올릴 수 있다.

## 커밋

[Conventional Commits](https://www.conventionalcommits.org/)을 쓴다.

- `feat:` 사용자 기능
- `fix:` 버그
- `refactor:` 동작 없는 구조 정리
- `chore:` 빌드/도구
- `docs:` 문서
- `test:` 테스트

## 스타일

커밋 전에 `./gradlew spotlessApply`를 실행한다. Spotless가 ktlint를 호출하므로 별도 `ktlintFormat`은 필요 없다.

## 행동

존중과 건설적 토론을 원칙으로 한다. 사용자 데이터나 위치 처리에 영향을 주는 PR은 보안 영향을 적는다.

## 빌드 입력

Wrapper, GitHub Action, JDK, Android SDK, Maven/plugin을 바꿀 때는 [Build Input Provenance](docs/runbooks/build-input-provenance.md)와 [검증 매트릭스](docs/verification-matrix.md)의 strict/cold-home 명령을 따른다. 그냥 `./gradlew` 결과는 검토된 receipt가 아니다.

# 빌드 입력 근거

빌드 도구를 교체하거나 서명 전 운영 APK의 재현성을 확인할 때 사용한다. 버전과 해시는 [빌드 입력 정책](../../config/quality/build-inputs.json)에 있다. [검증기](../../scripts/quality/verify_build_inputs.py)가 입력을 확인하고 [Gradle 실행기](../../scripts/quality/build_inputs/run_gradle.sh)가 빌드를 시작한다.

## 보장 범위와 정직한 경계

SHA-256을 대조하면 내려받은 파일이 이전에 검토한 파일과 같은지 확인할 수 있다. 게시자의 신원, 서명 이력, 취약점, 라이선스는 따로 확인해야 한다. Android Studio와 일반 `./gradlew` 명령은 개발에 사용할 수 있지만 릴리스에 필요한 검증 기록은 아래 절차로 만든다.

## 고정 입력 갱신

한 번에 Gradle 래퍼, GitHub Actions, JDK, Android SDK, Maven 의존성 중 한 종류만 바꾼다. [생성기](../../scripts/quality/build_inputs/generate_policy.py)의 값을 고쳐 `python3 scripts/quality/build_inputs/generate_policy.py`로 정책 파일을 다시 만들고 바뀐 항목의 공식 출처, 크기, SHA-256과 실행 파일을 대조한다.

- **Gradle**에서 제공하는 체크섬으로 9.6.1 배포 파일과 래퍼 JAR을 확인한다. 배포 URL과 래퍼 설정도 함께 확인한 후 빌드, 테스트, 린트와 구성 캐시 검사를 다시 실행한다.
- **GitHub Actions**는 공식 API로 릴리스 태그의 종류와 최종 커밋을 확인한다. 외부 액션의 `uses`에는 전체 커밋 SHA를 쓴다. 복합 액션은 하위 액션의 `uses`, 매니페스트 해시, 실행 환경까지 확인한다.
- **Linux x64 Temurin**은 컴파일용 `17.0.20+8`과 실행용 `21.0.12.1+1`을 사용한다. 버전별 공식 URL, 바이트 수, SHA-256을 확인하고 압축을 푼 뒤 `release`와 `bin/java`를 대조한다. 보안 업데이트도 정책을 먼저 검토한다.
- **Dependabot**은 [설정](../../.github/dependabot.yml)에 따라 매월 첫날 Maven 의존성을 네 묶음(빌드 도구, 테스트 도구, AndroidX, 나머지 라이브러리)으로, GitHub Actions와 Gradle 래퍼를 따로 제안한다. Actions와 래퍼 PR은 정책에 고정된 값을 바꾸므로 위 절차로 정책 파일을 다시 만들어 같은 PR 브랜치에 커밋한 뒤 병합한다. Robolectric을 올릴 때는 [컨벤션 빌드 파일](../../build-logic/convention/build.gradle.kts)의 `testKitRobolectricRuntime`도 새 버전이 쓰는 값으로 맞춘다.
- **환경 변수** 중 `JAVA_HOME`, `JAVA_HOME_17_X64`, `JAVA_HOME_21_X64`, `PATH`, `GRADLE_USER_HOME`은 실행기가 관리한다. `GRADLE_OPTS`, `JAVA_OPTS`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS`, `ORG_GRADLE_PROJECT_*`를 통해 외부 옵션을 주입하지 않는다.

### Temurin 다운로드가 실패한 경우

1. 쿼리가 없는 `github.com/adoptium/...`에서 역할별로 지정한 `release-assets.githubusercontent.com/github-production-release-asset/...` 경로로 한 번만 이동하는지 살핀다. HTTP 응답은 `302 → 200` 순서여야 한다.
2. 서명된 쿼리의 키 17개, 응답 파일명과 형식, JWT·서명·UUID·UTC 시각 형식, `skt <= se <= ske` 순서를 검사한다.
3. 최종 `Content-Length`, `Content-Type`, `Accept-Ranges`, 실제 수신 크기와 SHA-256을 대조한다. 압축을 풀기 직전에 해시를 다시 확인한다.
4. 기록에는 최초 URL, 응답 상태와 이동 횟수, 프로토콜·호스트·경로, 정렬된 키 이름, 형식 검사 결과, 허용된 헤더, 이동 주소와 최종 파일의 크기·해시만 남긴다. 서명된 URL, 쿼리 값, JWT, 서명, UUID, 시각, 쿠키, 인증 정보는 기록하거나 다른 다운로드에 재사용하지 않는다.

## Dependency resolution boundary

의존성 버전은 버전 카탈로그와 빌드 스크립트에 명시한다. 저장소는 `google()`, `mavenCentral()`, Gradle Plugin Portal로 제한한다. 검증기는 동적 버전, 범위 지정과 스냅샷을 거부한다.

IDE가 내려받는 소스와 Javadoc의 체크섬까지 관리하는 부담을 줄이기 위해 Gradle 의존성 검증 메타데이터를 따로 유지하지 않는다. 따라서 Maven 파일 하나하나를 외부 SHA-256 목록과 대조하지 않는다. 일반 빌드·테스트·린트로 호환성을 확인하며 Gradle 배포 파일에는 `distributionSha256Sum`을 적용한다. 전용 실행기의 초기화 스크립트와 도구 환경 제한도 유지한다.

## Android SDK와 Codecov

기기용 시스템 이미지와 빌드용 SDK를 구분한다. API 24와 36은 `google_apis`, API 28 AOSP는 `default`를 쓴다. 설치한 패키지의 리비전과 해시는 실제 설치 정보를 읽었을 때만 기록한다. 기기 검사를 실행하기 전에는 `runtimeEvidence: NOT RUN`으로 둔다.

### 플랫폼 버전

`compileSdk=37`이라도 설치 경로에는 소수점이 붙어 `platforms;android-37.0`이 된다. 빌드에 필요한 패키지와 리비전은 정책의 `requiredPackages`에 있다. 검증기는 실행한 환경에 설치된 리비전과 실행 파일의 해시를 기록하고 리비전이 정책과 다르면 실패한다.

### Codecov

업로드는 선택 사항으로 실패해도 빌드를 막지 않는다. 액션의 전체 SHA와 Codecov CLI의 URL·크기·SHA-256을 확인한 뒤 `binary` 입력으로 전달한다. `use_pypi`나 임의 다운로드 도구는 사용하지 않는다. 토큰은 커버리지 작업에서만 쓴다.

## Receipt와 evidence session

검증 기록에는 커밋 SHA, 정책 해시, 래퍼·JDK·액션·SDK 정보, 러너 식별자와 실행 결과를 남긴다. 사용자 절대 경로, 환경 변수 전체와 비밀 값은 제외한다. 중복 JSON 키, 심볼릭 링크, 커밋이나 이벤트 불일치, 미커밋 변경, 중복 결과 경로가 있으면 중단한다.

`build-inputs`는 정적 검사, 구성 캐시 재사용, 두 번의 독립 빌드와 검증 기록 저장이 모두 성공해야 통과한다. `release-assemble`과 `release-publish`는 동일한 커밋 SHA가 이름에 포함된 기록만 사용한다. 최신 파일로 대신하거나 실패를 무시할 수 없다.

## 실행 순서

정적 검사는 어느 PC에서나 실행할 수 있다. 나머지는 CI의 `build-inputs`처럼 Linux x64와 지정한 Temurin 17·21, 새 `GRADLE_USER_HOME`에서 실행한다. 미커밋 변경이 없어야 한다.

```bash
python3 scripts/quality/verify_build_inputs.py verify \
  --policy config/quality/build-inputs.json
python3 scripts/quality/verify_build_inputs.py configuration-cache \
  --policy config/quality/build-inputs.json
python3 scripts/quality/verify_build_inputs.py reproduce \
  --policy config/quality/build-inputs.json \
  --source-commit <source-commit> \
  --output build/reports/build-inputs/reproducible-build.json
python3 scripts/quality/verify_build_inputs.py capture \
  --policy config/quality/build-inputs.json \
  --source-commit <source-commit> \
  --evidence build/reports/build-inputs/reproducible-build.json \
  --output build/reports/build-inputs/build-input-receipt.json
```

`release-assemble`과 `release-publish`는 아래 명령으로 기록과 APK를 대조한다.

```bash
python3 scripts/quality/verify_build_inputs.py release-bind \
  --policy config/quality/build-inputs.json \
  --receipt <reproducible-prod-release-receipt.json> \
  --apk <GasStation-X.Y.Z-prod-release-unsigned.apk> \
  --source-commit <source-commit> \
  --artifact-name reproducible-prod-release-receipt-<source-commit>
```

## 문서의 Gradle 작업 대조

`python3 scripts/docs/validate.py --check-gradle-tasks`는 `./gradlew tasks --all`의 결과와 문서의 명령을 대조한다. 루트 작업 목록에 나오지 않는 `build-logic/convention`은 따로 조회한다. 존재하지 않는 작업이 문서에 있거나 작업 목록을 읽지 못하면 실패한다. CI에서는 `scripts/quality/build_inputs/run_gradle.sh`로 실행해 고정한 JDK를 사용한다.

## Unsigned prod release 재현성과 release binding

1. 같은 커밋을 두 작업 디렉터리에 준비하고 각각 Gradle 사용자 홈, 프로젝트·Kotlin 캐시를 분리한다. 빌드 캐시와 구성 캐시를 끄고 `:app:assembleProdRelease`를 각 디렉터리에서 새로 실행한다.
2. 서명 전 운영 APK가 각각 하나씩 생성됐는지 확인한다. 파일을 가공하지 않고 크기와 SHA-256을 대조한다. 커밋 SHA, 정책 해시, 파일명, 상대 경로와 두 파일의 크기·해시를 함께 기록한다.
3. `release-assemble`과 `release-publish`는 업로드와 발행 직전에 이 기록으로 APK의 서명 여부, 크기와 해시를 다시 검사한다. 다르면 발행을 멈추고 두 빌드의 로그, JDK·SDK 기록과 ZIP 항목별 메타데이터를 비교한다. 검증 기록은 공개 파일에 포함하지 않는다.

이 결과는 같은 호스트에서 작업 디렉터리를 바꿔 빌드한 경우에만 적용한다. 데모 디버그 APK, 서명된 APK와 다른 운영체제·러너에서의 재현성은 별도 검사 대상이다.

되돌릴 때도 한 번에 한 종류만 이전에 검토한 값으로 복원한다. 정적 검사, 구성 캐시 검사, 빌드·테스트·린트, 문서 검증, 두 빌드 비교와 배포용 APK 대조 테스트를 다시 실행한다.

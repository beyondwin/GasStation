# 빌드 입력 근거

빌드 도구를 교체하거나 서명 전 운영 APK의 재현성을 확인할 때 사용한다. 버전과 해시는 [빌드 입력 정책](../../config/quality/build-inputs.json)에 있다. [검증기](../../scripts/quality/verify_build_inputs.py)가 입력을 확인하고 [Gradle 실행기](../../scripts/quality/build_inputs/run_gradle.sh)가 빌드를 시작한다.

## 보장 범위와 정직한 경계

SHA-256을 대조하면 내려받은 파일이 이전에 검토한 파일과 같은지 확인할 수 있다. 게시자의 신원, 서명 이력, 취약점, 라이선스는 따로 확인해야 한다. Android Studio와 일반 `./gradlew` 명령은 개발에 사용할 수 있지만 릴리스에 필요한 검증 기록은 아래 절차로 만든다.

## 고정 입력 갱신

한 번에 Gradle 래퍼, GitHub Actions, JDK, Android SDK, Maven 의존성 중 한 종류만 바꾼다. 정책 파일을 다시 만들고 바뀐 항목의 공식 출처, 크기, SHA-256과 실행 파일을 대조한다.

- **Gradle**에서 제공하는 체크섬으로 9.6.1 배포 파일과 래퍼 JAR을 확인한다. 배포 URL과 래퍼 설정도 함께 확인한 후 빌드, 테스트, 린트와 구성 캐시 검사를 다시 실행한다.
- **GitHub Actions**는 공식 API로 릴리스 태그의 종류와 최종 커밋을 확인한다. 외부 액션의 `uses`에는 전체 커밋 SHA를 쓴다. 복합 액션은 하위 액션의 `uses`, 매니페스트 해시, 실행 환경까지 확인한다.
- **Linux x64 Temurin**은 컴파일용 `17.0.20+8`과 실행용 `21.0.12.1+1`을 사용한다. 버전별 공식 URL, 바이트 수, SHA-256을 확인하고 압축을 푼 뒤 `release`와 `bin/java`를 대조한다. 보안 업데이트도 정책을 먼저 검토한다.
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

### API 37 플랫폼

정책을 갱신하기 직전에 [Google SDK 목록](https://dl.google.com/android/repository/repository2-3.xml)을 다시 받아 본문 SHA-256과 패키지 목록을 대조한다. `compileSdk=37`이라도 설치 경로에는 소수점이 붙는다. `platforms;android-37`이 목록에 없고 다음 항목이 일치해야 한다.

| 항목 | 검토한 값 |
| --- | --- |
| 패키지 | `platforms;android-37.0`, `Android SDK Platform 37.0`, `channel-0` |
| 버전 | API 37.0, 확장 22, layoutlib 15, 리비전 2 |
| 파일 | `platform-37.0_r02.zip`, 67,281,901바이트 |

Google XML의 SHA-1 값은 출처 기록에만 남긴다. 목록이나 본문이 바뀌면 정책을 다시 검토한다.

### 로컬 Linux SDK

`commandlinetools-linux-15859902_latest.zip`의 크기와 SHA-256, 압축 항목 141개의 목록 해시를 확인한다. 원본에는 `cmdline-tools/source.properties`가 하나 있고 `package.xml`은 없다. 압축을 푼 후에는 아래 조건을 확인한다.

| 파일 | 확인 사항 |
| --- | --- |
| `cmdline-tools/latest/source.properties` | 86바이트, SHA-256, 권한 `0644`, LF 줄바꿈. `Pkg.Revision=22.0`, `Pkg.Path=cmdline-tools;22.0`, `Pkg.Desc=Android SDK Command-line Tools` |
| `package.xml` | `build-tools;36.0.0`, `platforms;android-37.0`, `platform-tools`에만 존재. 상대 경로, 패키지, 용도, 크기, SHA-256, 권한 `0644` |
| 실행 파일 | 명령줄 도구의 `sdkmanager`·`avdmanager`, 빌드 도구의 `aapt2`·`apksigner`·`zipalign`, 플랫폼 도구의 `adb`. 경로, 용도, 크기, SHA-256, 권한 `0755` |

원본 ZIP의 권한 `100755`와 설치 후 권한은 다르다. `cmdline-tools/latest/package.xml`을 임의로 만들거나 복사하지 않는다. 파일이 빠지거나 추가된 경우, 용도가 뒤바뀐 경우, 빌드용 SDK에 에뮬레이터나 시스템 이미지를 설치한 경우에는 실패한다.

### Codecov

업로드는 선택 사항으로 실패해도 빌드를 막지 않는다. 액션의 전체 SHA와 Codecov CLI의 URL·크기·SHA-256을 확인한 뒤 `binary` 입력으로 전달한다. `use_pypi`나 임의 다운로드 도구는 사용하지 않는다. 토큰은 커버리지 작업에서만 쓴다.

## Receipt와 evidence session

검증 기록에는 커밋 SHA, 정책 해시, 래퍼·JDK·액션·SDK 정보, 러너 식별자와 실행 결과를 남긴다. 사용자 절대 경로, 환경 변수 전체와 비밀 값은 제외한다. 중복 JSON 키, 심볼릭 링크, 커밋이나 이벤트 불일치, 미커밋 변경, 중복 결과 경로가 있으면 중단한다.

`build-inputs`는 정적 검사, 구성 캐시 재사용, 두 번의 독립 빌드와 검증 기록 저장이 모두 성공해야 통과한다. `release-assemble`과 `release-publish`는 동일한 커밋 SHA가 이름에 포함된 기록만 사용한다. 최신 파일로 대신하거나 실패를 무시할 수 없다.

정책에서 허용한 검증 세션의 명령은 다음 네 개다. 인수를 덧붙이거나 다른 명령을 추가하지 않는다.

1. `python3 scripts/quality/build_inputs/docs_gradle_validation_bridge.py --check-gradle-tasks`
2. `scripts/agent/verify-room-schemas.sh`
3. `scripts/agent/verify.sh auto`
4. `scripts/agent/verify.sh docs`

실행 순서와 전체 명령은 [검증 매트릭스](../verification-matrix.md)에 있다.

## 전용 로컬 Linux evidence host

macOS arm64에서 Linux x64 검증을 실행할 때는 전용 Colima 프로필 `gasstation-task9-linux-amd64`를 사용한다. VZ aarch64 가상 머신 안에서 Rosetta로 `linux/amd64` Ubuntu 컨테이너를 실행한다. 기본 프로필과 공유 Docker 자원은 건드리지 않는다.

### 자원과 이미지

- 실행 전 `/usr/sbin/sysctl -n hw.logicalcpu hw.physicalcpu hw.memsize`로 논리·물리 CPU가 각각 14개 이상이고 메모리가 51,539,607,552바이트 이상인지 확인한다. 관측값과 최소 사양은 따로 기록한다. 전용 가상 머신에 `--cpus 14 --memory 32`를 지정하고 저장된 값도 대조한다. 데이터 디스크는 120 GiB, 루트 디스크는 40 GiB다.
- Ubuntu OCI 인덱스, `linux/amd64` 매니페스트, 매니페스트의 설정과 압축 루트 파일 시스템 레이어 하나에 대해 각각 다이제스트, 미디어 유형, 크기를 기록한다. 설정은 `OCIManifest.config`에서 읽는다.
- Docker 29.2.1의 containerd 저장소에서 관측한 인덱스 `Id`, 빈 `Architecture`·`Os`·`Config`·`RootFS`, `Size=7112`, `RepoDigests=ubuntu@sha256:…`만으로는 아키텍처를 확인할 수 없다. 전체 인덱스 참조와 `--platform linux/amd64`로 컨테이너를 만들고 `.Image`, `.Config.Image`, `.Platform=linux`를 대조한다. 내부에서 `uname=x86_64`, `dpkg=amd64`, JDK와 SDK의 x64 여부도 확인한다.
- 컨테이너에는 실행 전용 레이블 6개와 상속된 `org.opencontainers.image.version=24.04`만 허용한다. 전용 볼륨은 `gasstation-task9-evidence-work`와 `gasstation-task9-linux-sdk` 두 개다.

### 소스와 실행 기록

실행기에는 변경 사항이 없는 전체 커밋 SHA와 정책만 전달한다. 실행 번호, 경로, 프로필, 컨텍스트, 이미지, 명령과 복구 방식은 실행기가 정한다. 상속한 `GIT_*` 설정을 거부하고 고정한 실행 파일과 최소 환경으로 Git을 실행한다. 전역 설정과 시스템 설정은 읽지 않는다.

현재 `HEAD`가 기준 커밋 `7b8c149c9f792aaf43cc00a94ba671929008979e`의 후손인지 확인한다. 임시 저장소에서 `HEAD`와 해당 기준을 가리키는 `refs/heads/main`만 Git 번들로 내보내 `docker cp`로 전달한다. 호스트 디렉터리를 마운트하거나 원본 브랜치를 바꾸지 않는다. 번들을 만든 뒤 임시 저장소를 제거한다.

각 Docker·Gradle 단계는 실행 직전에 명령 이름과 셸 SHA-256을 `STARTED`로 기록한다. 종료 후에는 종료 코드, 민감한 내용을 가린 통합 로그 크기와 해시, 잘림 여부를 기록한다. 로그는 끝에서 최대 64 KiB까지 보관하고 절대 경로와 비밀 값, 서명된 쿼리는 제외한다. 실패 원인이 사라졌거나 로그가 누락된 경우, 해시·크기·실행 기록이 어긋난 경우, 종료 코드가 0이 아닌 경우 모두 실패한다. 중간에 멈춰도 `failure-package/`에 그때까지의 기록, `FAIL` 판정과 파일 목록을 보존한다.

### 완료 조건

같은 커밋, 정책, 실행 번호로 정적 검사, 구성 캐시 재사용, 검증 세션 네 가지, 독립된 두 APK 비교, 세 번째 배포용 APK 대조, 잘못된 입력 거부 테스트, 정리를 모두 마쳐야 `PASS`다.

Docker 데몬이 실행 중일 때 전용 컨테이너와 볼륨 두 개가 모두 사라졌는지 확인한다. 이어서 실행기가 `colima delete gasstation-task9-linux-amd64 --data --force`로 전용 프로필을 정리하고 프로필, 컨텍스트와 실행 데이터가 남았는지 검사한다. 데몬에 연결할 수 없거나 자원 소유자가 불분명하면 통과할 수 없다.

Gradle 규칙 테스트는 `maxParallelForks=5`로 총 90건을 실행한다. 테스트를 별도 실행으로 나누거나 건너뛰거나 재시도하지 않는다. 전체 제한 시간은 50분이고 일반 테스트와 내부 TestKit 테스트는 15분이다. TestKit 환경은 필요한 의존성 캐시만 공유한다.

`build/reports/build-inputs/local-linux-host.json`과 `local-linux-evidence-package.json`은 이 로컬 에뮬레이션 환경에서 얻은 결과다. GitHub와 기기 검사는 별도로 실행하기 전까지 `NOT RUN`이다.

## 문서 Gradle bridge

문서 검증에서 Gradle은 `scripts/quality/build_inputs/docs_gradle_validation_bridge.py`만 실행한다. 이 스크립트는 `scripts/docs/validate.py`의 `validate_repository(root: pathlib.Path, *, discovered_gradle_tasks: frozenset[str] | None) -> list[str]`를 호출한다. 검증기를 직접 실행하면 로컬 진단 결과만 남는다.

스크립트는 `scripts/docs/extensions/`를 저장소 상대 경로순으로 한 번씩 읽고 실제 실행한 `scripts/docs/**/*.py`를 기록한다. 테스트·캐시·바이트코드는 제외한다. `scripts/quality/**` 등 문서 폴더 밖의 저장소 Python 코드는 가져올 수 없다.

일반 실행과 전용 스크립트가 읽는 소스와 확장 목록은 같아야 한다. 문서 검증 로직은 기존 검증기와 문서 전용 확장·도우미에서 수정한다. 연결 스크립트, 검증기 경로와 함수 형식, 허용 경로 또는 고정 해시를 바꾸려면 빌드 입력 정책부터 검토한다.

## Unsigned prod release 재현성과 release binding

1. 같은 커밋을 두 작업 디렉터리에 준비하고 각각 Gradle 사용자 홈, 프로젝트·Kotlin 캐시를 분리한다. 빌드 캐시와 구성 캐시를 끄고 `:app:assembleProdRelease`를 각 디렉터리에서 새로 실행한다.
2. 서명 전 운영 APK가 각각 하나씩 생성됐는지 확인한다. 파일을 가공하지 않고 크기와 SHA-256을 대조한다. 커밋 SHA, 정책 해시, 파일명, 상대 경로와 두 파일의 크기·해시를 함께 기록한다.
3. `release-assemble`과 `release-publish`는 업로드와 발행 직전에 이 기록으로 APK의 서명 여부, 크기와 해시를 다시 검사한다. 다르면 발행을 멈추고 두 빌드의 로그, JDK·SDK 기록과 ZIP 항목별 메타데이터를 비교한다. 검증 기록은 공개 파일에 포함하지 않는다.

이 결과는 같은 호스트에서 작업 디렉터리를 바꿔 빌드한 경우에만 적용한다. 데모 디버그 APK, 서명된 APK와 다른 운영체제·러너에서의 재현성은 별도 검사 대상이다.

되돌릴 때도 한 번에 한 종류만 이전에 검토한 값으로 복원한다. 정적 검사, 구성 캐시 검사, 빌드·테스트·린트, 문서 검증, 두 빌드 비교와 배포용 APK 대조 테스트를 다시 실행한다.

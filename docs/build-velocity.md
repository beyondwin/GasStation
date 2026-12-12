# 빌드 속도

[gradle.properties](../gradle.properties)에서 병렬 실행, 빌드 캐시, 구성 캐시를 기본으로 켠다. CI에서 APK의 재현성을 검사할 때는 두 빌드가 결과물을 공유하지 않도록 캐시를 끈다.

## 로컬 시간 스냅샷

2026년 5월 31일에 개발자 PC에서 Java 17로 측정했다. `real`은 실제 경과 시간이고 `user`와 `sys`는 각각 사용자 모드와 커널 모드의 CPU 시간이다.

| 실행 | 결과 | real | user | sys |
| --- | --- | ---: | ---: | ---: |
| 빠른 로컬 검사 | PASS | 14.22 s | 0.85 s | 0.10 s |
| `:app:assembleProdRelease` | PASS | 28.08 s | 0.83 s | 0.10 s |

## Convention Quality-Gate Timing Snapshot

`12e619b8`에서 Gradle 규칙 테스트 52개 묶음, 총 90건을 로컬에서 실행했다. 11분 46초가 걸렸고 실패·오류·건너뛴 테스트는 없었다. 당시 코드 리뷰와 명세 검토도 통과했다.

`4173dd05`에서 제한 시간을 35분으로 늘렸다. 이후 GitHub Actions의 `main` 빌드에서 기존 27분과 35분 모두 같은 테스트를 끝내기에 부족해 50분으로 조정했다. 개별 TestKit 빌드 안의 테스트에는 15분을 허용한다.

같은 `4173dd05`의 Linux 검증은 사전 점검에서 상속된 `SSH_AUTH_SOCK`을 발견해 0.602362792초 만에 종료 코드 2로 멈췄다. 테스트를 시작하지 못해 실행 횟수는 0회, 시간은 `NOT_MEASURED`로 기록했다. 같은 코드로 재시도하지 않았다. 실행 조건은 [검증 매트릭스](verification-matrix.md#build-input-provenance와-unsigned-release-재현성)에 있다.

## 결정

- `org.gradle.parallel=true`와 `org.gradle.caching=true`를 유지한다. 병렬 실행과 캐시를 켠 상태에서 로컬 검사와 릴리스 빌드가 모두 통과했다.
- `org.gradle.configuration-cache=true`는 [필수 검사](verification-matrix.md)가 모두 통과하는 동안 유지한다. 특정 작업에서만 문제가 생기면 해당 명령에 `--no-configuration-cache`를 붙여 원인을 좁힌다.

## CI 해석

[Android CI](../.github/workflows/android.yml)의 `assemble`은 러너의 메모리 사용량이 한꺼번에 늘지 않도록 데모 디버그, 운영 디버그, 벤치마크 빌드를 따로 실행한다.

PR에서도 `build-inputs`가 `:app:assembleProdRelease`를 두 번 실행한다. `main`과 `v*` 태그에서는 `release-assemble`이 검증된 APK를 받아 실행 기록과 대조한다. 작업별 범위는 [검증 매트릭스](verification-matrix.md#ci-연결), 원격 활성 여부는 [CI 운영 상태](deployment.md#ci-운영-상태)에서 확인한다.

## Mutation cost boundary

빠른 검사와 `auto`에는 변이 테스트가 포함되지 않는다. 별도 실행기인 `scripts/quality/run_pitest.sh`가 대상 모듈을 고르고 선택 근거를 기록한다. `verifyPitestConfiguration`을 거친 다음, 모듈은 하나씩, PIT는 프로세스당 두 스레드로 실행한다. CI의 제한 시간은 60분이다.

실행기는 구성 캐시를 사용하고 빌드 캐시를 끈다. `--rerun-tasks`로 매번 새로 실행하며 이전 변이 기록 재사용, 작업 제외, 모의 실행, 자동 재시도는 허용하지 않는다. 구성 캐시를 따로 검증할 때는 첫 실행에서 저장하고 두 번째 실행에서 재사용해야 한다.

Gradle 규칙을 검사하는 바깥쪽 TestKit 작업은 실행 기록에 따라 테스트를 다섯 그룹으로 나눈다. 리스너와 작업 배분 정보를 직렬화할 수 없어 구성 캐시를 끈다. GitHub의 `ubuntu-24.04` 이미지가 바뀌면 PIT를 시작하기 전에 중단될 수 있다. 이때는 [러너 이미지 검토 절차](deployment.md#merge-후-tag)를 따른다.

## Build-input cost boundary

각 CI 작업은 지정한 버전의 `setup-gradle`과 기본 캐시 제공자를 사용하되 `GRADLE_USER_HOME`을 따로 만든다. 구성 캐시의 저장·재사용은 한 작업 안에서 두 번 실행해 확인한다.

APK 재현성을 검사할 때는 작업 디렉터리마다 Gradle 사용자 홈, 프로젝트 캐시, Kotlin 캐시를 분리하고 빌드 캐시와 구성 캐시를 모두 끈다. 실행 조건과 실패 원인별 조치는 [빌드 입력과 재현성](runbooks/build-input-provenance.md)에 있다.

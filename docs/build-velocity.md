# 빌드 속도

[gradle.properties](../gradle.properties)에서 병렬 실행, 빌드 캐시, 구성 캐시를 기본으로 켠다. CI에서 APK의 재현성을 검사할 때는 두 빌드가 결과물을 공유하지 않도록 캐시를 끈다.

## 로컬 시간 스냅샷

2026년 5월 31일에 개발자 PC에서 Java 17로 측정했다. `real`은 실제 경과 시간이고 `user`와 `sys`는 각각 사용자 모드와 커널 모드의 CPU 시간이다.

| 실행 | 결과 | real | user | sys |
| --- | --- | ---: | ---: | ---: |
| 빠른 로컬 검사 | PASS | 14.22 s | 0.85 s | 0.10 s |
| `:app:assembleProdRelease` | PASS | 28.08 s | 0.83 s | 0.10 s |

## Convention Quality-Gate Timing Snapshot

`9ab00df8`에서 Gradle 규칙 테스트 52개 묶음, 총 90건을 로컬에서 실행했다. 11분 46초가 걸렸고 실패·오류·건너뛴 테스트는 없었다. 당시 코드 리뷰와 명세 검토도 통과했다.

`067ed993`에서 제한 시간을 35분으로 늘렸다. 이후 GitHub Actions의 `main` 빌드에서 기존 27분과 35분 모두 같은 테스트를 끝내기에 부족해 50분으로 조정했다. 2026년 12월 19일에는 같은 빌드 규칙이 한 번은 39분 43초에 통과하고 다음에는 50분을 넘겨 75분으로 늘렸다. 개별 TestKit 빌드 안의 테스트에는 15분을 허용한다.

같은 `067ed993`의 Linux 검증은 사전 점검에서 상속된 `SSH_AUTH_SOCK`을 발견해 0.602362792초 만에 종료 코드 2로 멈췄다. 테스트를 시작하지 못해 실행 횟수는 0회, 시간은 `NOT_MEASURED`로 기록했다. 같은 코드로 재시도하지 않았다.

## 결정

- `org.gradle.parallel=true`와 `org.gradle.caching=true`를 유지한다. 병렬 실행과 캐시를 켠 상태에서 로컬 검사와 릴리스 빌드가 모두 통과했다.
- `org.gradle.configuration-cache=true`는 [필수 검사](verification-matrix.md)가 모두 통과하는 동안 유지한다. 특정 작업에서만 문제가 생기면 해당 명령에 `--no-configuration-cache`를 붙여 원인을 좁힌다.

## CI 해석

[Android CI](../.github/workflows/android.yml)의 `assemble`은 러너의 메모리 사용량이 한꺼번에 늘지 않도록 데모 디버그, 운영 디버그, 벤치마크 빌드를 따로 실행한다.

12월 정리 전 `main`에서 `static-analysis` 41분 중 37분을 Gradle 규칙 테스트가 썼다. 이 테스트와 재현 빌드를 별도 작업으로 나눠 일반 PR에서는 건너뛴다. `coverage`가 모든 단위 테스트를 실행하므로 `unit-tests` 작업은 없앴다. 2026년 12월 19일 `v1.6.1`의 `main` CI는 59분 걸렸고 그중 53분을 규칙 테스트가 썼다.

같은 날 규칙 테스트를 러너 세 대로 나눴다. [PR #47](https://github.com/beyondwin/GasStation/pull/47)의 CI에서 세 묶음은 18.8분, 14.8분, 17.0분 걸렸고, 결과를 합치면 52개 클래스, 90개 테스트가 빠짐없이 통과했다. `build-inputs`도 13~17분 걸리므로 묶음을 더 늘려도 전체 시간은 크게 줄지 않는다. `main`을 통과한 커밋에 태그를 붙이면 규칙 테스트 결과를 Gradle 빌드 캐시에서 가져온다. 한 대로 실행하던 `v1.6.1` 태그에서는 36초 만에 끝났다. 캐시가 없으면 태그에서도 다시 실행한다. 작업마다 캐시를 경로로 구분하므로 묶음별로 Gradle 사용자 홈을 따로 둔다.

`main`과 `v*` 태그에서는 `release-assemble`이 검증된 APK를 받아 실행 기록과 대조한다. 작업별 범위는 [배포](deployment.md#경계), 원격 활성 여부는 [CI 운영 상태](deployment.md#ci-운영-상태)에서 확인한다.

## 변이 테스트 비용

`auto`에는 변이 테스트가 들어 있지 않다. [`run_pitest.sh`](runbooks/quality-baselines.md#변이-테스트)가 모듈을 하나씩, PIT는 스레드 두 개로 실행한다. 빌드 캐시를 끄고 매번 새로 실행한다. CI의 제한 시간은 60분이다.

## Build-input cost boundary

각 CI 작업은 지정한 버전의 `setup-gradle`과 기본 캐시 제공자를 사용하되 `GRADLE_USER_HOME`을 따로 만든다. 구성 캐시의 저장·재사용은 한 작업 안에서 두 번 실행해 확인한다.

Gradle 플러그인 저장소나 배포 서버가 응답하지 않으면 작업 전체가 실패한다. [실행기](../scripts/quality/build_inputs/run_gradle.sh)는 파일을 내려받지 못했을 때만 10초, 30초 뒤에 다시 실행한다. 컴파일이나 테스트 실패는 다시 실행하지 않는다.

캐시는 Gradle 사용자 홈 경로로 찾는다. 작업을 재실행해도 같은 경로를 쓰므로 재실행에서 저장한 캐시를 태그에서도 쓴다. 한 번 저장한 캐시는 덮어쓸 수 없어 실패한 작업은 저장하지 않는다.

APK 재현성을 검사할 때는 작업 디렉터리마다 Gradle 사용자 홈, 프로젝트 캐시, Kotlin 캐시를 분리하고 빌드 캐시와 구성 캐시를 모두 끈다. 실행 조건과 실패 원인별 조치는 [빌드 입력과 재현성](runbooks/build-input-provenance.md)에 있다.

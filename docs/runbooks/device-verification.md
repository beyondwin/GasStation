# Android 기기 검증

API 24·28·36 에뮬레이터에서 데모 앱과 Room 마이그레이션을 검사한다. API 36에서는 Geocoder 콜백도 확인한다. 로컬에서 앱만 점검할 때는 [연결 기기 테스트](#로컬-연결-기기에서-개발-테스트)를 사용한다.

## 지원 호스트와 사전 조건

`scripts/quality/device/verify_host.sh`가 실행 전에 Linux x86_64, JDK 21, Android SDK 명령줄 도구, `platform-tools`, 에뮬레이터, KVM 읽기·쓰기 권한과 디스크 여유를 확인한다. macOS arm64, KVM이 없는 호스트, `emulator-5554`가 이미 사용 중인 호스트에서는 정규 검사를 실행하지 않는다.

[기기 검증 워크플로](../../.github/workflows/device-evidence.yml)의 PR 검사 대상에는 `app`, `core`, `data`, `domain`, `feature`, `build-logic`, 데모 데이터와 Gradle·환경 설정·기기 도구가 포함된다. 필수 경로가 빠지거나 제외 패턴이 있으면 사전 검사에서 실패한다. GitHub 러너에서는 `/dev/kvm` 소유자를 실행 계정의 UID와 GID에 맞추고 권한을 `660`으로 설정한 뒤 읽기와 쓰기를 확인한다.

## 닫힌 lane 매트릭스

[기기 정책](../../config/quality/device-evidence-policy.json)은 아래 네 가지 조합만 허용한다. API 24는 `system-images;android-24;google_apis;x86_64`를 설치한다. API 28과 36은 Gradle Managed Device(GMD)가 관리한다. 모든 조합에서 건너뛴 테스트는 0건이어야 한다.

| 실행 이름 | 기기와 이미지 | 정확한 Gradle 작업 | 필수 테스트 | 역할 |
| --- | --- | --- | ---: | --- |
| `api28-pr-smoke` | GMD `gasstationPixel2Api28`, Pixel 2, API 28 AOSP | `:app:gasstationPixel2Api28DemoDebugAndroidTest` + `com.gasstation.test.DevicePrSmoke` 필터 | 앱 5 | PR 결과 보고 |
| `api24-scheduled` | connected AVD `gasstation_api24`, Pixel 2, API 24 Google APIs x86_64, `emulator-5554` | `:app:connectedDemoDebugAndroidTest`, `:core:database:connectedDebugAndroidTest` | 앱 10 + Room 7 | 정기·수동 진단 |
| `api28-scheduled` | GMD `gasstationPixel2Api28`, Pixel 2, API 28 AOSP | `:app:gasstationPixel2Api28DemoDebugAndroidTest`, `:core:database:gasstationPixel2Api28DebugAndroidTest` | 앱 10 + Room 7 | 정기·수동 진단 |
| `api36-scheduled` | GMD `gasstationPixel2Api36`, Pixel 2, API 36 Google | `:app:gasstationPixel2Api36DemoDebugAndroidTest`, `:core:database:gasstationPixel2Api36DebugAndroidTest`, `:core:location:gasstationPixel2Api36DebugAndroidTest` | 앱 10 + Room 7 + Geocoder 1 | 정기·수동 진단 |

각 Gradle 작업은 소프트웨어 GPU와 작업자 하나로 한 번만 실행한다. `--no-parallel`, `--rerun-tasks`, 구성 캐시를 사용하고 경고가 나면 실패로 처리한다. 테스트를 여러 기기에 나눠 실행하거나 자동 재시도하지 않는다.

## 정규 실행 명령

지원 호스트에서 미커밋 변경이 없는지, 실행을 요청한 커밋 SHA와 실행 ID가 있는지 확인한다.

<!-- command-owner: verification.device -->

```bash
scripts/quality/device/run_gmd_lane.sh --lane api28-pr-smoke
scripts/quality/device/run_api24_avd.sh --lane api24-scheduled
scripts/quality/device/run_gmd_lane.sh --lane api28-scheduled
scripts/quality/device/run_gmd_lane.sh --lane api36-scheduled
```

API 24는 전용 `ANDROID_AVD_HOME`을 만들고 `emulator-5554`의 부팅 상태, API, 빌드 지문, ABI를 확인한다. 앱과 Room 작업은 각각 시간 제한을 둔다. 준비 도중 실패해도 해당 실행에서 만든 디렉터리는 정리한다. 로그 수집과 에뮬레이터 종료, 완료 기록까지 성공해야 한다. GMD는 각 Gradle 작업의 제한 시간에 준비, 부팅, 종료를 포함한다.

| 구간 | 제한 시간 |
| --- | --- |
| API 24 사전 점검 | 총 17분. 준비 30초, 호스트 확인 30초, SDK·AVD 설치 660초, 부팅과 adb 기록 수집 300초 |
| API 28·36 사전 점검 | 준비 30초, 호스트 확인 150초 |
| 워크플로 공통 | 소스·Java·Gradle·KVM 준비 8분, 업로드 3분, 요약 1분, 실행별 예비 시간 9·10·14분 |

결과 수집, 정리, 완료 기록, 검증, 종료 기록에는 정책의 `phaseSeconds`와 GNU `timeout`을 적용한다. 부팅·종료 확인은 같은 에뮬레이터의 상태만 반복 조회한다. 시간 초과, 캐시된 작업, `UP-TO-DATE`, 필수 테스트 누락, 플랫폼 오류, 정리 실패는 모두 실패로 처리한다.

## receipt와 artifact

실행 기록은 `build/device-evidence/<lane>/<run-id>-<attempt>/`에 모인다. 실패 원인을 찾을 때는 다음 순서로 확인한다.

1. `terminal.json` 또는 `verification.json`에서 실패한 단계를 찾는다. `attempt.json`과 `completion.json`에서 커밋, 도구 해시, 실행 명령과 필터, 기기 정보, JUnit 테스트별 결과, 파일 해시와 정리 상태를 대조한다.
2. `raw/commands.json`, `logs/gradle-*.log`, JUnit XML, logcat과 UTP 기록을 확인한다. 앱 UI 테스트가 실패하면 Platform Test Storage를 통해 `failure-<attempt>-<class>-<method>-api<level>.png/.txt` 두 파일이 호스트에 도착해야 한다. API 28에서는 실패를 의도적으로 일으킨 결과와 복구 후 성공 기록이 모두 있어야 전송 경로를 검증할 수 있다.
3. 테스트 자체가 실패해도 JUnit, 화면, 진단 파일을 모두 수집했다면 `verification.json`에 `FAIL`을 남긴다. 파일 누락이나 불일치는 별도 수집 오류다.

실행 전에는 이전 결과와 APK 폴더를 비우되 이전 실행 기록은 덮어쓰지 않는다. 각 작업의 Gradle 로그, JUnit, HTML, APK와 테스트 APK, 원본 기록을 정책에 지정한 경로에서 확인한다. 빈 파일, 잘못된 JSON·XML·HTML, ZIP과 PNG 형식 오류는 허용하지 않는다. 원본 JSON·텍스트와 로그는 UTF-8로 읽기 전에 크기를 검사한다.

### 기기 정보와 종료 확인

- GMD는 기기에서 직접 작성한 JSON을 AGP와 UTP로 가져와 작업마다 `raw/gmd-task-<index>.json`으로 합친다. API, 프로필, 이미지, 패키지, 일련번호, ABI, 빌드 지문, 언어 설정, 권한 관리 앱 버전이 빠지거나 작업마다 다르면 실패한다. 중복 기록도 허용하지 않는다.
- API 24는 `raw/adb-devices.txt`, `getprop.txt`, AVD 설정과 권한 관리 앱 정보를 다시 읽는다. 연결을 승인한 x86_64 기기 `emulator-5554` 한 대만 있어야 한다. 실패 화면과 진단 파일은 저장하지만 GMD 전용 JSON은 만들지 않는다.
- GMD는 실행 전후의 PID, 실행 파일, AVD 이름을 기록한다. Gradle 데몬은 재사용하지 않는다. 종료 직전에 `/proc/<pid>/environ`의 실행별 식별자와 AVD 이름, 프로세스 정보가 다시 일치하는지 확인한다. 기존 에뮬레이터나 다른 실행에서 만든 프로세스는 종료하지 않는다.
- GMD는 `raw/gmd-teardown.json`에서 작업 종료와 최종 adb 연결을 확인한다. API 24는 `raw/teardown.json`에서 에뮬레이터·logcat 종료, PID·일련번호 해제, 5554·5555 포트와 AVD 삭제를 확인한다. 기록이 빠지거나 정리가 끝나지 않으면 통과할 수 없다.

### 결과 보관

워크플로는 실행 기록과 모듈별 `build/outputs/androidTest-results/{managedDevice,connected}`, `build/reports/androidTests/{managedDevice,connected}`, 정책에서 허용한 APK 폴더를 함께 올린다. PR 파일 `device-api28-pr-<run-id>-<attempt>`는 14일, 예약 실행 파일은 30일 보관한다. 업로드할 파일이 없으면 실패한다. KVM 점검, 검사와 업로드 결과, 파일 ID·URL·압축 파일 해시는 작업 요약에서 확인한다. 개별 파일 해시는 `completion.json`에 있다.

## 판정, 승격, 격리

| 상태 | 판정 기준 |
| --- | --- |
| `PASS` | 해당 커밋의 모든 필수 테스트가 실패·오류·건너뜀 없이 끝나고 기기 정보, 실행 기록, 해시, 정리 검사가 모두 통과했다. |
| `FAIL` | 실행 중 한 가지 이상 기준을 충족하지 못했다. |
| `QUARANTINED` | 격리 중인 테스트가 있어 통과로 처리할 수 없다. |
| `NOT RUN` | 지원 환경에서 검사를 실행하지 않았다. |

PR 검사만 작업 단위에서 `continue-on-error: true`를 사용한다. 워크플로 전체가 성공해도 작업별 결과와 해당 커밋의 `verification.json`을 확인한다. 정기·수동 검사에서 실패하면 해당 작업은 실패로 표시한다. 기기 검사는 `release-publish`의 필수 조건에 포함되지 않는다.

PR 필수 검사로 바꾸려면 마지막 정책·선택자·워크플로·테스트 변경 이후 주간 전체 검사를 3회 연속 통과하고 서로 다른 PR 세 건에서도 통과해야 한다. 모든 기록이 남아 있고 격리, 건너뜀, 재시도, 결과 폐기가 없어야 한다. 변경은 커밋 SHA와 실행·파일 ID를 명시한 별도 리뷰 커밋으로 진행한다.

격리할 때는 `config/quality/device-evidence-quarantine.json`에 테스트 하나의 전체 이름, 담당자, 이슈, 사유, 시작일과 만료일을 적는다. 기간은 최대 7일이다. 클래스·API 단위 일괄 격리, 와일드카드, `@Ignore`, 목록 삭제, `|| true`는 허용하지 않는다. 필수 테스트 목록은 유지하고 격리 기간에는 `QUARANTINED`로 표시한다.

## 현재 runtime 증거와 한계

- 2026년 8월 21일에는 macOS arm64에서 파서와 TestKit, 컴파일만 검사했다. Linux x86_64와 KVM이 필요한 네 가지 정규 검사 및 API 28 실패 파일 전송은 `NOT RUN`, GitHub 실행은 `HOSTED NOT RUN`이었다.
- 2026년 10월 28일에는 격리한 API 37 에뮬레이터(arm64-v8a, 16 KiB)에서 앱 10건(`1d80239`), Room 이전 7건과 위치 1건(`213d4fa`)을 실행했다. 모두 실패·오류·건너뜀 없이 통과했다. 두 커밋 사이에는 테스트와 테스트 전략 문서만 바뀌었다.
- [화면 개편 검증](../history/drive/PROGRESS.md)에서도 API 37에서 앱 10건, Room 7건, 위치 1건이 통과했다. 지도 실행은 테스트용 구현으로 목적지 전달을 확인했다. [개편 당시 기록](https://github.com/beyondwin/GasStation/tree/drive-design-archive/docs/design-assets/drive/evidence/walkthrough)에는 시스템 권한 창과 지도 앱이 없을 때의 동작도 포함한다. [최신 데모 촬영본](../../web/demo/reports/index.html)은 API 37에서 주유량 변경, 관심 정렬과 해제 취소 과정을 보여 준다.

두 로컬 실행은 API 24·28·36 정규 검사와 별도로 기록한다. 에뮬레이터 이미지와 SDK는 바뀔 수 있다. 제조사별 권한 창, 운영 서버의 가격이나 실제 주소 품질, 실기기 성능은 각 환경에서 따로 확인해야 한다.

## 로컬 연결 기기에서 개발 테스트

```bash
ANDROID_SERIAL=<connected-serial> ./gradlew :app:connectedDemoDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceLane=local-connected \
  -Pandroid.testInstrumentationRunnerArguments.deviceEvidenceAttemptId=local-manual \
  --warning-mode fail
```

실행 ID는 `local-`로 시작하고 ASCII 영문, 숫자, 점, 밑줄, 하이픈만 써서 80자 이내로 짓는다. 테스트 하나만 실행하려면 `-Pandroid.testInstrumentationRunnerArguments.class=<클래스 전체 이름>`을 더한다.

| 확인할 것 | Gradle 작업 | 클래스 |
| --- | --- | --- |
| 위치 권한 안내와 허용·거부 | `:app:connectedDemoDebugAndroidTest` | `com.gasstation.DemoPermissionFlowTest` |
| 설정 공유, 관심 저장, 지도 요청 | `:app:connectedDemoDebugAndroidTest` | `com.gasstation.StationPortfolioFlowTest` |
| Room 마이그레이션 | `:core:database:connectedDebugAndroidTest` | 전체 |
| 주소 변환(API 33 이상) | `:core:location:connectedDebugAndroidTest` | `com.gasstation.core.location.AndroidAddressResolverDeviceTest` |

선택한 기기의 앱·DB·위치 테스트 결과는 JUnit에 남는다. 데모 지도 테스트는 예시 주유소 안내가 닫힌 뒤 실제 주유소를 눌러 선택한 지도 제공자가 테스트 실행기에 한 번 전달되는지 확인한다. 이 방식은 GMD 기기 기록을 생성하지 않으며 정규 검사 판정에서는 제외한다.

### 위치 권한

처음 들어오면 [앱의 위치 안내](../../web/demo/evidence/current/permission.webp)가 보이고 요청 버튼을 눌러야 [Android 권한 창](../design/images/permission-dialog.webp)이 열린다. 거부하면 안내가 남고 허용하면 데모 목록이 보인다. 사용자가 나중에 권한을 취소한 상황은 정확한 위치와 대략적인 위치를 모두 취소하고 앱을 강제 종료한 뒤 다시 열어 확인한다. 위치 서비스가 꺼졌을 때는 권한 거부와 다른 안내가 나와야 한다.

### 지도 앱 실행

데모 테스트는 지도 요청만 기록한다. 실제 목적지 화면을 보려면 티맵이 설치됐는지 확인한다.

```bash
"$ANDROID_HOME/platform-tools/adb" -s <connected-serial> shell pm list packages com.skt.tmap.ku
```

없으면 설치하지 않고 목적지 화면은 확인하지 못했다고 적는다. 지도 앱이 없을 때 Play 스토어 앱, 웹 스토어로 이어지는 순서는 단위 테스트가 검사한다.

### 런처와 시작 화면

아이콘이나 시작 화면을 바꿨다면 API 30과 37에서 앱을 완전히 종료한 뒤 애니메이션 배율을 기본값과 0배로 바꿔 가며 녹화한다.

1. 시작 화면에 앱 아이콘과 같은 물방울과 한글 로고가 보인다.
2. 기본 배율에서는 180ms 동안 사라지고, 애니메이션을 끄면 잔상 없이 바로 사라진다.
3. [API 24](../design/images/launcher-api24.webp)와 [API 30·37](../design/images/launcher-api30-37.webp)의 런처에서 아이콘이 중앙에 있고, 단색 테마에서도 화살표가 잘리지 않는다.

시작 시간은 같은 부팅 상태의 에뮬레이터에서 변경 전후를 10회씩 잰다. `startupToFirstContent`의 첫 표시나 전체 표시 중앙값이 10% 넘게 느려지면 실패다.

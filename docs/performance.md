# 성능

앱 시작 시간과 스크롤 성능은 같은 데이터를 반복해서 불러올 수 있는 `demoBenchmark`로 측정한다. `prod`에서는 기기 위치와 네트워크, 서버 응답 시간이 매번 달라진다.

실기기 측정은 2026년 12월 12일과 개편 전인 5월 18일의 기록을 구분한다. [화면 개편 전후 비교](design-assets/drive/PROGRESS.md)에는 API 37 에뮬레이터를 사용했다.

## 핵심 흐름

[StationListBenchmark](../benchmark/src/main/kotlin/com/gasstation/benchmark/StationListBenchmark.kt)는 앱 시작을 10회, 나머지 동작은 각각 5회 측정한다.

| 동작 | 측정 구간 | 지표 |
| --- | --- | --- |
| 앱 시작 | 프로세스가 없는 상태에서 앱을 열어 첫 화면과 주변 목록을 표시할 때까지 | `StartupTimingMetric` |
| 목록 스크롤 | 주변 목록을 위로 쓸어 올리는 동안 | `FrameTimingMetric` |
| 새로고침 | 새로고침을 누르고 목록을 다시 표시할 때까지 | `FrameTimingMetric` |
| 관심 탭 열기 | 주유소 한 곳을 저장하고 관심 목록에서 확인할 때까지 | `FrameTimingMetric` |

관심 탭은 측정 전에 매번 앱 프로세스를 종료한다. 홈 화면에서 앱으로 돌아오면 이전 탭이 그대로 열리기 때문이다. 데모 앱을 새로 시작하면 관심 목록이 비어 있어 매번 같은 조건에서 측정할 수 있다.

## 최근 물리 기기 측정

2026년 12월 12일 Samsung Galaxy S20+ 5G(`SM-G986N`, Android 13, API 33)에서 `demoBenchmark`를 무선 ADB로 측정했다. 컴파일 모드는 `verify`이며 CPU 클록은 고정하지 않았다. 네 시나리오와 베이스라인 프로필 수집, 새로고침 완료 상태 검사를 포함한 6건이 모두 통과했다.

콜드 시작 10회의 중앙값은 첫 표시 **294.731ms**, 전체 표시 **486.174ms**다. 나머지 동작은 각각 5회 실행했다. 아래 값은 프레임당 밀리초다.

| 동작 | 프레임 수 | CPU p50 | CPU p95 | 표시 기한 초과 p95 |
| --- | ---: | ---: | ---: | ---: |
| 목록 스크롤 | 238 | 4.472 | 7.996 | +0.845 |
| 새로고침 | 86 | 3.957 | 8.577 | +5.460 |
| 관심 탭 열기 | 136 | 3.324 | 7.950 | +3.916 |

세 동작 모두 일부 프레임이 표시 기한을 넘겼다. 특히 새로고침의 초과 시간이 길었다. 이전 측정과는 연결 방식과 새로고침 완료 판정이 달라 개선율을 계산하지 않았다. 측정 이후 관심 지도 명령을 별도 함수로 분리했으며 해당 변경은 단위 테스트로 확인했다.

원본은 `benchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/SM-G986N - 13/` 아래 `com.gasstation.benchmark-benchmarkData.json`과 `*.perfetto-trace` 25개다. JSON의 SHA-256은 `07545acecd06f54118a454278590b4c2ca9b011f979d6450666503eb81078982`다.

## 2026년 5월 18일 개편 전 측정

| 항목 | 측정 조건 |
| --- | --- |
| 기기 | Samsung Galaxy S20+ 5G (`SM-G986N`) |
| 운영체제 | Android 13, API 33, 빌드 `TP1A.220624.014` |
| 하드웨어 | CPU 8코어, 최대 2.84 GHz, 클록 미고정, RAM 11.1 GB |
| 빌드 | `demoBenchmark` (`isDebuggable=false`, `isProfileable=true`, R8 `isMinifyEnabled=true`) |
| 컴파일 모드 | `verify`, 베이스라인 프로필 미설치 |
| 측정일 | 2026-05-18 (한국 시간) |

당시 원본 파일 경로는 `benchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/SM-G986N - 13/com.gasstation.benchmark-benchmarkData.json`이다.

### 결과

| 동작 | 지표 | p50 | p95 | 반복 | 표본 |
| --- | --- | --- | --- | ---: | ---: |
| 앱 시작 | `timeToInitialDisplayMs` | 347 ms | 393 ms | 10 | 10 |
| 앱 시작 | `timeToFullDisplayMs` | 546 ms | 622 ms | 10 | 10 |
| 목록 스크롤 | `frameDurationCpuMs` | 3.84 ms/frame | 6.83 ms/frame | 5 | 225 |
| 목록 스크롤 | `frameOverrunMs` | -3.50 ms/frame | -0.48 ms/frame | 5 | 225 |
| 새로고침 | `frameDurationCpuMs` | 3.83 ms/frame | 6.05 ms/frame | 5 | 185 |
| 새로고침 | `frameOverrunMs` | -3.42 ms/frame | -1.15 ms/frame | 5 | 185 |

## Baseline profile 흐름

`BaselineProfileGenerator.collectHeroJourney`는 앱을 열고 첫 목록이 보이면 새로고침과 스크롤을 한 뒤, 한 곳을 저장해 관심 탭을 연다.

관심 탭 진입에 사용하는 표시는 순서대로 `station-list-watch-toggle`, `bottom-nav-watchlist`, `watchlist-card`다. 이 세 `testTag`는 리소스 ID로 노출된다. [벤치마크 코드](../benchmark/src/main/kotlin/com/gasstation/benchmark/GasStationBenchmarkActions.kt)는 활성화된 새로고침 버튼의 `station-refresh-N-success`에서 완료 번호를 읽는다. 누른 뒤 바로 완료되더라도 다음 번호의 성공과 목록 표시를 모두 확인한다. 실패 상태나 시간 초과는 측정 실패로 처리한다. 각 대기 시간은 최대 20초다.

콜드 시작 추적에서 `DemoSeedStartupHook` 구간은 데모 데이터 초기화에 걸린 시간이다. 첫 화면 전체 표시에 걸린 시간과 구분한다.

## 명령

실기기를 연결하고 `<device serial>`을 해당 기기의 일련번호로 바꾼다.

<!-- command-owner: performance.hero -->

```bash
./gradlew :app:assembleDemoBenchmark :benchmark:assembleBenchmark
ANDROID_SERIAL=<device serial> ./gradlew :app:installDemoBenchmark :benchmark:connectedBenchmarkAndroidTest
```

`benchmark`는 릴리스 설정을 기반으로 코드를 축소하고 디버그 키로 서명한다. 테스트가 `com.gasstation.demo/com.gasstation.MainActivity`를 직접 실행하므로 앱을 먼저 설치한다.

측정이 끝나면 새로 생성된 JSON을 찾는다.

```bash
find benchmark/build/outputs/connected_android_test_additional_output -name '*benchmarkData.json' -print
```

## 결과 읽기

- `timeToInitialDisplayMs`는 첫 프레임이 보일 때까지, `timeToFullDisplayMs`는 앱이 `reportFullyDrawn()`으로 첫 콘텐츠 표시를 알릴 때까지 걸린 시간이다.
- `frameDurationCpuMs`는 한 프레임을 만드는 데 쓴 CPU 시간이다. `frameOverrunMs`가 양수면 표시 기한을 넘겼고 음수면 그만큼 여유가 있었다. 5월 측정에서는 스크롤과 새로고침 모두 p95에서 여유가 있었다.
- p50은 중앙값이다. p95를 함께 보면 유난히 오래 걸리는 구간을 찾는 데 도움이 된다. 원인은 해당 구간의 Perfetto 트레이스에서 확인한다. 트레이스 원본은 로컬에 보관한다.

## 한계

- 5월 표에서는 `openWatchlistFrameTiming`의 실기기 JSON과 트레이스가 없어 해당 항목을 제외했다. 결과를 갱신할 때는 실기기에서 전체 측정을 마치고 기기, 빌드, 날짜, 시나리오와 원본 경로를 함께 기록한다.
- 5월 측정 당시 실기기에는 `BaselineProfileGenerator`로 만든 프로필을 설치하지 않았다. 프로필을 설치한 결과와 비교할 때는 컴파일 모드를 함께 확인한다.
- 측정 기기에서 `SUSTAINED_PERFORMANCE_MODE`를 사용할 수 없었다. 발열에 따라 속도가 달라질 수 있으므로 재측정 전에는 기기를 충분히 식힌다.
- [에뮬레이터 기능 검사](runbooks/device-verification.md)와 [빌드 검증 시간](build-velocity.md)은 각각 별도로 기록한다.

## APK 크기 (`demo`)

5월 18일 실기기 측정 당시 빌드한 APK 크기다. `demoBenchmark`에는 R8 코드 축소와 리소스 축소를 적용했고 `demoDebug`는 디버깅을 켰다.

| 빌드 | APK | 크기 |
| --- | --- | --- |
| `demoBenchmark` | `app/build/outputs/apk/demo/benchmark/app-demo-benchmark.apk` | **2.51 MB** |
| `demoDebug` | `app/build/outputs/apk/demo/debug/app-demo-debug.apk` | 22.70 MB |

현재 코드로 빌드한 APK 크기는 아래 명령으로 확인한다.

```bash
./gradlew :app:assembleDemoBenchmark :app:assembleDemoDebug
ls -l app/build/outputs/apk/demo/{benchmark,debug}/*.apk
```

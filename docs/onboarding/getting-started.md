# 시작하기

로컬에서 저장소를 열고 `demo`/`prod`를 처음 빌드한다. 규칙은 [`AGENTS.md`](../../AGENTS.md), 전체 경로는 [온보딩](developer-onboarding-guide.md)이다.

## 준비물

- Java 21 이상. bytecode target은 JVM 17이다.
- Android SDK 37, 저장소 Gradle wrapper.
- agent script용 Python 3.9 이상.
- direct `prod`를 실제로 켤 때만 `opinet.apikey`가 필요하다. direct/proxy 모두 위치·네트워크를 쓴다.

첫 실행은 키나 실서버 없이 같은 조건을 재현할 수 있는 `demo`를 권장한다.

## checkout

```bash
git clone https://github.com/beyondwin/GasStation.git
cd GasStation
git status --short
scripts/agent/preflight.sh
```

이미 worktree가 있으면 새로 만들기 전에 `git worktree list`와 그 공간의 status, diff를 본다. 기존 변경을 자동으로 stash/reset/clean하지 않는다.

## 첫 `demo`

```bash
./gradlew :app:assembleDemoDebug
```

APK는 `app/build/outputs/apk/demo/debug/`에 생긴다. Android Studio에서 `demoDebug`를 고르거나 아래처럼 설치한다.

```bash
./gradlew :app:installDemoDebug
```

1. 앱 프로세스가 시작되면 [`DemoSeedStartupHook`](../../app/src/demo/kotlin/com/gasstation/startup/DemoSeedStartupHook.kt)이 캐시와 가격 이력을 시드로 다시 채우고 관심 목록을 비운다. 설정도 휘발유·3km·전체 브랜드·거리순·티맵으로 돌아간다.
2. 앱의 [위치 안내](../design-assets/drive/evidence/walkthrough/02.webp)에서 ‘위치 권한 요청’을 누르면 [Android 권한 창](../design-assets/drive/evidence/walkthrough/03.webp)이 열린다. 대략적인 위치 또는 정확한 위치를 허용하면 강남역 2번 출구를 기준으로 휘발유 3km 주변 36곳이 거리순으로 보인다. 권한을 거부하면 데모 데이터가 있어도 목록을 표시하지 않는다.
3. 주유소 행을 누르면 외부 지도 앱으로 목적지를 보낸다. 북마크를 누르면 관심 탭에서 해당 주유소를 비교할 수 있다. 앱 프로세스를 다시 시작하면 저장한 데모 항목도 초기화된다.

[데모 영상](../design-assets/drive/evidence/walkthrough/demo.mp4)처럼 가격순으로 바꾸고 처음 세 곳을 저장해 본다. 경유로 변경한 뒤 관심에서 가격이 없는 곳도 남는지 확인한다. 탭을 옮겨도 설정과 관심 목록은 유지된다.

데모 단위 테스트는 다음 명령으로 실행한다.

```bash
./gradlew :app:testDemoDebugUnitTest
```

실제 검증 범위는 [검증 매트릭스](../verification-matrix.md)에서 고른다.

## `prod`

`prod`는 실제 위치와 Opinet(또는 proxy)을 쓴다. 빈 키로 빌드는 되지만 direct 모드로 시작하면 `ProdSecretsStartupHook`가 바로 실패한다. proxy 모드는 앱에 Opinet 키 없이 시작한다.

키는 저장소 `gradle.properties`에 쓰지 않는다. 넣는 위치와 한계는 [README 실행](../../README.md#실행)과 [보안](../security-trade-offs.md)을 본다.

```bash
./gradlew :app:assembleProdDebug
```

[에뮬레이터 조작 기록](../design-assets/drive/WALKTHROUGH.md)의 73–74번에서 `prod` 재시작 전후의 설정값을 비교할 수 있다. 로컬 프록시로 조회 실패를 재현했으며 실시간 가격은 검증하지 않았다.

공개 배포 전 proxy 승격은 ADR과 보안 문서를 본다. `prod` 실서버 호출은 로컬 검증의 전제가 아니다.

## 끝나면

- wrapper가 Java와 SDK를 찾는다.
- 키 없이 `demoDebug`가 빌드된다.
- `demo`에서 시드 초기화 시점과 위치 권한이 필요한 시점을 구분할 수 있다.
- `prod` 키를 저장소에 커밋하지 않는다.

다음은 [아키텍처 둘러보기](architecture-tour.md) 또는 [변경 플레이북](change-playbook.md). 전체 지도는 [문서 허브](../README.md)다.

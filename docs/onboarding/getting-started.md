# 시작하기

처음에는 `demoDebug`로 실행한다. 저장소에 포함된 강남역 주변 주유소 데이터로 가격 비교와 관심 목록을 시험할 수 있다. Opinet API 키는 필요 없다.

## 개발 환경 준비

- Gradle과 Robolectric을 실행하려면 Java 21 이상이 필요하다. 앱의 JVM 타깃은 17이다.
- Android SDK 37을 설치한다. Gradle은 저장소에 있는 `./gradlew`를 사용한다.
- 저장소의 점검 스크립트를 실행하려면 Python 3.9 이상이 필요하다.

```bash
git clone https://github.com/beyondwin/GasStation.git
cd GasStation
git status --short
scripts/agent/preflight.sh
```

이미 저장소가 있다면 해당 디렉터리에서 마지막 두 명령만 실행한다. 기존 작업을 이어갈 때는 `git worktree list`로 작업 위치를 찾고 그곳에서 `git diff`와 `git diff --cached`를 확인한다.

## 데모 설치

```bash
./gradlew :app:assembleDemoDebug
```

APK는 `app/build/outputs/apk/demo/debug/`에 생성된다. Android Studio에서 `demoDebug`를 선택해 실행하거나, 에뮬레이터 또는 기기를 연결하고 아래 명령으로 설치한 뒤 앱을 연다.

```bash
./gradlew :app:installDemoDebug
```

### 첫 실행에서 확인할 동작

1. 기기 위치 서비스를 켠다. 앱의 [위치 안내](../../web/demo/evidence/current/permission.webp)에서 **위치 권한 요청**을 누르면 [Android 권한 창](../design/images/permission-dialog.webp)이 열린다. 대략적인 위치와 정확한 위치 중 어느 쪽을 허용해도 데모는 강남역 2번 출구를 기준으로 검색한다.
2. **주변** 탭에 반경 3km 안의 휘발유 판매 주유소 36곳이 거리순으로 표시된다. [반경을 4km와 5km로 바꾸면](https://gasstation-demo.vercel.app/reports#step2) 각각 46곳, 59곳이 표시되며 최저가는 1,968원으로 같다. 3km로 돌아온다. 최저가 요약을 누르면 정렬은 그대로 두고 해당 행으로 이동한다. 주유량을 누를 때마다 40 → 60 → 20L로 바뀌며 표시된 평균 대비 차액에 이동 비용은 포함하지 않는다.
   - 행복드림 알뜰주유소와 우리동네 주유소는 가상의 예시다. 주변과 관심에서 눌러도 안내만 표시한다. 데모의 가격은 고정이고 갱신 시각은 앱에서 데이터를 불러온 때다.
   - 에너지플러스허브 삼방주유소 같은 실제 주유소를 누르면 기본 지도 앱인 티맵으로 목적지를 보낸다. 티맵을 실행할 수 없으면 스토어에서 앱을 찾는다. 지도 앱은 **설정**에서 바꿀 수 있다.
3. [데모 영상](https://gasstation-demo.vercel.app/reports/walkthrough.mp4)처럼 거리순에서 최저가 요약을 누른 뒤 [이동한 행](../../web/demo/evidence/current/jump.webp)부터 세 곳의 북마크를 누른다. 경유로 바꾸고 **관심** 탭을 열면 세 곳 모두 남아 있다. ‘가격 정보 없음’으로 표시된 곳은 평균에서 빠진다. 요약에서 평균에 포함된 수를 확인한다. [경유 화면](../../web/demo/evidence/current/diesel.webp)처럼 다섯 곳 중 네 곳에 가격이 있으면 **5곳 중 4곳 기준**으로 표시한다. 데모의 관심 목록은 **데모 가격**으로 표시한다. [운영 화면 예시](../../feature/watchlist/src/test/snapshots/watchlist-check-ages.png)에서는 최근 확인 후 지난 시간과 5분이 넘은 가격 수를 볼 수 있다.
   - 관심에서 **저장순**을 누르면 가격순으로 바뀐다. 행을 누르면 길찾기, 북마크를 누르면 해제한다. [스낵바의 실행 취소](../../web/demo/evidence/current/undo.webp)로 복원할 수 있다. 위치가 없어도 저장 목록은 열리고 거리와 출발지만 생략한다.
4. **주변**에서 LPG와 GS칼텍스를 함께 고르면 검색 결과가 없다. **조건 초기화**를 누르면 휘발유·3km·전체 브랜드로 돌아간다. 정렬 순서와 지도 앱, 관심 목록은 그대로다.

탭을 옮길 때는 설정과 관심 목록이 유지된다. 데모 **프로세스가 새로 시작될 때마다** [DemoSeedStartupHook](../../app/src/demo/kotlin/com/gasstation/startup/DemoSeedStartupHook.kt)이 캐시와 가격 이력을 다시 채우고 관심 목록을 비운다. 설정도 [기본값](../../domain/settings/src/main/kotlin/com/gasstation/domain/settings/model/UserPreferences.kt)으로 돌아간다.

데모 앱의 단위 테스트는 다음 명령으로 실행한다.

```bash
./gradlew :app:testDemoDebugUnitTest
```

## 실제 위치로 실행하기

`prod`는 기기 위치를 기준으로 Opinet에서 가격을 조회한다. 아래 명령은 키 없이도 빌드할 수 있다.

```bash
./gradlew :app:assembleProdDebug
```

- **직접 연결**이 기본값이다. 빌드 전에 `~/.gradle/gradle.properties`에 `opinet.apikey`를 설정한다. 키가 비어 있으면 [ProdSecretsStartupHook](../../app/src/prod/kotlin/com/gasstation/startup/ProdSecretsStartupHook.kt)에서 앱 시작을 중단한다.
- **프록시 연결**은 서버가 인증을 맡는다. `gasstation.stationEndpointMode=proxy`와 `gasstation.proxyBaseUrl`을 설정하고 빌드한다. [앱 빌드 설정](../../app/build.gradle.kts)은 프록시 모드에서 키를 비운다. [배포 전 설정 검사](../deployment.md#공개-배포-전-보안-gate)를 거쳐 실제 기동도 확인한다.

키를 저장소에 커밋하지 않는다. 배포 시 주의할 점은 [키 관리](../security-trade-offs.md)와 [프록시 전환 결정](../adr/2026-05-18-backend-proxy-escalation.md)에 정리했다.

[에뮬레이터 조작 기록](https://github.com/beyondwin/GasStation/tree/fbcabce893e438bd9c9f8e5152d3e0cee36ae613/docs/design-assets/drive/evidence/walkthrough)의 73–74번에는 `prod`를 재시작해도 설정이 유지되는 모습이 담겨 있다. 이때는 조회 실패를 재현하기 위해 로컬 프록시 주소를 사용했고, 실시간 가격은 확인하지 않았다.

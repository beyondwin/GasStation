<picture>
  <source media="(max-width: 600px)" srcset="docs/readme-assets/drive-cover-mobile.png">
  <img width="100%" src="docs/readme-assets/drive-cover.png" alt="주유주유소 Android 데모. 한눈에 가격, 한 번에 길찾기. 주간 주변 최저가와 야간 관심 목록">
</picture>

# 주유주유소 (GasStation)

가까운 주유소의 리터당 가격과 거리를 비교하고, 자주 가는 곳은 관심 목록에 저장하세요. 주변이나 관심에서 주유소를 누르면 미리 선택한 티맵, 카카오맵 또는 네이버지도로 목적지를 보냅니다.

[공개된 APK 받기](https://github.com/beyondwin/GasStation/releases) · [웹에서 체험하기](https://gasstation-demo.vercel.app/) · [화면 안내서 PDF](docs/design-assets/drive/GasStation-Guide.pdf) · [개발 문서](docs/README.md)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-7F52FF.svg?logo=kotlin)](https://kotlinlang.org)
[![Compose BOM](https://img.shields.io/badge/Compose%20BOM-2026.08.00-4285F4.svg)](https://developer.android.com/jetpack/compose/bom)
[![minSdk](https://img.shields.io/badge/minSdk-24-3DDC84.svg)](https://developer.android.com/about/versions)

최저가 요약을 누르면 정렬을 유지한 채 해당 주유소로 이동합니다. 주유량을 눌러 20·40·60L를 바꾸면 목록 평균과의 차액을 볼 수 있습니다. 이동 비용은 제외합니다.

위치 권한 없이도 관심 탭에서 저장한 곳과 가격을 볼 수 있습니다. 저장순과 가격순을 전환하고, 잘못 해제했다면 **실행 취소**를 누르세요. [경유 가격이 5곳 중 4곳에만 있으면](docs/design-assets/drive/evidence/current/diesel.webp) 네 곳의 평균을 보여 주고 다섯 곳 모두 목록에 남깁니다.

## 미리보기

[현재 주변 화면](feature/station-list/src/test/snapshots/populated.png) · [현재 관심 화면](feature/watchlist/src/test/snapshots/watchlist-five-rows.png)

Android 17 에뮬레이터에서 촬영했습니다. 영상에서는 주유량을 60L로 바꾸고 최저가 주유소로 이동한 뒤, 관심 목록을 가격순으로 정렬하고 해제한 곳을 복구합니다.

[Android 데모 영상 24초](https://gasstation-demo.vercel.app/reports/walkthrough.mp4) · [앱 화면 20장](https://gasstation-demo.vercel.app/reports) · [변경 전후 비교](https://gasstation-demo.vercel.app/reports/compare.html)

<picture>
  <source media="(max-width: 600px)" srcset="docs/readme-assets/drive-preview-mobile.png">
  <img width="100%" src="docs/readme-assets/drive-preview.png" alt="주변 주유소의 최저가와 거리 비교, 주유량별 차액, 관심 주유소 다섯 곳의 가격과 거리">
</picture>

## 실행

처음 실행할 때는 `demoDebug`를 권장합니다. 앱에 강남역 주변 주유소 데이터가 들어 있어 API 키 없이도 가격을 비교하고 길찾기를 시험할 수 있습니다. 가격은 고정 예시이며 표시 시각은 데모에서 데이터를 불러온 때입니다. 행복드림 알뜰주유소와 우리동네 주유소는 가상 목적지로, 안내만 표시합니다.

JDK 21 이상과 Android SDK 37을 설치한 뒤, Android Studio에서 `demoDebug`를 선택해 실행하세요. 터미널에서 APK를 빌드하려면 저장소 루트에서 다음 명령을 실행합니다.

```bash
./gradlew :app:assembleDemoDebug
```

APK는 `app/build/outputs/apk/demo/debug/`에 생성됩니다. 기기 설치 방법과 첫 실행 순서는 [시작하기](docs/onboarding/getting-started.md)에 정리했습니다.

### 실제 위치와 가격으로 실행하기

`prodDebug`는 기기의 현재 위치를 사용합니다. 기본 설정에서는 [오피넷 Open API](https://www.opinet.co.kr/user/custapi/openApiIntro.do)에 직접 연결합니다. 발급받은 키를 개인 설정 파일 `~/.gradle/gradle.properties`에 넣고 빌드하세요.

```properties
opinet.apikey=<발급받은 키>
```

```bash
./gradlew :app:assembleProdDebug
```

**프록시를 쓸 때는 빌드에 키를 전달하지 마세요.** 프록시 빌드는 앱에 오피넷 키를 넣지 않습니다. 개인 설정 파일에서도 키를 빼고 빌드 옵션에 `-Pgasstation.stationEndpointMode=proxy`와 `-Pgasstation.proxyBaseUrl=<https-url>`을 지정하세요. 자세한 내용은 [API 키 관리](docs/security-trade-offs.md)를 참고하세요.

## 개발

Kotlin과 Jetpack Compose로 만든 앱입니다. [18개 모듈][18-module] 중 `feature`는 주변·관심·설정 화면을, `domain`은 검색과 설정 규칙을, `data`는 가격 조회와 저장을 맡습니다. `app`에서 실행 환경에 맞게 이들을 연결합니다.

[18-module]: docs/architecture.md#모듈-그래프

- [코드 읽기](docs/project-reading-guide.md) · [모듈별 역할](docs/module-contracts.md) · [기여 방법](CONTRIBUTING.md)
- [테스트 선택](docs/verification-matrix.md) · [실기기 성능 측정](docs/performance.md) · [배포 절차](docs/deployment.md)

<details>
<summary>주변 목록의 상태 처리와 재시도 규칙</summary>

목록을 새로 불러오지 못해도 같은 검색 조건으로 이전에 받은 결과가 있으면 화면에 남겨 둡니다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](docs/state-model.md#station-list-결정적-상태-계약)

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](docs/offline-strategy.md#기계-판독-정책-계약)

</details>

## 버전

[앱 빌드 설정](app/build.gradle.kts)의 버전은 `1.6.0` (`versionCode` 12)입니다. 설치용 데모 APK는 [GitHub Releases](https://github.com/beyondwin/GasStation/releases/latest)에서 받을 수 있습니다. [변경 사항](docs/release-notes/2026-12-13-v1.6.0.md)에서 가격 비교와 관심 목록 사용법을 확인하세요. 버전별 변경 내역은 [릴리스 노트](docs/release-notes/README.md)에서 확인하세요.

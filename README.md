<picture>
  <source media="(max-width: 600px)" srcset="docs/readme-assets/drive-cover-mobile.png">
  <img width="100%" src="docs/readme-assets/drive-cover.png" alt="주유주유소 Android 데모. 한눈에 가격, 한 번에 길찾기. 주간 주변 최저가와 야간 관심 목록">
</picture>

# 주유주유소 (GasStation)

가까운 주유소의 **리터당 가격과 거리**를 나란히 비교하는 Android 앱이다. 자주 가는 곳은 북마크로 저장하고, 주변 목록에서 주유소를 누르면 티맵·카카오맵·네이버지도 중 선택한 앱으로 목적지를 보낸다.

[APK 받기](https://github.com/beyondwin/GasStation/releases) · [실행](#실행) · [디자인 시안 보기](https://gasstation-demo.vercel.app/) · [디자인 PDF](docs/design-assets/drive/GasStation-Design.pdf) · [구현과 검증](docs/design-assets/drive/PROGRESS.md)

## 미리보기

표지와 아래 이미지는 이 브랜치의 **Android 데모 앱**을 API 37 에뮬레이터에서 촬영했다. 표지의 왼쪽은 가격순으로 정렬한 주변 목록이고 오른쪽은 다섯 곳을 저장한 야간 관심 목록이다. 가격은 2026년 4월 18일 강남역 데모 데이터이며 확인 시각은 기기 기준이다. 배포된 `1.5.0`에는 이번 변경이 포함되지 않았다.

<p align="center">
  <a href="docs/readme-assets/drive-brand.png"><img width="31%" alt="주변에서 정유사 로고와 이름을 보고 브랜드를 고르는 하단 선택 창" src="docs/readme-assets/drive-brand.png"></a>
  <a href="docs/readme-assets/drive-large.png"><img width="31%" alt="시스템 글자 크기 200%에서 가격과 조건, 거리 표시" src="docs/readme-assets/drive-large.png"></a>
  <a href="docs/readme-assets/drive-map.png"><img width="31%" alt="설정에서 티맵, 카카오맵, 네이버지도 중 길찾기 앱 선택" src="docs/readme-assets/drive-map.png"></a>
</p>

- **주변**에서 유종·반경·브랜드를 바꾸면 해당 조건의 최저가와 평균을 비교할 수 있다.
- **관심**에는 선택한 유종의 가격이 없는 곳도 남는다. 평균은 가격이 확인된 곳만으로 계산한다.
- **설정**에서 검색 조건과 정렬을 바꾸거나 길찾기에 쓸 지도 앱을 고른다.

[데모 영상 39초](docs/design-assets/drive/evidence/walkthrough/demo.mp4) · [에뮬레이터 조작 기록 96장](docs/design-assets/drive/WALKTHROUGH.md) · [시안과 구현 44종 비교](docs/design-assets/drive/EVIDENCE.md) · [시안 사용법](docs/design-assets/drive/DESIGN.md) · [브라우저 시안 원본](docs/design-assets/drive/index.html)

<details>
<summary>시안과 Android 데모에서 같은 흐름 확인하기</summary>

1. [디자인 시안](https://gasstation-demo.vercel.app/)에서 ‘직접 써보기’를 누르면 가격순과 관심 5곳으로 시작한다. 오프라인에서는 저장소의 [index.html](docs/design-assets/drive/index.html)을 브라우저로 연다. 권한과 지도 실행은 화면에서만 재현한다.
2. 새로 설치한 `demo`에서 위치 권한을 허용하면 강남역 주변 목록이 나온다. 데모 화면에는 정규화한 주소인 ‘서울특별시 역삼동’이 표시된다. 처음에는 휘발유·3km·전체 브랜드·거리순이며 관심 목록은 비어 있다.
3. 가격순으로 바꾸면 첫 가격이 1,987원에서 1,968원으로 바뀐다. 상위 3곳을 저장하고 경유로 바꾸면 관심 목록에 3곳이 남고, 경유 기록이 없는 한 곳은 평균에서 빠진다.
4. 주변에서 LPG와 GS칼텍스를 선택한 뒤 ‘조건 초기화’를 누르면 36곳이 돌아온다. 정렬과 저장 목록은 그대로다. `demo` 프로세스를 완전히 종료하고 다시 시작하면 기본 설정과 빈 관심 목록으로 돌아간다.

</details>

## 한눈에

[![CI](https://github.com/beyondwin/GasStation/actions/workflows/android.yml/badge.svg)](https://github.com/beyondwin/GasStation/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-7F52FF.svg?logo=kotlin)](https://kotlinlang.org)
[![Compose BOM](https://img.shields.io/badge/Compose%20BOM-2026.08.00-4285F4.svg)](https://developer.android.com/jetpack/compose/bom)
[![minSdk](https://img.shields.io/badge/minSdk-24-3DDC84.svg)](https://developer.android.com/about/versions)

| 항목 | 내용 |
| --- | --- |
| 길찾기 | 위치 확인 → 주변 가격·거리 비교 → 외부 지도 |
| 관심 | 주변에서 북마크 → 관심에서 저장한 곳의 가격·확인 시각 비교 |
| 구조 | 18-module · `app / feature / domain / data / core / tools / benchmark` |
| 실행 | 고정 데이터로 재현하는 `demo`, Opinet에 직접 또는 프록시로 연결하는 `prod` |
| 버전 | `1.5.0` (`versionCode` 11) |
| 저장 | `station_cache`, `station_cache_snapshot`, `station_price_history`, `watched_station` |

관심 저장에 실패하면 기존 상태를 유지하고 다시 시도할 수 있게 안내한다. 목록 갱신에 실패해도 마지막으로 불러온 결과가 있으면 그대로 보여준다.

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](docs/offline-strategy.md#기계-판독-정책-계약)

목록 상태는 `LocationStateMachine`, `StationSearchOrchestrator`, `RefreshCoordinator`, `StationListCommandQueue`가 나누고, `StationListStateAssembler`가 최종 화면 상태를 만든다.

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](docs/state-model.md#station-list-결정적-상태-계약)

## 레이어

자주 바뀌지 않는 방향만 그린다. 18개 모듈의 직접 의존은 [아키텍처](docs/architecture.md#모듈-그래프)가 맞는다. 스냅샷, 오래됨, 요청 세대는 [쉬운 말](docs/architecture.md#쉬운-말)을 본다.

```mermaid
flowchart LR
    App["app<br/>조립 · navigation · flavor"] --> Feature["feature<br/>화면 · 상태"]
    App --> Data["data<br/>저장소 구현"]
    Feature --> Domain["domain<br/>계약 · use case"]
    Data --> Domain
    Feature --> Core["core<br/>공유 UI · 인프라"]
    Data --> Core
    Benchmark["benchmark"] --> App
    Tools["tools:demo-seed"] --> Domain
    Tools --> Core
```

`tools:demo-seed`는 JVM CLI다. 생성한 JSON을 `app/src/demo/assets/demo-station-seed.json`에 쓰며 앱 런타임에는 들어가지 않는다.

## 실행

| 모드 | 쓰는 이유 | 특징 | 빌드 |
| --- | --- | --- | --- |
| `demo` | 같은 시작 상태를 반복 | 권한 허용 뒤에만 강남역 2번 출구 고정 좌표. API 키 없음 | `./gradlew :app:assembleDemoDebug` |
| `prod` | 실제 위치와 API | direct 모드는 시작 시 `opinet.apikey`를 검사한다. proxy 모드는 앱에 키가 필요 없다 | `./gradlew :app:assembleProdDebug` |

`prod` 기본 direct 모드 실행에는 발급받은 키가 필요하다. 키는 저장소 `gradle.properties`에 넣지 말고 `~/.gradle/gradle.properties`나 `-Popinet.apikey=<issued-key>`로 넘긴다. [오피넷](https://www.opinet.co.kr), [Open API](https://www.opinet.co.kr/user/custapi/openApiIntro.do).

`prod` 빌드는 연결 모드와 관계없이 전달된 키를 `BuildConfig`에 넣는다. proxy 빌드에는 키를 제공하지 않는다. 키 관리의 한계와 프록시 전환 조건은 [보안](docs/security-trade-offs.md)을 본다. 앱은 로컬 캐시/설정을 Android backup으로 내보내지 않는다.

공개 배포용 proxy 빌드는 `-Pgasstation.stationEndpointMode=proxy -Pgasstation.proxyBaseUrl=<https-url>`이다. 체크인된 기본값은 `direct`다.

```properties
# ~/.gradle/gradle.properties
opinet.apikey=
```

체크인된 demo seed는 키 없이 검사한다.

```bash
./gradlew :tools:demo-seed:verifyDemoSeedAsset
```

실제 Opinet 데이터로 seed를 다시 만들 때만 아래를 쓴다.

```bash
./gradlew :tools:demo-seed:generateDemoSeed
```

키가 없을 때 기존 asset으로 조용히 넘어가지 않는다.

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](docs/offline-strategy.md#기계-판독-정책-계약)

## 릴리스

지금 버전은 `1.5.0`이다. 요약은 [CHANGELOG](CHANGELOG.md), APK는 [GitHub Releases](https://github.com/beyondwin/GasStation/releases), 발행은 [배포](docs/deployment.md)를 본다.

- [Unreleased](CHANGELOG.md#unreleased)
- [1.5.0](docs/release-notes/2026-08-29-v1.5.0.md)
- [1.4.0](docs/release-notes/2026-07-31-v1.4.0.md)
- [1.3.0](docs/release-notes/2026-07-25-v1.3.0.md)

이전 노트는 [릴리스 노트](docs/release-notes/README.md)다.

## 문서

전체 지도는 [문서 허브](docs/README.md)다. 코드는 [읽기 가이드](docs/project-reading-guide.md), 작업 순서는 [작업 절차](docs/agent-workflow.md)를 본다.

`docs/history/`, `docs/improvements/`는 이력이다. 지금 계약을 여기서 판단하지 않는다.

## 성능

숫자는 물리 기기 `demoBenchmark` 결과다. 에뮬레이터는 smoke만 한다. 재현 명령은 [성능](docs/performance.md)에 있다.

| Hero journey | Primary metric | p50 | p95 |
| --- | --- | --- | --- |
| Startup to first content | startup (`timeToInitialDisplayMs`) | 347 ms | 393 ms |
| Startup to first content | startup (`timeToFullDisplayMs`) | 546 ms | 622 ms |
| List scroll | frame (`frameDurationCpuMs`) | 3.84 ms/frame | 6.83 ms/frame |
| Refresh | frame (`frameDurationCpuMs`) | 3.83 ms/frame | 6.05 ms/frame |

Samsung Galaxy S20+ 5G (`SM-G986N`, Android 13 / API 33), `demoBenchmark`, 2026-05-18.

## 검증

어떤 명령을 돌릴지는 [검증 매트릭스](docs/verification-matrix.md)가 맞는다. 기기, 빌드 입력, 릴리스, 성능은 [런북](docs/runbooks/README.md)을 본다.

저장소에는 PR 검증과 태그 릴리스 workflow가 정의되어 있다. 원격 실행 상태는 [배포의 CI 운영 상태](docs/deployment.md#ci-운영-상태), job별 범위는 [검증 매트릭스](docs/verification-matrix.md#ci-연결)를 본다. workflow 파일이 있다는 사실만으로 자동 검증이나 릴리스 발행을 보장하지 않는다.

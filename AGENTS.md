# GasStation 작업 지침

주유주유소는 한국 운전자가 주변 주유소의 리터당 가격과 거리를 비교하고, 관심 주유소를 저장하거나 외부 지도에서 길찾기를 시작하는 Android 앱이다.

## 시작 전

1. `git status --short`로 기존 변경을 확인한다. 다른 작업의 수정과 미추적 파일을 보존하고 임의로 stash·reset하지 않는다.
2. 수정할 경로에 따라 [문서](docs/AGENTS.md), [Room 데이터베이스](core/database/AGENTS.md), [벤치마크](benchmark/AGENTS.md) 지침도 읽는다.
3. 단순 문구 수정을 제외하고는 먼저 `scripts/agent/preflight.sh`를 실행한다. 작업을 이어갈 때는 새 브랜치나 worktree를 만들기 전에 `git worktree list`와 해당 작업 공간의 상태·diff를 확인한다. preflight가 진행 기록을 찾으면 함께 읽는다.
4. [읽기 가이드](docs/project-reading-guide.md)에서 관련 테스트와 구현을 찾는다. 현재 동작은 코드·테스트·빌드 설정으로 확인하고 [문서 목록](docs/documentation-catalog.json)에서 해당 계약을 찾는다. `docs/history/`, `docs/improvements/`와 과거 측정값은 당시 기록으로만 쓴다.

## 요청 범위

- 진단·리뷰·설명만 요청받으면 파일을 바꾸지 않는다. 실행 요청은 수정·검증·보고까지 마친다. push, PR, tag, release, publish, deploy는 요청 범위에 있을 때만 한다.
- 승인된 결정은 다시 묻지 않는다. 결과나 범위를 크게 바꾸고 저장소에서 답을 찾을 수 없는 경우에만 질문한다. 답을 기다리는 동안 독립적인 작업을 계속한다.
- 추가 요청은 진행 중인 작업에 반영한다. 중간 질문에 답한 뒤 원래 작업을 이어가고, 목표 변경이나 취소를 따른다.
- 시스템·개발자 지침 안에서 사용자의 명시적 요청을 스킬의 일반 절차보다 우선한다. 스킬 때문에 멈추거나 승인을 요청하면 해당 `SKILL.md` 경로와 문구를 제시하고 해석과 구분한다.
- 작은 수정은 직접 처리한다. 병렬 위임이 허용된 경우 독립적인 작업의 범위·파일·기대 결과를 정하고 결과와 diff를 확인한다. 문서, `rg`, 코드와 테스트로 관계를 찾기 어려울 때만 Graphify 같은 생성형 분석을 쓴다.

## 다시 쌓이지 않게

- 화면이나 구현을 교체하면 이전 구현, 테스트, 기준 이미지, 문구, 의존성을 같은 작업에서 지운다. 바로 지울 수 없으면 진행 중인 `docs/improvements/` 계획에 삭제 조건을 적는다.
- 새 검사를 넣을 때는 막으려는 실제 사고와 없앨 조건을 커밋 메시지나 ADR에 한 줄씩 적는다. 검사를 줄인 기준은 [품질 도구 결정](docs/adr/2026-12-17-quality-tooling-scope.md)에 있다.
- 릴리스를 준비할 때 쓰지 않는 리소스와 의존성, 테스트만 부르는 공개 코드를 확인한다.

## 코드와 의존성

활성 모듈은 [settings.gradle.kts](settings.gradle.kts)의 `activeModulePaths`와 `include`로 확인한다. 새 코드의 위치는 [모듈 계약](docs/module-contracts.md), 직접 의존은 [의존성 정책](config/quality/production-dependency-policy.txt)과 대조한다. 기능 변경은 계약 → 구현 → 상태 → 화면 순으로 살핀다.

| 모듈 | 맡는 일과 경계 |
| --- | --- |
| `app` | Hilt 조립, 시작, 탐색, flavor별 연결, 외부 지도 실행을 맡는다. 검색·캐시 정책은 두지 않는다. |
| `feature:*` | 화면 상태, UI 모델, Compose와 화면 효과를 맡는다. Room, Retrofit, DataStore, `core:location`을 직접 호출하지 않는다. |
| `domain:*` | 저장소 계약, 유스케이스, 도메인 모델을 둔다. Android·UI·저장소 구현 타입을 공개 API에 노출하지 않는다. |
| `data:*` | 저장소를 구현하고 원격 데이터와 캐시를 조합한다. 화면 상태나 문구를 만들지 않는다. |
| `core:*` | 값 객체, SDK와 독립적인 관찰 계약, 공통 UI와 인프라를 제공한다. 실제 SDK는 `app`에서 연결하고 화면별 문구는 `feature:*`에 둔다. |
| `tools:demo-seed`, `benchmark` | 데모 데이터 준비와 성능 측정을 맡는다. 앱 기능을 따로 구현하지 않는다. |

## 기능별 확인 사항

- **위치와 설정** — `feature:station-list`와 `core:location`이 각각 `domain:location`에 의존한다. 화면은 도메인 계약을 사용하고 위치 구현은 `core:location`에 둔다. 화면에서 설정을 바꿀 때는 `domain:settings` 유스케이스를 거친다.
- **주변 검색** — `StationQuery`와 `StationRepository`부터 확인한다. 위치 요청, 검색 관찰, 새로고침, 명령 전달, 화면 상태 조합은 [상태 모델](docs/state-model.md)의 담당 클래스에 둔다. 이전 요청의 결과가 새 조건의 화면을 덮지 않게 한다.
- **캐시와 관심** — 캐시 유무는 `StationSearchResult.hasCachedSnapshot`으로 판단한다. 성공한 빈 결과도 스냅샷이다. 갱신 실패 시 같은 검색의 기존 결과를 유지한다. 관심 목록은 저장한 곳을 기준으로 비교하며 선택한 유종의 가격이 없어도 항목을 남긴다. [오프라인 전략](docs/offline-strategy.md)을 따른다.
- **실행 환경** — `demo`와 `prod` 모두 정식 경로다. 사용자 흐름은 [시작하기](docs/onboarding/getting-started.md)에 따라 `demo`에서 재현하고 `prod` 조립에 미치는 영향도 확인한다. 자동화 테스트는 실서버에 의존하지 않는다.

## 화면 변경

- 가격을 먼저 읽고 바로 옆에서 거리를 비교할 수 있게 한다. 노란색 강조와 명암 대비를 지키고, 장식보다 가격·확인 시각·실패 시 다음 행동을 우선한다.
- 현재 화면은 `core:designsystem`의 토큰·공통 컴포넌트와 해당 화면의 테스트 이미지로 확인한다. 화면 변경은 [디자인 지침](.impeccable.md)을 따르고, 디자인 전환 작업은 승인된 시안과 구현 계획을 함께 본다. 구현 여부는 앱 코드와 실제 화면에서 확인한다.
- 접근성 설명과 ASCII `testTag`를 구분한다. semantics나 선택자를 바꾸면 관련 UI 테스트와 벤치마크도 확인하고 대체 검증을 함께 마련한다. 사용자 흐름이 달라지면 관련 테스트와 [데모 실행 안내](docs/onboarding/getting-started.md)를 갱신하고 README의 앱 소개도 확인한다.

## 검증과 보고

1. [작업 절차](docs/agent-workflow.md)와 [검증 매트릭스](docs/verification-matrix.md)에서 변경에 필요한 검사를 고른다. 이력 문구만 바꾸면 `git diff --check -- <변경한 파일>`로 마친다.
2. 그 외에는 마무리 전에 `scripts/agent/verify.sh auto`를 실행한다. 브랜치에 커밋한 변경과 미커밋·미추적 파일이 함께 반영되므로 범위가 불분명하면 `scripts/agent/verify.sh auto --dry-run`으로 먼저 확인한다.
3. `auto`에 `docs`가 포함되면 `scripts/agent/verify.sh docs`를 반복하지 않는다. 공개 API, Room 스키마, 기기 검증 등은 매트릭스에서 추가로 필요한 검사를 확인한다.
4. 최종 diff와 `git status --short`를 확인한다. 결과부터 간결한 한국어로 보고한다. 변경 파일, 실행 명령과 결과, 미실행 범위와 이유, 로컬·원격 반영 여부를 적고 가정은 확인한 사실과 구분한다.

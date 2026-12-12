# 개발자 온보딩

[시작하기](getting-started.md)에서 데모를 설치한 뒤, 주변 주유소를 관심 목록에 저장하고 유종을 바꿔 본다. 이 과정에서 위치 권한, 검색 조건, 가격 이력이 각 화면에 어떻게 반영되는지 확인할 수 있다.

| 하려는 일 | 안내 |
| --- | --- |
| 개발 환경 준비와 첫 빌드 | [시작하기](getting-started.md)에서 `demo`와 `prod`의 실행 조건을 확인한다. |
| 앱의 동작 이해 | [아키텍처 둘러보기](architecture-tour.md)에서 앱 시작부터 검색 결과가 표시되기까지 코드를 따라간다. |
| 버그 수정과 기능 추가 | [변경 플레이북](change-playbook.md)에서 증상별로 관련 모듈과 테스트를 찾는다. |
| 결과 확인과 공유 | [검증과 전달](verification-and-delivery.md)에서 변경 범위에 맞는 검사와 PR에 남길 내용을 확인한다. |

## 코드를 수정하기 전에

[저장소 지침](../../AGENTS.md)과 [작업 절차](../agent-workflow.md)를 읽는다. 문서를 고칠 때는 [문서 작업 규칙](../AGENTS.md)도 확인한다.

- 구현 파일을 찾으려면 [읽기 가이드](../project-reading-guide.md)를 참고한다. 빌드에 포함되는 모듈은 [settings.gradle.kts](../../settings.gradle.kts)의 `activeModulePaths`에서 확인할 수 있다.
- 모듈 간 의존 관계는 [아키텍처](../architecture.md)에, 코드를 둘 위치와 의존성 제한은 [모듈 계약](../module-contracts.md)에 정리했다.
- 테스트가 무엇을 확인하는지는 [테스트 전략](../test-strategy.md)에, 실행 명령은 [검증 매트릭스](../verification-matrix.md)에 있다. 위치 정보나 API 키를 다룰 때는 [보안](../security-trade-offs.md)도 확인한다.

## 주변 검색의 세부 규칙

검색 결과가 언제 바뀌는지는 [상태 모델](../state-model.md), 저장한 결과를 언제 다시 쓸 수 있는지는 [오프라인 전략](../offline-strategy.md)에서 확인한다. 다음 세 항목은 문서 검사 스크립트도 참조한다.

<!-- station-data-policy-ref: retry -->[오프라인 전략의 구조화된 `retry` 계약](../offline-strategy.md#기계-판독-정책-계약)

<!-- station-data-policy-ref: freshness -->[오프라인 전략의 구조화된 `freshness` 계약](../offline-strategy.md#기계-판독-정책-계약)

<!-- station-list-state-contract-ref -->[상태 모델의 구조화된 station-list 계약](../state-model.md#station-list-결정적-상태-계약)

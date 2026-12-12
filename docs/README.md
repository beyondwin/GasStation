# 주유주유소 개발 문서

처음이라면 [시작하기](onboarding/getting-started.md)에서 데모 앱을 실행해 보세요. [개발자 안내서](onboarding/developer-onboarding-guide.md)는 앱을 둘러본 뒤 어떤 코드부터 읽으면 좋을지 안내합니다.

## 화면과 디자인

- [웹에서 체험하기](https://gasstation-demo.vercel.app/) · [디자인 기준](design-assets/drive/DESIGN.md) · [화면 작업 지침](../.impeccable.md)
- [Android 데모 영상](https://gasstation-demo.vercel.app/reports/walkthrough.mp4) · [Android 17 화면 20장](https://gasstation-demo.vercel.app/reports) · [화면 안내서 PDF](design-assets/drive/GasStation-Guide.pdf)
- [변경 전후 6쌍과 승인 시안 44종](https://gasstation-demo.vercel.app/reports/compare.html) · [상태별 재현 방법과 테스트](design-assets/drive/EVIDENCE.md) · [화면 폭과 글자 크기별 비교](design-assets/drive/LAYOUT.md)
- [구현 계획](design-assets/drive/PLAN.md) · [단계별 변경 사항과 검증 결과](design-assets/drive/PROGRESS.md)

## 코드와 동작

| 궁금한 점 | 관련 문서 |
| --- | --- |
| 화면에서 누른 버튼은 어떤 코드를 거칠까? | [코드 읽기](project-reading-guide.md) · [아키텍처 둘러보기](onboarding/architecture-tour.md) |
| 새 기능은 어느 모듈에 넣을까? | [아키텍처](architecture.md) · [모듈별 역할과 의존성](module-contracts.md) |
| 검색 조건을 바꾸면 목록은 언제 갱신될까? | [화면 상태](state-model.md) · [캐시와 재시도](offline-strategy.md) |
| 위치와 API 키는 어떻게 다룰까? | [보안](security-trade-offs.md) · [프록시 도입 기준](adr/2026-05-18-backend-proxy-escalation.md) |

## 개발과 배포

| 작업 | 관련 문서 |
| --- | --- |
| 개발 환경 준비 | [앱 소개와 빌드](../README.md) · [기여 방법](../CONTRIBUTING.md) |
| 기능 수정 | [작업 순서](agent-workflow.md) · [변경 사례](onboarding/change-playbook.md) · [Room 작업 지침](../core/database/AGENTS.md) |
| 테스트 선택 | [테스트 전략](test-strategy.md) · [검증 명령](verification-matrix.md) · [결과 정리](onboarding/verification-and-delivery.md) |
| 기기와 빌드 환경 확인 | [운영 절차](runbooks/README.md) · [기기 검증](runbooks/device-verification.md) · [빌드 환경 재현](runbooks/build-input-provenance.md) |
| 성능 측정 | [앱 성능](performance.md) · [벤치마크 지침](../benchmark/AGENTS.md) · [빌드 시간](build-velocity.md) |
| 버전 관리 | [배포](deployment.md) · [변경 내역](../CHANGELOG.md) · [릴리스 노트](release-notes/README.md) |

## 문서 관리와 이력

[문서 목록](documentation-catalog.json)에서 각 문서의 근거와 갱신 시점을 확인할 수 있습니다. 자동화 작업에는 [저장소 지침](../AGENTS.md)과 [문서 작성 지침](AGENTS.md)이 적용됩니다.

[설계 결정](adr/README.md) · [분석 보고서](history/README.md) · [개선 작업](improvements/README.md) · [Compose 컴파일러 보고서](compose-metrics/README.md)

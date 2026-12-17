# 운영 런북

변경한 코드에 필요한 검사는 [검증 매트릭스](../verification-matrix.md)에서 고른다. 실행 환경을 준비하거나 실패 원인을 찾을 때는 아래 문서를 참고한다.

| 하려는 일 | 문서 |
| --- | --- |
| API 24·28·36 에뮬레이터에서 테스트하고 실패 화면 찾기 | [기기 검증](device-verification.md) |
| Gradle·JDK·SDK 버전을 바꾸거나 두 빌드의 APK가 다른 이유 찾기 | [빌드 입력과 재현성](build-input-provenance.md) |
| 공개 ABI, 커버리지, 변이 테스트, 화면 이미지의 기준 바꾸기 | [품질 기준](quality-baselines.md) |
| 버전 올리기, 태그 검증, GitHub Release 발행 | [배포](../deployment.md) |
| 실기기에서 앱 시작 시간과 프레임 성능 측정하기 | [성능](../performance.md) |
| Gradle 캐시 설정과 CI 소요 시간 확인하기 | [빌드 속도](../build-velocity.md) |
| 웹 데모 조립, 확인, 배포와 되돌리기 | [웹 데모](web-demo.md) |
| 기능별 테스트와 회귀 사례 찾기 | [테스트 전략](../test-strategy.md) |

[전체 문서로 돌아가기](../README.md)

# 문서 작업 규칙

`docs/`를 수정할 때는 [저장소 지침](../AGENTS.md)과 아래 규칙을 함께 따른다.

## 작성과 갱신

- [문서 목록](documentation-catalog.json)에서 각 문서의 범위와 근거를 찾는다. 현재 문서(`live`)를 추가할 때는 이 목록과 [문서 안내](README.md)에서 두 번 안에 닿는 문서, 두 곳을 고친다. 목록에 없는 `.md`를 커밋하면 문서 검사가 실패한다. 처음 참여하는 개발자를 위한 안내는 [개발자 안내서](onboarding/developer-onboarding-guide.md)에서 시작한다.
- 동작은 코드와 테스트로, 모듈·버전·명령은 `settings.gradle.kts`와 Gradle 설정으로 확인한다. CI 작업은 워크플로 정의와 실제 활성 상태를 구분한다.
- 한국어로 쉽게 쓰되 코드 식별자와 자동 검사에 쓰이는 문구는 유지한다. 같은 절차를 여러 문서에 복사하는 대신 원문을 연결한다.
- `docs/history/`와 과거 릴리스 노트는 당시 기록으로 보존한다. 예전 계획이나 측정값을 현재 구현에 맞춰 다시 쓰지 않는다. 파일을 옮겨 깨진 링크만 고친다.
- 끝난 `docs/improvements/` 계획은 결정만 원문이나 ADR에 옮기고 `docs/history/`로 보낸다. 현재 문서는 `docs/history/`를 동작의 근거로 삼지 않는다.
- 새 캡처나 영상에는 쓰는 곳과 배포 경로가 있어야 한다. 지난 근거로만 남길 큰 이미지는 `main`에서 지우고, 문서에는 지우기 전 커밋이나 GitHub Release의 주소를 남긴다.

## 검증

현재 동작을 설명하는 문서를 수정했다면 `scripts/agent/verify.sh auto` 결과에 `docs`가 포함됐는지 확인한다. 빠졌을 때만 `scripts/agent/verify.sh docs`를 실행한다. 파일 경로와 링크, 모듈, 버전, Gradle 명령, CI 작업 이름을 실제 정의와 대조한다.

과거 기록의 문구만 고쳤다면 `git diff --check -- <changed files>`로 해당 파일을 검사한다. 변경 범위별 명령은 [검증 매트릭스](verification-matrix.md#문서-변경)를 따른다.

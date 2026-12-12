# 검증과 전달

[검증 매트릭스](../verification-matrix.md)에서 변경한 기능에 맞는 검사를 고른다. 예를 들어 관심 목록의 평균 계산을 바꿨다면 가격이 없는 주유소를 포함한 단위 테스트부터 실행한다. 화면 표시까지 달라졌다면 해당 화면의 테스트와 실제 모습도 확인한다.

## 로컬에서 확인하기

```bash
git diff --check
git diff --cached --check
scripts/agent/verify.sh auto --dry-run
scripts/agent/verify.sh auto
```

`auto`는 기준 브랜치와의 차이, 스테이징한 파일, 작업 중인 변경, 미추적 파일을 함께 본다. `--dry-run`으로 어떤 검사가 선택됐는지 미리 확인할 수 있다.

- 현재 문서를 수정했다면 `auto`에 `docs`가 포함되는지 확인한다. 이미 포함됐다면 같은 검사를 반복할 필요가 없다.
- `docs/history/`, `docs/improvements/`, `docs/compose-metrics/`의 과거 기록만 고쳤다면 해당 파일에 `git diff --check -- <변경한 파일>`만 실행한다.
- 앱을 바꿨다면 `demo`와 `prod`에 미치는 영향을 각각 확인한다. 일반 테스트에는 실제 Opinet 호출이 필요 없다.

## 별도 확인이 필요한 변경

| 바꾼 부분 | 확인할 내용 |
| --- | --- |
| UI와 접근성 | [테스트 전략](../test-strategy.md)에서 화면 테스트를 고른다. 기기에서 확인할 때는 [기기 검증](../runbooks/device-verification.md)에 따라 화면 크기와 글자 배율도 기록한다. |
| 앱 시작과 스크롤 성능 | [성능 측정](../performance.md)에 따라 기기와 빌드 조건, 결과 JSON과 트레이스를 남긴다. |
| Gradle, JDK, Android SDK, 의존성, GitHub Actions | [빌드 입력 검증](../runbooks/build-input-provenance.md)에 따라 버전과 출처를 확인한다. |
| 버전과 배포 파일 | [배포 절차](../deployment.md)에서 릴리스 조건과 원격 CI 상태를 확인한다. |

## 결과 공유

커밋 전 `git status --short`와 `git diff --cached`로 다른 작업의 변경이 섞이지 않았는지 확인한다. [기여 안내](../../CONTRIBUTING.md)에 따라 독립적으로 되돌릴 수 있는 단위로 커밋한다. 원격 푸시, PR 생성, 태그, 릴리스는 요청받은 경우에만 진행한다.

결과를 공유할 때는 다른 사람이 같은 조건에서 재현할 수 있도록 다음을 남긴다.

- 작업한 브랜치와 작업 디렉터리, 변경 전후 커밋, 주요 파일과 달라진 동작
- 실행한 명령과 결과, 실패 후 수정했다면 그 원인과 다시 확인한 범위
- 확인하지 못한 기기나 빌드, 원격 CI 등과 그 이유
- 로컬에 남은 변경과 미추적 파일, 원격에 반영한 내용

PR을 작성한다면 [템플릿](../../.github/PULL_REQUEST_TEMPLATE.md)에 문서 영향과 수정 경로를 적는다. 화면이 달라졌다면 스크린샷이나 영상을 첨부한다.

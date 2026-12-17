# 웹 데모

[공개 사이트](https://gasstation-demo.vercel.app/)의 원본은 [`web/demo/`](../../web/demo/index.html)에 있다. 빌드 도구 없이 정적 파일만 쓴다. 가격은 Android 데모와 같은 예시이며 화면 규칙은 [디자인 기준](../design/DESIGN.md)을 따른다.

## 조립과 미리보기

저장소 루트에서 실행한다. 앱의 정유사 로고와 테스트 이미지를 함께 복사하므로 `web/demo/`만 따로 배포하면 그림이 빠진다.

```bash
python3 web/demo/build_site.py
python3 -m http.server 8000 --bind 127.0.0.1 --directory build/gasstation-web
```

조립 스크립트는 기존 출력 폴더를 비우지 않는다. 파일을 지웠거나 이름을 바꿨다면 `build/gasstation-web`을 지우고 다시 조립한다.

## 확인

```bash
python3 -m unittest scripts.docs.tests.test_design_assets
```

빈 폴더에 조립한 사이트의 링크와 이미지, Android 데모와 같은 가격, 상태 44종의 테스트, 계산식과 데모 APK 주소의 버전을 검사한다. 배포 전에는 브라우저에서 주변·관심·설정, 주간과 야간, 휴대폰 폭을 직접 연다.

앱 버전을 올리면 `web/demo/showcase.js`의 APK 주소도 바꾼다. 그 주소는 [릴리스](../deployment.md)가 끝나야 열리므로 사이트는 릴리스 뒤에 배포한다.

## 배포

자동 배포는 없다. Vercel의 `gasstation-demo` 프로젝트 권한이 있는 사람이 조립한 폴더를 올린다. 배포는 요청받았을 때만 한다.

```bash
cd build/gasstation-web
npx vercel link
npx vercel deploy --prod
```

`vercel link`가 만드는 `.vercel/`은 `build/` 아래에 있어 Git에 들어가지 않는다. 폴더를 지웠다면 다시 연결한다.

## 되돌리기

Vercel 프로젝트의 배포 목록에서 이전 배포를 골라 공개 주소로 되돌린다. 원인을 고친 뒤 다시 조립해 배포한다.

[운영 절차로 돌아가기](README.md)

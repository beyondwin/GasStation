# 보안

`prod`의 기본 설정은 오피넷(Opinet)에 직접 연결하는 `direct`다. 직접 연결과 프록시 연결은 API 키를 보관하는 곳과 검색 좌표를 보내는 곳이 다르다.

취약점을 발견했다면 [보안 정책](../SECURITY.md)에 따라 비공개로 알린다.

## API 키

| 연결 방식 | 앱에서 보내는 정보 | 키 관리 |
| --- | --- | --- |
| `direct` | 오피넷에 API 키, 변환한 좌표, 반경, 유종, 정렬 조건을 보낸다. | 앱을 시작할 때 `ProdSecretsStartupHook`이 키를 확인한다. |
| `proxy` | 프록시 서버에 위도·경도, 반경, 유종을 보낸다. | 서버가 오피넷 키를 관리한다. 앱은 키 없이 실행할 수 있다. |

프록시 빌드에는 키를 전달할 필요가 없다. [앱 빌드 설정](../app/build.gradle.kts)은 `prod` 직접 연결에서만 키를 넣고 프록시와 `demo`의 `BuildConfig.OPINET_API_KEY`를 비운다. 직접 연결 APK에 포함된 키는 추출될 수 있다.

프록시를 사용하려면 서버를 별도로 준비하고 `gasstation.stationEndpointMode=proxy`와 `gasstation.proxyBaseUrl`을 함께 지정한다. [NetworkModule](../core/network/src/main/kotlin/com/gasstation/core/network/di/NetworkModule.kt)은 HTTP와 HTTPS 절대 URL을 모두 해석하지만, 앱에서는 평문 통신이 막혀 있어 HTTPS 주소만 쓸 수 있다. 호스트만 입력하면 경로를 `/`로 채운다. 경로를 직접 입력할 때는 끝에 `/`를 붙인다. [배포 설정 검사](deployment.md#공개-배포-전-보안-gate)는 HTTPS만 허용하고 사용자 정보·쿼리·프래그먼트를 거부한다.

키는 `~/.gradle/gradle.properties`처럼 저장소 밖에 둔다. 저장소 안에 보관해야 하는 비공개 파일은 [.gitignore](../.gitignore)에 등록된 `private/`에만 둔다. 이미 커밋한 키는 파일에서 지워도 이력에 남으므로 바로 폐기하고 다시 발급받는다.

배포 대상을 넓히거나 앱 업데이트 없이 키를 교체해야 할 때, 호출량 제한과 모니터링이 필요할 때는 [프록시 전환 기준](adr/2026-05-18-backend-proxy-escalation.md)을 따른다.

## Cleartext HTTP

[네트워크 보안 설정](../app/src/main/res/xml/network_security_config.xml)은 모든 호스트에 평문 HTTP를 금지한다. Android 7과 8은 평문을 기본으로 허용하므로 설정에 직접 적어 둔다.

`direct`에서는 [오피넷 요청](../core/network/src/main/kotlin/com/gasstation/core/network/service/OpinetService.kt)의 URL에 키와 검색 좌표가 들어가므로 HTTPS로 보낸다. 오피넷의 HTTPS 연결에 문제가 생겨도 HTTP로 되돌리지 않는다. 앱은 저장된 결과를 보여 주고 갱신 실패로 처리한다.

## Android Backup

[앱 매니페스트](../app/src/main/AndroidManifest.xml)에 `android:allowBackup="false"`를 지정했다. 검색 캐시, 관심 주유소, 사용자 설정은 Android 클라우드 백업에서 제외한다.

## Certificate pinning

현재는 인증서 고정을 사용하지 않는다. 전송하는 정보가 더 민감해지면 인증서 교체와 앱 업데이트에 드는 비용을 함께 검토한다.

## CrashReporter

`core:observability`가 오류 보고 인터페이스를 정의하고 `app`이 빌드별 구현을 연결한다. `prod`의 `LogcatCrashReporter`는 Timber로 예외와 부가 정보를 기록한다. `App.onCreate()`는 디버그 빌드에서만 `DebugTree`를 등록한다. 원격 오류 수집을 도입할 때는 수집 항목을 이 문서와 개인정보 처리방침에 명시한다.

## 빌드 입력

CI에서는 GitHub Actions의 커밋 SHA, Gradle Wrapper 체크섬, Temurin 압축 파일과 Android SDK 버전을 확인한다. Maven 의존성은 버전과 저장소를 검사한다. 개별 파일의 SHA 대조, 배포자 서명 검증, 취약점 검사는 이 절차에 포함되지 않는다. 자세한 검사 항목과 갱신 방법은 [빌드 입력 검증 절차](runbooks/build-input-provenance.md)에 있다.

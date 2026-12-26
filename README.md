# LAN Bridge 0.1.3 (test preview)

로컬 Wi-Fi/개인 핫스팟에서 Android 기기의 선택한 폴더를 브라우저로 읽는 초경량 서버.
광고, 클라우드 릴레이, 분석 SDK, 외부 앱 의존성은 없다. 일반 공유 중 외부 발신 연결이 없으며 설정의 수동 업데이트에 한해 GitHub HTTPS를 사용한다. 원본은 읽기 전용이다.

## 사용 방법
1. Galaxy Z Fold5 또는 Galaxy Tab S8 Ultra에 APK 설치. 첫 설치 시 Android 설치 앱 권한을 허용해야 할 수 있다. 설치 후 해당 권한은 필요하지 않다.
2. **내 저장소 공유**에서 기본값인 전체 공용 저장소를 유지하거나 지정한 폴더만 선택한다. 기본 전체 공유 시 Android 설정의 모든 파일 접근 권한을 직접 허용해야 한다. 내부 공유 저장소 및 접근 가능한 SD 카드가 표시되며 Android/data·obb, 다른 앱 전용 데이터 및 시스템 영역은 제외된다.
3. Wi-Fi 또는 개인 핫스팟을 선택하고 공유 시작. 공유 화면 상단과 팝업에 8자리 코드 및 주소가 표시된다.
4. 다른 Android에서 **접속** 탭 → 주변 서버 선택(또는 IP 직접 입력) → 네이티브 연결 코드 화면. 양쪽 Android 기기 모두 v0.1.3 이상을 설치해야 한다. PC에서는 표시된 주소(예: `http://192.168.0.12:8765/`)를 브라우저에서 접근한다. 자동 검색은 DNS-SD가 가능한 네트워크에 한한다.
5. 공유 기기에 표시된 8자리 연결 코드를 입력한다. Android 앱 안에서 파일 목록, 영상·이미지·오디오 미리보기(기기 코덱에 따라 다름), 파일 저장이 가능하다. 외부 브라우저가 열리지 않는다. PC나 태블릿에서 IP 직접 접근할 때는 앱 설치가 필요 없다.
6. 공유 종료 후 앱 또는 알림에서 공유 중지. 반대 Android 기기에서도 똑같이 설치하고 폴더를 공유할 수 있다.

## 설정 → 최신 버전 확인 및 설치
LANBridge는 비공개 GitHub 저장소이므로 기본적으로 업데이트 페이지를 브라우저에서 열 수 있다. 앱 내 확인 및 다운로드를 원하면 다음을 기기마다 한 번 설정한다.

1. 설정 → GitHub fine-grained 토큰 설정 열기.
2. GitHub에서 본인 계정으로 로그인하고 Repository access → Only select repositories → **JJHbrams/LANBridge** 선택.
3. Repository permissions → Contents: **Read-only** 설정, 만료 기간 선택 후 생성.
4. 발급된 토큰을 앱의 '읽기 전용 GitHub 토큰 등록'에 입력한다. 채팅/저장소/파일에 토큰을 올리지 않는다. Android Keystore AES-GCM으로 암호화한 값을 앱 비공개 저장소에 보관하며 '토큰 삭제'로 제거한다.
5. '최신 버전 확인' → 새 버전 발견 시 APK 다운로드 및 설치. Android의 알 수 없는 앱 설치 권한을 앱에 직접 허용한 뒤 다시 설치 버튼을 누른다. 최종 Android 설치 화면에서 직접 확인한다.

업데이트는 사용자가 버튼을 눌렀을 때만 실행한다. GitHub API에 토큰을 보내며 CDN 리디렉션에는 토큰을 전달하지 않는다. APK는 릴리스 SHA-256, 파일 크기, 패키지 이름, 버전, 현재 앱 서명 인증서 검증을 모두 통과해야 설치 화면을 연다. API에 해시가 없는 APK나 서명이 다른 APK는 설치하지 않는다. 비공개 릴리스 토큰으로 실제 다운로드 및 Android 설치는 아직 검증하지 않았다. 

## 대상 환경
- Galaxy Z Fold5: 최신 Android 17(One UI 9, 지역 및 통신사별 차이)
- Galaxy Tab S8 Ultra: 최신 Android 16(One UI 8, 지역 및 통신사별 차이)
- Windows 11: Edge / Chrome / Firefox
- Steam Deck / SteamOS: 데스크톱 모드 Firefox / Chrome
- APK minSdk 30 (Android 11), targetSdk 36 (Android 16). Android 17은 호환 모드로 설치되며 Android 17 target SDK용 새 LAN 권한 적용은 후속 작업. 실제 기기에서 검증하지 못했다.

## 구성
- Java 8 소스 / Android SDK 36. 외부 앱 라이브러리 없음.
- `ClientActivity` / `PeerClient`: Android 네이티브 PIN 연결, 폴더 목록, MediaPlayer/VideoView 스트리밍, 이미지 표시, SAF 저장. `/api/list` 읽기 전용 API.
- `MainActivity`: 전체/지정 폴더 공유, 주소 선택, 시작/정지, 연결 코드 팝업 및 탐색 탭
- `ShareService`: 알림을 표시하는 foreground service, 네트워크 변경 시 중지
- `FileStore` / `AndroidVolumes`: 허용된 공용 볼륨을 읽기 전용으로 탐색.
- `Discovery`: DNS-SD 서버 광고 및 주변 서버 자동 발견, 같은 IPv4 서브넷 제한.
- `AndroidStore`: Storage Access Framework의 로컬 폴더 읽기
- `BridgeServer`: 제한된 read-only HTTP/1.1, 세션 인증, 안전한 파일명 표시, 단일 byte range
- `Networks`: 사설 IPv4 Wi-Fi/핫스팟/USB/Ethernet/BT PAN 주소만 후보로 표시
- 수신 서버는 선택한 IP에만 바인딩하고 같은 IPv4 서브넷의 연결만 허용한다. IP 고정 연결 + Host 검증 + 무작위 8자리 코드(분당 IP별 로그인 시도 제한) + IP 연계 세션 쿠키.
- HTML/SVG 등 실행 가능한 콘텐츠는 브라우저에서 실행하지 않고 다운로드한다. 직접 파일 경로를 받지 않고 서버가 부여한 난수 ID만 사용한다.

## 보안 관련 주의
**테스트 프리뷰, 보안 감사를 받은 제품이 아니다. HTTP 평문 통신이므로 공개/공용 Wi-Fi에서는 사용하지 말 것.** 같은 네트워크의 공격자가 패킷을 감청할 수 있다. 외부 포트포워딩 및 인터넷 노출 금지. 코드와 세션은 서버를 다시 시작할 때 바뀐다. 원본 수정·삭제·업로드·외부 파일 릴레이·원격 조작은 제공하지 않는다. HTTPS 및 기기별 승인/철회, QR, WebDAV, 데스크톱 호스팅은 향후 작업. 네트워크가 기기 간 연결을 막거나, Bluetooth가 IP 네트워크를 제공하지 않으면 연결 불가. 브라우저 코덱에 따라 일부 동영상은 다운로드가 필요하다.

## 빌드 (Linux/WSL)
공식 JDK21, Android SDK Platform 36, Build-Tools 35.0.0 및 zip 설치.
```sh
sdkmanager "platforms;android-36" "build-tools;35.0.0"
./test.sh
./build.sh
```
`ANDROID_SDK_ROOT` 또는 `ANDROID_HOME`을 SDK 위치로 설정한다. 처음 빌드 시 개발 서명 키를 로컬 생성한다. 키를 안전한 별도 저장소에 보관하면 이후 APK를 업데이트할 수 있다. 0.1.0 테스트용 서명과 0.1.2 이후 고정 개발 서명을 사용한다. 0.1.0을 사용 중이라면 제거 후 0.1.3을 설치해야 한다. 0.1.2 사용자는 앱 제거 없이 그대로 업데이트 가능하다. 직접 다른 키로 빌드한 경우에도 기존 앱 제거가 필요할 수 있다. 개인 서명 키/비밀번호는 git에 포함하지 않는다.

## v0.1.3 변경 사항
- 0.1.2 브라우저 로그인 오류 재현: 실제 Chromium 폼 제출 시 `Referrer-Policy: no-referrer`로 인해 `Origin: null`이 전송되어 정상 PIN도 403을 반환했다. `same-origin`으로 변경 후 실제 Chromium 로그인, 목록, 다운로드를 검증했다.
- Android 연결 및 탐색 화면을 네이티브로 추가. 서버/클라이언트 양쪽에 최신 APK 설치 필요. PC 브라우저 접근 유지.
- 다크 UI 및 공유·접속·설정 탭 정리. 공유 시작 버튼과 PIN을 상단에 배치.
- HTTP LAN 스트리밍을 위해 Android cleartext 허용. 네이티브 클라이언트는 선택한 같은 서브넷 IPv4 및 고정 포트로만 URL을 구성하고 HTTP 요청의 프록시/리디렉션을 비활성화한다. GitHub 업데이트는 계속 HTTPS만 허용한다.

## 검증
- 공식 Android SDK 36으로 컴파일 → DEX 변환 → APK 생성 → 서명 검증 완료.
- JVM 테스트: 49개 통과(인증 실패, 세션 쿠키, 경로 차단, HTML 이스케이프, 전체 바이트 및 range 응답, HEAD, 쓰기 요청 거부, 서버 중지, 전체 저장소 경계·심볼릭 링크 차단, 8자리 PIN, 페이지 이동, 업데이트 버전 비교·다운로드 URL·해시 형식 검증 등).
- Chromium 실제 브라우저: 0.1.2의 정상 PIN 제출 403 재현, 0.1.3 정상 PIN 제출 200·목록 표시·다운로드 내용 일치.
- Native HTTP 통합: 동일 프로토콜의 HttpURLConnection 로그인, 루트 및 하위 폴더 JSON, Range, 다운로드 정확 바이트 검증.
- Galaxy 기기에서 실제 접속 피드백을 받았지만 v0.1.3의 실제 기기 전체 볼륨·자동 검색·핫스팟 통신 및 화면 꺼진 상태의 지속 재생은 미검증. 첫 설치 시 테스트용 폴더와 파일로 확인 권장.

Android 공식 참고:
- https://developer.android.com/training/data-storage/shared/documents-files
- https://developer.android.com/develop/background-work/services/fgs/service-types
- https://developer.android.com/privacy-and-security/local-network-permission

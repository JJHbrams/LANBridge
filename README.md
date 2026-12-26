# LAN Bridge 0.1.0 (test preview)

로컬 Wi-Fi/개인 핫스팟에서 Android 기기의 선택한 폴더를 브라우저로 읽는 초경량 서버.
광고, 클라우드, 분석 SDK, 외부 의존성, 외부 발신 연결이 없다. 원본은 읽기 전용이다.

## 사용 방법
1. Galaxy Z Fold5 또는 Galaxy Tab S8 Ultra에 APK 설치. 첫 설치 시 Android 설치 앱 권한을 허용해야 할 수 있다. 설치 후 해당 권한은 필요하지 않다.
2. LAN Bridge를 실행하고 내부 저장소나 SD 카드의 폴더를 선택한다(예: Movies, DCIM 하위). Android가 전체 저장소 루트나 Download 루트 선택을 제한할 수 있다.
3. Wi-Fi 또는 개인 핫스팟을 선택하고 공유 시작. 서버가 표시한 주소(예: http://192.168.0.12:8765/)를 다른 기기의 Chrome, Edge, Samsung Internet 또는 Firefox에서 연다.
4. 폰에 표시된 32자리 연결 코드를 입력한다. 파일 목록, 영상·이미지·오디오 미리보기, 다운로드 가능. 상대 기기에는 앱 설치가 필요 없다.
5. 공유 종료 후 앱 또는 알림에서 공유 중지. 반대 Android 기기에서도 똑같이 설치하고 폴더를 공유할 수 있다.

## 대상 환경
- Galaxy Z Fold5: 최신 Android 17(One UI 9, 지역 및 통신사별 차이)
- Galaxy Tab S8 Ultra: 최신 Android 16(One UI 8, 지역 및 통신사별 차이)
- Windows 11: Edge / Chrome / Firefox
- Steam Deck / SteamOS: 데스크톱 모드 Firefox / Chrome
- APK minSdk 30 (Android 11), targetSdk 36 (Android 16). Android 17은 호환 모드로 설치되며 Android 17 target SDK용 새 LAN 권한 적용은 후속 작업. 실제 기기에서 검증하지 못했다.

## 구성
- Java 8 소스 / Android SDK 36. 외부 앱 라이브러리 없음.
- `MainActivity`: 폴더 권한 선택, 주소 선택, 시작/정지, 접속 정보
- `ShareService`: 알림을 표시하는 foreground service, 네트워크 변경 시 중지
- `AndroidStore`: Storage Access Framework의 로컬 폴더 읽기
- `BridgeServer`: 제한된 read-only HTTP/1.1, 세션 인증, 안전한 파일명 표시, 단일 byte range
- `Networks`: 사설 IPv4 Wi-Fi/핫스팟/USB/Ethernet/BT PAN 주소만 후보로 표시
- 수신 서버는 선택한 IP에만 바인딩하고 같은 IPv4 서브넷의 연결만 허용한다. IP 고정 연결 + Host 검증 + 무작위 코드(128 bit) + IP 연계 세션 쿠키.
- HTML/SVG 등 실행 가능한 콘텐츠는 브라우저에서 실행하지 않고 다운로드한다. 직접 파일 경로를 받지 않고 서버가 부여한 난수 ID만 사용한다.

## 보안 관련 주의
**테스트 프리뷰, 보안 감사를 받은 제품이 아니다. HTTP 평문 통신이므로 공개/공용 Wi-Fi에서는 사용하지 말 것.** 같은 네트워크의 공격자가 패킷을 감청할 수 있다. 외부 포트포워딩 및 인터넷 노출 금지. 코드와 세션은 서버를 다시 시작할 때 바뀐다. 원본 수정·삭제·업로드·외부 서버·원격 조작은 제공하지 않는다. HTTPS 및 기기별 승인/철회, mDNS/QR, WebDAV, 데스크톱 호스팅은 향후 작업. 네트워크가 기기 간 연결을 막거나, Bluetooth가 IP 네트워크를 제공하지 않으면 연결 불가. 브라우저 코덱에 따라 일부 동영상은 다운로드가 필요하다.

## 빌드 (Linux/WSL)
공식 JDK21, Android SDK Platform 36, Build-Tools 35.0.0 및 zip 설치.
```sh
sdkmanager "platforms;android-36" "build-tools;35.0.0"
./test.sh
./build.sh
```
`ANDROID_SDK_ROOT` 또는 `ANDROID_HOME`을 SDK 위치로 설정한다. 처음 빌드 시 개발 서명 키를 로컬 생성한다. 키를 안전한 별도 저장소에 보관하면 이후 APK를 업데이트할 수 있다. 이 배포본은 테스트용 서명으로 빌드되었으므로 직접 새 키로 빌드한 APK는 최초 배포본과 서명이 달라 기존 앱을 제거해야 설치될 수 있다. 개인 서명 키/비밀번호는 git에 포함하지 않는다.

## 검증
- 공식 Android SDK 36으로 컴파일 → DEX 변환 → APK 생성 → 서명 검증 완료.
- JVM 테스트: 18개 통과(인증 실패, 세션 쿠키, 경로 차단, HTML 이스케이프, 전체 바이트 및 range 응답, HEAD, 쓰기 요청 거부, 서버 중지 등).
- Galaxy 기기 실제 실행/폴더 접근/핫스팟 통신/화면 꺼진 상태의 지속 재생은 미검증. 첫 설치 시 테스트용 폴더와 파일로 확인 권장.

Android 공식 참고:
- https://developer.android.com/training/data-storage/shared/documents-files
- https://developer.android.com/develop/background-work/services/fgs/service-types
- https://developer.android.com/privacy-and-security/local-network-permission

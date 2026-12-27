![LANE — 로컬 네트워크 파일 탐색기](assets/banner.jpg)

[English](README.md) · **한국어** · [릴리스](https://github.com/JJHbrams/LANBridge/releases)

# 내 기기들의 하나의 파일 탐색 공간

LANE(구 LAN Bridge)는 Android 폰·태블릿의 저장소를 동일 로컬 네트워크에서 다른 Android 기기나 PC 브라우저로 탐색하는 도구입니다. 원본을 변경하지 않으며 외부 서버 릴레이나 클라우드 저장소가 필요하지 않습니다.

> **0.2.1:** 탭·폴더 트리의 개별 박스/그림자 정리, 이미지·영상 썸네일 및 파일 형식별 아이콘 추가. [현재 검증 기록](docs/0.2.1-verification.md). 0.2.0과 동일한 고정 배포 키를 사용하므로 덮어쓰기 업데이트가 가능합니다. 구 0.1.x만 최초 1회 재설치가 필요합니다.

### 브라우저 탐색기

![실제 0.2.1 격자 미리보기, 합성 파일](docs/screenshots/web-preview-grid.png)

*실제 브라우저 UI에서 합성 JPEG 썸네일 응답과 파일 형식별 아이콘을 확인한 화면입니다.*

![실제 웹 탐색기, 합성 테스트 파일](docs/screenshots/web-desktop.png)

*실제 제품 코드를 로컬 BridgeServer에서 실행해 합성 파일을 탐색한 화면입니다.*

<details>
<summary>좁은 화면의 브라우저 레이아웃</summary>

<img src="docs/screenshots/web-mobile.png" width="360" alt="실제 모바일 브라우저 탐색기">

</details>


### Android 네이티브 탐색기

![실제 0.2.1 Android 네이티브 미리보기 격자](docs/screenshots/android-preview-grid.png)

| 폰: 파일 목록 | 폰: 접을 수 있는 트리 |
|---|---|
| <img width="275" src="docs/screenshots/android-phone.png" alt="실제 Android 파일 목록"> | <img width="275" src="docs/screenshots/android-tree.png" alt="실제 Android 폴더 트리"> |

![실제 확장 화면 네이티브 탐색기](docs/screenshots/android-tablet.png)

*실제 Android API 36 에뮬레이터에서 합성 저장소를 탐색한 네이티브 View 캡처입니다. 실기 사진이나 목업이 아닙니다.*


## 주요 기능

| 기능 | 동작 |
|---|---|
| 파일 탐색 | 접을 수 있는 지연 로딩 폴더 트리, 경로 표시 및 이동, 이전·다음·상위·홈·새로고침, 목록/격자, 현재 폴더 검색 및 정렬. |
| 미디어 썸네일 | 공유 Android에서 작은 JPEG로 생성하고 화면에 보이는 미디어만 지연 요청. 지원하지 않는 파일이나 구버전 서버는 포맷 아이콘으로 대체하며 원본 영상·이미지를 썸네일 때문에 다운로드하지 않습니다. |
| Android 연결 | 인증 연결을 별도 관리하며 저장된 서버 세션이 유효한 동안 재입력 없이 탐색을 다시 열 수 있습니다. |
| 파일 열기 | Android는 읽기 전용 탐색 가능 content URI와 MIME으로 호환 앱에서 열기, 웹은 미디어 미리보기 또는 다운로드. 실제 호환 여부는 설치 앱·브라우저에 따릅니다. |
| 공유 | 접근 가능한 공용 저장소 전체가 기본(권한 필요), 지정 로컬 폴더 옵션. 시스템 및 앱 보호 저장소 제외. |
| PC | Windows/Linux/SteamOS 브라우저에서 공유 주소로 접속. PC 전용 프로그램 설치 불필요. |
| 업데이트 | 공개 GitHub 릴리스를 수동 확인하며 PAT 불필요. SHA-256, 패키지 ID, 버전, 서명을 검증하여 시스템 설치 화면 표시. |

## 사용 방법

1. [GitHub 릴리스](https://github.com/JJHbrams/LANBridge/releases)에서 검증된 APK를 설치합니다. 0.1.x 사용자는 필요한 설정을 기록한 뒤 0.2.0으로 한 번 재설치하세요.
2. 공유 Android의 **공유** 탭에서 네트워크와 공유 범위를 선택한 뒤 시작합니다. 전체 공용 저장소는 Android 설정에서 명시적으로 권한을 허용해야 합니다.
3. 접속 Android의 **기기** 탭에서 서버를 검색하거나 IPv4 주소를 직접 입력하고, 제공된 8자리 연결 코드를 입력합니다. 저장된 연결은 **파일** 탭에서 탐색합니다.
4. Windows/Linux는 공유 기기에 표시된 주소를 브라우저에 입력하고 코드를 인증합니다.
5. 사용을 마치면 공유를 중지합니다.

## 보안과 지원 범위

- 신뢰하는 개인 Wi-Fi/핫스팟 전용 HTTP 연결입니다. 코드 인증은 전송 암호화(TLS)가 아닙니다.
- 읽기 전용 탐색기입니다. SMB/WebDAV, 인터넷 공개 서버, 파일시스템 마운트, 동기화, 원격 조작 앱이 아닙니다.
- Android/data, Android/obb, 시스템 및 앱 전용 파일은 공유하지 않습니다.
- 네트워크의 멀티캐스트 또는 기기 격리 정책에 따라 자동 검색이 되지 않을 수 있습니다. 직접 IP로 시도할 수 있습니다.
- 업데이트는 같은 서명과 패키지 ID(`io.lanbridge`)가 필요합니다. 0.1.x는 0.2.0과 인증서가 달라 덮어쓰기 업데이트가 되지 않습니다. 이번 전환 시 기존 연결 및 설정이 삭제됩니다. 0.2.1부터는 0.2.0의 고정 배포 인증서를 유지하고 versionCode를 증가시킵니다.
- Android 11+는 명시된 최소 지원 버전입니다. Fold5, Tab S8 Ultra, Windows 11, SteamOS는 목표 환경이며 실기 호환 인증이 아닙니다.

## 구조

```mermaid
flowchart LR
    A["Android 공유 기기"] --> B["범위 제한 읽기 전용 저장소"]
    A --> C["로컬 HTTP 서버 / 코드 인증"]
    C --> D["Android 네이티브 탐색기"]
    C --> E["PC/모바일 브라우저"]
    D --> F["MIME / 탐색 가능한 content URI"]
    E --> G["미리보기 / 다운로드"]
    D -. 수동 업데이트 .-> H["공개 GitHub 릴리스"]
```

서버는 사용자가 선택한 로컬 네트워크 인터페이스에 바인딩합니다. 폴더·파일 ID는 불투명 식별자이며, 탐색과 인증은 별도 상태입니다.

## 개발

```sh
./test.sh
./build.sh --dev
# Playwright + Chromium 설치 후:
CHROMIUM_PATH=/path/to/chromium python tests/browser_login.py build/test
CHROMIUM_PATH=/path/to/chromium python tests/browser_explorer.py
CHROMIUM_PATH=/path/to/chromium python tests/browser_previews.py
python3 tests/upgrade_gate.py
```

빌드: JDK 21, Android SDK 플랫폼 36 및 Build Tools 35.0.0. 개발 APK는 `dist/dev/`에 생성되며 기본 개발 빌드에서만 테스트 키를 자동 생성합니다. 배포 빌드는 기존 배포 키를 필수로 요구하고 서명 전후 인증서 지문을 검증합니다. [배포 서명 및 검증 절차](docs/release-signing.md)를 참고하세요. 키와 인증 토큰은 저장소에 커밋하지 마세요.

- [제품 기획과 수용 기준](docs/design/0001-unified-explorer.md)
- [검증 결과와 제한](docs/verification.md)
- [Android 런타임 회귀 테스트](tests/android-runtime/README.md)
- [인터랙티브 디자인 시안](design/prototype/index.html) (합성 데이터만 사용하며 실제 제품 화면이 아님)

업데이트 연속성을 위해 원래 저장소 URL 및 Android 패키지 ID를 유지합니다.

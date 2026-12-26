---
id: 0001-unified-explorer
title: LANE: Unified local-network explorer
tier: L
status: approved
issue:
owner: maintainer
created: 2026-12-27
---

# LANE: Unified local-network explorer

> Product design / technical contract. LANE is a proposed display brand; package ID remains `io.lanbridge`. Existing repository and signing identity remain unchanged. A UI prototype is not a shipping-product screenshot.

## 1. 의도 (Intent)

| 항목 | 내용 |
|---|---|
| 문제 | LANBridge는 파일 열기와 접속 기능은 있지만, 사용자의 실제 목적(멀리 있는 내 다른 기기의 저장소를 로컬 파일 탐색기처럼 탐색)이 단절됨. 웹과 Android 각각 기능과 상태가 다르게 발전했고, 홈만 있는 탐색 UI와 인증 재입력으로 이동 비용이 큼. |
| 왜 지금 | 공개 배포·업데이트 전에 사용자가 기대하는 공통 파일 탐색 UX와 설계를 고정. 반복적인 소규모 핫픽스·서명 변경·실기 미검증을 방지. |
| 주 사용자 | Android 폰·태블릿을 공유 호스트/클라이언트로 바꿔 쓰고, Windows 11과 SteamOS 브라우저에서 같은 폴더를 탐색하는 개인 사용자. |
| 불변식 | 읽기 전용 원본, LAN 직접 연결, 저장소 범위 검증, 외부 릴레이/광고/추적 없음, 외부 통신은 명시적 업데이트 확인/다운로드만, 업데이트 서명 연속성, 접속 인증과 탐색 상태 분리. |
| 비목표 | 인터넷 공개 파일 서버, 동기화·쓰기·삭제·이동, Windows/Linux 전용 설치 앱, 무단 APK 설치, 전역 파일시스템 마운트, WebDAV/SMB 서버, 미디어 트랜스코딩. HTTPS 신뢰 설정은 후속 설계 주제로 남김; 이번에는 신뢰하는 개인 LAN에서 HTTP임을 명시. |

## 2. 수용 기준 (Acceptance)

| ID | 수용 기준 | 검증 방법 |
|---|---|---|
| AC-1 | Android와 Web에서 뒤로·앞으로·상위·새로고침·루트, 클릭 가능한 breadcrumb. 새 경로 이동은 forward history만 절단; refresh는 기록 불변; 루트에서 상위 버튼 비활성. | 동일 navigation vectors로 Java/JVM 및 브라우저 자동화. 실제 경로 이동 시 확인. |
| AC-2 | 좌측 폴더 트리: 펼치기·접기·숨기기·다시 열기; 현재 경로 및 조상 강조, 폴더 클릭으로 이동, 파일 목록과 일치. 초기부터 전체 저장소를 재귀 스캔하지 않음. | 브라우저와 Android UI에서 3단계 폴더 진입, tree toggle, 현재 노드 하이라이트; tree API는 dirs 전용 및 pagination 검증. |
| AC-3 | 넓은 화면에서 트리와 목록 동시 표시, 좁은 화면에서 트리를 drawer로 사용. 폴더·툴바·경로는 작은 화면에서도 가로 잘림 없이 접근 가능, 회전/폴드 전환 시 탐색 이력 유지. | 360×800, 800×1280, 1280×800, 1440×900 브라우저 viewport 확인. Android 36 런타임(에뮬레이터 또는 실제 단말) screenshot 및 조작 검증. |
| AC-4 | 서버 연결 상태와 파일 탐색 워크스페이스 분리. 연결 후 탐색을 닫아도 같은 peer의 인증·탐색 상태 복원; 다른 peer와 상태 혼입 없음. 서버 재시작·인증 만료·명시적 연결 해제 시 해당 세션만 재인증. | 두 mock peer 간 왕복 및 세션 재사용, HTTP 403/재인증·logout 테스트. Android 실제 연결 흐름 확인. |
| AC-5 | 파일 목록에 이름·유형·크기·수정일(확인 가능한 경우), 폴더 우선, 정렬·현재 폴더 검색/필터, 목록/그리드 전환, 접근성 이름 및 선택 표시. | 파일 200+ fixture: 전체 범위 검색·정렬·페이지 이동; 유효하지 않은 필터·메타데이터 테스트; UI screenshot. |
| AC-6 | 파일 탭 시 Android 호환 앱으로 MIME/seekable content URI, 별도 메뉴로 앱 선택·미리보기·저장. Web은 브라우저 미리보기 또는 다운로드, PC 로컬 등록 앱을 원격 파일에 직접 연결한다고 주장하지 않음. | MIME/Range/cache 테스트, Android 다른 앱 열기 handler 및 미지원 폴백 실기 또는 emulator에서 확인. Web 실제 Chromium 다운로드와 미디어 seek. |
| AC-7 | 공유 카드: 상태, 정확한 주소·연결 코드·범위·시작/중지; 전체 공용 저장소 기본 + 권한 승인, 지정 폴더 선택 옵션. Android/data·obb·시스템 및 전용 저장소 제외. | 권한 거절·허용·중지 상태, root 격리 fixture, 네트워크 변경 시 종료 확인. |
| AC-8 | 디렉토리 조회·tree·stat·download 모두 승인된 opaque ID만 사용; 서버는 scope 외 경로, 심볼릭 탈출, 쓰기 요청 및 인증 없는 파일 요청 거절. MIME 활성 HTML은 다운로드만. | 경로/ID 변조, 범위, Host/Origin, auth, 쓰기 거절 및 보호 폴더 테스트. |
| AC-9 | 인증 실패·서버 오프라인·디렉토리 삭제·전송 실패 시 이유와 재시도 표시. 늦은 응답이 이전 폴더/다른 peer 화면을 덮지 않음. 로딩 중 이중 귀환 및 오래된 tree 선택은 무해. | 장애 fixture 및 request-generation test; 빠른 클릭·back/forward, stale response 확인. |
| AC-10 | 공개 GitHub release 조회·다운로드에 PAT 불필요. 기존 앱의 PAT 제거 가능/미사용. 명시적인 확인→다운로드→SHA-256/크기/패키지·버전·서명 검증→Android 시스템 설치. 서명 불일치/다운그레이드 거부. | 공개 REST 응답 및 asset checksum, mock 악성 URL/digest/version, 기존 0.1.4→새 버전 APK 인증서 일치. Android installer 실제 검증. |
| AC-11 | 앱 브랜드·아이콘·레이아웃·Web 스타일 일관성. 데스크톱과 폰에서 읽기 쉬운 간격/명확한 상태 및 터치 target, 키보드 탐색과 tooltips. | 시안 기반 리뷰, 실제 구현물 screenshot 비교, WCAG 대비 측정, 키보드·모바일 터치용 viewport 검사. |
| AC-12 | 새 공식 릴리스는 빌드·정적 검증·자동 회귀·실제 브라우저·Android 앱 런타임 smoke·서명 검증을 통과해야 게시. 실기 미검증 작업을 완료 처리하지 않음. README는 측정 근거·실제 제품 스크린샷에 한정. | 증거 파일, 테스트 명령/로그, APK SHA-256, release manifest, README hygiene 확인. 물리 기기 전용 항목은 명시적으로 분리. |

## 3. 확정 사실 (Findings)

| 항목 | 확인된 사실 | 설계 반영 |
|---|---|---|
| 현행 APK | v0.1.4 APK 빌드 및 서명 확인, 69 JVM tests, Chromium 브라우저 로그인/다운로드 실측 통과. Android 앱 runtime/호환앱 미검증. | 테스트 계층별 주장 분리; 런타임 gate 추가. |
| 배포 | GitHub 저장소 public 확인. v0.1.4 source 커밋 825c921, APK 사용자 전달, 릴리스 게시 전 단계. | 공개 REST 사용, v0.1.3 이상 같은 인증서 유지. |
| 현재 탐색 | Java ClientActivity/PeerClient, BridgeServer 웹에 독립 탐색; web 이전 폴더 href만, Android history stack up/down 혼용. | 네비게이션 의미를 별도 모델로 명시하고 같은 벡터를 양쪽에 적용. |
| 설계 근거 | [WinSCP navigation](https://winscp.net/eng/docs/task_navigate) 및 [file panels](https://winscp.net/eng/docs/ui_file_panel): tree, breadcrumb, back/forward/up/refresh. [Dolphin panels](https://docs.kde.org/stable_kf6/en/dolphin/dolphin/panels.html), [Android adaptive layouts](https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout): 확장 화면에 지원 pane, 좁은 화면 전환. | 익숙한 탐색어휘; tree와 목록을 별개 UI가 아닌 동일 선택 모델로 연결. |
| 기기 | Galaxy Z Fold5, Tab S8 Ultra, Windows 11, Steam Deck/SteamOS 브라우저가 대상. | adaptive, 키보드·터치, 웹 무설치 유지. 실제 대상 OS 버전은 단말에서 확인 필요. |
| 기존 범위 | SAF 지정 폴더 또는 공용 볼륨, 읽기 전용 ID/인증 및 Range. | 기존 안전한 성질 유지하고 tree 전용 API·부모 메타데이터 추가. |
| 설치 환경 | 공식 Android SDK 36, JDK, 실제 Chromium headless. 별도 개발 환경. | 에뮬레이터 실제 실행 여부는 실측으로 판단. |

## 4. 유스케이스 / 시나리오

```mermaid
flowchart LR
  U["개인 사용자"] --> Dev["기기 관리"]
  U --> Ex["파일 워크스페이스"]
  U --> Share["내 기기 공유"]
  U --> Set["앱 설정 / 업데이트"]
  Dev --> P["검색 → 인증 → 연결 목록"]
  Ex --> N["tree · breadcrumb · 이력"]
  N --> O["열기 / 미리보기 / 저장"]
  Share --> Scope["공용 저장소 또는 지정 폴더"]
  P -. 독립 연결 .-> Ex
  O --> A["Android 호환 앱 / PC 브라우저"]
  Set --> G["GitHub 공개 릴리스"]
```

**주 시나리오**: 폰 공유 시작 → 태블릿 기기 등록/PIN → 파일 탭에서 저장소 탐색 → Movies 폴더 진입 → 호환 앱에서 영상 재생 → 탐색 화면 닫음 → 다시 파일 탭으로 열어 같은 peer/경로 유지. PC에서는 주소 접속 → PIN → 동일 tree/경로/탐색 이력 → 미리보기/다운로드.

**예외 시나리오**: 서버 중지 → 연결 목록에는 오프라인 표시, explorer 내용은 로딩 실패로 표시하되 기존 경로 유지 → 동일 주소가 재등장해도 세션 만료 시 사용자에게 새 코드 요청. Refresh 실패 시 이력 이동 없음. 저장 취소·전송 실패는 부분 상태를 안내한다.

## 5. 파이프라인 (flowchart)

```mermaid
flowchart TD
  D["Device session manager"] --> E["Explorer workspace: peer + current path + history + tree state"]
  E --> C{"Navigation action"}
  C -->|back/forward/up/crumb/tree| R["Resolve target opaque node"]
  C -->|refresh/sort/filter| R
  R --> Q["Versioned read-only API; generation token"]
  Q -->|valid data matching request| S["Commit snapshot/history; sync tree + breadcrumb + rows"]
  Q -->|stale/inaccessible/timeout| F["Discard stale; preserve previous snapshot; show error/retry"]
  S --> M["File open / preview / save"]
  M --> A["Range reader, URI grant / Web download"]
```

## 6. 액션 · 상태 전이 (action diagram)

```mermaid
stateDiagram-v2
  [*] --> Unpaired
  Unpaired --> Pairing: discover/select/PIN
  Pairing --> Connected: valid session
  Pairing --> Unpaired: denial/error
  Connected --> Browsing: open workspace
  Browsing --> Connected: close workspace
  Browsing --> Browsing: nav/refresh/switch pane
  Connected --> Offline: network lost
  Browsing --> Offline: timeout/network lost
  Offline --> Connected: probe same session success
  Offline --> Expired: rejected cookies
  Expired --> Pairing: reauthenticate
  Connected --> Unpaired: disconnect
  Browsing --> Unpaired: disconnect
```

| 상태 | 저장/이벤트 | UI 반응 |
|---|---|---|
| Pairing | PIN 메모리 한 번 사용; 브라우저 origin 검증, 403 구분 | 코드 입력과 실패 이유 표시, 성공하면 기기 목록 |
| Connected | peer identity 및 인증 쿠키 저장, PIN 저장 금지 | 접속과 탐색 열기 구분 |
| Browsing | history + current node + tree expansion + sort/view/filter; 최신 request ID만 commit | toolbar enabled/disabled 동기화, breadcrumb/트리 강조 |
| Offline | 마지막 정상 메타데이터 유지, 쓰기·열기·다운로드 금지 | 오류·retry; 다른 기기는 사용 가능 |
| Expired/Unpaired | URI grant/ticket 폐기, 해당 peer 쿠키 제거. 네비게이션 저장값을 신뢰하지 않음 | 재인증 또는 기기 삭제; 다른 peer 영향 없음 |

## 7. 타이밍 (sequence)

```mermaid
sequenceDiagram
  participant U as 사용자
  participant N as Explorer state
  participant S as LAN API
  U->>N: folder A 선택
  N->>S: GET children A (request #1)
  U->>N: folder B 선택
  N->>S: GET children B (request #2)
  S-->>N: B 성공
  N-->>U: B snapshot commit
  S-->>N: A 지연 응답
  Note over N: request #1 무효 → discard, 역사 불변
  U->>N: refresh
  N->>S: GET children B
  S-->>N: 성공 또는 시간 초과
  N-->>U: 성공만 snapshot 갱신 또는 retry 제공
```

기존 연결 타임아웃(8초)과 읽기 타임아웃(15초)은 초기 상한으로 유지하되 지연/취소 테스트 결과에 따라 조정. 로컬 네트워크 실제 지연·코덱은 아직 측정하지 않음.

## 8. 데이터 (ER)

```mermaid
erDiagram
  PEER ||--o| CONNECTION : owns
  PEER ||--o{ EXPLORER_TAB : opens
  EXPLORER_TAB ||--o{ HISTORY_ENTRY : keeps
  EXPLORER_TAB ||--o{ TREE_STATE : keeps
  CONNECTION ||--o{ FILE_TICKET : permits
  PEER {
    string peerId PK
    string alias
    string endpoint
  }
  CONNECTION {
    string peerId FK
    string encryptedSession
    long lastSeen
  }
  EXPLORER_TAB {
    string tabId PK
    string peerId FK
    string currentNode
    int historyCursor
  }
  HISTORY_ENTRY {
    string tabId FK
    string nodeId
    string breadcrumb
  }
  TREE_STATE {
    string tabId FK
    string nodeId
    bool expanded
  }
  FILE_TICKET {
    string opaqueId PK
    string peerId FK
    long expiresAt
  }
```

기존 암호화 세션은 peer endpoint 단위로 마이그레이션. 서버 재시작/인증 거절 시 CONNECTION과 FILE_TICKET만 무효화하고 별개의 최근 기기/탐색 상태는 안전한 root 재확인 후 복원. 명시적인 기기 삭제는 연결·탭·기록·ticket을 cascade 제거.

## 9. 변경 지점

| 파일 | 변경 |
|---|---|
| `src/main/java/io/lanbridge/BridgeServer.java` | API의 node/부모, 검색·정렬·folder-only paging·정적 브라우저 UI, 기존 경로 호환성 유지 |
| `src/main/java/io/lanbridge/FileStore.java`, `src/main/java/io/lanbridge/AndroidStore.java` | 파일 메타데이터 보완, canonical scope 유지 |
| `src/main/java/io/lanbridge/PeerClient.java`, `src/main/java/io/lanbridge/PeerSessions.java` | API·연결 상태·인증·탐색 상태 모델 분리 |
| `src/main/java/io/lanbridge/NavigationHistory.java` | back/forward/up/refresh의 순수 모델과 스냅샷 |
| `src/main/java/io/lanbridge/ClientActivity.java`, `src/main/java/io/lanbridge/MainActivity.java` | 파일 워크스페이스·기기·공유·설정, 적응형 sidebar, toolbar·breadcrumb·파일액션 |
| `src/main/assets/explorer/index.html`, `src/main/assets/explorer/app.js`, `src/main/assets/explorer/style.css` | 동일한 의미의 브라우저 탐색기, 외부 리소스 없음 |
| `src/main/java/io/lanbridge/Updater.java`, `src/main/java/io/lanbridge/UpdatePolicy.java` | 공개 release API, 무인증, signature/digest 유지 |
| `src/main/AndroidManifest.xml`, `src/main/res/values/styles.xml` | 브랜드·테마, package/signing identity 유지 |
| `tests/ExplorerTest.java`, `tests/browser_explorer.py`, `tests/NativeHttpFlowTest.java`, `tests/BridgeServerTest.java` | 동일 navigation 사례, 실제 Chromium e2e·HTTP API·기존 회귀 |
| `README.md`, `docs/design/0001-unified-explorer.md` | 제품 설명·사실표·검증된 실제 제품 스크린샷, 제약과 추적성 |

## 10. 잠재 문제 & 대응

| 문제 | 대응 |
|---|---|
| Android 실제 단말·emulator의 availability | 설치/런타임 테스트 가능한 SDK 이미지 확보 시도. 불가하면 Android gate 실패로 명시하고 공식 배포 보류; 사용자 단말에서 확인 전 성공 주장 금지. |
| 브라우저와 Android의 history semantics divergence | 동일 test vector 및 API 계약 기반 독립 구현. 에지 케이스를 양쪽에서 시험. |
| 주소가 바뀌거나 다른 peer가 같은 IP 사용 | 서버 identity와 기존 인증 유효성 확인, 강제 root 재검증. 이름/IP만으로 신뢰 승격 금지. |
| 폴더가 크거나 메타데이터 접근 제한 | dirs-only 요청과 제한된 page size. 권한 실패는 부분 오류, 파일 날짜 미확인 표시. |
| 원격 파일 호환 앱 content URI 지원 | Android OS의 기본 MIME chooser, 읽기 전용 seekable FD, 미지원 시 내장/저장. 기기별 검증 필요. |
| 소스 공개와 개인 데이터 보호 | 인증키·세션·서명키·실사용 파일·실주소 미포함; README 샘플/스크린샷 위생 점검. |
| HTTPS 미지원 | 신뢰 가능한 개인 LAN으로 제한. TLS 자체서명·브라우저 인증서 UX는 별도 설계 전까지 암호화라고 주장하지 않음. |
| APK 공개 업로드 승인 게이트 | 사용자 이미 공개 및 릴리스 의사 명시. 도구가 별도 승인을 요구하고 받을 수 없으면 승인 없이 우회하지 않고 패키지 및 커밋 보존. |

## 11. 착수 순서

- [x] 1. 상호작용 시안과 문서 검증; 사용자 행동을 재현할 수 있는 합성 데이터 프로토타입 (AC-1, AC-2, AC-3, AC-4, AC-5, AC-7, AC-11)
- [x] 2. API metadata/tree/filter, 격리·HEAD·paging 및 request failure 모델 (AC-1, AC-2, AC-5, AC-8, AC-9)
- [x] 3. Android 네이티브 작업공간: history/tree/breadcrumb, 연결 복원·MIME actions·adaptive layout (AC-1, AC-2, AC-3, AC-4, AC-5, AC-6, AC-7, AC-9, AC-11)
- [x] 4. Web 탐색기: 동일 toolbar/sidebar, 파일 열기/다운로드/미리보기 (AC-1, AC-2, AC-3, AC-4, AC-5, AC-6, AC-8, AC-9, AC-11)
- [x] 5. 공개 GitHub 무인증 업데이트, package/서명 검증, 기존 토큰 미사용·정리 (AC-10)
- [ ] 6. 양쪽 자동/실제 런타임 및 장애 회귀, 설치·SHA-256·README 사실 검증, 독립 증거 확인 후 릴리스 (AC-12)

> 구현·회귀 검증은 [검증 보고서](../verification.md)에 기록. 6번 배포 게이트는 기존 배포 서명 연속성 및 물리 단말 확인이 미해결이라 닫지 않는다.

## 12. 추적성

| AC | 구현 커밋 | 테스트 | 위험 항목 |
|---|---|---|---|
| AC-1 | 0.2.0 candidate branch | ExplorerTest / 브라우저 e2e | 경로 이력 혼선 |
| AC-2 | 0.2.0 candidate branch | tree API paging / responsive tree e2e | scope 이탈/과도 열거 |
| AC-3 | 0.2.0 candidate branch | UI screenshot/viewport / Android runtime | UI 잘림 |
| AC-4 | 0.2.0 candidate branch | session reuse/disconnect | peer간 쿠키 혼입 |
| AC-5 | 0.2.0 candidate branch | search/sort/paging | 불완전 탐색 |
| AC-6 | 0.2.0 candidate branch | MIME, range, external app/다운로드 | 실제 호환앱|
| AC-7 | 0.2.0 candidate branch | permission/start/stop | 의도치 않은 노출 |
| AC-8 | 0.2.0 candidate branch | auth/path/subnet tests | 파일 접근 탈출 |
| AC-9 | 0.2.0 candidate branch | stale/fail tests | 잘못된 상태 반영 |
| AC-10 | 0.2.0 candidate branch | update policy, signature, public asset | 서명/다운그레이드 |
| AC-11 | 0.2.0 candidate branch | 렌더링/접근성 | 사용 불가 |
| AC-12 | 0.2.0 candidate branch | 빌드·런타임·증거·release | 미검증 배포 |

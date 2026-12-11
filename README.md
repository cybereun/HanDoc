# HanDoc v2.0.0 — 안드로이드 HWP · HWPX 뷰어 & 간편 편집기

스마트폰과 태블릿(Android 8.0+, 삼성 DeX 대응)에서 **100% 오프라인(기기 내 처리)**으로 한글 문서를 원본 그대로 열고, 수정·S펜 서명·PDF 변환·암호 저장·출력까지 해결하는 안드로이드 네이티브 앱입니다.

## 주요 기능 (v2.0.0)

- **한글 원본 동일 조판 (`@rhwp/core` 0.9.2 Rust + WebAssembly + Pretendard/나눔명조 내장)**: HWP 5.0 · HWP 3.0 · HWPX · HML 문서를 원본과 동일한 쪽 분할·여백·다단·중첩 표·이미지·도형·수식·머리말/꼬리말·각주까지 벡터 SVG로 정밀 렌더링
- **읽기 UX**: 더블탭 확대/맞춤 토글, 화면 맞춤, 하단 페이지 빠른 이동(슬라이더·쪽 버튼), 롱프레스 텍스트 복사/바로 수정, 용지 야간 반전(눈 보호), 읽기 중 화면 꺼짐 방지
- **모바일 실전 편집 & S펜 서명**: 문단·표 셀 터치 수정, B/I/U/S·크기·색상·정렬 서식, 표 행/열 추가·삭제, 문단/새 표 삽입, **S펜/손글씨 투명 PNG 서명 패드**, 갤러리 사진 삽입, 새 한글 문서 템플릿 4종, 찾기 및 바꾸기, Undo/Redo
- **자동 임시 저장(Auto-Save Draft) & 복구**: 편집 중 2.5초 후 자동 임시 저장, 비정상 종료 시 홈 화면에서 원터치 초안 복구
- **PDF 변환 & 보안 저장 & 출력**: PDF → 편집 가능한 한글 변환(`importPdf`), 암호 걸어 저장(`exportHwpxWithPassword`/`exportHwpWithPassword`), 현재 쪽 고해상도 PNG 공유, Android `PrintManager` 무선 프린터 인쇄 및 A4 PDF 저장
- **삼성 DeX · 태블릿 대화면 & 키보드 단축키**: 가로 720dp 이상에서 좌측 쪽 탐색 사이드바 자동 표시 및 `Ctrl+S`/`F`/`H`/`Z`/`Y`/`P`/`E`/`0` 단축키 지원

## 배포 파일 및 웹사이트

- **최신 Release APK (R8 최적화·서명 완료)**: `dist/HanDoc-v2.0.0-release.apk`
- **홍보 및 APK 다운로드 웹사이트 (GitHub Pages)**: `docs/index.html` (실시간 누적/오늘 KST 방문자 및 누적 다운로드 카운터 내장)

## 빌드 및 테스트

```powershell
gradle testDebugUnitTest assembleRelease
```

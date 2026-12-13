# HanDoc

<p align="left">
  <a href="https://github.com/cybereun">
    <img src="https://img.shields.io/badge/Developer-Lebi__Cybereun-1E4E8C?style=flat-square&logo=github&logoColor=white" alt="Developer Lebi_Cybereun" />
  </a>
  <a href="https://github.com/cybereun/HanDoc/releases/latest">
    <img src="https://img.shields.io/github/v/release/cybereun/HanDoc?style=flat-square&color=0284C7&label=Release" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0%20%2B%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <a href="https://github.com/edwardkim/rhwp">
    <img src="https://img.shields.io/badge/Engine-rhwp%20(MIT)-EA580C?style=flat-square&logo=rust&logoColor=white" alt="Powered by rhwp" />
  </a>
  <a href="./LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-15803D?style=flat-square" alt="MIT License" />
  </a>
  <a href="https://cybereun.github.io/HanDoc/">
    <img src="https://img.shields.io/badge/Website-GitHub%20Pages-0F172A?style=flat-square&logo=githubpages&logoColor=white" alt="Website" />
  </a>
</p>

스마트폰과 태블릿(Android 8.0+, 삼성 DeX 대응)에서 **100% 오프라인(기기 내 처리)**으로 한글 문서를 원본 그대로 열고, 수정 · S펜 서명 · PDF 변환 · 암호 저장 · 출력까지 해결하는 안드로이드 네이티브 앱입니다.

- **공식 안내 · 다운로드 웹사이트**: https://cybereun.github.io/HanDoc/
- **최신 APK 다운로드 (GitHub Releases)**: https://github.com/cybereun/HanDoc/releases/latest

---

## 주요 기능 (v2.1.0)

- **앱 내 자동 업데이트 확인 & 원터치 설치**: GitHub Releases 최신 버전을 자동 감지해 홈 화면 배너 및 진행률 바로 새 APK를 바로 다운로드·업데이트 (기존 데이터·최근 문서 유지)
- **한글 원본 동일 조판 (100% 오프라인)**: HWP 5.0 · HWP 3.0 · HWPX · HML 문서를 원본과 동일한 쪽 분할 · 여백 · 다단 · 중첩 표 · 이미지 · 도형 · 수식 · 머리말/꼬리말 · 각주까지 벡터 SVG로 정밀 렌더링 (한글 대표 폰트 Pretendard · 나눔명조 내장)
- **읽기 UX**: 화면 맞춤, 더블탭 확대/맞춤 토글, 하단 페이지 빠른 이동(슬라이더 · 쪽 버튼), 롱프레스 텍스트 복사/바로 수정, 용지 야간 반전(눈 보호), 읽기 중 화면 꺼짐 방지
- **모바일 실전 편집 & S펜 서명**: 문단 · 표 셀 터치 수정, B/I/U/S · 크기 · 색상 · 정렬 서식, 표 행/열 추가 · 삭제, 문단/새 표 삽입, **S펜/손글씨 투명 PNG 서명 패드**, 갤러리 사진 삽입, 새 한글 문서 템플릿 4종, 찾기 및 바꾸기, Undo/Redo
- **자동 임시 저장(Auto-Save Draft) & 복구**: 편집 중 2.5초 후 자동 임시 저장, 비정상 종료 시 홈 화면에서 원터치 초안 복구
- **PDF 변환 · 보안 저장 · 출력**: PDF → 편집 가능한 한글 변환, 암호 문서 열기 및 암호 걸어 저장, 현재 쪽 고해상도 PNG 공유, Android `PrintManager` 무선 프린터 인쇄 및 A4 PDF 저장
- **삼성 DeX · 태블릿 대화면 & 키보드 단축키**: 가로 720dp 이상에서 좌측 쪽 탐색 사이드바 자동 표시 및 `Ctrl+S`/`F`/`H`/`Z`/`Y`/`P`/`E`/`0` 단축키 지원

---

## 빌드 및 테스트

```powershell
gradle testDebugUnitTest assembleRelease
```

---

## 개발자 정보 (Developer)

| 항목 | 정보 |
| :--- | :--- |
| **개발자** | **Lebi_Cybereun** |
| **GitHub** | [@cybereun](https://github.com/cybereun) |
| **공식 웹사이트** | https://cybereun.github.io/HanDoc/ |
| **릴리즈 & 다운로드** | https://github.com/cybereun/HanDoc/releases |
| **버그 제보 / 문의** | https://github.com/cybereun/HanDoc/issues |

---

## 오픈소스 사용 및 저작권 고지 (Third-Party Licenses & Acknowledgements)

HanDoc은 아래 오픈소스 프로젝트의 기술과 폰트를 바탕으로 제작되었으며, 각 프로젝트의 라이선스 조건을 준수합니다. 자세한 전문은 [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md)에서 확인하실 수 있습니다.

| 오픈소스 | 용도 | 저작권자 | 라이선스 |
| :--- | :--- | :--- | :--- |
| **[edwardkim/rhwp](https://github.com/edwardkim/rhwp)** (`@rhwp/core` 0.9.2) | HWP / HWPX / PDF 파싱 · 조판 · SVG 렌더링 · 편집 · 내보내기 코어 엔진 | Edward Kim (`Copyright (c) 2025-2026 Edward Kim`) | [MIT License](./app/src/main/assets/rhwp/LICENSE) |
| **[Pretendard](https://github.com/orioncactus/pretendard)** | 한글 고딕/돋움 계열 오프라인 폴백 폰트 | Kil Hyung-jin (orioncactus) | SIL OFL 1.1 |
| **[Nanum Myeongjo](https://hangeul.naver.com)** (`@fontsource/nanum-myeongjo`) | 한글 바탕/명조 계열 오프라인 폴백 폰트 | NAVER Corporation | SIL OFL 1.1 |
| **AndroidX / Jetpack Compose / Kotlin** | 안드로이드 UI 및 런타임 프레임워크 | Google / JetBrains | Apache 2.0 |

<details>
<summary><strong>edwardkim/rhwp MIT License 고지 전문 보기</strong></summary>

```text
MIT License

Copyright (c) 2025-2026 Edward Kim

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

</details>

---

## 저작권 및 라이선스 (Copyright & License)

Copyright © 2026 **Lebi_Cybereun**. All rights reserved.

본 프로젝트(**HanDoc**)는 **MIT License**에 따라 배포됩니다. 자세한 내용은 [LICENSE](./LICENSE) 파일을 참고해 주세요.

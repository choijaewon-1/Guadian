# GuADian

시니어 모바일 광고 구분, 위험 광고 착지 전 차단, 보호자 기록·알림 Android 보호 서비스

> 광고 표시 → 클릭 순간 판정 → 위험 진입 차단 → 보호자 기록·알림

![Android](https://img.shields.io/badge/Android-Kotlin%20%7C%20minSdk%2026-5DBE8C?logo=android&logoColor=white&labelColor=24292F)
![FastAPI](https://img.shields.io/badge/FastAPI-Python%203.10%2B-4BA39A?logo=fastapi&logoColor=white&labelColor=24292F)
![Claude](https://img.shields.io/badge/Claude-haiku%204.5-D08A70?logo=anthropic&logoColor=white&labelColor=24292F)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20FCM-E3BD5A?logo=firebase&logoColor=white&labelColor=24292F)

---

## Table of Contents

1. [Why](#1-why)
2. [What It Does](#2-what-it-does)
3. [System Components](#3-system-components)
4. [Tech Stack](#4-tech-stack)
5. [Architecture](#5-architecture)
6. [Quick Start](#6-quick-start)
7. [API](#7-api)
8. [Environment Variables](#8-environment-variables)
9. [Verification](#9-verification)
10. [Deployment Status](#10-deployment-status)
11. [Project Notes](#11-project-notes)
12. [Docs](#12-docs)

---

## 1. Why

시니어의 기사·검색 결과·쇼핑 화면 내 광고 오인 가능성

광고 자체 차단이 아닌 광고 인지 보조와 위험 착지 전 개입

| 문제 | GuADian 기준 |
| :-- | :-- |
| 기사·콘텐츠와 광고 구분 어려움 | 광고 영역 테두리 표시 |
| 광고 클릭 후 사칭·개인정보 입력·APK 설치 유도 | 클릭 직후 도착지 판정 |
| 위험 여부를 알기 전 페이지 진입 | 쉴드 화면으로 일시 정지 |
| 가족의 사후 확인 어려움 | Firestore 기록·FCM 알림 |

---

## 2. What It Does

| 영역 | 기능 |
| :-- | :-- |
| 광고 표시 | 접근성 트리 기반 광고 라벨·iframe/id·광고망 도메인 탐지, 화면 테두리 표시 |
| 투터치 보호 | 광고 첫 터치 가로채기, 4초 안 두 번째 터치 시 진입 |
| 클릭 후 판정 | 광고 클릭 직후 서버 판정 요청, 쉴드 오버레이 표시 |
| 위험 차단 | `HIGH` 돌아가기만, `MEDIUM`·`UNKNOWN` 돌아가기/그래도 보기 |
| 클릭 전 캐시 | `/peek` 기반 기존 위험도 조회, 고위험 광고 빨간 테두리·마스킹 |
| 검색 결과 보호 | Google·Naver·Daum·Bing 검색 결과 온디바이스 규칙 판정 |
| 가족 기록 | 위험 이벤트 Firestore 저장, 보호자 화면 실시간 확인 |
| 보호자 알림 | 고위험 항상 알림, 중위험 14일 내 같은 사이트 재조우 알림 |
| APK 차단 | 스토어 밖 APK 다운로드·설치 흐름 감지, 설치 차단 쉴드 |

### Screens

| 광고 표시 | 광고 판별 | 광고 개입 | 보호자 알림 |
| :-: | :-: | :-: | :-: |
| 클릭 전 | 클릭 중 | 클릭 후 | 사용자-보호자 |
| <img src="docs/images/before-click.jpg" width="180"> |  |  |  |

---

## 3. System Components

| 컴포넌트 | 경로 | 역할 |
| :-- | :-- | :-- |
| Android App | `app/` | 접근성 서비스, 광고 감지, 쉴드 UI, 가족 화면 |
| Judge Server | `server/` | FastAPI 판정 API, Claude 판정, 캐시, 차단 목록 |
| Firebase | `firebase/` | Firestore 보안 규칙, 가족 계정 데이터 |
| Docs | `docs/` | 기능 명세, 배포 기준, Firebase 설정, 발표 Q&A |

---

## 4. Tech Stack

| 분야 | 기술 |
| :-- | :-- |
| 앱 | Kotlin · Android minSdk 26 / targetSdk 36 · AccessibilityService · kotlinx-coroutines |
| 빌드 | JDK 17 · Gradle 8.7 · AGP 8.2.2 · Android SDK 36 |
| 판정 서버 | Python 3.10+ · FastAPI · uvicorn · SQLite |
| AI 판정 | Claude `claude-haiku-4-5` · 프리페치 기반 왕복 1회 판정 |
| 판정 보조 도구 | 페이지 읽기 · 페이지 신호 · 차단 목록 · 판정 기록 · 공식 도메인 · 도메인 등록일 |
| 호스팅 | Azure App Service `https://adalert-judge.azurewebsites.net` |
| 가족 계정 | Firebase Auth · Firestore · FCM |

기본 판정 모드: `JUDGE_ONESHOT=1`

판정 보조 정보 6종 선수집, Claude 초기 프롬프트 주입, 대부분 추가 도구 호출 없는 왕복 1회 판정

에이전트 모드: `JUDGE_ONESHOT=0`, 추가 도구 호출 최대 3회

---

## 5. Architecture

### System Overview

```
```

### Judge Flow

```
```

## 6. Quick Start

### App

```bash
git clone https://github.com/SKT-FLY-AI-TEAM-6/GuADian23.git
cd GuADian23

# app/google-services.json 배치 필요
./gradlew assembleDebug

adb install -r app/build/outputs/apk/debug/app-debug.apk
```

접근성 권한: Android 설정 › 접근성 › GuADian 활성화

재설치 기준: 접근성 권한 재활성화 필요

### Server

```bash
cd server
pip install -r requirements.txt

export ANTHROPIC_API_KEY=sk-ant-...
python -m uvicorn main:app --host 0.0.0.0 --port 8000
```

로컬 Firebase 키 없음: 서버 기동 가능, `/notify`만 비활성

앱 기본 서버 주소: `HttpJudge.BASE_URL`

```text
https://adalert-judge.azurewebsites.net
```

로컬 서버 연결: `HttpJudge.kt`의 `BASE_URL` 변경 후 앱 재빌드

---

## 7. API

| Endpoint | Method | Description |
| :-- | :-: | :-- |
| `/health` | GET | 서버 상태, 모델, 판정 모드, FCM 키, 차단 목록 건수 |
| `/peek` | POST | 기존 광고 위험도 조회, 응답 경로 Claude 호출 없음 |
| `/judge` | POST | 실제 광고 도착지 판정 |
| `/notify` | POST | 보호자 FCM 알림 발송 |
| `/recent` | GET | 최근 판정 HTML 확인, 실사용 전 인증 필요 |

### `/judge`

```jsonc
// request
{
  "url": "https://unknown-download.site/x",
  "click_url": "https://www.googleadservices.com/pagead/aclk?...&adurl=..."
}

// response
{
  "risk": "HIGH",
  "type": "blocklist",
  "reason": "악성 사이트로 신고된 곳이에요.",
  "advice": "들어가지 마시고 돌아가세요.",
  "site": "unknown-download.site"
}
```

`stream=true` 응답: `application/x-ndjson`

```jsonc
{ "early": true, "risk": "LOW", "site": "shop.example" }
{ "risk": "LOW", "type": "none", "reason": "...", "advice": "...", "site": "shop.example" }
```

### Risk

| 값 | 의미 | 앱 동작 |
| :-- | :-- | :-- |
| `LOW` | 저위험 | 쉴드 해제 |
| `MEDIUM` | 주의 | 돌아가기 / 그래도 보기 |
| `HIGH` | 차단 | 돌아가기만 |
| `UNKNOWN` | 확인 실패 | 확인 불가 안내 + 선택지 |

### Type

```text
impersonation · credentials · apk · personal_info · payment
urgency · investment · contentfarm · unverifiable · none · blocklist
```

`blocklist`: 서버 차단 목록 fast-path 전용

---

## 8. Environment Variables

| 변수 | 기본값 | 설명 |
| :-- | :-- | :-- |
| `ANTHROPIC_API_KEY` | 없음 | Claude API 키 |
| `JUDGE_MODEL` | `claude-haiku-4-5` | 판정 모델 |
| `DB_PATH` | `/home/judgments.db` | SQLite DB 경로 |
| `FIREBASE_SA_PATH` | `/home/firebase-sa.json` | FCM 서비스 계정 키 |
| `JUDGE_AGENT` | `1` | `0`이면 도구 없는 단일 판정 |
| `JUDGE_ONESHOT` | `1` | 프리페치 기반 왕복 1회 판정 |
| `JUDGE_LLM_STREAM` | `0` | 저위험 조기 통보 스트리밍 |
| `PREJUDGE_DAILY_CAP` | `300` | 클릭 전 백그라운드 판정 하루 상한 |

---

## 9. Verification

### App Preview

```bash
adb shell am start -n com.flyai.adalert/.IntroActivity --ez preview true --es screen home
```

### Overlay Preview

```bash
adb shell am broadcast -p com.flyai.adalert -a com.flyai.adalert.PREVIEW --es screen high
```

지원 `screen` 값:

```text
working · medium · high · apk · mask · unmask · bar · skip · unpin
```

### Logs

```bash
adb logcat -s AdDetectService Shield NavGuard Judge HttpJudge Family PushService GuADian
```

### Server Tests

```bash
cd server

python test_agent.py
python test_prejudge.py
python smoke.py [llm]
python smoke_stream.py
python eval.py --server http://127.0.0.1:8000
python eval.py --server http://127.0.0.1:8000 --fresh --stream
```

---

## 10. Deployment Status

| 컴포넌트 | 상태 |
| :-- | :-- |
| Android App | APK 직접 설치, 스토어 미등록 |
| Judge Server | Azure App Service 수동 zip 배포 |
| Firebase | Auth + Firestore + FCM 사용 |
| API Auth | `/judge`, `/recent` 인증 미적용, 실사용 전 App Check 또는 앱 토큰 필요 |
| App Tests | Android 단위 테스트 없음, 실기기·ADB 검증 중심 |

배포 기준: [docs/deploy.md](docs/deploy.md)

---

## 11. Project Notes

| 항목 | 기준 |
| :-- | :-- |
| 광고 정책 | 광고 제거 없음, 광고 표시 중심 |
| 정상 광고 | 클릭 차단 없음 |
| 위험 판정 기준 | 광고가 데려간 최종 도착지 |
| 트래커 선열기 | 클릭 전 금지 |
| 검색 결과 보호 | 서버 없는 온디바이스 규칙 판정 |
| 보호자 알림 | 차단된 악성 사이트 주소 직접 노출 없음 |
| `UNKNOWN` | 판정 실패 상태, 캐시 대상 아님 |

---

## 12. Docs

| 문서 | 내용 |
| :-- | :-- |
| [docs/spec.md](docs/spec.md) | 기능 명세 |
| [docs/figma.md](docs/figma.md) | UI 구현 현황 |
| [docs/firebase.md](docs/firebase.md) | Firebase 설정 |
| [docs/deploy.md](docs/deploy.md) | Azure 배포 기준 |
| [docs/presentation-qa.md](docs/presentation-qa.md) | 발표 Q&A |
| [docs/convention.md](docs/convention.md) | 협업 규칙 |

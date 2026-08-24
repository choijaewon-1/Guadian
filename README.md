# GuADian

시니어의 안전한 디지털 일상을 지키는 서비스. 화면의 광고를 테두리로 표시, 광고가 데려간 곳이 위험하면 진입 전 차단, 그 기록을 가족(보호자)에게 전달.

> 어르신 폰(접근성 서비스) → 판정 에이전트(Claude, 도구 호출) → 보호자 폰(FCM 푸시)

![Android](https://img.shields.io/badge/Android-Kotlin%20%7C%20minSdk%2026-5DBE8C?logo=android&logoColor=white&labelColor=24292F)
![Claude](https://img.shields.io/badge/Claude-haiku%204.5-D08A70?logo=anthropic&logoColor=white&labelColor=24292F)
![FastAPI](https://img.shields.io/badge/FastAPI-Python%203.10%2B-4BA39A?logo=fastapi&logoColor=white&labelColor=24292F)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20FCM-E3BD5A?logo=firebase&logoColor=white&labelColor=24292F)

---

## Table of Contents

1. [Tech Stack](#1-tech-stack)
2. [Key Features](#2-key-features)
3. [Quick Start](#3-quick-start)
4. [Architecture](#4-architecture)
5. [Repository Layout](#5-repository-layout)
6. [API](#6-api)
7. [Environment Variables](#7-environment-variables)
8. [Verification](#8-verification)
9. [Deployment Status](#9-deployment-status)
10. [Contributing](#10-contributing)

---

## 1. Tech Stack

| 분야 | 기술 |
| :-- | :-- |
| 앱 | Kotlin · Android minSdk 26 / targetSdk 36 · 접근성 서비스 · kotlinx-coroutines |
| 빌드 | JDK 17 · Gradle 8.7 (9.x는 AGP 8.2와 불일치) · AGP 8.2.2 · Android SDK 36 |
| 판정 서버 | Python 3.10+ · FastAPI · uvicorn · SQLite |
| AI | Claude `claude-haiku-4-5` 에이전트 — 도구 5종(페이지 읽기 · 페이지 신호 · 차단 목록 · 판정 기록 · 도메인 등록일) 결과를 프리페치(prefetch)해 초기 프롬프트에 주입 · 추가 도구 호출 예산 3회 (기본은 프리페치만으로 **왕복 1회** 판정 — `JUDGE_ONESHOT`) |
| 호스팅 | Azure App Service (`https://adalert-judge.azurewebsites.net`) |
| 가족 계정 | Firebase Auth(이메일/비밀번호 — 앱은 가족 코드 + PIN) · Firestore · FCM |

---

## 2. Key Features

| 광고 표시 | 광고 판별 | 광고 개입 | 보호자 알림 |
| :-: | :-: | :-: | :-: |
| 클릭 전 | 클릭 중 | 클릭 후 | 사용자-보호자 |
| <img src="docs/images/before-click.jpg" width="180"> |  |  |  |
---

## 3. Quick Start

### 1. App

```bash
git clone https://github.com/SKT-FLY-AI-TEAM-6/GuADian23.git
cd GuADian23

# app/google-services.json 배치 (커밋 금지) — 발급 방법은 docs/firebase.md
./gradlew assembleDebug        # JDK 17 필요 (JAVA_HOME) · Gradle 8.7은 래퍼가 내려받음
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

설치 후 설정 › 접근성 › GuADian 활성화 (재설치 시마다 해제됨).

### 2. Server (local)

```bash
cd server
pip install -r requirements.txt
export ANTHROPIC_API_KEY=sk-ant-...
python -m uvicorn main:app --host 0.0.0.0 --port 8000
```

- 로컬에선 Firebase 키 없이 기동 — `FIREBASE_SA_PATH`에 파일이 없으면 푸시(`/notify`)만 비활성.
- 앱이 보는 서버 주소는 `HttpJudge.BASE_URL`(`private const val`, 기본: 애저 배포 주소). 로컬 서버에 붙이려면 에뮬레이터는 `http://10.0.2.2:8000`, 실기기는 PC IP로 바꿔 재빌드. `http`는 Android 9+에서 기본 차단이라 `app/src/debug/AndroidManifest.xml`을 새로 만들어 `<application android:usesCleartextTraffic="true" />`도 필요.

---

## 4. Architecture

### 1. System Overview

```

```

### 2. Judge Sequence

```

```
---

## 5. Repository Layout

```text
GuADian
├── app/                                   # 안드로이드 앱
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/flyai/adalert/        # 접근성 서비스 · 화면 · 가족 계정
│       │   └── serp/                      # 검색 결과 위험 배지
│       └── res/                           # 레이아웃 · 드로어블 · 글꼴 · xml/ad_detect_service.xml(접근성 서비스 설정)
├── server/                                # 판정 서버
│   ├── main.py                            # API · 캐시 · 차단 목록
│   ├── judge_agent.py                     # Claude 에이전트
│   ├── requirements.txt
│   ├── eval.py · eval_set.json            # 정확도 평가
│   └── test_agent.py · test_prejudge.py · smoke.py · smoke_stream.py · smoke_cachekey.py
├── firebase/
│   └── firestore.rules
├── docs/
│   ├── spec.md                            # 기능 명세
│   ├── figma.md                           # UI 구현 현황
│   ├── firebase.md                        # Firebase 설정
│   ├── deploy.md                          # 판정 서버 배포
│   ├── convention.md                      # 협업 규칙
│   └── presentation-qa.md                 # 발표 Q&A
├── build.gradle · settings.gradle · gradle.properties
└── gradlew · gradlew.bat · gradle/wrapper/
```

---

## 6. API

| 엔드포인트 | 메소드 | 설명 |
| :-- | :-: | :-- |
| `/health` | GET | 상태 — `ok` · `model` · `mode`(oneshot/agent/single) · `llm_stream` · `push` · `blocklist` 건수 |
| `/peek` | POST | 아는 위험도만 조회 (광고 테두리 색) — Claude 호출 없음. 모르는 광고 중 목적지가 확실한 것은 백그라운드 클릭 전 판정 |
| `/judge` | POST | 실제 판정 (클릭 후 쉴드) |
| `/notify` | POST | FCM 발송 (보호자 알림) |
| `/recent` | GET | 최근 판정 HTML (인증 없음 — 실사용 전 잠금) |

`/judge` 요청·응답 (`click_url`은 누른 광고의 href · `fresh`는 캐시 건너뛰기 · `stream`은 NDJSON 스트리밍 — 셋 다 선택):

```jsonc
// POST /judge
{ "url": "https://unknown-download.site/x", "click_url": "https://www.googleadservices.com/pagead/aclk?...&adurl=..." }

// 200
{ "risk": "HIGH", "type": "blocklist", "reason": "악성 사이트로 신고된 곳이에요.",
  "advice": "들어가지 마시고 돌아가세요.", "site": "unknown-download.site", "at": "unknown-download.site" }

// POST /judge  { ..., "stream": true }  → 200 application/x-ndjson, 한 줄씩
{ "early": true, "risk": "LOW", "site": "shop.example" }   // 등급 확정 즉시 (저위험만) — 앱은 여기서 쉴드를 걷음
{ "risk": "LOW", "type": "none", "reason": "...", "advice": "...", "site": "shop.example" }   // 결론
```

- `risk`: `LOW` · `MEDIUM` · `HIGH` · `UNKNOWN`
- `type`: `impersonation` · `credentials` · `apk` · `personal_info` · `payment` · `urgency` · `investment` · `contentfarm` · `unverifiable` · `blocklist` · `none`
- `site`: 판정이 붙은 등록 도메인 (앱의 테두리 색 캐시 열쇠 — 공용 호스팅이면 비움) · `at`: 서버가 실제 도착한 등록 도메인 (도착지 대조용, 항상 채움)
- `/peek`은 `{ "urls": [...] }`(최대 20) → `{ url: risk | null }`
- 시간 예산: 서버 7.5초(미리 모으기 ≤4.5초 → Claude → 잔여 2.5초 미만이면 도구 없이 판정 강제) · 앱 "확인 중" 상한 12초.
  페이지 읽기는 홉 합산 3.5초·300KB에서 끊음. 도메인 등록일(RDAP)은 백그라운드 조회 — 첫 판정엔 없고 다음 판정부터 반영(.kr은 조회 없음)
- 앱은 클릭 **즉시** 첫 홉 주소로 요청하고(트래커·광고망이면 생략) 주소가 멎으면 답의 `at`과 도착 사이트를 대조 — 다르면 도착지로 재요청

---

## 7. Environment Variables

| 변수명 | 기본 | 설명 |
| :-- | :-- | :-- |
| `ANTHROPIC_API_KEY` | — | Claude 키 (필수) |
| `JUDGE_MODEL` | `claude-haiku-4-5` | 판정 모델 |
| `DB_PATH` | `/home/judgments.db` (`/home` 없으면 `judgments.db`) | SQLite (판정 캐시 · 차단 목록) |
| `FIREBASE_SA_PATH` | `/home/firebase-sa.json` | FCM 서비스 계정 키 |
| `JUDGE_AGENT` | `1` | `0`이면 도구 없는 1회 판정 |
| `JUDGE_ONESHOT` | `1` | 미리 모은 것만으로 **왕복 1회** 판정 (`/health`의 `mode`). `0`이면 에이전트가 도구를 더 쓰는 모드 — eval 42건(2026-08-24): 왕복 1회 33/42·중앙값 3.8s ↔ 에이전트 32/42·4.4s |
| `JUDGE_LLM_STREAM` | `0` | `1`이면 Claude 호출을 스트리밍해 저위험 등급이 확정되는 즉시 앱에 선행 통보(`early` 줄). Azure에서 호출이 간헐적으로 멈추는 문제 확인 전까지 꺼 둠 — 켜면 첫 이벤트가 늦을 때 일반 호출로 자동 대체 |
| `PREJUDGE_DAILY_CAP` | `300` | 클릭 전 판정 하루 상한 — 목적지가 확실한 광고만 대상 (버튼을 눌러야 나타나는 피싱은 클릭 전 탐지 불가) |

---

## 8. Verification

### 1. App (preview / logs)

앱 단위 테스트 없음 — 화면·오버레이를 adb로 바로 띄우는 미리보기 통로 사용 (디버그 빌드만 수신).

```bash
# 화면 미리보기 (화면 이름은 IntroActivity.kt)
adb shell am start -n com.flyai.adalert/.IntroActivity --ez preview true --es screen home

# 오버레이 미리보기 — screen 값:
#   working 분석 중 · medium 주의 쉴드 · high 차단 쉴드 · apk 설치 파일 위험
#   mask / unmask 광고 가리개 표시·해제 · bar / skip 하단 바(돌아가기·건너뛰기) · unpin 바 해제
adb shell am broadcast -p com.flyai.adalert -a com.flyai.adalert.PREVIEW --es screen high

# 로그
adb logcat -s AdDetectService Shield NavGuard Judge HttpJudge Family PushService GuADian
```

### 2. Server (tests / eval)

```bash
cd server
python test_agent.py                  # 에이전트 단위 (로컬 가짜 페이지)
python test_prejudge.py               # 클릭 전 판정
python smoke.py [llm]                 # 배포 전 동작 확인 (llm: Claude 호출까지)
python smoke_stream.py                # /judge 스트리밍(NDJSON) 줄 순서
python eval.py --server http://127.0.0.1:8000   # 라벨 URL 묶음 정확도
python eval.py --server ... --fresh --stream    # 캐시 없이 — 소요 시간·저위험 선행 통보 시각 (LLM 비용 발생)
```

에이전트 ↔ 왕복 1회(`JUDGE_ONESHOT=1`) 비교는 같은 eval 세트를 두 서버에 각각 `--fresh`로 돌려 맞춤·오탐·소요를 나란히 놓고 판단

---

## 9. Deployment Status

| 컴포넌트 | 플랫폼 | 참고 |
| :-- | :-- | :-- |
| 앱 | APK 직접 설치 | `./gradlew assembleDebug` → `adb install` (스토어 미등록) |
| 판정 서버 | Azure App Service | `adalert-judge` / `adalert-rg` · zip push 수동 배포 — [docs/deploy.md](docs/deploy.md) |
| 가족 계정 | Firebase | Auth(이메일/비밀번호 — 앱은 가족 코드 + PIN) + Firestore(`asia-northeast3`) + FCM — [docs/firebase.md](docs/firebase.md) |

---

## 10. Contributing

이슈 · 브랜치 · 커밋 · PR · 리뷰 규칙 — [docs/convention.md](docs/convention.md)

---

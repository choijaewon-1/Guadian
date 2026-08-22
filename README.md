# GuADian

> 시니어의 안전한 디지털 일상을 지키는 서비스. 화면의 광고를 테두리로 표시, 광고가 데려간 곳이 위험하면 진입 전 차단, 그 기록을 가족(보호자)에게 전달.

![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.11%2B-3776AB?logo=python&logoColor=white)
![Android](https://img.shields.io/badge/Android-minSdk%2026%20%C2%B7%20target%2036-3DDC84?logo=android&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-009688?logo=fastapi&logoColor=white)
![Claude](https://img.shields.io/badge/Claude-haiku%204.5-D97757?logo=anthropic&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%C2%B7%20Firestore%20%C2%B7%20FCM-FFCA28?logo=firebase&logoColor=black)
![Azure](https://img.shields.io/badge/Azure-App%20Service-0078D4?logo=icloud&logoColor=white)

어르신 폰(접근성 서비스) → 판정 에이전트(Claude, 도구 호출) → 보호자 폰(FCM 푸시)

---

## Table of Contents

1. [Tech Stack](#1-tech-stack)
2. [Getting Started](#2-getting-started)
3. [Repository Structure](#3-repository-structure)
4. [Architecture](#4-architecture)
5. [API](#5-api)
6. [Environment Variables](#6-environment-variables)
7. [Testing](#7-testing)
8. [Deployment](#8-deployment)

---

## 1. Tech Stack

| 분야 | 기술 |
| :-- | :-- |
| 앱 | Kotlin · Android minSdk 26 / targetSdk 36 · 접근성 서비스 · kotlinx-coroutines |
| 빌드 | JDK 17 · Gradle 8.7 (9.x는 AGP 8.2와 불일치) · AGP 8.2.2 · Android SDK 36 |
| 판정 서버 | Python 3.11+ · FastAPI · uvicorn · SQLite |
| AI | Claude `claude-haiku-4-5` 에이전트 — 도구 결과 프리페치(prefetch) 후 초기 프롬프트에 주입 · 추가 도구 호출 예산 3회 |
| 호스팅 | Azure App Service (`https://adalert-judge.azurewebsites.net`) |
| 가족 계정 | Firebase Auth(이메일) · Firestore · FCM |

## 2. Getting Started

### 2.1 App

```bash
git clone https://github.com/jisu217/GuADian.git
cd GuADian

# app/google-services.json 배치 (커밋 금지) — 발급 방법은 docs/firebase.md
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

설치 후 설정 › 접근성 › GuADian 활성화 (재설치 시마다 해제됨).

### 2.2 Server (local)

```bash
cd server
pip install -r requirements.txt
export ANTHROPIC_API_KEY=sk-ant-...
python -m uvicorn main:app --host 0.0.0.0 --port 8000
```

앱이 보는 서버 주소는 `HttpJudge.BASE_URL` (기본: 애저 배포 주소).

## 3. Repository Structure

```
GuADian
├── app/                                   # 안드로이드 앱
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/flyai/adalert/        # 접근성 서비스 · 화면 · 가족 계정
│       │   └── serp/                      # 검색 결과 위험 배지
│       └── res/                           # 레이아웃 · 드로어블 · 글꼴
├── server/                                # 판정 서버
│   ├── main.py                            # API · 캐시 · 차단 목록
│   ├── judge_agent.py                     # Claude 에이전트
│   ├── eval.py · eval_set.json            # 정확도 평가
│   └── test_agent.py · test_prejudge.py · smoke.py
├── firebase/
│   └── firestore.rules
├── docs/
│   ├── spec.md                            # 기능 명세
│   ├── figma.md                           # UI 구현 현황
│   └── firebase.md                        # Firebase 설정
└── build.gradle · settings.gradle
```

## 4. Architecture

### 4.1 System Overview

```

```

### 4.2 Judge Sequence

```

```

### 4.3 Features by Stage

| 기능 | 단계 | 정의 | 광고 상태 |
| :-: | :-- | :-- | :-- |
| 1 | 클릭 전 | 광고 "표시" | 일반 광고 |
|  |  | (DB 재활용) | 차단 |
| 2 | 클릭 중 | 광고 "판별" |  |
| 3 | 클릭 후 | 광고 "개입" | 일반 광고 |
|  |  |  | 주의 |
|  |  |  | 차단 |
| 4 | 사용자 요청 | 광고 "닫기" |  |
| 5 | 사용자-보호자 |  |  |

## 5. API

| 엔드포인트 | 메소드 | 설명 |
| :-- | :-: | :-- |
| `/health` | GET | 상태 — `ok` · `model` · `push` · `blocklist` 건수 |
| `/peek` | POST | 아는 위험도만 조회 (광고 테두리 색). 목적지가 확실한 광고는 클릭 전 미리 판정 (하루 상한 300 · 버튼을 눌러야 나타나는 피싱은 탐지 불가) |
| `/judge` | POST | 실제 판정 (클릭 후 쉴드) |
| `/notify` | POST | FCM 발송 (보호자 알림) |
| `/recent` | GET | 최근 판정 HTML (인증 없음 — 실사용 전 잠금) |

## 6. Environment Variables

| 변수명 | 기본 | 설명 |
| :-- | :-- | :-- |
| `ANTHROPIC_API_KEY` | — | Claude 키 (필수) |
| `JUDGE_MODEL` | `claude-haiku-4-5` | 판정 모델 |
| `DB_PATH` | `/home/judgments.db` (`/home` 없으면 `judgments.db`) | SQLite (판정 캐시 · 차단 목록) |
| `FIREBASE_SA_PATH` | `/home/firebase-sa.json` | FCM 서비스 계정 키 |
| `JUDGE_AGENT` | `1` | `0`이면 도구 없는 1회 판정 |
| `PREJUDGE_DAILY_CAP` | `300` | 클릭 전 판정 하루 상한 |

## 7. Testing

앱 단위 테스트 없음 — 화면·오버레이를 adb로 바로 띄우는 미리보기 통로 사용.

```bash
# 화면 미리보기 (화면 이름은 IntroActivity.kt)
adb shell am start -n com.flyai.adalert/.IntroActivity --ez preview true --es screen home

# 오버레이 미리보기 — working medium high apk mask bar skip unpin unmask
adb shell am broadcast -p com.flyai.adalert -a com.flyai.adalert.PREVIEW --es screen high

# 로그
adb logcat -s AdDetectService Shield Judge HttpJudge Family GuADian
```

```bash
cd server
python test_agent.py                  # 에이전트 단위 (로컬 가짜 페이지)
python test_prejudge.py               # 클릭 전 판정
python smoke.py [llm]                 # 배포 전 동작 확인 (llm: Claude 호출까지)
python eval.py --server http://127.0.0.1:8000   # 라벨 URL 묶음 정확도
```

## 8. Deployment

| 컴포넌트 | 플랫폼 | 참고 |
| :-- | :-- | :-- |
| 앱 | APK 직접 설치 | `gradle assembleDebug` → `adb install` (스토어 미등록) |
| 판정 서버 | Azure App Service | 시작 명령 `python -m uvicorn main:app --host 0.0.0.0 --port 8000` |
| 가족 계정 | Firebase | Auth(이메일) + Firestore(`asia-northeast3`) + FCM — [docs/firebase.md](docs/firebase.md) |

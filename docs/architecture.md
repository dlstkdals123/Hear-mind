# HearMind - 시스템 아키텍처

> 상담 음성 감정 분석 풀스택 시스템

## 목차

1. [시스템 개요](#시스템-개요)
2. [아키텍처 다이어그램](#아키텍처-다이어그램)
3. [컴포넌트 구조](#컴포넌트-구조)
4. [통신 방식](#통신-방식)
5. [포트 및 저장소](#포트-및-저장소)
6. [레거시 구성](#레거시-구성)

---

## 시스템 개요

HearMind는 상담사가 내담자별로 녹음을 관리하고, AI가 감정·스크립트·리포트를 생성하는 웹 애플리케이션입니다.

### 핵심 기능

- 상담사 회원가입·로그인
- 내담자(폴더) CRUD
- 상담 녹음 업로드 및 동기 분석
- 실시간 분석 진행률 (SSE)
- 상담 상세: 감정 타임라인, 스크립트, AI 요약·제안
- 내담자 종합 리포트 (다회차 집계 + LLM)

### 기술 스택

| 레이어 | 기술 |
|--------|------|
| **Frontend** | React 19, Vite, Tailwind CSS, Zustand, TanStack Query |
| **Backend** | Java 17, Spring Boot 3, Spring Data JPA, SQLite |
| **AI Server** | Python 3.10+, FastAPI, Whisper, PyTorch, LangChain |
| **통신** | REST (HTTP), SSE |
| **DB** | SQLite (`backend/data/hearmind.db`) |

---

## 아키텍처 다이어그램

```
┌──────────────────────────────────────────────────────────────────┐
│                     React Frontend (:5173)                        │
│  auth · client · voice · counseling pages                         │
└────────────────────────────┬─────────────────────────────────────┘
                             │ REST + Bearer Token
                             ▼
┌──────────────────────────────────────────────────────────────────┐
│                  Spring Boot Backend (:8080)                      │
│  ┌─────────────┐ ┌──────────────┐ ┌─────────────────────────┐  │
│  │ AuthController│ │VoiceController│ │ ClientReportController  │  │
│  └──────┬──────┘ └──────┬───────┘ └───────────┬─────────────┘  │
│         │               │                      │                │
│  ┌──────▼───────────────▼──────────────────────▼─────────────┐   │
│  │ VoiceService · ClientReportService · AiClientService     │   │
│  └──────┬───────────────────────────────┬──────────────────┘   │
│         │                               │                       │
│  ┌──────▼──────┐                 ┌──────▼──────┐               │
│  │ SQLite JPA  │                 │ SseListener │               │
│  │ users,      │                 │ (progress)  │               │
│  │ voices, ... │                 └─────────────┘               │
│  └─────────────┘                                                │
└────────────────────────────┬─────────────────────────────────────┘
                             │ HTTP POST /api/ai/*
                             ▼
┌──────────────────────────────────────────────────────────────────┐
│                   FastAPI AI Server (:8000)                       │
│  ┌────────────────┐  ┌─────────────┐  ┌──────────────────────┐ │
│  │ analysis_runner │→│ stt_service  │→│ bimodal_service       │ │
│  │ (pipeline)      │  │ (Whisper)   │  │ (emotion inference)  │ │
│  └────────────────┘  └─────────────┘  └──────────────────────┘ │
│  ┌────────────────┐  ┌─────────────┐                            │
│  │ audio_processor│  │ voice_chain │ → LLM 리포트 (LangChain)   │
│  │ (diarization)  │  │ report_chain│                            │
│  └────────────────┘  └─────────────┘                            │
└──────────────────────────────────────────────────────────────────┘
```

### 음성 분석 시퀀스

1. 프론트 → `POST /voice/analyze` (multipart)
2. 백엔드: 파일 저장 → `voices` 레코드 생성 (PROCESSING)
3. 백엔드 → AI: `POST /api/ai/voice/analyze` (`file_path`, `user_id`)
4. AI: 화자분리 → STT → 감정추론 → LLM → `POST /internal/progress/{userId}` (진행률)
5. AI: 분석 결과 JSON 반환
6. 백엔드: segments·analysis 저장 → COMPLETED
7. 프론트: SSE로 진행률 수신 후 상세 조회

---

## 컴포넌트 구조

### Frontend (`frontend/`)

```
frontend/src/
├── pages/          # auth, home, client, counseling
├── components/     # UI 컴포넌트
├── service/        # API 클라이언트 (authApi, speechApi, folderApi)
├── store/          # Zustand 상태
└── mocks/          # MSW 목 핸들러
```

### Backend (`backend/`)

```
backend/src/main/java/com/hearmind/
├── controller/
│   ├── AuthController.java
│   ├── CategoryController.java      # /client
│   ├── VoiceController.java           # /voice
│   ├── ClientReportController.java
│   ├── SseController.java
│   ├── InternalProgressController.java
│   └── AnalysisController.java      # 레거시 /api/*
├── service/
│   ├── VoiceService.java
│   ├── AiClientService.java           # → FastAPI HTTP
│   └── ClientReportService.java
├── entity/          # User, Category, Voice, VoiceSegment, ...
├── repository/
└── config/
    ├── AuthInterceptor.java
    └── DataInitializer.java
```

### AI Server (`ai/`)

```
ai/
├── main.py                    # FastAPI 앱
├── schemas.py                 # Pydantic 모델
└── services/
    ├── analysis_runner.py     # 파이프라인 오케스트레이션
    ├── audio_processor.py     # 화자 분리·청킹
    ├── stt_service.py         # Whisper STT
    ├── bimodal_service.py     # 감정 추론
    ├── voice_chain.py         # LLM 상담 분석
    ├── report_chain.py        # LLM 내담자 리포트
    └── progress.py            # 진행률 콜백
```

---

## 통신 방식

### REST (Frontend ↔ Backend)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/login`, `/register` | 인증 |
| GET/POST/PUT/DELETE | `/client/*` | 내담자 |
| GET/POST/DELETE | `/voice/*` | 상담 녹음 |
| GET | `/client/{id}/report` | 종합 리포트 |

### HTTP (Backend ↔ AI Server)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/ai/voice/analyze` | 음성 분석 |
| POST | `/api/ai/client/report` | 내담자 리포트 |

### SSE

| 경로 | 방향 | 설명 |
|------|------|------|
| `GET /voice/progress/{userId}` | Backend → Frontend | 분석 진행률 |
| `POST /internal/progress/{userId}` | AI → Backend | 진행률 업데이트 |

---

## 포트 및 저장소

| 서비스 | 포트 | 프로토콜 |
|--------|------|----------|
| Frontend | 5173 | HTTP |
| Backend | 8080 | HTTP |
| AI Server | 8000 | HTTP |

| 경로 | 용도 |
|------|------|
| `backend/data/hearmind.db` | SQLite DB |
| `backend/uploads/` | 업로드 음성 파일 |
| `model/checkpoints/` | 감정 모델 가중치 |

---

## 레거시 구성

다음은 이전 gRPC 기반 설계의 잔존 코드입니다.

| 경로 | 설명 |
|------|------|
| `ai-service/` | gRPC Python AI 서비스 |
| `protos/` | gRPC proto 정의 |
| `GrpcClientService` | gRPC 클라이언트 |
| `AnalysisController` | `/api/upload` 비동기 API |
| `docker-compose.yml` | ai-service + backend 컨테이너 |

현재 프론트엔드·메인 분석 플로우는 **`ai/` FastAPI + HTTP** 를 사용합니다.

---

## 다음 문서

- [API 레퍼런스](./api_reference.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터베이스 가이드](./database_guide.md)
- [개발 가이드](./development_guide.md)

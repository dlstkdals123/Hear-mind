# Hear Mind - 시스템 아키텍처

> AI 기반 상담 음성 감정 분석 시스템의 전체 아키텍처 및 컴포넌트 설명

## 목차
1. [시스템 개요](#시스템-개요)
2. [아키텍처 다이어그램](#아키텍처-다이어그램)
3. [컴포넌트 구조](#컴포넌트-구조)
4. [통신 방식](#통신-방식)
5. [배포 구조](#배포-구조)

---

## 시스템 개요

Hear Mind는 **마이크로서비스 아키텍처**를 채택한 AI 기반 감정 분석 시스템입니다.

### 핵심 기능
- 상담 오디오 파일 업로드 및 저장
- 오디오 전처리 및 블록 분할 (5초 단위)
- 멀티모달 감정 분석 (Audio + Text)
- STT (Speech-to-Text) 변환
- LLM 기반 상담 요약 및 코칭 팁 생성

### 기술 스택

| 레이어 | 기술 |
|--------|------|
| **Backend API** | Java 17+, Spring Boot 3.x, Spring Data JPA |
| **AI Service** | Python 3.10+, gRPC, PyTorch, Transformers |
| **통신** | gRPC (Protocol Buffers) |
| **데이터베이스** | H2 (개발) / PostgreSQL (운영) |
| **배포** | Docker, Docker Compose |

---

## 아키텍처 다이어그램

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client                                  │
│                    (Web/Mobile App)                             │
└──────────────────────────┬──────────────────────────────────────┘
                           │ REST API (HTTP)
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                  Java Backend (Spring Boot)                     │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  │
│  │ AnalysisController│ │ AnalysisService  │  │ GrpcClientService │
│  │ (REST API)        │ │ (비즈니스 로직)    │  │ (gRPC 클라이언트)  │
│  └────────┬──────────┘  └────────┬────────┘  └────────┬────────┘  │
│           │                      │                    │         │
│  ┌────────▼──────────────────────▼──────────┐  ┌────▼────────┐ │
│  │         AnalysisTaskRepository             │  │  File I/O   │ │
│  │         (H2/PostgreSQL)                    │  │  (uploads/) │ │
│  └────────────────────────────────────────────┘  └─────────────┘ │
└──────────────────────────┬──────────────────────────────────────┘
                           │ gRPC (Protocol Buffers)
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Python AI Service                            │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  │
│  │  gRPC Server     │→ │ AudioPreprocessor │→│ EmotionAnalyzer │  │
│  │  (AnalysisServicer)│ │ (블록 분할)       │  │ (감정 분류)      │  │
│  └──────────────────┘  └─────────────────┘  └────────┬────────┘  │
│                                                      │          │
│  ┌─────────────────────────────────────────────────▼────────┐  │
│  │                    Fusion Pipelines                        │  │
│  │  ┌────────────────────┐  ┌─────────────────────────────┐  │  │
│  │  │ Early Fusion       │  │ Cross-Attention Fusion      │  │  │
│  │  │ (Concatenation)    │  │ (Transformer Attention)     │  │  │
│  │  └────────────────────┘  └─────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────┘  │
│  ┌─────────────────┐                                            │
│  │  LLMSummarizer   │ → 상담 요약, 감정 원인, 코칭 팁 생성          │
│  └─────────────────┘                                            │
└─────────────────────────────────────────────────────────────────┘
```

---

## 컴포넌트 구조

### 1. Java Backend (`/backend`)

```
backend/
├── src/main/java/com/hearmind/
│   ├── HearMindApplication.java    # Spring Boot 메인
│   ├── config/
│   │   ├── AppConfig.java          # 앱 설정 (CORS, 비동기)
│   │   └── OpenApiConfig.java      # Swagger 설정
│   ├── controller/
│   │   └── AnalysisController.java # REST API 엔드포인트
│   ├── service/
│   │   └── AnalysisService.java    # 비즈니스 로직
│   ├── dto/
│   │   ├── UploadResponse.java     # 업로드 응답
│   │   ├── TaskStatusResponse.java # 상태 조회 응답
│   │   ├── AnalysisResultResponse.java # 분석 결과 응답
│   │   └── ErrorResponse.java      # 에러 응답
│   ├── entity/
│   │   └── AnalysisTask.java       # JPA 엔티티
│   ├── repository/
│   │   └── AnalysisTaskRepository.java
│   └── grpc/
│       └── GrpcClientService.java  # AI 서비스 gRPC 클라이언트
└── build.gradle
```

**핵심 역할:**
- REST API 제공 (파일 업로드, 상태 조회, 결과 조회)
- 작업(Task) 상태 관리 및 DB 저장
- AI 서비스와 gRPC 통신
- 비동기 처리 (`@Async`)

### 2. Python AI Service (`/ai-service`)

```
ai-service/
├── app/
│   ├── main.py                     # 진입점 (gRPC 코드 생성 + 서버 시작)
│   ├── grpc_server.py              # gRPC 서버 구현
│   ├── analysis/
│   │   ├── emotion_analyzer.py     # 감정 분석기 (Mock)
│   │   ├── early_fusion_pipeline.py    # Early Fusion 모델
│   │   └── cross_attention_pipeline.py # Cross-Attention 모델
│   ├── preprocessing/
│   │   └── audio_processor.py      # 오디오 전처리
│   ├── llm/
│   │   └── summarizer.py           # LLM 요약기 (Mock)
│   └── training/
│       ├── dataset.py              # 학습 데이터셋
│       └── trainer.py              # 모델 학습기
├── protos/
│   └── analysis.proto              # gRPC 프로토콜 정의
├── requirements.txt
└── Dockerfile
```

**핵심 역할:**
- gRPC 서버로 분석 요청 처리
- 오디오 전처리 (로드, 정규화, 블록 분할)
- 멀티모달 감정 분석 (Audio + Text Fusion)
- STT 변환 및 LLM 요약

### 3. Protocol Buffers (`/protos`)

```
protos/
└── analysis.proto                  # gRPC 서비스 정의
```

**주요 메시지:**
- `AnalysisRequest`: 분석 요청 (task_id, audio_data, config)
- `AnalysisResponse`: 분석 응답 (timeline, summary, coaching_tips)
- `TimelineBlock`: 시간별 감정 분석 결과
- `ModalityScores`: 모달리티별 신뢰도 점수

---

## 통신 방식

### REST API (Client ↔ Backend)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| `POST` | `/api/upload` | 오디오 파일 업로드 |
| `GET` | `/api/status/{taskId}` | 작업 상태 조회 |
| `GET` | `/api/result/{taskId}` | 분석 결과 조회 |

### gRPC (Backend ↔ AI Service)

```protobuf
service AnalysisService {
  rpc AnalyzeAudio (AnalysisRequest) returns (AnalysisResponse);
  rpc AnalyzeAudioStream (stream AudioChunk) returns (AnalysisResponse);
}
```

**통신 흐름:**
1. 클라이언트가 오디오 파일을 REST API로 업로드
2. Backend가 파일을 저장하고 Task 생성
3. Backend가 gRPC로 AI Service 호출 (비동기)
4. AI Service가 분석 수행 후 결과 반환
5. Backend가 결과를 DB에 저장
6. 클라이언트가 결과 조회

---

## 배포 구조

### Docker Compose

```yaml
services:
  backend:
    ports: ["8080:8080"]
    depends_on: [ai-service]
    environment:
      - GRPC_CLIENT_AI_SERVICE_HOST=ai-service
      - GRPC_CLIENT_AI_SERVICE_PORT=50051

  ai-service:
    ports: ["50051:50051"]
    environment:
      - GRPC_PORT=50051
```

### 포트 할당

| 서비스 | 포트 | 프로토콜 |
|--------|------|----------|
| Java Backend | 8080 | HTTP (REST) |
| AI Service | 50051 | gRPC |
| H2 Console | 8080/h2-console | HTTP |

### 볼륨

| 경로 | 용도 |
|------|------|
| `./uploads` | 업로드된 오디오 파일 |
| `./data` | 데이터 / 모델 파일 |

---

## 다음 문서

- [API 레퍼런스](./api_reference.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터 형식](./data_format.md)
- [개발 가이드](./development_guide.md)

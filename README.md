# Hear Mind - AI 기반 감정 분석 API 서버

상담 음성 데이터를 분석하여 내담자의 감정을 정밀 분석하고, 상담 내용을 요약하는 AI 백엔드 서버입니다.

## Architecture

```
┌─────────────────────────────────────────┐
│     Java Backend (Spring Boot)          │
│  - REST API                             │
│  - Database (H2/PostgreSQL)             │
│  - gRPC Client                          │
└───────────────┬─────────────────────────┘
                │ gRPC
                ▼
┌─────────────────────────────────────────┐
│     Python AI Service                   │
│  - Audio Preprocessing                  │
│  - Emotion Analysis                     │
│  - LLM Summarizer                       │
└─────────────────────────────────────────┘
```

## 빠른 시작

### Docker Compose (권장)
```bash
docker-compose up
```

### 개별 실행

#### 1. Python AI Service
```bash
cd ai-service
pip install -r requirements.txt
python -m app.main
```

#### 2. Java Backend
```bash
cd backend
./gradlew bootRun
```

### API 문서

- Swagger UI: `http://localhost:8080/swagger-ui.html`

## API 엔드포인트

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/upload` | 오디오 파일 업로드 |
| GET | `/api/status/{taskId}` | 작업 상태 확인 |
| GET | `/api/result/{taskId}` | 분석 결과 조회 |

## 프로젝트 구조

```
Hear Mind/
├── backend/          # Java Spring Boot
├── ai-service/       # Python AI
├── protos/           # gRPC Proto
└── docker-compose.yml
```
# temp

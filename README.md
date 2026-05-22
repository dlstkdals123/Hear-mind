# HearMind

상담 녹음 업로드 → 화자 분리 · STT → 감정 분석 → AI 리포트를 제공하는 풀스택 프로젝트입니다.

| 구성 | 기술 | 포트 |
|------|------|------|
| Frontend | React 19 + Vite + Tailwind | 5173 |
| Backend | Spring Boot 3 + SQLite | 8080 |
| AI Server | FastAPI + Whisper + 감정 모델 | 8000 |

---

## 아키텍처

```
┌──────────────────┐     REST (Bearer)      ┌─────────────────────┐
│  React Frontend  │ ◄────────────────────► │  Spring Boot API    │
│  localhost:5173  │                        │  localhost:8080     │
└──────────────────┘                        └──────────┬──────────┘
                                                       │ HTTP
                                                       │ /api/ai/*
                                                       ▼
                                            ┌─────────────────────┐
                                            │  FastAPI AI Server  │
                                            │  localhost:8000     │
                                            │  STT · 감정 · LLM   │
                                            └─────────────────────┘
```

음성 분석 시 백엔드가 업로드 파일 경로를 AI 서버에 전달하고, AI 서버는 분석 진행률을 SSE(`GET /voice/progress/{userId}`)로 백엔드에 보고합니다.

---

## 사전 요구사항

| 항목 | 버전 | 용도 |
|------|------|------|
| Java | 17+ | 백엔드 |
| Node.js | 18+ | 프론트엔드 |
| Python | 3.10+ | AI 서버 |
| FFmpeg | 6.x 권장 | STT(Whisper) · 오디오 변환 |
| GPU | 선택 | PyTorch 추론 가속 (CPU도 동작) |

화자 분리(pyannote)를 쓰려면 Hugging Face 토큰(`HF_TOKEN`)이 필요합니다. 없으면 단일 화자 모드로 동작합니다.

---

## 프로젝트 구조

```
HearMindRepo/
├── frontend/          # React 웹 UI
├── backend/           # Spring Boot REST API · SQLite
├── ai/                # FastAPI 음성 분석 파이프라인 (메인 AI 서버)
├── ai-service/        # (레거시) gRPC 기반 AI 서비스
├── model/             # 감정 분석 체크포인트 · 학습 코드
├── protos/            # gRPC proto (레거시)
├── docs/              # 개발·API 상세 문서
└── docker-compose.yml # (레거시) ai-service + backend 컨테이너
```

---

## 로컬 실행

세 서비스를 **AI → Backend → Frontend** 순으로 실행하세요. 음성 분석 기능은 AI 서버가 떠 있어야 합니다.

### 1. AI 서버 (포트 8000)

```bash
cd ai

python -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate

pip install -r requirements.txt

cp .env.example .env
# OPENAI_API_KEY, HF_TOKEN, MODEL_CHECKPOINT_PATH 등 필요 시 수정

python main.py
```

- API 문서: http://localhost:8000/docs
- `OPENAI_API_KEY`가 없으면 GPT 리포트는 fallback 응답을 사용합니다.
- 감정 모델 가중치: `model/checkpoints/wav2vec_xattn_best.pt` (없으면 더미 모델로 동작)

### 2. 백엔드 (포트 8080)

```bash
cd backend

./gradlew bootRun   # Windows: gradlew.bat bootRun
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- DB: `backend/data/hearmind.db` (SQLite, 자동 생성)
- 업로드: `backend/uploads/`

**테스트 계정** (최초 기동 시 자동 생성):

| 이메일 | 비밀번호 |
|--------|----------|
| `test@hearmind.com` | `password123` |

### 3. 프론트엔드 (포트 5173)

```bash
cd frontend

npm install
npm run dev
```

- 앱: http://localhost:5173
- API 베이스 URL: `http://localhost:8080` (`frontend/src/service/*.ts`에서 설정)

---

## 환경 변수

### AI 서버 (`ai/.env`)

| 변수 | 설명 |
|------|------|
| `OPENAI_API_KEY` | GPT 리포트 생성 (선택) |
| `HF_TOKEN` | pyannote 화자 분리 (선택) |
| `MODEL_CHECKPOINT_PATH` | 감정 모델 경로 (기본: `../model/checkpoints/wav2vec_xattn_best.pt`) |
| `BLOCK_DURATION_SECONDS` | 감정 분석 블록 길이(초), 기본 `5` |

### 백엔드 (`backend/src/main/resources/application.yml`)

| 설정 | 기본값 | 설명 |
|------|--------|------|
| `hearmind.ai-server-url` | `http://localhost:8000` | AI 서버 URL |
| `hearmind.upload-dir` | `${user.dir}/uploads` | 음성 파일 저장 경로 |
| `hearmind.cors-origins` | `http://localhost:5173` | CORS 허용 Origin |

---

## 주요 API

인증이 필요한 API는 `Authorization: Bearer {access_token}` 헤더를 사용합니다. 로그인·회원가입·Swagger·SSE 진행률 엔드포인트는 인증 없이 접근 가능합니다.

상세 스펙은 [docs/api_reference.md](docs/api_reference.md) 및 Swagger UI를 참고하세요.

### 인증

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/login` | 로그인 |
| POST | `/register` | 회원가입 |
| GET | `/check-email` | 이메일 중복 확인 |
| DELETE | `/user/me` | 회원 탈퇴 |

### 내담자(폴더)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| GET | `/client` | 내담자 목록 |
| POST | `/client` | 내담자 생성 |
| PUT | `/client/{clientId}` | 내담자 수정 |
| DELETE | `/client/{clientId}` | 내담자 삭제 |
| GET | `/client/{clientId}/report` | 내담자 종합 리포트 |

### 상담 녹음

| 메서드 | 경로 | 설명 |
|--------|------|------|
| GET | `/voice/list` | 상담 목록 (`?client_id=` 필터 가능) |
| GET | `/voice/{voiceId}` | 상담 상세·분석 결과 |
| POST | `/voice/analyze` | 음성 업로드 및 분석 (`file`, `name`, `client_id`) |
| DELETE | `/voice/{voiceId}` | 상담 삭제 |
| GET | `/voice/progress/{userId}` | 분석 진행률 (SSE) |

### AI 서버 (내부·직접 호출)

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/ai/voice/analyze` | 음성 파일 경로 기반 동기 분석 |
| POST | `/api/ai/client/report` | 세션 데이터 기반 내담자 리포트 생성 |

---

## Docker Compose (레거시)

루트의 `docker-compose.yml`은 **gRPC 기반 `ai-service`** 와 백엔드만 기동합니다. 현재 웹 앱이 사용하는 **FastAPI `ai/` 서버·프론트엔드는 포함되지 않습니다.**

로컬 개발은 위 [로컬 실행](#로컬-실행) 절차를 권장합니다.

---

## 관련 문서

| 문서 | 내용 |
|------|------|
| [docs/development_guide.md](docs/development_guide.md) | 개발 환경·워크플로 |
| [docs/architecture.md](docs/architecture.md) | 시스템 아키텍처 |
| [docs/api_reference.md](docs/api_reference.md) | REST API 상세 |
| [docs/ai_pipeline.md](docs/ai_pipeline.md) | AI 분석 파이프라인 |
| [docs/database_guide.md](docs/database_guide.md) | DB·파일 저장소 |
| [docs/data_format.md](docs/data_format.md) | 응답·스키마 형식 |
| [docs/training_guide.md](docs/training_guide.md) | 감정 모델 학습 |

---

## 분석 파이프라인 요약

1. **화자 분리** — pyannote(또는 단일 화자 fallback)
2. **STT** — Whisper(FFmpeg) 또는 librosa fallback
3. **감정 추론** — Wav2Vec2-BERT 크로스어텐션 모델 (`model/`)
4. **LLM 리포트** — LangChain + OpenAI (키 없으면 fallback)

---

## 문제 해결

| 증상 | 확인 사항 |
|------|-----------|
| 음성 분석 실패 | AI 서버(8000) 실행 여부, `hearmind.ai-server-url` 설정 |
| STT 오류 | FFmpeg PATH 등록 |
| 화자 분리 미동작 | `ai/.env`의 `HF_TOKEN` 설정 |
| CORS 오류 | 백엔드 `hearmind.cors-origins`에 프론트 URL 포함 여부 |
| 401 Unauthorized | 로그인 후 Bearer 토큰 전달 여부 |

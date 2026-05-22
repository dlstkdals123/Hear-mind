# HearMind - 개발 가이드

> 로컬 개발 환경 설정 및 개발 워크플로우

## 목차

1. [환경 요구사항](#환경-요구사항)
2. [초기 설정](#초기-설정)
3. [로컬 실행](#로컬-실행)
4. [개발 워크플로우](#개발-워크플로우)
5. [디버깅](#디버깅)
6. [문제 해결](#문제-해결)

---

## 환경 요구사항

| 소프트웨어 | 버전 | 용도 |
|-----------|------|------|
| Java | 17+ | Backend |
| Node.js | 18+ | Frontend |
| Python | 3.10+ | AI Server (`ai/`) |
| FFmpeg | 6.x 권장 | STT · 오디오 변환 |
| npm | 9+ | Frontend 패키지 관리 |

| 항목 | 최소 | 권장 |
|------|------|------|
| RAM | 8GB | 16GB+ |
| Storage | 10GB | 30GB+ (모델·의존성 포함) |
| GPU | - | CUDA 지원 GPU (추론·학습 가속) |

---

## 초기 설정

### 1. 저장소 클론

```bash
git clone <repository-url>
cd HearMindRepo
```

### 2. AI 서버 환경 변수

```bash
cd ai
cp .env.example .env
# OPENAI_API_KEY, HF_TOKEN 등 설정
cd ..
```

### 3. Python 가상환경 (AI 서버)

```bash
cd ai
python -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cd ..
```

### 4. Backend 의존성

```bash
cd backend
./gradlew dependencies   # Windows: gradlew.bat dependencies
cd ..
```

### 5. Frontend 의존성

```bash
cd frontend
npm install
cd ..
```

### 6. 런타임 디렉터리

백엔드를 `backend/`에서 실행하면 DB·업로드 경로가 자동 생성됩니다.

```bash
cd backend
mkdir -p data uploads
cd ..
```

---

## 로컬 실행

**권장 순서:** AI Server(8000) → Backend(8080) → Frontend(5173)

### 터미널 1 — AI Server

```bash
cd ai
source .venv/bin/activate
python main.py
```

- API 문서: http://localhost:8000/docs

### 터미널 2 — Backend

```bash
cd backend
./gradlew bootRun
```

- Swagger: http://localhost:8080/swagger-ui.html
- 테스트 계정: `test@hearmind.com` / `password123`

### 터미널 3 — Frontend

```bash
cd frontend
npm run dev
```

- 앱: http://localhost:5173

### Docker Compose (레거시)

`docker-compose.yml`은 gRPC `ai-service` + backend만 포함합니다. 현재 웹 앱 개발에는 위 개별 실행을 사용하세요.

```bash
docker compose up --build
```

---

## 개발 워크플로우

### API 테스트

**Swagger UI:** http://localhost:8080/swagger-ui.html

**로그인 후 토큰으로 호출:**

```bash
# 로그인 (form 파라미터)
curl -X POST "http://localhost:8080/login?email=test@hearmind.com&password=password123"

# 응답의 access_token 사용
TOKEN="<access_token>"

# 내담자 목록
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/client

# 음성 업로드 및 분석
curl -X POST http://localhost:8080/voice/analyze \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@sample.wav" \
  -F "name=학업 스트레스" \
  -F "client_id=1"
```

**SSE 진행률 구독:**

```bash
curl -N http://localhost:8080/voice/progress/1
```

### 코드 변경 시

| 구성 | 재시작 |
|------|--------|
| AI Server (`ai/`) | 수동 재시작 (`python main.py`) |
| Backend | `./gradlew bootRun` 재시작 (또는 IDE hot reload) |
| Frontend | Vite HMR (대부분 자동 반영) |

### Proto / gRPC (레거시)

현재 메인 플로우는 HTTP(`AiClientService` → `ai/` FastAPI)입니다. gRPC 관련 코드(`ai-service/`, `protos/`, `GrpcClientService`)는 레거시이며 `AnalysisController`(`/api/upload`)에서만 사용됩니다.

---

## 디버깅

### AI Server

```bash
cd ai
export PYTHONUNBUFFERED=1
python main.py
```

`ai/services/` 각 모듈에 `print` 로그가 출력됩니다. STT·화자 분리 실패 시 FFmpeg·`HF_TOKEN`을 확인하세요.

### Backend

`application.yml`에 로그 레벨 추가:

```yaml
logging:
  level:
    com.hearmind: DEBUG
```

### DB 확인 (SQLite)

백엔드 실행 디렉터리(`backend/`) 기준:

```bash
sqlite3 data/hearmind.db
.tables
SELECT * FROM users;
.quit
```

---

## 문제 해결

### FFmpeg 미설치

```
Couldn't find ffmpeg
```

```bash
# macOS
brew install ffmpeg

# Ubuntu/Debian
sudo apt install ffmpeg
```

### AI 서버 연결 실패

```
Failed to parse AI response / Connection refused
```

1. `ai/` 서버가 8000 포트에서 실행 중인지 확인
2. `application.yml`의 `hearmind.ai-server-url` 확인

### CORS 오류

프론트 Origin이 `hearmind.cors-origins`에 포함되어 있는지 확인 (기본: `http://localhost:5173`).

### 메모리 부족 (Java)

`backend/build.gradle`의 `bootRun`에 JVM 옵션 추가:

```gradle
bootRun {
    jvmArgs = ['-Xmx2g', '-Xms512m']
}
```

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [API 레퍼런스](./api_reference.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터베이스 가이드](./database_guide.md)

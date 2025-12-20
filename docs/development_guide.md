# Hear Mind - 개발 가이드

> 로컬 개발 환경 설정 및 개발 워크플로우

## 목차
1. [환경 요구사항](#환경-요구사항)
2. [초기 설정](#초기-설정)
3. [로컬 실행](#로컬-실행)
4. [개발 워크플로우](#개발-워크플로우)
5. [디버깅](#디버깅)
6. [테스트](#테스트)

---

## 환경 요구사항

### 필수 소프트웨어

| 소프트웨어 | 버전 | 용도 |
|-----------|------|------|
| Java | 17+ | Backend 실행 |
| Python | 3.10+ | AI Service 실행 |
| Gradle | 8.x | Java 빌드 |
| Docker | 24.x | 컨테이너 실행 |
| FFmpeg | 6.x | 오디오 변환 (pydub 의존) |

### 시스템 요구사항

| 항목 | 최소 | 권장 |
|------|------|------|
| RAM | 8GB | 16GB+ |
| Storage | 5GB | 20GB+ |
| GPU | - | CUDA 지원 GPU (학습용) |

---

## 초기 설정

### 1. 저장소 클론

```bash
git clone <repository-url>
cd "Hear Mind"
```

### 2. 환경 변수 설정

```bash
cp .env.example .env
```

**.env 파일:**

```bash
# AI Service
GRPC_PORT=50051

# Backend
SPRING_PROFILES_ACTIVE=local
GRPC_CLIENT_AI_SERVICE_HOST=localhost
GRPC_CLIENT_AI_SERVICE_PORT=50051

# (추후) LLM API Key
# OPENAI_API_KEY=sk-xxx
# GOOGLE_API_KEY=xxx
```

### 3. Python 가상환경 설정

```bash
cd ai-service
python -m venv venv
source venv/bin/activate  # Windows: venv\Scripts\activate
pip install -r requirements.txt
cd ..
```

### 4. Java 의존성 설치

```bash
cd backend
./gradlew dependencies
cd ..
```

### 5. Proto 파일 복사

AI Service용 proto 파일 동기화:

```bash
cp protos/analysis.proto ai-service/protos/
```

### 6. 디렉토리 생성

```bash
mkdir -p uploads data
```

---

## 로컬 실행

### 방법 1: 개별 실행 (개발용)

**터미널 1 - AI Service:**

```bash
cd ai-service
source venv/bin/activate
python -m app.main
```

출력:
```
🚀 Hear Mind AI Service 시작...
✅ gRPC 코드 생성 완료
✅ AI Service gRPC server started on port 50051
```

**터미널 2 - Java Backend:**

```bash
cd backend
./gradlew bootRun
```

출력:
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
...
Started HearMindApplication in 3.5 seconds
```

### 방법 2: Docker Compose

```bash
docker-compose up --build
```

### 방법 3: 스크립트 실행

```bash
chmod +x run-local.sh
./run-local.sh
```

---

## 개발 워크플로우

### API 테스트

**Swagger UI:**
```
http://localhost:8080/swagger-ui.html
```

**cURL 테스트:**

```bash
# 1. 파일 업로드
curl -X POST http://localhost:8080/api/upload \
  -F "file=@sample.wav"

# 응답:
# {"taskId":"abc123...","status":"PROCESSING"}

# 2. 상태 확인
curl http://localhost:8080/api/status/abc123...

# 3. 결과 조회
curl http://localhost:8080/api/result/abc123...
```

### 코드 변경 시

**AI Service (Python):**
- 서버 재시작 필요
- `Ctrl+C`로 중지 후 다시 실행

**Backend (Java):**
- Gradle 개발 모드에서 자동 재시작
- 또는 `./gradlew bootRun --continuous`

### Proto 파일 수정 시

1. `protos/analysis.proto` 수정
2. AI Service proto 복사: `cp protos/analysis.proto ai-service/protos/`
3. AI Service 재시작 (자동으로 gRPC 코드 생성)
4. Backend gRPC 코드 재생성: `cd backend && ./gradlew generateProto`

---

## 디버깅

### Python AI Service

**로그 레벨 설정:**

```python
import logging
logging.basicConfig(level=logging.DEBUG)
```

**gRPC 디버깅:**

```bash
export GRPC_VERBOSITY=debug
export GRPC_TRACE=all
python -m app.main
```

### Java Backend

**application.yml 로그 레벨:**

```yaml
logging:
  level:
    com.hearmind: DEBUG
    net.devh.boot.grpc: DEBUG
```

**IntelliJ 디버깅:**
1. `HearMindApplication.java` 열기
2. main 함수 옆 디버그 버튼 클릭
3. 브레이크포인트 설정

### H2 Database Console

```
http://localhost:8080/h2-console
```

설정:
- JDBC URL: `jdbc:h2:file:./data/hearmind`
- User: `sa`
- Password: (비어있음)

---

## 테스트

### AI Service 단위 테스트

```bash
cd ai-service
source venv/bin/activate
pytest tests/ -v
```

### Backend 테스트

```bash
cd backend
./gradlew test
```

### 통합 테스트

```bash
# 샘플 오디오 파일로 End-to-End 테스트
curl -X POST http://localhost:8080/api/upload \
  -F "file=@data/sample/test.wav" \
  -F "clientName=테스트"
```

### gRPC 직접 테스트

**grpcurl 설치:**

```bash
# macOS
brew install grpcurl

# Linux
go install github.com/fullstorydev/grpcurl/cmd/grpcurl@latest
```

**서비스 목록 조회:**

```bash
grpcurl -plaintext localhost:50051 list
```

**메서드 호출:**

```bash
grpcurl -plaintext -d '{
  "task_id": "test-123",
  "audio_data": "<base64_encoded>",
  "file_format": "wav"
}' localhost:50051 hearmind.AnalysisService/AnalyzeAudio
```

---

## 프로젝트 구조 요약

```
Hear Mind/
├── backend/                    # Java Spring Boot
│   ├── src/main/java/com/hearmind/
│   │   ├── controller/        # REST API
│   │   ├── service/           # 비즈니스 로직
│   │   ├── dto/               # 데이터 전송 객체
│   │   ├── entity/            # JPA 엔티티
│   │   └── grpc/              # gRPC 클라이언트
│   └── build.gradle
│
├── ai-service/                 # Python AI Service
│   ├── app/
│   │   ├── main.py            # 진입점
│   │   ├── grpc_server.py     # gRPC 서버
│   │   ├── analysis/          # 감정 분석 모델
│   │   ├── preprocessing/     # 오디오 전처리
│   │   ├── llm/               # LLM 요약
│   │   └── training/          # 모델 학습
│   └── requirements.txt
│
├── protos/                     # gRPC Proto 정의
│   └── analysis.proto
│
├── docs/                       # 문서
│   ├── architecture.md
│   ├── api_reference.md
│   ├── ai_pipeline.md
│   ├── data_format.md
│   └── development_guide.md
│
├── uploads/                    # 업로드 파일 저장
├── data/                       # 데이터 / 모델
├── docker-compose.yml
└── .env
```

---

## 문제 해결

### FFmpeg 미설치 오류

```
RuntimeWarning: Couldn't find ffmpeg or avconv
```

**해결:**

```bash
# macOS
brew install ffmpeg

# Ubuntu/Debian
sudo apt install ffmpeg

# Windows
# https://ffmpeg.org/download.html 에서 다운로드
```

### gRPC 연결 실패

```
grpc._channel._InactiveRpcError: Connection refused
```

**확인 사항:**
1. AI Service가 실행 중인지 확인
2. 포트 50051이 열려있는지 확인: `lsof -i :50051`
3. 환경 변수 `GRPC_CLIENT_AI_SERVICE_HOST` 확인

### 메모리 부족

```
OutOfMemoryError: Java heap space
```

**해결:**

```bash
# backend/build.gradle 수정
bootRun {
    jvmArgs = ['-Xmx2g', '-Xms512m']
}
```

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [API 레퍼런스](./api_reference.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터 형식](./data_format.md)

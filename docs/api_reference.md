# HearMind - API 레퍼런스

> Spring Boot 백엔드 REST API 및 FastAPI AI 서버 엔드포인트

## 목차

1. [기본 정보](#기본-정보)
2. [인증 API](#인증-api)
3. [내담자 API](#내담자-api)
4. [상담 녹음 API](#상담-녹음-api)
5. [AI 서버 API](#ai-서버-api)
6. [레거시 API](#레거시-api)
7. [에러 응답](#에러-응답)

---

## 기본 정보

### Backend Base URL

```
http://localhost:8080
```

### AI Server Base URL

```
http://localhost:8000
```

### Swagger UI

```
http://localhost:8080/swagger-ui.html
```

### 인증

대부분의 API는 Bearer 토큰이 필요합니다.

```http
Authorization: Bearer {access_token}
```

인증 없이 접근 가능한 경로:

- `/login`, `/register`, `/check-email`
- `/voice/progress/*` (SSE)
- `/internal/progress/*` (AI 서버 → 백엔드 진행률 콜백)
- `/swagger-ui*`, `/v3/api-docs*`

로그인·회원가입은 **form/query 파라미터**를 사용합니다 (JSON body 아님).

---

## 인증 API

### POST /login

| 파라미터 | 위치 | 필수 | 설명 |
|----------|------|------|------|
| `email` | query/form | ✅ | 이메일 |
| `password` | query/form | ✅ | 비밀번호 |

**Response 200:**

```json
{
  "message": "Login successful",
  "user": {
    "id": 1,
    "email": "test@hearmind.com",
    "name": "테스트 상담사",
    "gender": "남성"
  },
  "access_token": "ce871b06-e9ff-4877-84a0-ad2e658f488f",
  "token_type": "bearer"
}
```

```bash
curl -X POST "http://localhost:8080/login?email=test@hearmind.com&password=password123"
```

### POST /register

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `email` | ✅ | 이메일 |
| `password` | ✅ | 비밀번호 |
| `name` | ✅ | 이름 |
| `gender` | ❌ | 성별 |

### GET /check-email

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `email` | ✅ | 확인할 이메일 |

### DELETE /user/me

Bearer 토큰 필요. 회원 탈퇴.

---

## 내담자 API

모든 엔드포인트에 Bearer 토큰 필요. Base path: `/client`

### GET /client

내담자(폴더) 목록 조회.

### POST /client

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `name` | ✅ | 내담자 이름 |
| `age` | ❌ | 나이 |
| `gender` | ❌ | 성별 |

### PUT /client/{clientId}

동일 파라미터로 수정.

### DELETE /client/{clientId}

내담자 삭제.

### GET /client/{clientId}/report

내담자 종합 리포트 (AI 서버 `/api/ai/client/report` 호출 후 반환).

---

## 상담 녹음 API

Base path: `/voice`. Bearer 토큰 필요 (SSE 제외).

### GET /voice/list

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `client_id` | ❌ | 내담자 ID로 필터 |

### GET /voice/{voiceId}

상담 상세·분석 결과.

**Response 주요 필드:**

```json
{
  "voice_id": 1,
  "voice_name": "학업 스트레스",
  "session_label": "김민수 · 1회차 상담",
  "voice_created_at": "2025-05-22T10:00:00Z",
  "voice_duration": 2700,
  "emotionTimeline": { "neutral": [], "happiness": [], "anger": [], "sadness": [] },
  "analysis": { "summary": {}, "emotionPeaks": {}, "suggestions": {} },
  "scripts": []
}
```

### POST /voice/analyze

`multipart/form-data`

| 필드 | 필수 | 설명 |
|------|------|------|
| `file` | ✅ | MP3/WAV 음성 파일 |
| `name` | ✅ | 상담 제목 |
| `client_id` | ✅ | 내담자 ID |

**Response 200:**

```json
{
  "voice_id": 1,
  "user_id": 1,
  "message": "Analysis completed"
}
```

분석 중 진행률은 `GET /voice/progress/{user_id}` (SSE)로 수신합니다.

```bash
curl -X POST http://localhost:8080/voice/analyze \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@sample.wav" \
  -F "name=학업 스트레스" \
  -F "client_id=1"
```

### DELETE /voice/{voiceId}

상담 녹음 삭제.

### GET /voice/progress/{userId}

**SSE** (Server-Sent Events). 인증 불필요.

```bash
curl -N http://localhost:8080/voice/progress/1
```

---

## AI 서버 API

Base URL: `http://localhost:8000`. 백엔드가 내부적으로 호출하며, 디버깅 시 직접 호출 가능합니다.

### POST /api/ai/voice/analyze

**Request (JSON):**

```json
{
  "file_path": "/absolute/path/to/audio.wav",
  "user_id": "1",
  "backend_url": "http://localhost:8080"
}
```

**Response:**

```json
{
  "message": "Analysis completed successfully",
  "data": {
    "emotionTimeline": {},
    "analysis": {}
  }
}
```

### POST /api/ai/client/report

**Request (JSON):**

```json
{
  "sessions": [
    {
      "session_id": 1,
      "category_name": "김민수",
      "emotionTimeline": {},
      "summary_content": "..."
    }
  ]
}
```

---

## 레거시 API

`AnalysisController` — gRPC `ai-service` 기반 비동기 업로드 플로우. **현재 프론트엔드는 사용하지 않습니다.**

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/upload` | 오디오 업로드 (taskId 반환) |
| GET | `/api/status/{taskId}` | 작업 상태 |
| GET | `/api/result/{taskId}` | 분석 결과 |

---

## 에러 응답

```json
{
  "error": "에러 메시지"
}
```

| 코드 | 설명 |
|------|------|
| 200 | 성공 |
| 401 | 인증 실패 (토큰 없음/무효) |
| 404 | 리소스 없음 |
| 409 | 이메일 중복 (회원가입) |
| 500 | 서버 오류 |

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터 형식](./data_format.md)
- [데이터베이스 가이드](./database_guide.md)

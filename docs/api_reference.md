# Hear Mind - API 레퍼런스

> REST API 엔드포인트 상세 명세

## 목차
1. [기본 정보](#기본-정보)
2. [오디오 업로드](#오디오-업로드)
3. [작업 상태 조회](#작업-상태-조회)
4. [분석 결과 조회](#분석-결과-조회)
5. [에러 응답](#에러-응답)

---

## 기본 정보

### Base URL
```
http://localhost:8080/api
```

### Swagger UI
```
http://localhost:8080/swagger-ui.html
```

### 공통 헤더
| 헤더 | 값 |
|------|-----|
| `Content-Type` | `application/json` 또는 `multipart/form-data` |

---

## 오디오 업로드

오디오 파일을 업로드하고 분석을 시작합니다.

### Request

```http
POST /api/upload
Content-Type: multipart/form-data
```

**파라미터:**

| 필드 | 타입 | 필수 | 설명 |
|------|------|------|------|
| `file` | File | ✅ | 오디오 파일 (.wav, .mp3, .m4a, .ogg, .flac) |
| `clientName` | String | ❌ | 내담자 이름 |
| `counselorName` | String | ❌ | 상담사 이름 |
| `sessionDate` | String | ❌ | 상담 날짜 |
| `notes` | String | ❌ | 메모 |

### Response (200 OK)

```json
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "message": "파일 업로드 완료. 분석이 시작되었습니다.",
  "filename": "sample.wav",
  "status": "PROCESSING"
}
```

### Response (400 Bad Request)

```json
{
  "error": "지원하지 않는 파일 형식입니다",
  "details": "지원 형식: wav, mp3, m4a, ogg, flac"
}
```

### cURL 예제

```bash
curl -X POST http://localhost:8080/api/upload \
  -F "file=@sample.wav" \
  -F "clientName=홍길동" \
  -F "counselorName=김상담"
```

---

## 작업 상태 조회

분석 작업의 현재 상태를 조회합니다.

### Request

```http
GET /api/status/{taskId}
```

**경로 파라미터:**

| 필드 | 타입 | 설명 |
|------|------|------|
| `taskId` | String (UUID) | 작업 ID |

### Response (200 OK)

```json
{
  "taskId": "550e8400-e29b-41d4-a716-446655440000",
  "status": "PROCESSING",
  "progress": 0.45,
  "message": "블록 5/10 분석 중...",
  "createdAt": "2024-12-20T10:30:00",
  "updatedAt": "2024-12-20T10:31:15"
}
```

### 상태 값 (status)

| 값 | 설명 |
|----|------|
| `PENDING` | 대기 중 |
| `PROCESSING` | 분석 진행 중 |
| `COMPLETED` | 완료 |
| `FAILED` | 실패 |

### Response (404 Not Found)

```json
{
  "error": "작업을 찾을 수 없습니다",
  "details": "550e8400-e29b-41d4-a716-446655440000"
}
```

---

## 분석 결과 조회

완료된 분석 작업의 결과를 조회합니다.

### Request

```http
GET /api/result/{taskId}
```

### Response (200 OK) - 분석 완료

```json
{
  "sessionId": "abc12345-6789-0abc-def0-123456789abc",
  "overallSentiment": "Anxiety",
  "summary": "내담자는 학업 스트레스로 인한 불안과 우울감을 호소하고 있습니다. 부모님과의 소통 문제도 함께 언급되었으며, 전반적으로 압박감을 느끼고 있는 상태입니다.",
  "emotionCauses": [
    "학업 스트레스",
    "부모님과의 소통 문제",
    "미래에 대한 불안"
  ],
  "coachingTips": [
    {
      "category": "공감",
      "tip": "내담자의 감정을 먼저 인정하고 공감해주세요."
    },
    {
      "category": "경청",
      "tip": "적극적 경청 기법을 활용하여 내담자가 충분히 표현할 수 있도록 해주세요."
    }
  ],
  "timeline": [
    {
      "blockId": 1,
      "startTime": "00:00:00",
      "endTime": "00:00:05",
      "transcript": "선생님 요즘 너무 힘들어요",
      "emotion": "Sad",
      "confidence": 0.85,
      "modalityScores": {
        "audio": 0.82,
        "text": 0.88
      }
    },
    {
      "blockId": 2,
      "startTime": "00:00:05",
      "endTime": "00:00:10",
      "transcript": "학교에서 스트레스를 많이 받아요",
      "emotion": "Anxiety",
      "confidence": 0.91,
      "modalityScores": {
        "audio": 0.89,
        "text": 0.93
      }
    }
  ],
  "totalDuration": "00:02:35",
  "analyzedAt": "2024-12-20T10:35:42"
}
```

### Response (202 Accepted) - 분석 진행 중

```json
{
  "error": "분석 진행 중",
  "details": "진행률: 45.0%"
}
```

### Response (500 Internal Server Error) - 분석 실패

```json
{
  "error": "분석 실패",
  "details": "Audio file corrupted or unsupported format"
}
```

---

## 에러 응답

### 에러 응답 형식

```json
{
  "error": "에러 메시지",
  "details": "상세 정보 (optional)"
}
```

### HTTP 상태 코드

| 코드 | 의미 | 설명 |
|------|------|------|
| 200 | OK | 요청 성공 |
| 202 | Accepted | 요청 수락됨 (처리 중) |
| 400 | Bad Request | 잘못된 요청 (파일 형식, 필수 파라미터 누락) |
| 404 | Not Found | 리소스를 찾을 수 없음 (taskId) |
| 500 | Internal Server Error | 서버 내부 오류 |

---

## 타입 정의

### UploadResponse

```typescript
interface UploadResponse {
  taskId: string;      // UUID
  message: string;
  filename: string;
  status: string;      // "PROCESSING"
}
```

### TaskStatusResponse

```typescript
interface TaskStatusResponse {
  taskId: string;
  status: "PENDING" | "PROCESSING" | "COMPLETED" | "FAILED";
  progress: number;    // 0.0 ~ 1.0
  message: string;
  createdAt: string;   // ISO 8601
  updatedAt: string;   // ISO 8601
}
```

### AnalysisResultResponse

```typescript
interface AnalysisResultResponse {
  sessionId: string;
  overallSentiment: string;
  summary: string;
  emotionCauses: string[];
  coachingTips: CoachingTip[];
  timeline: TimelineBlock[];
  totalDuration: string;   // "HH:MM:SS"
  analyzedAt: string;      // ISO 8601
}

interface TimelineBlock {
  blockId: number;
  startTime: string;       // "HH:MM:SS"
  endTime: string;
  transcript: string;
  emotion: string;
  confidence: number;      // 0.0 ~ 1.0
  modalityScores: {
    audio: number;
    text: number;
  };
}

interface CoachingTip {
  category: string;
  tip: string;
}
```

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [AI 파이프라인](./ai_pipeline.md)
- [데이터 형식](./data_format.md)

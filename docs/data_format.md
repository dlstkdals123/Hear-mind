# Hear Mind - 데이터 형식 가이드

> gRPC 메시지, 데이터베이스 스키마, 학습 데이터 형식

## 목차
1. [gRPC 프로토콜](#grpc-프로토콜)
2. [데이터베이스 스키마](#데이터베이스-스키마)
3. [학습 데이터 형식](#학습-데이터-형식)
4. [응답 데이터 구조](#응답-데이터-구조)

---

## gRPC 프로토콜

**파일:** `protos/analysis.proto`

### 서비스 정의

```protobuf
service AnalysisService {
  // 일반 분석 요청
  rpc AnalyzeAudio (AnalysisRequest) returns (AnalysisResponse);
  
  // 스트리밍 분석 (대용량 파일용)
  rpc AnalyzeAudioStream (stream AudioChunk) returns (AnalysisResponse);
}
```

### 요청 메시지

#### AnalysisRequest

```protobuf
message AnalysisRequest {
  string task_id = 1;           // 작업 ID (UUID)
  bytes audio_data = 2;         // 오디오 바이너리 데이터
  string file_format = 3;       // "wav", "mp3" 등
  AnalysisConfig config = 4;    // 분석 설정
}
```

#### AnalysisConfig

```protobuf
message AnalysisConfig {
  int32 block_duration_seconds = 1;   // 블록 길이 (기본 5초)
  float confidence_threshold = 2;      // 신뢰도 임계값 (기본 0.6)
  bool include_transcript = 3;         // STT 결과 포함 여부
  bool include_coaching_tips = 4;      // 코칭 팁 포함 여부
}
```

#### AudioChunk (스트리밍용)

```protobuf
message AudioChunk {
  string task_id = 1;
  bytes data = 2;
  int32 chunk_index = 3;
  bool is_last = 4;
  string file_format = 5;
  AnalysisConfig config = 6;
}
```

### 응답 메시지

#### AnalysisResponse

```protobuf
message AnalysisResponse {
  string session_id = 1;              // 세션 ID
  string overall_sentiment = 2;       // 전체 주요 감정
  string summary = 3;                 // 상담 요약
  repeated string emotion_causes = 4; // 주요 감정 원인
  repeated CoachingTip coaching_tips = 5;
  repeated TimelineBlock timeline = 6;
  string total_duration = 7;          // 전체 길이 "HH:MM:SS"
  bool success = 8;
  string error_message = 9;
}
```

#### TimelineBlock

```protobuf
message TimelineBlock {
  int32 block_id = 1;
  string start_time = 2;              // "HH:MM:SS"
  string end_time = 3;
  string transcript = 4;              // STT 텍스트
  string emotion = 5;                 // 감정 분류
  float confidence = 6;               // 신뢰도 (0.0~1.0)
  ModalityScores modality_scores = 7;
}
```

#### ModalityScores

```protobuf
message ModalityScores {
  float audio = 1;   // 오디오 기반 점수
  float text = 2;    // 텍스트 기반 점수
}
```

#### CoachingTip

```protobuf
message CoachingTip {
  string category = 1;   // 카테고리 (공감, 경청, 이완 등)
  string tip = 2;        // 팁 내용
}
```

---

## 데이터베이스 스키마

### AnalysisTask 테이블

**Entity:** `com.hearmind.entity.AnalysisTask`

```sql
CREATE TABLE analysis_tasks (
    id VARCHAR(36) PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    progress DOUBLE NOT NULL,
    message TEXT,
    original_filename VARCHAR(255) NOT NULL,
    saved_filepath VARCHAR(500) NOT NULL,
    client_name VARCHAR(100),
    counselor_name VARCHAR(100),
    session_date VARCHAR(20),
    notes TEXT,
    result_json CLOB,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    completed_at TIMESTAMP
);
```

### 컬럼 설명

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | VARCHAR(36) | UUID 형식 작업 ID |
| `status` | VARCHAR(20) | PENDING, PROCESSING, COMPLETED, FAILED |
| `progress` | DOUBLE | 진행률 (0.0 ~ 1.0) |
| `message` | TEXT | 상태 메시지 |
| `original_filename` | VARCHAR(255) | 원본 파일명 |
| `saved_filepath` | VARCHAR(500) | 저장된 파일 경로 |
| `client_name` | VARCHAR(100) | 내담자 이름 |
| `counselor_name` | VARCHAR(100) | 상담사 이름 |
| `session_date` | VARCHAR(20) | 상담 날짜 |
| `notes` | TEXT | 메모 |
| `result_json` | CLOB | 분석 결과 JSON |
| `created_at` | TIMESTAMP | 생성 시간 |
| `updated_at` | TIMESTAMP | 수정 시간 |
| `completed_at` | TIMESTAMP | 완료 시간 |

### TaskStatus Enum

```java
public enum TaskStatus {
    PENDING,      // 대기 중
    PROCESSING,   // 처리 중
    COMPLETED,    // 완료
    FAILED        // 실패
}
```

---

## 학습 데이터 형식

### 디렉토리 구조

```
data/
├── audio/
│   ├── sample_001.wav
│   ├── sample_002.wav
│   └── ...
└── metadata.csv
```

### 메타데이터 CSV

**필수 컬럼:**

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `audio_file` | String | 오디오 파일명 |
| `text` | String | 전사 텍스트 (STT 결과) |
| `emotion` | String | 감정 레이블 |

**선택 컬럼:**

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `split` | String | 데이터셋 분할 (train/valid/test) |
| `speaker` | String | 화자 ID |
| `duration` | Float | 오디오 길이 (초) |

**예시:**

```csv
audio_file,text,emotion,split
sample_001.wav,오늘 기분이 정말 좋아요,Joy,train
sample_002.wav,너무 사랑스러워요,Love,train
sample_003.wav,무서워요 두려워요,Fear,valid
sample_004.wav,화가 나서 참을 수가 없어요,Anger,train
sample_005.wav,너무 슬퍼요 힘들어요,Sadness,train
sample_006.wav,깜짝 놀랐어요,Surprise,valid
sample_007.wav,별다른 감정 없어요,None,test
```

### 감정 레이블 매핑

```python
EMOTION_TO_ID = {
    "Joy": 0,       # 기쁨
    "Love": 1,      # 사랑스러움
    "Fear": 2,      # 두려움
    "Anger": 3,     # 화남
    "Sadness": 4,   # 슬픔
    "Surprise": 5,  # 놀라움
    "None": 6,      # 없음
}

ID_TO_EMOTION = {v: k for k, v in EMOTION_TO_ID.items()}
```

### 오디오 요구사항

| 항목 | 권장 값 |
|------|---------|
| 포맷 | WAV (무손실) |
| 샘플레이트 | 16kHz |
| 채널 | 모노 |
| 비트 깊이 | 16-bit |
| 길이 | 1~30초 |

---

## 응답 데이터 구조

### Java DTO 클래스

#### UploadResponse

```java
public class UploadResponse {
    private String taskId;      // UUID
    private String message;     // "파일 업로드 완료..."
    private String filename;    // 원본 파일명
    private String status;      // "PROCESSING"
}
```

#### TaskStatusResponse

```java
public class TaskStatusResponse {
    private String taskId;
    private String status;           // PENDING, PROCESSING, COMPLETED, FAILED
    private Double progress;         // 0.0 ~ 1.0
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

#### AnalysisResultResponse

```java
public class AnalysisResultResponse {
    private String sessionId;
    private String overallSentiment;
    private String summary;
    private List<String> emotionCauses;
    private List<CoachingTip> coachingTips;
    private List<TimelineBlock> timeline;
    private String totalDuration;
    private LocalDateTime analyzedAt;

    @Data
    public static class TimelineBlock {
        private Integer blockId;
        private String startTime;
        private String endTime;
        private String transcript;
        private String emotion;
        private Double confidence;
        private ModalityScores modalityScores;
    }

    @Data
    public static class ModalityScores {
        private Double audio;
        private Double text;
    }

    @Data
    public static class CoachingTip {
        private String category;
        private String tip;
    }
}
```

#### ErrorResponse

```java
public class ErrorResponse {
    private String error;    // 에러 메시지
    private String details;  // 상세 정보
}
```

---

## JSON 예시

### 분석 결과 (result_json)

```json
{
  "sessionId": "abc12345-6789-0abc-def0-123456789abc",
  "overallSentiment": "Anxiety",
  "summary": "내담자는 학업 스트레스로 인한 불안과 우울감을 호소하고 있습니다.",
  "emotionCauses": [
    "학업 스트레스",
    "부모님과의 소통 문제"
  ],
  "coachingTips": [
    {
      "category": "공감",
      "tip": "내담자의 감정을 먼저 인정하고 공감해주세요."
    }
  ],
  "timeline": [
    {
      "blockId": 1,
      "startTime": "00:00:00",
      "endTime": "00:00:05",
      "transcript": "선생님 요즘 너무 힘들어요",
      "emotion": "Sadness",
      "confidence": 0.85,
      "modalityScores": {
        "audio": 0.82,
        "text": 0.88
      }
    }
  ],
  "totalDuration": "00:02:35",
  "analyzedAt": "2024-12-20T10:35:42"
}
```

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [API 레퍼런스](./api_reference.md)
- [AI 파이프라인](./ai_pipeline.md)
- [개발 가이드](./development_guide.md)

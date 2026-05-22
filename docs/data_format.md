# HearMind - 데이터 형식 가이드

> API 응답, DB 스키마, AI 서버 스키마

## 목차

1. [API 응답 구조](#api-응답-구조)
2. [데이터베이스 스키마](#데이터베이스-스키마)
3. [AI 서버 스키마](#ai-서버-스키마)
4. [학습 데이터 형식](#학습-데이터-형식)
5. [레거시 (gRPC)](#레거시-grpc)

---

## API 응답 구조

### 로그인 (`LoginResponse`)

```json
{
  "message": "Login successful",
  "user": { "id": 1, "email": "test@hearmind.com", "name": "테스트 상담사", "gender": "남성" },
  "access_token": "uuid-token",
  "token_type": "bearer"
}
```

### 음성 분석 완료 (`VoiceAnalyzeResponse`)

```json
{
  "voice_id": 1,
  "user_id": 1,
  "message": "Analysis completed"
}
```

### 상담 상세 (`VoiceDetailResponse`)

| 필드 | 타입 | 설명 |
|------|------|------|
| `voice_id` | number | 상담 ID |
| `voice_name` | string | 상담 제목 |
| `session_label` | string | 예: `김민수 · 3회차 상담` |
| `voice_created_at` | string | ISO 8601 |
| `voice_duration` | number | 초 |
| `emotionTimeline` | object | 4감정 시계열 + `client_mask` |
| `analysis` | object | summary, emotionPeaks, suggestions |
| `scripts` | array | 화자별 스크립트 구간 |

### 에러 (`ErrorResponse`)

```json
{
  "error": "Unauthorized"
}
```

---

## 데이터베이스 스키마

SQLite (`backend/data/hearmind.db`). Hibernate `ddl-auto: update`로 스키마 자동 관리.

### ER 개요

```
users ──┬── categories (내담자)
        └── voices ──┬── voice_segments
                     ├── voice_analyses
                     └── emotion_peaks
```

### users

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | BIGINT PK | 상담사 ID |
| `email` | VARCHAR UNIQUE | 이메일 |
| `password_hash` | VARCHAR | BCrypt 해시 |
| `name` | VARCHAR | 이름 |
| `gender` | VARCHAR | 성별 |
| `access_token` | VARCHAR | Bearer 토큰 |

### categories (내담자)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | BIGINT PK | 내담자 ID |
| `name` | VARCHAR | 이름 |
| `age` | INT | 나이 |
| `gender` | VARCHAR | 성별 |
| `user_id` | BIGINT FK | 소유 상담사 |

### voices (상담 녹음)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `id` | BIGINT PK | 상담 ID |
| `name` | VARCHAR | 상담 제목 |
| `category_id` | BIGINT | 내담자 ID |
| `user_id` | BIGINT | 상담사 ID |
| `session_number` | INT | 회차 |
| `file_path` | VARCHAR | 저장 경로 |
| `category_name_label` | VARCHAR | 표시 라벨 |
| `duration_sec` | INT | 길이(초) |
| `preview_text` | VARCHAR | 미리보기 텍스트 |
| `status` | ENUM | PENDING, PROCESSING, COMPLETED, FAILED |
| `error_message` | VARCHAR | 실패 시 메시지 |
| `created_at` | TIMESTAMP | 생성 시각 |

### voice_segments

| 컬럼 | 타입 | 설명 |
|------|------|------|
| `voice_id` | BIGINT FK | 상담 ID |
| `segment_id` | INT | 구간 번호 |
| `speaker` | VARCHAR | 화자 (내담자 등) |
| `text` | TEXT | 전사 텍스트 |
| `start_sec` / `end_sec` | FLOAT | 구간 시간 |
| `emotions_json` | TEXT | 감정 점수 JSON |

### voice_analyses / emotion_peaks

AI 분석 결과(요약·제안)와 감정 피크 구간을 정규화 저장합니다. 상세 필드는 엔티티 `VoiceAnalysis`, `EmotionPeak` 참고.

### analysis_tasks (레거시)

gRPC 비동기 플로우용 테이블. 현재 프론트엔드 메인 플로우에서는 사용하지 않습니다.

---

## AI 서버 스키마

정의: `ai/schemas.py`

### SegmentInput

```python
{
  "segment_id": 1,
  "speaker": "내담자",
  "text": "요즘 너무 힘들어요",
  "start": 0.0,
  "end": 5.0,
  "emotions": {
    "neutral": 0.1,
    "happiness": 0.0,
    "anger": 0.0,
    "sadness": 0.9
  },
  "metrics": { "dB": -20.0, "pitch_mean_hz": 180.0, "rate_wpm": 120.0 }
}
```

### EmotionTimeline

```python
{
  "neutral": [0.1, 0.2, ...],      # 1초 단위 배열
  "happiness": [...],
  "anger": [...],
  "sadness": [...],
  "client_mask": [0, 1, 1, 0, ...]  # 1=내담자 발화 구간
}
```

### EmotionPeak

```python
{
  "emotion": "슬픔",
  "emoji": "😢",
  "timeRange": "02:15 - 02:45",
  "intensity": 0.85,
  "trigger": "학업 스트레스",
  "description": "..."
}
```

---

## 학습 데이터 형식

감정 모델 학습(`model/`, `ai-service/app/training/`)용 메타데이터 예시:

```csv
audio_file,text,emotion,split
sample_001.wav,오늘 기분이 좋아요,happiness,train
sample_002.wav,너무 슬퍼요,sadness,train
```

### 프로덕션 감정 레이블 (4-class)

| 레이블 | 설명 |
|--------|------|
| `neutral` | 중립 |
| `happiness` | 행복 |
| `anger` | 분노 |
| `sadness` | 슬픔 |

### 오디오 요구사항

| 항목 | 권장 |
|------|------|
| 포맷 | WAV |
| 샘플레이트 | 16kHz |
| 채널 | 모노 |

---

## 레거시 (gRPC)

`protos/analysis.proto` — gRPC `AnalysisService` 메시지 정의. `ai-service` 및 `AnalysisController`에서 사용.

주요 메시지: `AnalysisRequest`, `AnalysisResponse`, `TimelineBlock`, `CoachingTip`

현재 웹 앱 메인 플로우는 HTTP + `ai/schemas.py` 형식을 사용합니다.

---

## 다음 문서

- [API 레퍼런스](./api_reference.md)
- [데이터베이스 가이드](./database_guide.md)
- [AI 파이프라인](./ai_pipeline.md)

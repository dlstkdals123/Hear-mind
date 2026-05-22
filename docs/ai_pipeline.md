# HearMind - AI 파이프라인

> `ai/` FastAPI 서버의 음성 분석 처리 흐름

## 목차

1. [파이프라인 개요](#파이프라인-개요)
2. [처리 단계](#처리-단계)
3. [감정 레이블](#감정-레이블)
4. [주요 모듈](#주요-모듈)
5. [환경 변수](#환경-변수)
6. [레거시 (ai-service)](#레거시-ai-service)

---

## 파이프라인 개요

진입점: `ai/services/analysis_runner.py` → `run_analysis_pipeline()`

```
Audio File
    │
    ▼
┌─────────────────┐
│ AudioProcessor  │  pyannote 화자 분리 (HF_TOKEN 없으면 단일 화자)
│ diarize + chunk │
└────────┬────────┘
         │
    ┌────┴────┐
    ▼         ▼
┌────────┐ ┌──────────┐
│ STT    │ │ Client   │  내담자 구간만 STT 재매핑
│Whisper │ │ audio    │
└───┬────┘ └────┬─────┘
    │           │
    └─────┬─────┘
          ▼
┌─────────────────┐
│ BimodalService  │  Wav2Vec2-BERT CrossAttention 감정 추론
│ (5초 블록)      │  체크포인트 없으면 DummyBimodalModel
└────────┬────────┘
         ▼
┌─────────────────┐
│ VoiceChainService│ LangChain + OpenAI → 요약·피크·제안
└────────┬────────┘
         ▼
   AnalysisResponse (JSON)
```

---

## 처리 단계

### 1. 화자 분리 (`audio_processor.py`)

- **pyannote** `speaker-diarization-3.1` ( `HF_TOKEN` 필요 )
- 실패 시 전체 구간을 내담자 단일 화자로 처리
- 내담자 구간 오디오 추출 후 STT·감정 분석에 사용

### 2. STT (`stt_service.py`)

- **1차:** OpenAI Whisper + FFmpeg (다양한 포맷 지원)
- **fallback:** librosa로 로드 후 Whisper
- 단어별 타임스탬프 → 5초 블록(`BLOCK_DURATION_SECONDS`)에 텍스트 매핑

### 3. 감정 추론 (`bimodal_service.py`)

- 모델: `model/checkpoints/wav2vec_xattn_best.pt`
- 경로: `MODEL_CHECKPOINT_PATH` 환경 변수
- 체크포인트 없음 → `DummyBimodalModel` (4-class softmax)

### 4. LLM 리포트 (`voice_chain.py`)

- 입력: 세그먼트(텍스트·감정·메트릭)·감정 타임라인
- 출력: `summary`, `emotionPeaks`, `suggestions`
- `OPENAI_API_KEY` 없으면 규칙 기반 fallback

### 5. 진행률 보고 (`progress.py`)

```python
POST {backend_url}/internal/progress/{user_id}
{"progress": 50}
```

백엔드 `SseListener`가 프론트 SSE(`GET /voice/progress/{userId}`)로 전달합니다.

---

## 감정 레이블

프로덕션 파이프라인은 **4-class** 감정을 사용합니다.

| 키 | 한국어 |
|----|--------|
| `neutral` | 중립 |
| `happiness` | 행복 |
| `anger` | 분노 |
| `sadness` | 슬픔 |

`ai/services/pipeline.py`에서 한국어 라벨로 변환해 LLM·응답에 사용합니다.

---

## 주요 모듈

| 파일 | 역할 |
|------|------|
| `analysis_runner.py` | 파이프라인 오케스트레이션 |
| `audio_processor.py` | 화자 분리, 청킹, 메트릭(dB, pitch, WPM) |
| `stt_service.py` | Whisper STT, 텍스트-청크 매핑 |
| `bimodal_service.py` | 오디오+텍스트 감정 추론 |
| `pipeline.py` | 세그먼트·타임라인·피크·응답 DTO 조립 |
| `voice_chain.py` | 상담 단위 LLM 분석 |
| `report_chain.py` | 내담자 다회차 리포트 (map-reduce) |
| `schemas.py` | Pydantic 입출력 스키마 |

### 응답 스키마 (`VoiceAnalysisResponse`)

```python
{
  "emotionTimeline": {
    "neutral": [0.1, 0.2, ...],   # 초 단위
    "happiness": [...],
    "anger": [...],
    "sadness": [...],
    "client_mask": [0, 1, 1, ...]
  },
  "analysis": {
    "summary": { "title", "content", "metrics" },
    "emotionPeaks": { "title", "peaks": [...] },
    "suggestions": { "title", "items": [...] }
  }
}
```

---

## 환경 변수

| 변수 | 기본값 | 설명 |
|------|--------|------|
| `OPENAI_API_KEY` | - | GPT 리포트 (선택) |
| `HF_TOKEN` | - | pyannote 화자 분리 (선택) |
| `MODEL_CHECKPOINT_PATH` | `../model/checkpoints/wav2vec_xattn_best.pt` | 감정 모델 |
| `BLOCK_DURATION_SECONDS` | `5` | 분석 블록 길이(초) |

---

## 레거시 (ai-service)

`ai-service/` 디렉터리는 gRPC 기반 이전 구현입니다.

- Early Fusion / Cross-Attention 파이프라인 (`app/analysis/`)
- 7-class 감정 (Joy, Love, Fear, Anger, Sadness, Surprise, None)
- `python -m app.main` → gRPC 포트 50051

모델 학습·실험 코드는 `ai-service/app/training/` 및 [training_guide.md](./training_guide.md)를 참고하세요. 프로덕션 추론은 `ai/` + `model/checkpoints/` 를 사용합니다.

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [데이터 형식](./data_format.md)
- [모델 학습 가이드](./training_guide.md)

# HearMind - 감정 모델 학습 가이드

> Audio-Text 멀티모달 감정 분석 모델 학습

## 개요

| 구분 | 경로 | 용도 |
|------|------|------|
| **프로덕션 추론** | `ai/` + `model/checkpoints/` | FastAPI 파이프라인에서 사용 |
| **모델 정의** | `model/src/` | Wav2Vec2-BERT CrossAttention |

프로덕션 서버는 `MODEL_CHECKPOINT_PATH`(기본: `model/checkpoints/wav2vec_xattn_best.pt`)의 가중치를 로드합니다.

---

## 1. 데이터 준비

### 디렉터리 구조

```
data/
├── audio/
│   ├── sample_001.wav
│   └── ...
└── metadata.csv
```

### 메타데이터 CSV

| 필드 | 타입 | 설명 |
|------|------|------|
| `audio_file` | string | 파일명 |
| `text` | string | 전사 텍스트 |
| `emotion` | string | 감정 레이블 |
| `split` | string | train / valid / test |

```csv
audio_file,text,emotion,split
sample_001.wav,오늘 기분이 좋아요,happiness,train
sample_002.wav,너무 슬퍼요,sadness,valid
```

### 프로덕션 감정 레이블 (4-class)

| 레이블 | 한국어 |
|--------|--------|
| `neutral` | 중립 |
| `happiness` | 행복 |
| `anger` | 분노 |
| `sadness` | 슬픔 |

---

## 2. 오디오 전처리

| 단계 | 상세 |
|------|------|
| 로드 | `librosa.load(path, sr=16000, mono=True)` |
| 길이 | pad/truncate (예: 10초) |
| 증강 | noise, pitch, speed (학습 시) |
| 특징 | Wav2Vec2Processor |

---

## 3. 학습 실행

`model/` 디렉터리의 학습 스크립트를 사용합니다. 학습 완료 후 `best_model.pt`를 `model/checkpoints/wav2vec_xattn_best.pt`로 배치하고 루트 `.env`의 `MODEL_CHECKPOINT_PATH`를 확인하세요.

---

## 4. 하이퍼파라미터 권장값

| 파라미터 | Early Fusion | Cross-Attention |
|----------|--------------|-----------------|
| Batch Size | 8–16 | 4–8 |
| Learning Rate | 1e-4 | 5e-5 |
| Epochs | 20–30 | 20–30 |
| Weight Decay | 0.01 | 0.01 |

---

## 5. 출력 파일

```
checkpoints/
├── best_model.pt
├── checkpoint_epoch_5.pt
└── training_history.json
```

---

## 6. 추천 데이터셋

| 데이터셋 | 용도 |
|----------|------|
| AIHub 감정 음성 | 한국어 |
| IEMOCAP / MELD | 영어 transfer learning |

---

## 7. 문제 해결

| 문제 | 해결 |
|------|------|
| CUDA OOM | `batch_size` 감소 |
| 체크포인트 로드 실패 | 경로·`model/src` 구조와 호환 여부 확인 |
| 추론 시 더미 모델 | `MODEL_CHECKPOINT_PATH` 파일 존재 확인 |

---

## 다음 문서

- [AI 파이프라인](./ai_pipeline.md)
- [데이터 형식](./data_format.md)

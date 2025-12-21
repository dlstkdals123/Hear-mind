# Fusion Model 학습 가이드

Audio-Text 멀티모달 감정 분석 모델 학습을 위한 종합 가이드입니다.

---

## 1. 데이터 준비

### 1.1 필요한 데이터 구조

```
data/
├── audio/                    # 오디오 파일 디렉토리
│   ├── sample_001.wav
│   ├── sample_002.wav
│   └── ...
├── metadata.csv              # 메타데이터 파일
└── splits/                   # (선택) 분할 정보
    ├── train.txt
    ├── valid.txt
    └── test.txt
```

### 1.2 메타데이터 CSV 형식

| 필드 | 타입 | 설명 | 예시 |
|------|------|------|------|
| `audio_file` | string | 오디오 파일명 | sample_001.wav |
| `text` | string | 발화 텍스트 (STT 결과) | 오늘 기분이 좋아요 |
| `emotion` | string | 감정 레이블 | Happy |
| `split` | string | 데이터 분할 | train/valid/test |

**예시 CSV:**
```csv
audio_file,text,emotion,split
sample_001.wav,오늘 정말 기분이 좋아요,Joy,train
sample_002.wav,너무 사랑스러워요,Love,train
sample_003.wav,무서워요 두려워요,Fear,valid
sample_004.wav,화가 많이 나요,Anger,valid
sample_005.wav,너무 슬프고 우울해요,Sadness,train
sample_006.wav,깜짝 놀랐어요,Surprise,test
sample_007.wav,별다른 감정 없어요,None,test
```

### 1.3 지원 감정 레이블

| ID | 감정 | 한국어 |
|----|------|--------|
| 0 | Joy | 기쁨 |
| 1 | Love | 사랑스러움 |
| 2 | Fear | 두려움 |
| 3 | Anger | 화남 |
| 4 | Sadness | 슬픔 |
| 5 | Surprise | 놀라움 |
| 6 | None | 없음 |

---

## 2. 오디오 전처리 파이프라인

```mermaid
flowchart LR
    A[Raw Audio] --> B[Resample to 16kHz]
    B --> C[Convert to Mono]
    C --> D[Normalize Length]
    D --> E[Data Augmentation]
    E --> F[Wav2Vec2 Processor]
    F --> G[Input Tensors]
```

### 2.1 전처리 단계

| 단계 | 상세 | 코드 |
|------|------|------|
| **1. 로드** | librosa로 오디오 로드 | `librosa.load(path, sr=16000, mono=True)` |
| **2. 리샘플링** | 16kHz로 통일 | 자동 처리 |
| **3. 길이 정규화** | 10초 (160,000 samples) | Pad or Truncate |
| **4. 증강** | Noise, Pitch, Speed | Train only |
| **5. 토크나이징** | Wav2Vec2Processor | `processor(audio, return_tensors="pt")` |

### 2.2 데이터 증강 기법

```python
# 학습 시에만 적용
augmentation_methods = {
    "noise": "가우시안 노이즈 추가 (σ=0.005)",
    "pitch": "피치 변경 (±2 반음)",
    "speed": "속도 변경 (0.9x ~ 1.1x)",
}
```

---

## 3. 텍스트 전처리 파이프라인

```mermaid
flowchart LR
    A[Raw Text] --> B[Tokenize]
    B --> C[Add Special Tokens]
    C --> D[Pad/Truncate]
    D --> E[Create Attention Mask]
    E --> F[Input Tensors]
```

### 3.1 전처리 단계

| 단계 | 상세 |
|------|------|
| **1. 토크나이징** | KoBERT Tokenizer (한국어) |
| **2. Special Tokens** | [CLS], [SEP] 추가 |
| **3. 길이 조정** | max_length=512, padding="max_length" |
| **4. Attention Mask** | 실제 토큰=1, 패딩=0 |

---

## 4. 학습 실행

### 4.1 환경 설정

```bash
# 가상환경 생성
python -m venv venv
source venv/bin/activate

# 의존성 설치
pip install -r requirements.txt

# 사전 학습 모델 다운로드 (자동)
# - facebook/wav2vec2-base
# - monologg/kobert
```

### 4.2 학습 명령어

```bash
# Early Fusion 학습
python -m app.training.trainer \
    --model early \
    --audio_dir ./data/audio \
    --metadata ./data/metadata.csv \
    --epochs 20 \
    --batch_size 8 \
    --lr 1e-4 \
    --save_dir ./checkpoints/early_fusion

# Cross-Attention Fusion 학습
python -m app.training.trainer \
    --model cross \
    --audio_dir ./data/audio \
    --metadata ./data/metadata.csv \
    --epochs 20 \
    --batch_size 4 \
    --lr 5e-5 \
    --save_dir ./checkpoints/cross_attention
```

### 4.3 하이퍼파라미터 권장값

| 파라미터 | Early Fusion | Cross-Attention |
|----------|--------------|-----------------|
| **Batch Size** | 8-16 | 4-8 |
| **Learning Rate** | 1e-4 | 5e-5 |
| **Epochs** | 20-30 | 20-30 |
| **Weight Decay** | 0.01 | 0.01 |
| **Warmup Steps** | 500 | 1000 |
| **Gradient Clipping** | 1.0 | 1.0 |

---

## 5. 출력 파일

학습 완료 후 생성되는 파일:

```
checkpoints/
├── best_model.pt           # 최고 성능 모델
├── checkpoint_epoch_5.pt   # 주기적 체크포인트
├── checkpoint_epoch_10.pt
└── training_history.json   # 학습 로그
```

---

## 6. 추천 데이터셋

### 한국어 데이터셋

| 데이터셋 | 크기 | 다운로드 |
|----------|------|----------|
| **AIHub 감정 음성 데이터** | ~50h | [AIHub](https://aihub.or.kr) |
| **KEMDy19** | ~10h | 연구용 신청 |

### 영어 데이터셋 (Transfer Learning용)

| 데이터셋 | 크기 | 특징 |
|----------|------|------|
| **IEMOCAP** | 12h | 대화형, 고품질 |
| **MELD** | 13h | 다화자, 다양한 감정 |
| **RAVDESS** | 2h | 배우 연기 |

---

## 7. 문제 해결

| 문제 | 원인 | 해결책 |
|------|------|--------|
| CUDA OOM | 배치 크기 과다 | batch_size 줄이기, gradient checkpointing |
| 느린 학습 | CPU 사용 | GPU 확인, mixed precision 사용 |
| 낮은 정확도 | 데이터 부족 | 데이터 증강, pre-training 활용 |
| 과적합 | 데이터 불균형 | Dropout 증가, early stopping |

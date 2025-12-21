# Hear Mind - AI 파이프라인

> 멀티모달 감정 분석 AI 시스템 상세 문서

## 목차
1. [파이프라인 개요](#파이프라인-개요)
2. [오디오 전처리](#오디오-전처리)
3. [감정 분석 모델](#감정-분석-모델)
4. [Fusion 전략](#fusion-전략)
5. [LLM 요약기](#llm-요약기)
6. [모델 학습](#모델-학습)

---

## 파이프라인 개요

### 처리 흐름

```
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  Audio File   │───▶│ AudioPreprocessor │───▶│ Audio Blocks  │
└───────────────┘    └───────────────┘    └───────┬───────┘
                                                  │
                     ┌────────────────────────────┴──────────────┐
                     │                                           │
                     ▼                                           ▼
              ┌─────────────┐                           ┌─────────────┐
              │  Wav2Vec2   │                           │   Whisper   │
              │ (Audio Emb) │                           │   (STT)     │
              └──────┬──────┘                           └──────┬──────┘
                     │                                         │
                     │         ┌─────────────────────┐         │
                     │         │   BERT/KoBERT       │◀────────┘
                     │         │   (Text Emb)        │
                     │         └──────────┬──────────┘
                     │                    │
                     └──────────┬─────────┘
                                │
                     ┌──────────▼──────────┐
                     │   Fusion Model      │
                     │ (Early/Cross-Attn)  │
                     └──────────┬──────────┘
                                │
                     ┌──────────▼──────────┐
                     │  Emotion Classifier │
                     │  (7-class)          │
                     └──────────┬──────────┘
                                │
                     ┌──────────▼──────────┐
                     │   LLM Summarizer    │
                     │ (요약 + 코칭 팁)     │
                     └──────────┬──────────┘
                                │
                                ▼
                     ┌──────────────────────┐
                     │  Analysis Response   │
                     └──────────────────────┘
```

### 지원 감정 레이블

| ID | 감정 | 설명 |
|----|------|------|
| 0 | Joy | 기쁨, 행복 |
| 1 | Love | 사랑스러움, 애정 |
| 2 | Fear | 두려움, 공포 |
| 3 | Anger | 화남, 분노 |
| 4 | Sadness | 슬픔, 우울 |
| 5 | Surprise | 놀라움, 당황 |
| 6 | None | 없음, 중립 |

---

## 오디오 전처리

### AudioPreprocessor 클래스

**위치:** `ai-service/app/preprocessing/audio_processor.py`

```python
class AudioPreprocessor:
    TARGET_SAMPLE_RATE = 16000  # 16kHz 정규화
    
    def __init__(self, block_duration_seconds: int = 5):
        self.block_duration_ms = block_duration_seconds * 1000
```

### 처리 단계

1. **오디오 로드**
   - 지원 형식: WAV, MP3, M4A, OGG, FLAC
   - `pydub` 라이브러리 사용

2. **정규화**
   - 모노 변환 (채널 > 1인 경우)
   - 샘플레이트 정규화 (16kHz)

3. **블록 분할**
   - 기본 5초 단위로 분할
   - 각 블록에 시작/종료 시간 할당

### AudioBlock 데이터 구조

```python
@dataclass
class AudioBlock:
    block_id: int           # 블록 번호 (1부터 시작)
    audio: AudioSegment     # pydub AudioSegment
    start_ms: int           # 시작 시간 (밀리초)
    end_ms: int             # 종료 시간 (밀리초)
    
    @property
    def start_time(self) -> str:  # "HH:MM:SS" 형식
    
    @property
    def end_time(self) -> str:    # "HH:MM:SS" 형식
```

---

## 감정 분석 모델

### EmotionAnalyzer 클래스 (현재 Mock)

**위치:** `ai-service/app/analysis/emotion_analyzer.py`

```python
class EmotionAnalyzer:
    def __init__(
        self,
        audio_model_path: Optional[str] = None,
        text_model_path: Optional[str] = None,
        confidence_threshold: float = 0.6
    ):
        pass
    
    def analyze(self, audio: AudioSegment) -> Tuple[EmotionResult, str]:
        """단일 블록 분석"""
        pass
    
    def analyze_merged(self, blocks: List[AudioSegment]) -> Tuple[EmotionResult, str]:
        """병합 블록 분석 (Uncertainty 처리)"""
        pass
```

### EmotionResult 데이터 구조

```python
@dataclass
class EmotionResult:
    emotion: str         # 감정 레이블
    confidence: float    # 신뢰도 (0.0 ~ 1.0)
    audio_score: float   # 오디오 기반 점수
    text_score: float    # 텍스트 기반 점수
```

### Uncertainty 처리

신뢰도가 임계값(0.6) 미만인 경우:
1. 전후 블록과 병합
2. 병합된 오디오로 재분석
3. 더 긴 컨텍스트로 정확도 향상

```python
if analyzer.should_merge(result.confidence):
    merge_blocks = blocks[i-1:i+2]  # 전후 블록 포함
    result, transcript = analyzer.analyze_merged(merge_blocks)
```

---

## Fusion 전략

### 1. Early Fusion (Concatenation)

**위치:** `ai-service/app/analysis/early_fusion_pipeline.py`

```
Audio → Wav2Vec2 → Mean Pooling → Projection (768→512)
Text  → BERT    → [CLS] Token → Projection (768→512)
                         ↓
                  Concatenate (1024d)
                         ↓
                  MLP Classifier
                         ↓
                  7-class Output
```

**모델 구조:**

```python
@dataclass
class FusionConfig:
    audio_model_name: str = "facebook/wav2vec2-base"
    text_model_name: str = "monologg/kobert"  # 한국어
    audio_dim: int = 768
    text_dim: int = 768
    hidden_dim: int = 512
    num_classes: int = 7
    dropout: float = 0.3
    freeze_encoders: bool = True  # 인코더 고정
```

**장점:**
- 구현 간단
- 학습 빠름
- 리소스 효율적

**단점:**
- 모달리티 간 상호작용 제한적
- 정적 가중치

### 2. Cross-Attention Fusion

**위치:** `ai-service/app/analysis/cross_attention_pipeline.py`

```
Audio → Wav2Vec2 → Audio Embeddings (seq_len, 768)
Text  → BERT    → Text Embeddings (seq_len, 768)
                         ↓
        [BiDirectional Cross-Attention × N layers]
        - Audio attends to Text
        - Text attends to Audio
                         ↓
        Weighted Pooling → Concatenate → Classifier
```

**모델 구조:**

```python
@dataclass
class CrossAttentionConfig:
    audio_model_name: str = "facebook/wav2vec2-base"
    text_model_name: str = "monologg/kobert"
    d_model: int = 768
    nhead: int = 8
    num_fusion_layers: int = 2
    dim_feedforward: int = 2048
    num_classes: int = 7
    dropout: float = 0.1
    freeze_encoders: bool = True
```

**Cross-Modal Attention:**

```python
class BiDirectionalCrossAttention(nn.Module):
    def forward(self, audio_emb, text_emb):
        # Audio가 Text에 attend
        audio_attended = self.audio_to_text_attn(audio_emb, text_emb)
        # Text가 Audio에 attend
        text_attended = self.text_to_audio_attn(text_emb, audio_emb)
        return audio_attended, text_attended
```

**장점:**
- 모달리티 간 동적 상호작용
- 더 풍부한 표현 학습
- Context-aware 융합

**단점:**
- 계산 비용 높음
- 더 많은 학습 데이터 필요

### 모델 비교

| 항목 | Early Fusion | Cross-Attention |
|------|--------------|-----------------|
| 파라미터 수 | ~220M | ~230M |
| 학습 가능 파라미터 | ~2M | ~10M |
| 추론 속도 | 빠름 | 느림 |
| 정확도 (예상) | 75-80% | 80-85% |
| 권장 상황 | 리소스 제한 | 고정확도 필요 |

---

## LLM 요약기

### LLMSummarizer 클래스 (현재 Mock)

**위치:** `ai-service/app/llm/summarizer.py`

```python
class LLMSummarizer:
    def __init__(self, api_key: Optional[str] = None):
        pass
    
    def summarize(
        self,
        transcripts: List[str],
        emotions: List[str],
        overall_emotion: str
    ) -> SummaryResult:
        """상담 내용 요약"""
        pass
    
    def determine_overall_emotion(self, emotions: List[str]) -> str:
        """전체 주요 감정 결정 (빈도 기반)"""
        pass
```

### SummaryResult 데이터 구조

```python
@dataclass
class SummaryResult:
    summary: str              # 상담 요약 텍스트
    emotion_causes: List[str] # 감정 원인 목록
    coaching_tips: List[dict] # 코칭 팁 목록
```

### 추후 LangChain 연동 예시

```python
from langchain_openai import ChatOpenAI
from langchain.prompts import ChatPromptTemplate

class LLMSummarizer:
    def __init__(self, api_key: str):
        self.llm = ChatOpenAI(api_key=api_key, model="gpt-4")
        self.prompt = ChatPromptTemplate.from_template("""
        다음 상담 내용을 분석해주세요:
        
        [전사 텍스트]
        {transcripts}
        
        [감정 분석 결과]
        {emotions}
        
        다음 형식으로 응답해주세요:
        1. 요약 (2-3문장)
        2. 주요 감정 원인 (3-5개)
        3. 상담사 코칭 팁 (2-3개)
        """)
```

---

## 모델 학습

### 데이터셋 준비

**위치:** `ai-service/app/training/dataset.py`

**메타데이터 CSV 형식:**

```csv
audio_file,text,emotion,split
sample_001.wav,오늘 기분이 좋아요,Joy,train
sample_002.wav,너무 슬퍼요,Sadness,train
sample_003.wav,화가 나요,Anger,valid
```

**데이터 설정:**

```python
@dataclass
class DataConfig:
    audio_dir: str                    # 오디오 파일 디렉토리
    metadata_path: str                # 메타데이터 CSV 경로
    sample_rate: int = 16000
    max_audio_length: int = 160000    # 10초 at 16kHz
    max_text_length: int = 512
```

### 데이터 증강

```python
def _augment_audio(self, audio: np.ndarray) -> np.ndarray:
    aug_type = np.random.choice(["noise", "pitch", "speed", "none"])
    
    if aug_type == "noise":
        noise = np.random.randn(len(audio)) * 0.005
        audio = audio + noise
    elif aug_type == "pitch":
        n_steps = np.random.uniform(-2, 2)
        audio = librosa.effects.pitch_shift(audio, sr=16000, n_steps=n_steps)
    elif aug_type == "speed":
        rate = np.random.uniform(0.9, 1.1)
        audio = librosa.effects.time_stretch(audio, rate=rate)
    
    return audio
```

### 학습 실행

**위치:** `ai-service/app/training/trainer.py`

```bash
# Early Fusion 모델 학습
python -m app.training.trainer \
  --model early \
  --audio_dir ./data/audio \
  --metadata ./data/metadata.csv \
  --epochs 20 \
  --batch_size 8 \
  --lr 1e-4 \
  --save_dir ./checkpoints

# Cross-Attention 모델 학습
python -m app.training.trainer \
  --model cross \
  --audio_dir ./data/audio \
  --metadata ./data/metadata.csv \
  --epochs 20 \
  --batch_size 8
```

### 학습 설정

```python
class Trainer:
    def __init__(
        self,
        model: nn.Module,
        train_loader,
        valid_loader,
        device: str = "cuda",
        learning_rate: float = 1e-4,
        weight_decay: float = 0.01,
        num_epochs: int = 20,
        save_dir: str = "./checkpoints"
    ):
        self.criterion = nn.CrossEntropyLoss()
        self.optimizer = AdamW(trainable_params, lr=learning_rate)
        self.scheduler = CosineAnnealingWarmRestarts(optimizer, T_0=5, T_mult=2)
```

### 체크포인트

학습 중 저장되는 파일:
- `best_model.pt` - 최고 정확도 모델
- `checkpoint_epoch_N.pt` - 주기적 체크포인트 (5 에폭마다)
- `training_history.json` - 학습 히스토리

---

## 다음 문서

- [시스템 아키텍처](./architecture.md)
- [API 레퍼런스](./api_reference.md)
- [데이터 형식](./data_format.md)

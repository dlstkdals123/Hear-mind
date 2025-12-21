"""
Early Fusion Pipeline for Audio-Text Emotion Recognition

Feature 레벨에서 Audio와 Text 임베딩을 Concatenate하여 감정 분류
"""

import torch
import torch.nn as nn
import torch.nn.functional as F
from dataclasses import dataclass
from typing import Optional, List, Dict, Tuple
import numpy as np


@dataclass
class FusionConfig:
    """Early Fusion 모델 설정"""
    audio_model_name: str = "facebook/wav2vec2-base"
    text_model_name: str = "monologg/kobert"  # 한국어
    audio_dim: int = 768
    text_dim: int = 768
    hidden_dim: int = 512
    num_classes: int = 7  # 7가지 감정 분류
    dropout: float = 0.3
    freeze_encoders: bool = True  # 인코더 freeze 여부 (리소스 절약)


# 감정 레이블 (7가지)
EMOTION_LABELS = ["Joy", "Love", "Fear", "Anger", "Sadness", "Surprise", "None"]
# 한국어: 기쁨, 사랑스러움, 두려움, 화남, 슬픔, 놀라움, 없음


class EarlyFusionModel(nn.Module):
    """
    Early Fusion Model: Audio + Text 임베딩을 Concatenate 후 MLP로 분류
    
    Architecture:
        Audio → Wav2Vec2 → [CLS] → Audio Embedding (768d)
        Text  → BERT/KoBERT → [CLS] → Text Embedding (768d)
        Concat → FC(1536→512) → FC(512→256) → FC(256→num_classes)
    """
    
    def __init__(self, config: FusionConfig):
        super().__init__()
        self.config = config
        
        # Audio Encoder (Wav2Vec2)
        from transformers import Wav2Vec2Model
        self.audio_encoder = Wav2Vec2Model.from_pretrained(config.audio_model_name)
        
        # Text Encoder (BERT/KoBERT)
        from transformers import BertModel
        self.text_encoder = BertModel.from_pretrained(config.text_model_name)
        
        # Freeze encoders for training efficiency
        if config.freeze_encoders:
            for param in self.audio_encoder.parameters():
                param.requires_grad = False
            for param in self.text_encoder.parameters():
                param.requires_grad = False
        
        # Projection layers (optional, for dimension alignment)
        self.audio_proj = nn.Linear(config.audio_dim, config.hidden_dim)
        self.text_proj = nn.Linear(config.text_dim, config.hidden_dim)
        
        # Fusion MLP
        self.fusion_mlp = nn.Sequential(
            nn.Linear(config.hidden_dim * 2, config.hidden_dim),
            nn.LayerNorm(config.hidden_dim),
            nn.GELU(),
            nn.Dropout(config.dropout),
            nn.Linear(config.hidden_dim, config.hidden_dim // 2),
            nn.LayerNorm(config.hidden_dim // 2),
            nn.GELU(),
            nn.Dropout(config.dropout),
            nn.Linear(config.hidden_dim // 2, config.num_classes)
        )
    
    def encode_audio(self, audio_values: torch.Tensor, attention_mask: Optional[torch.Tensor] = None) -> torch.Tensor:
        """Audio를 Wav2Vec2으로 인코딩하여 임베딩 추출"""
        outputs = self.audio_encoder(audio_values, attention_mask=attention_mask)
        # Mean pooling over time dimension
        hidden_states = outputs.last_hidden_state
        if attention_mask is not None:
            mask = attention_mask.unsqueeze(-1).float()
            audio_embedding = (hidden_states * mask).sum(dim=1) / mask.sum(dim=1)
        else:
            audio_embedding = hidden_states.mean(dim=1)
        return self.audio_proj(audio_embedding)
    
    def encode_text(self, input_ids: torch.Tensor, attention_mask: torch.Tensor) -> torch.Tensor:
        """Text를 BERT/KoBERT으로 인코딩하여 [CLS] 임베딩 추출"""
        outputs = self.text_encoder(input_ids=input_ids, attention_mask=attention_mask)
        cls_embedding = outputs.last_hidden_state[:, 0, :]  # [CLS] token
        return self.text_proj(cls_embedding)
    
    def forward(
        self,
        audio_values: torch.Tensor,
        audio_attention_mask: Optional[torch.Tensor],
        text_input_ids: torch.Tensor,
        text_attention_mask: torch.Tensor
    ) -> torch.Tensor:
        """
        Forward pass
        
        Args:
            audio_values: (batch, seq_len) - raw audio waveform
            audio_attention_mask: (batch, seq_len) - audio attention mask
            text_input_ids: (batch, token_len) - tokenized text
            text_attention_mask: (batch, token_len) - text attention mask
        
        Returns:
            logits: (batch, num_classes)
        """
        audio_emb = self.encode_audio(audio_values, audio_attention_mask)
        text_emb = self.encode_text(text_input_ids, text_attention_mask)
        
        # Concatenate embeddings
        fused = torch.cat([audio_emb, text_emb], dim=-1)
        
        # Classification
        logits = self.fusion_mlp(fused)
        return logits


class EarlyFusionPipeline:
    """
    Early Fusion 추론 파이프라인
    
    사용법:
        pipeline = EarlyFusionPipeline()
        result = pipeline.predict(audio_array, text)
    """
    
    def __init__(
        self,
        model_path: Optional[str] = None,
        config: Optional[FusionConfig] = None,
        device: str = "cuda" if torch.cuda.is_available() else "cpu"
    ):
        self.device = device
        self.config = config or FusionConfig()
        
        # Load processors
        from transformers import Wav2Vec2Processor, BertTokenizer
        self.audio_processor = Wav2Vec2Processor.from_pretrained(self.config.audio_model_name)
        self.text_tokenizer = BertTokenizer.from_pretrained(self.config.text_model_name)
        
        # Load model
        self.model = EarlyFusionModel(self.config)
        if model_path:
            self.model.load_state_dict(torch.load(model_path, map_location=device))
        self.model.to(device)
        self.model.eval()
    
    def preprocess_audio(self, audio_array: np.ndarray, sampling_rate: int = 16000) -> Dict[str, torch.Tensor]:
        """오디오 전처리"""
        inputs = self.audio_processor(
            audio_array,
            sampling_rate=sampling_rate,
            return_tensors="pt",
            padding=True
        )
        return {k: v.to(self.device) for k, v in inputs.items()}
    
    def preprocess_text(self, text: str) -> Dict[str, torch.Tensor]:
        """텍스트 전처리"""
        inputs = self.text_tokenizer(
            text,
            return_tensors="pt",
            padding=True,
            truncation=True,
            max_length=512
        )
        return {k: v.to(self.device) for k, v in inputs.items()}
    
    @torch.no_grad()
    def predict(
        self,
        audio_array: np.ndarray,
        text: str,
        sampling_rate: int = 16000
    ) -> Dict:
        """
        감정 예측
        
        Args:
            audio_array: 오디오 waveform (numpy array)
            text: 텍스트 (STT 결과)
            sampling_rate: 샘플링 레이트
        
        Returns:
            {
                "emotion": str,
                "confidence": float,
                "probabilities": Dict[str, float]
            }
        """
        # Preprocess
        audio_inputs = self.preprocess_audio(audio_array, sampling_rate)
        text_inputs = self.preprocess_text(text)
        
        # Forward
        logits = self.model(
            audio_values=audio_inputs["input_values"],
            audio_attention_mask=audio_inputs.get("attention_mask"),
            text_input_ids=text_inputs["input_ids"],
            text_attention_mask=text_inputs["attention_mask"]
        )
        
        # Get probabilities
        probs = F.softmax(logits, dim=-1)[0]
        predicted_idx = probs.argmax().item()
        
        return {
            "emotion": EMOTION_LABELS[predicted_idx],
            "confidence": probs[predicted_idx].item(),
            "probabilities": {
                label: probs[i].item() 
                for i, label in enumerate(EMOTION_LABELS)
            }
        }
    
    def get_model_info(self) -> Dict:
        """모델 정보 및 리소스 요구 사항"""
        total_params = sum(p.numel() for p in self.model.parameters())
        trainable_params = sum(p.numel() for p in self.model.parameters() if p.requires_grad)
        
        return {
            "total_parameters": total_params,
            "trainable_parameters": trainable_params,
            "frozen_parameters": total_params - trainable_params,
            "estimated_memory_mb": total_params * 4 / (1024 * 1024),  # FP32
            "config": self.config.__dict__
        }

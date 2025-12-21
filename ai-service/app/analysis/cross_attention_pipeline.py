"""
Cross-Attention Fusion Pipeline for Audio-Text Emotion Recognition

Transformer Cross-Attention을 사용하여 모달리티 간 동적 상호작용 학습
"""

import torch
import torch.nn as nn
import torch.nn.functional as F
from dataclasses import dataclass
from typing import Optional, Dict, Tuple
import numpy as np
import math


@dataclass
class CrossAttentionConfig:
    """Cross-Attention Fusion 모델 설정"""
    audio_model_name: str = "facebook/wav2vec2-base"
    text_model_name: str = "monologg/kobert"
    d_model: int = 768
    nhead: int = 8
    num_fusion_layers: int = 2
    dim_feedforward: int = 2048
    num_classes: int = 7  # 7가지 감정 분류
    dropout: float = 0.1
    freeze_encoders: bool = True


# 감정 레이블 (7가지)
EMOTION_LABELS = ["Joy", "Love", "Fear", "Anger", "Sadness", "Surprise", "None"]
# 한국어: 기쁨, 사랑스러움, 두려움, 화남, 슬픔, 놀라움, 없음


class CrossModalAttention(nn.Module):
    """
    Cross-Modal Attention Layer
    
    Query: Source modality
    Key, Value: Target modality
    """
    
    def __init__(self, d_model: int, nhead: int, dropout: float = 0.1):
        super().__init__()
        self.multihead_attn = nn.MultiheadAttention(d_model, nhead, dropout=dropout, batch_first=True)
        self.norm = nn.LayerNorm(d_model)
        self.dropout = nn.Dropout(dropout)
    
    def forward(
        self,
        query: torch.Tensor,
        key_value: torch.Tensor,
        key_padding_mask: Optional[torch.Tensor] = None
    ) -> torch.Tensor:
        """
        Args:
            query: (batch, seq_q, d_model) - source modality
            key_value: (batch, seq_kv, d_model) - target modality
            key_padding_mask: (batch, seq_kv) - padding mask for key/value
        
        Returns:
            attended: (batch, seq_q, d_model)
        """
        attended, _ = self.multihead_attn(query, key_value, key_value, key_padding_mask=key_padding_mask)
        attended = self.norm(query + self.dropout(attended))
        return attended


class BiDirectionalCrossAttention(nn.Module):
    """
    Bi-Directional Cross-Attention Block
    
    Audio attends to Text AND Text attends to Audio
    """
    
    def __init__(self, d_model: int, nhead: int, dim_feedforward: int, dropout: float = 0.1):
        super().__init__()
        
        # Audio-to-Text attention
        self.audio_to_text_attn = CrossModalAttention(d_model, nhead, dropout)
        
        # Text-to-Audio attention
        self.text_to_audio_attn = CrossModalAttention(d_model, nhead, dropout)
        
        # Feed-forward for audio
        self.audio_ffn = nn.Sequential(
            nn.Linear(d_model, dim_feedforward),
            nn.GELU(),
            nn.Dropout(dropout),
            nn.Linear(dim_feedforward, d_model),
            nn.Dropout(dropout)
        )
        self.audio_norm = nn.LayerNorm(d_model)
        
        # Feed-forward for text
        self.text_ffn = nn.Sequential(
            nn.Linear(d_model, dim_feedforward),
            nn.GELU(),
            nn.Dropout(dropout),
            nn.Linear(dim_feedforward, d_model),
            nn.Dropout(dropout)
        )
        self.text_norm = nn.LayerNorm(d_model)
    
    def forward(
        self,
        audio_emb: torch.Tensor,
        text_emb: torch.Tensor,
        audio_mask: Optional[torch.Tensor] = None,
        text_mask: Optional[torch.Tensor] = None
    ) -> Tuple[torch.Tensor, torch.Tensor]:
        """
        Args:
            audio_emb: (batch, audio_len, d_model)
            text_emb: (batch, text_len, d_model)
        
        Returns:
            audio_out: (batch, audio_len, d_model)
            text_out: (batch, text_len, d_model)
        """
        # Cross-attention
        audio_attended = self.audio_to_text_attn(audio_emb, text_emb, key_padding_mask=text_mask)
        text_attended = self.text_to_audio_attn(text_emb, audio_emb, key_padding_mask=audio_mask)
        
        # Feed-forward
        audio_out = self.audio_norm(audio_attended + self.audio_ffn(audio_attended))
        text_out = self.text_norm(text_attended + self.text_ffn(text_attended))
        
        return audio_out, text_out


class CrossAttentionFusionModel(nn.Module):
    """
    Cross-Attention Fusion Model
    
    Architecture:
        Audio → Wav2Vec2 → Audio Embeddings (seq_len, 768)
        Text  → BERT → Text Embeddings (seq_len, 768)
            ↓
        [BiDirectional Cross-Attention × N layers]
            ↓
        Pooling → Concatenate → Classifier
    """
    
    def __init__(self, config: CrossAttentionConfig):
        super().__init__()
        self.config = config
        
        # Audio Encoder
        from transformers import Wav2Vec2Model
        self.audio_encoder = Wav2Vec2Model.from_pretrained(config.audio_model_name)
        
        # Text Encoder
        from transformers import BertModel
        self.text_encoder = BertModel.from_pretrained(config.text_model_name)
        
        # Freeze encoders
        if config.freeze_encoders:
            for param in self.audio_encoder.parameters():
                param.requires_grad = False
            for param in self.text_encoder.parameters():
                param.requires_grad = False
        
        # Cross-attention layers
        self.cross_attention_layers = nn.ModuleList([
            BiDirectionalCrossAttention(
                config.d_model,
                config.nhead,
                config.dim_feedforward,
                config.dropout
            )
            for _ in range(config.num_fusion_layers)
        ])
        
        # Pooling layers
        self.audio_pool = nn.Sequential(
            nn.Linear(config.d_model, config.d_model),
            nn.Tanh()
        )
        self.text_pool = nn.Sequential(
            nn.Linear(config.d_model, config.d_model),
            nn.Tanh()
        )
        
        # Classifier
        self.classifier = nn.Sequential(
            nn.Linear(config.d_model * 2, config.d_model),
            nn.LayerNorm(config.d_model),
            nn.GELU(),
            nn.Dropout(config.dropout),
            nn.Linear(config.d_model, config.num_classes)
        )
    
    def forward(
        self,
        audio_values: torch.Tensor,
        audio_attention_mask: Optional[torch.Tensor],
        text_input_ids: torch.Tensor,
        text_attention_mask: torch.Tensor
    ) -> torch.Tensor:
        # Encode audio
        audio_outputs = self.audio_encoder(audio_values, attention_mask=audio_attention_mask)
        audio_emb = audio_outputs.last_hidden_state  # (batch, audio_len, 768)
        
        # Encode text
        text_outputs = self.text_encoder(input_ids=text_input_ids, attention_mask=text_attention_mask)
        text_emb = text_outputs.last_hidden_state  # (batch, text_len, 768)
        
        # Create padding masks (True = masked position)
        audio_pad_mask = ~audio_attention_mask.bool() if audio_attention_mask is not None else None
        text_pad_mask = ~text_attention_mask.bool()
        
        # Cross-attention layers
        for layer in self.cross_attention_layers:
            audio_emb, text_emb = layer(audio_emb, text_emb, audio_pad_mask, text_pad_mask)
        
        # Pooling (attention-weighted mean)
        audio_pooled = self._weighted_pool(audio_emb, audio_attention_mask)
        text_pooled = self._weighted_pool(text_emb, text_attention_mask)
        
        audio_pooled = self.audio_pool(audio_pooled)
        text_pooled = self.text_pool(text_pooled)
        
        # Concatenate and classify
        fused = torch.cat([audio_pooled, text_pooled], dim=-1)
        logits = self.classifier(fused)
        
        return logits
    
    def _weighted_pool(self, hidden_states: torch.Tensor, attention_mask: Optional[torch.Tensor]) -> torch.Tensor:
        """Attention-weighted mean pooling"""
        if attention_mask is None:
            return hidden_states.mean(dim=1)
        
        mask = attention_mask.unsqueeze(-1).float()
        return (hidden_states * mask).sum(dim=1) / mask.sum(dim=1).clamp(min=1e-9)


class CrossAttentionPipeline:
    """
    Cross-Attention Fusion 추론 파이프라인
    """
    
    def __init__(
        self,
        model_path: Optional[str] = None,
        config: Optional[CrossAttentionConfig] = None,
        device: str = "cuda" if torch.cuda.is_available() else "cpu"
    ):
        self.device = device
        self.config = config or CrossAttentionConfig()
        
        # Load processors
        from transformers import Wav2Vec2Processor, BertTokenizer
        self.audio_processor = Wav2Vec2Processor.from_pretrained(self.config.audio_model_name)
        self.text_tokenizer = BertTokenizer.from_pretrained(self.config.text_model_name)
        
        # Load model
        self.model = CrossAttentionFusionModel(self.config)
        if model_path:
            self.model.load_state_dict(torch.load(model_path, map_location=device))
        self.model.to(device)
        self.model.eval()
    
    def preprocess_audio(self, audio_array: np.ndarray, sampling_rate: int = 16000) -> Dict[str, torch.Tensor]:
        inputs = self.audio_processor(
            audio_array,
            sampling_rate=sampling_rate,
            return_tensors="pt",
            padding=True
        )
        return {k: v.to(self.device) for k, v in inputs.items()}
    
    def preprocess_text(self, text: str) -> Dict[str, torch.Tensor]:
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
        
        # Estimate memory for batch size 1
        # FP32: 4 bytes per param, + activations (~2x for gradients during training)
        model_memory_mb = total_params * 4 / (1024 * 1024)
        
        return {
            "total_parameters": total_params,
            "trainable_parameters": trainable_params,
            "frozen_parameters": total_params - trainable_params,
            "estimated_model_memory_mb": model_memory_mb,
            "config": self.config.__dict__
        }

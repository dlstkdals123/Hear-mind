"""
감정 분석 엔진 (Mocked)
멀티모달 감정 분류기

NOTE: 현재는 Mock 구현
실제 모델 로딩 인터페이스만 준비
"""

import random
from dataclasses import dataclass
from typing import List, Optional, Tuple
from pathlib import Path

from pydub import AudioSegment


@dataclass
class EmotionResult:
    """감정 분석 결과"""
    emotion: str
    confidence: float
    audio_score: float
    text_score: float


# 지원하는 감정 목록
EMOTIONS = ["Happy", "Sad", "Angry", "Neutral", "Anxiety", "Depression"]

# 더미 텍스트 (STT Mock)
DUMMY_TRANSCRIPTS = [
    "선생님 요즘 너무 힘들어요",
    "학교에서 스트레스를 많이 받아요",
    "(한숨)",
    "그래도 조금씩 나아지고 있는 것 같아요",
    "친구들이 도와줘서 감사해요",
    "부모님과 대화가 잘 안 돼요",
    "제 마음을 아무도 몰라주는 것 같아요",
    "미래가 걱정돼요",
    "조금 기분이 나아졌어요",
    "감사합니다 선생님",
]


class EmotionAnalyzer:
    """
    감정 분석기 (Mocked)
    
    추후 구현 시:
    - Audio Feature: MFCC, Mel-Spectrogram → CNN 모델
    - Text Feature: Whisper STT → BERT 임베딩
    - Fusion: 두 벡터 결합 → 감정 분류
    """
    
    def __init__(
        self,
        audio_model_path: Optional[str] = None,
        text_model_path: Optional[str] = None,
        confidence_threshold: float = 0.6
    ):
        self.audio_model_path = audio_model_path
        self.text_model_path = text_model_path
        self.confidence_threshold = confidence_threshold
        
        self.audio_model = None
        self.text_model = None
        
        # 모델 로드 (추후 구현)
        if audio_model_path and Path(audio_model_path).exists():
            self._load_audio_model(audio_model_path)
        
        if text_model_path and Path(text_model_path).exists():
            self._load_text_model(text_model_path)
    
    def _load_audio_model(self, model_path: str):
        """
        오디오 감정 분석 모델 로드 (추후 구현)
        
        예시:
            import torch
            self.audio_model = torch.load(model_path)
        """
        print(f"[Mock] 오디오 모델 로드: {model_path}")
    
    def _load_text_model(self, model_path: str):
        """
        텍스트 감정 분석 모델 로드 (추후 구현)
        
        예시:
            from transformers import BertModel
            self.text_model = BertModel.from_pretrained(model_path)
        """
        print(f"[Mock] 텍스트 모델 로드: {model_path}")
    
    def transcribe(self, audio: AudioSegment) -> str:
        """
        STT 변환 (Mocked)
        
        추후 구현 시:
            import whisper
            model = whisper.load_model("base")
            result = model.transcribe(audio_path)
            return result["text"]
        """
        return random.choice(DUMMY_TRANSCRIPTS)
    
    def analyze(self, audio: AudioSegment) -> Tuple[EmotionResult, str]:
        """
        오디오 블록 감정 분석 (Mocked)
        
        Returns:
            Tuple[EmotionResult, str]: (감정 결과, 텍스트)
        """
        # STT (mocked)
        transcript = self.transcribe(audio)
        
        # 감정 분류 (mocked - random)
        emotion = random.choice(EMOTIONS)
        
        # 신뢰도 (mocked)
        confidence = random.uniform(0.5, 0.98)
        audio_score = random.uniform(0.3, 0.95)
        text_score = random.uniform(0.3, 0.95)
        
        result = EmotionResult(
            emotion=emotion,
            confidence=round(confidence, 2),
            audio_score=round(audio_score, 2),
            text_score=round(text_score, 2),
        )
        
        return result, transcript
    
    def should_merge(self, confidence: float) -> bool:
        """신뢰도가 임계값 미만인지 확인 (재분석 필요 여부)"""
        return confidence < self.confidence_threshold
    
    def analyze_merged(
        self, 
        blocks: List[AudioSegment]
    ) -> Tuple[EmotionResult, str]:
        """
        병합된 블록 재분석 (Mocked)
        
        Uncertainty 처리: 신뢰도가 낮으면 전후 블록과 합쳐서 재분석
        """
        # 블록 병합
        merged_audio = blocks[0]
        for block in blocks[1:]:
            merged_audio += block
        
        # 재분석 (신뢰도 약간 높게)
        transcript = self.transcribe(merged_audio)
        emotion = random.choice(EMOTIONS)
        
        confidence = random.uniform(0.65, 0.98)  # 병합 시 신뢰도 향상
        audio_score = random.uniform(0.5, 0.95)
        text_score = random.uniform(0.5, 0.95)
        
        result = EmotionResult(
            emotion=emotion,
            confidence=round(confidence, 2),
            audio_score=round(audio_score, 2),
            text_score=round(text_score, 2),
        )
        
        return result, transcript

"""
학습용 데이터 전처리 및 데이터셋 클래스
Early Fusion / Cross-Attention Fusion 모델 학습을 위한 데이터 파이프라인
"""

import os
import torch
import numpy as np
import librosa
import pandas as pd
from pathlib import Path
from typing import Dict, List, Optional, Tuple
from dataclasses import dataclass
from torch.utils.data import Dataset, DataLoader
from transformers import Wav2Vec2Processor, BertTokenizer


@dataclass
class DataConfig:
    """데이터 설정"""
    audio_dir: str                    # 오디오 파일 디렉토리
    metadata_path: str                # 메타데이터 CSV 경로
    audio_model_name: str = "facebook/wav2vec2-base"
    text_model_name: str = "monologg/kobert"
    sample_rate: int = 16000
    max_audio_length: int = 160000    # 10초 at 16kHz
    max_text_length: int = 512
    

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


class AudioTextDataset(Dataset):
    """
    Audio-Text 멀티모달 데이터셋
    
    메타데이터 CSV 형식:
        audio_file,text,emotion
        sample_001.wav,오늘 기분이 좋아요,Happy
        sample_002.wav,너무 슬퍼요,Sad
    """
    
    def __init__(
        self,
        config: DataConfig,
        split: str = "train",  # train, valid, test
        augment: bool = False
    ):
        self.config = config
        self.split = split
        self.augment = augment
        
        # 프로세서 로드
        self.audio_processor = Wav2Vec2Processor.from_pretrained(config.audio_model_name)
        self.text_tokenizer = BertTokenizer.from_pretrained(config.text_model_name)
        
        # 메타데이터 로드
        self.metadata = pd.read_csv(config.metadata_path)
        
        # Split 필터링 (split 컬럼이 있는 경우)
        if "split" in self.metadata.columns:
            self.metadata = self.metadata[self.metadata["split"] == split]
        
        self.metadata = self.metadata.reset_index(drop=True)
    
    def __len__(self) -> int:
        return len(self.metadata)
    
    def __getitem__(self, idx: int) -> Dict[str, torch.Tensor]:
        row = self.metadata.iloc[idx]
        
        # 오디오 로드 및 전처리
        audio_path = os.path.join(self.config.audio_dir, row["audio_file"])
        audio_inputs = self._process_audio(audio_path)
        
        # 텍스트 전처리
        text = row["text"]
        text_inputs = self._process_text(text)
        
        # 레이블
        emotion = row["emotion"]
        label = EMOTION_TO_ID[emotion]
        
        return {
            "input_values": audio_inputs["input_values"],
            "audio_attention_mask": audio_inputs["attention_mask"],
            "input_ids": text_inputs["input_ids"],
            "text_attention_mask": text_inputs["attention_mask"],
            "labels": torch.tensor(label, dtype=torch.long)
        }
    
    def _process_audio(self, audio_path: str) -> Dict[str, torch.Tensor]:
        """오디오 파일 로드 및 전처리"""
        # Load audio
        audio, sr = librosa.load(audio_path, sr=self.config.sample_rate, mono=True)
        
        # Data augmentation (training only)
        if self.augment and self.split == "train":
            audio = self._augment_audio(audio)
        
        # Pad or truncate
        if len(audio) > self.config.max_audio_length:
            audio = audio[:self.config.max_audio_length]
            attention_mask = torch.ones(self.config.max_audio_length)
        else:
            pad_length = self.config.max_audio_length - len(audio)
            attention_mask = torch.cat([
                torch.ones(len(audio)),
                torch.zeros(pad_length)
            ])
            audio = np.pad(audio, (0, pad_length), mode="constant")
        
        # Wav2Vec2 처리
        inputs = self.audio_processor(
            audio,
            sampling_rate=self.config.sample_rate,
            return_tensors="pt",
            padding=False
        )
        
        return {
            "input_values": inputs["input_values"].squeeze(0),
            "attention_mask": attention_mask
        }
    
    def _process_text(self, text: str) -> Dict[str, torch.Tensor]:
        """텍스트 토크나이징"""
        inputs = self.text_tokenizer(
            text,
            max_length=self.config.max_text_length,
            padding="max_length",
            truncation=True,
            return_tensors="pt"
        )
        
        return {
            "input_ids": inputs["input_ids"].squeeze(0),
            "attention_mask": inputs["attention_mask"].squeeze(0)
        }
    
    def _augment_audio(self, audio: np.ndarray) -> np.ndarray:
        """오디오 데이터 증강"""
        aug_type = np.random.choice(["noise", "pitch", "speed", "none"])
        
        if aug_type == "noise":
            noise = np.random.randn(len(audio)) * 0.005
            audio = audio + noise
        elif aug_type == "pitch":
            n_steps = np.random.uniform(-2, 2)
            audio = librosa.effects.pitch_shift(audio, sr=self.config.sample_rate, n_steps=n_steps)
        elif aug_type == "speed":
            rate = np.random.uniform(0.9, 1.1)
            audio = librosa.effects.time_stretch(audio, rate=rate)
        
        return audio


def create_dataloaders(
    config: DataConfig,
    batch_size: int = 8,
    num_workers: int = 4
) -> Tuple[DataLoader, DataLoader, DataLoader]:
    """
    Train/Valid/Test DataLoader 생성
    """
    train_dataset = AudioTextDataset(config, split="train", augment=True)
    valid_dataset = AudioTextDataset(config, split="valid", augment=False)
    test_dataset = AudioTextDataset(config, split="test", augment=False)
    
    train_loader = DataLoader(
        train_dataset,
        batch_size=batch_size,
        shuffle=True,
        num_workers=num_workers,
        pin_memory=True
    )
    
    valid_loader = DataLoader(
        valid_dataset,
        batch_size=batch_size,
        shuffle=False,
        num_workers=num_workers,
        pin_memory=True
    )
    
    test_loader = DataLoader(
        test_dataset,
        batch_size=batch_size,
        shuffle=False,
        num_workers=num_workers,
        pin_memory=True
    )
    
    return train_loader, valid_loader, test_loader

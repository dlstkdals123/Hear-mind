import os
import sys
from typing import List, Dict, Any, Optional

import torch
import torch.nn as nn
import torch.nn.functional as F
import torchaudio
from transformers import AutoTokenizer

# Dummy implementation — used when checkpoint is unavailable
class DummyBimodalModel(nn.Module):
    def __init__(self):
        super().__init__()
        self.fc = nn.Linear(3, 4)

    def forward(self, x):
        return torch.softmax(self.fc(x), dim=-1)


# Label order from model/src/config.py: neutral, sad, happy, angry
MODEL_LABELS = ["neutral", "sadness", "happiness", "anger"]


class RealBimodalModel:
    """Wav2Vec2-BERT CrossAttention loader for model/checkpoints/wav2vec_xattn_best.pt"""

    def __init__(self, checkpoint_path: Optional[str] = None):
        self.device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
        self.sample_rate = 16000
        self.max_audio_len = self.sample_rate * 5
        self.max_text_tokens = 32

        base_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
        model_src = os.path.join(base_dir, "..", "model", "src")
        if model_src not in sys.path:
            sys.path.insert(0, model_src)

        default_ckpt = os.path.join(base_dir, "..", "model", "checkpoints", "wav2vec_xattn_best.pt")
        self.checkpoint_path = checkpoint_path or os.environ.get("MODEL_CHECKPOINT_PATH", default_ckpt)
        self._model = None
        self._tokenizer = None
        self._available = os.path.isfile(self.checkpoint_path)

        if self._available:
            self._load()

    def is_available(self) -> bool:
        return self._available and self._model is not None

    def _load(self):
        from models import build_model  # noqa: WPS433 — model repo on sys.path
        from config import TEXT_MODEL  # noqa: WPS433

        self._model = build_model("wav2vec_xattn").to(self.device)
        ckpt = torch.load(self.checkpoint_path, map_location=self.device)
        self._model.load_state_dict(ckpt["model"])
        self._model.eval()
        self._tokenizer = AutoTokenizer.from_pretrained(TEXT_MODEL)

    def _load_chunk_audio(self, file_path: str, start_sec: float, end_sec: float) -> torch.Tensor:
        wav, sr = torchaudio.load(file_path)
        if wav.size(0) > 1:
            wav = wav.mean(dim=0, keepdim=True)
        if sr != self.sample_rate:
            wav = torchaudio.functional.resample(wav, sr, self.sample_rate)
        wav = wav.squeeze(0)

        start_sample = int(start_sec * self.sample_rate)
        end_sample = int(end_sec * self.sample_rate)
        chunk = wav[start_sample:end_sample]

        if chunk.size(0) > self.max_audio_len:
            chunk = chunk[: self.max_audio_len]
        elif chunk.size(0) < self.max_audio_len:
            chunk = F.pad(chunk, (0, self.max_audio_len - chunk.size(0)))

        return chunk

    def predict(self, file_path: str, start_sec: float, end_sec: float, text: str) -> Dict[str, float]:
        if not self.is_available():
            raise RuntimeError("Real bimodal model is not loaded")

        audio = self._load_chunk_audio(file_path, start_sec, end_sec).unsqueeze(0).to(self.device)
        tok = self._tokenizer(
            text or " ",
            max_length=self.max_text_tokens,
            padding="max_length",
            truncation=True,
            return_tensors="pt",
        )
        input_ids = tok["input_ids"].to(self.device)
        attention_mask = tok["attention_mask"].to(self.device)

        with torch.no_grad():
            logits = self._model(audio, input_ids, attention_mask)
            probs = torch.softmax(logits, dim=-1)[0].cpu().numpy() * 100.0

        return {
            "neutral": float(probs[0]),
            "sadness": float(probs[1]),
            "happiness": float(probs[2]),
            "anger": float(probs[3]),
        }


class BimodalService:
    def __init__(self, file_path: Optional[str] = None):
        self.file_path = file_path
        self.real_model = RealBimodalModel()
        self.dummy_model = DummyBimodalModel()
        self.dummy_model.eval()
        self.use_real = self.real_model.is_available()
        if self.use_real:
            print(f"[BimodalService] Using Wav2Vec2-BERT CrossAttention: {self.real_model.checkpoint_path}")
        else:
            print("[BimodalService] Checkpoint not found — using DummyBimodalModel")

    def run_inference(self, chunks: List[Dict[str, Any]], file_path: Optional[str] = None) -> List[Dict[str, Any]]:
        audio_path = file_path or self.file_path

        for chunk in chunks:
            if self.use_real and audio_path:
                try:
                    chunk["emotions"] = self.real_model.predict(
                        audio_path,
                        chunk["start"],
                        chunk["end"],
                        chunk.get("text", ""),
                    )
                    continue
                except Exception as e:
                    print(f"[BimodalService] Real inference failed, chunk fallback to dummy: {e}")

            text_len = len(chunk.get("text", ""))
            db = chunk["metrics"]["dB"]
            pitch = chunk["metrics"]["pitch_mean_hz"]
            features = torch.tensor([[db, pitch, text_len]], dtype=torch.float32)
            with torch.no_grad():
                probs = self.dummy_model(features)[0].numpy() * 100.0
            chunk["emotions"] = {
                "neutral": float(probs[0]),
                "sadness": float(probs[1]),
                "happiness": float(probs[2]),
                "anger": float(probs[3]),
            }
        return chunks

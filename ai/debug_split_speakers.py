"""
Debug: run speaker diarization on test_audio.wav and save two wav files
(client = longest talk time, same heuristic as audio_processor.py).
"""

import os
import sys
from pathlib import Path

import librosa
import numpy as np
import soundfile as sf
from dotenv import load_dotenv

AI_DIR = Path(__file__).resolve().parent
ROOT = AI_DIR.parent
AUDIO_PATH = AI_DIR / "test_audio.wav"
OUT_DIR = AI_DIR / "debug_output"

load_dotenv(ROOT / ".env")


def diarize(file_path: Path):
    hf_token = os.environ.get("HF_TOKEN")
    if not hf_token:
        raise RuntimeError("HF_TOKEN not set (check .env in project root)")

    from pyannote.audio import Pipeline

    pipeline = Pipeline.from_pretrained(
        "pyannote/speaker-diarization-3.1",
        token=hf_token,
    )
    output = pipeline(str(file_path))
    annotation = (
        output.speaker_diarization
        if hasattr(output, "speaker_diarization")
        else output
    )

    speaker_times = {}
    speaker_segments = {}
    for turn, _, speaker in annotation.itertracks(yield_label=True):
        duration = turn.end - turn.start
        speaker_times[speaker] = speaker_times.get(speaker, 0.0) + duration
        speaker_segments.setdefault(speaker, []).append(
            {"start": turn.start, "end": turn.end}
        )

    client_speaker = max(speaker_times, key=speaker_times.get)
    return speaker_segments, client_speaker, speaker_times


def concat_segments(y: np.ndarray, sr: int, segments: list) -> np.ndarray:
    parts = []
    for seg in segments:
        start = int(seg["start"] * sr)
        end = int(seg["end"] * sr)
        parts.append(y[start:end])
    if not parts:
        return np.array([], dtype=y.dtype)
    return np.concatenate(parts)


def main():
    if not AUDIO_PATH.exists():
        print(f"Missing audio file: {AUDIO_PATH}")
        sys.exit(1)

    print(f"Diarizing: {AUDIO_PATH}")
    speaker_segments, client_id, speaker_times = diarize(AUDIO_PATH)

    print("\n=== Speaker talk times ===")
    for speaker, total_sec in sorted(speaker_times.items(), key=lambda x: -x[1]):
        role = "client (longest)" if speaker == client_id else "other"
        print(f"  {speaker}: {total_sec:.1f}s  [{role}]")

    print("\n=== Segments ===")
    for speaker, segments in speaker_segments.items():
        role = "client" if speaker == client_id else "other"
        print(f"\n{speaker} ({role}), {len(segments)} segments:")
        for seg in segments:
            print(f"  {seg['start']:.2f}s ~ {seg['end']:.2f}s")

    y, sr = librosa.load(str(AUDIO_PATH), sr=None, mono=True)
    OUT_DIR.mkdir(exist_ok=True)

    client_audio = concat_segments(y, sr, speaker_segments[client_id])
    client_path = OUT_DIR / "test_audio_client.wav"
    sf.write(str(client_path), client_audio, sr)
    print(f"\nSaved client -> {client_path} ({len(client_audio) / sr:.1f}s)")

    other_speakers = [s for s in speaker_segments if s != client_id]
    if other_speakers:
        other_parts = [
            concat_segments(y, sr, speaker_segments[s]) for s in other_speakers
        ]
        other_audio = np.concatenate(other_parts)
        other_path = OUT_DIR / "test_audio_other.wav"
        sf.write(str(other_path), other_audio, sr)
        print(f"Saved other  -> {other_path} ({len(other_audio) / sr:.1f}s)")
    else:
        print("\nOnly one speaker detected — other file not created.")

    print(f"\nDone. Listen to files in: {OUT_DIR}")


if __name__ == "__main__":
    main()

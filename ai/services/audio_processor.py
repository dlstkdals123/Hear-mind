import os
import tempfile

import librosa
import numpy as np
import soundfile as sf


class AudioProcessor:
    def __init__(self):
        hf_token = os.environ.get("HF_TOKEN")
        self.diarization_pipeline = None
        try:
            from pyannote.audio import Pipeline
            self.diarization_pipeline = Pipeline.from_pretrained(
                "pyannote/speaker-diarization-3.1",
                token=hf_token
            )
        except Exception as e:
            print("Failed to load pyannote pipeline. Will fallback to single segment.", e)

    def _run_diarization(self, file_path: str):
        try:
            return self.diarization_pipeline(file_path, min_speakers=2, max_speakers=2)
        except TypeError:
            return self.diarization_pipeline(file_path)

    def diarize_and_separate(self, file_path: str):
        client_segments = []
        other_segments = []
        speaker_times = {}
        client_speaker_id = None
        confidence = "high"

        if self.diarization_pipeline:
            output = self._run_diarization(file_path)
            annotation = (
                output.speaker_diarization
                if hasattr(output, "speaker_diarization")
                else output
            )

            for turn, _, speaker in annotation.itertracks(yield_label=True):
                speaker_times[speaker] = speaker_times.get(speaker, 0.0) + (turn.end - turn.start)

            if speaker_times:
                client_speaker_id = max(speaker_times, key=speaker_times.get)
                if len(speaker_times) < 2:
                    confidence = "low"
                    print("[Diarization] Warning: fewer than 2 speakers detected")

                for turn, _, speaker in annotation.itertracks(yield_label=True):
                    seg = {"start": turn.start, "end": turn.end}
                    if speaker == client_speaker_id:
                        client_segments.append(seg)
                    else:
                        other_segments.append(seg)
        else:
            confidence = "low"
            duration = librosa.get_duration(path=file_path)
            client_segments.append({"start": 0.0, "end": duration})

        return {
            "client_segments": client_segments,
            "other_segments": other_segments,
            "speaker_times": speaker_times,
            "client_speaker_id": client_speaker_id,
            "confidence": confidence,
        }

    def export_client_audio(self, file_path: str, client_segments: list) -> tuple:
        """Concatenate client segments into a temp WAV. Returns (wav_path, segment_map)."""
        y, sr = librosa.load(file_path, sr=None, mono=True)
        parts = []
        segment_map = []
        local_offset = 0.0

        for seg in client_segments:
            start_sample = int(seg["start"] * sr)
            end_sample = int(seg["end"] * sr)
            part = y[start_sample:end_sample]
            if part.size == 0:
                continue
            segment_map.append({
                "local_start": local_offset,
                "session_start": seg["start"],
                "session_end": seg["end"],
            })
            parts.append(part)
            local_offset += len(part) / sr

        if not parts:
            duration = librosa.get_duration(path=file_path)
            client_segments = [{"start": 0.0, "end": duration}]
            return self.export_client_audio(file_path, client_segments)

        client_audio = np.concatenate(parts)
        fd, wav_path = tempfile.mkstemp(suffix="_client.wav")
        os.close(fd)
        sf.write(wav_path, client_audio, sr)
        return wav_path, segment_map

    def _compute_chunk_metrics(self, y_chunk: np.ndarray, sr: int, chunk_duration_sec: float) -> dict:
        rms = librosa.feature.rms(y=y_chunk)
        db = float(librosa.amplitude_to_db(rms, ref=np.max).mean()) if rms.size > 0 else 0.0

        pitches, _ = librosa.piptrack(y=y_chunk, sr=sr)
        pitch_mean = float(np.mean(pitches[pitches > 0])) if np.any(pitches > 0) else 0.0

        onset_env = librosa.onset.onset_strength(y=y_chunk, sr=sr)
        peaks = librosa.util.peak_pick(
            onset_env, pre_max=3, post_max=3, pre_avg=3, post_avg=5, delta=0.5, wait=10
        )
        rate_wpm = float(len(peaks) * (60.0 / max(chunk_duration_sec, 0.1)))

        return {"dB": db, "pitch_mean_hz": pitch_mean, "rate_wpm": rate_wpm}

    def chunk_audio(self, separated_audio, file_path: str, chunk_size_sec: int = 5):
        y, sr = librosa.load(file_path, sr=None)
        chunks = []
        client_segments = separated_audio["client_segments"]

        for seg in client_segments:
            start_sec = seg["start"]
            end_sec = seg["end"]
            current_start = start_sec

            while current_start + chunk_size_sec <= end_sec:
                chunk_end = current_start + chunk_size_sec
                start_sample = int(current_start * sr)
                end_sample = int(chunk_end * sr)
                y_chunk = y[start_sample:end_sample]
                metrics = self._compute_chunk_metrics(y_chunk, sr, chunk_size_sec)
                chunks.append({
                    "start": float(current_start),
                    "end": float(chunk_end),
                    "metrics": metrics,
                })
                current_start += chunk_size_sec

            if current_start < end_sec:
                chunk_end = end_sec
                start_sample = int(current_start * sr)
                end_sample = int(chunk_end * sr)
                y_chunk = y[start_sample:end_sample]
                remainder_sec = chunk_end - current_start
                metrics = self._compute_chunk_metrics(y_chunk, sr, remainder_sec)
                chunks.append({
                    "start": float(current_start),
                    "end": float(chunk_end),
                    "metrics": metrics,
                })

        return chunks

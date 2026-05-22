import numpy as np
import librosa
import whisper


class STTService:
    def __init__(self):
        try:
            self.model = whisper.load_model("base")
        except Exception as e:
            print("Failed to load Whisper model:", e)
            self.model = None

    def _load_audio_librosa(self, file_path: str) -> np.ndarray:
        audio, _ = librosa.load(file_path, sr=16000, mono=True)
        return audio.astype(np.float32)

    def extract_text_with_timestamps(self, file_path: str):
        if not self.model:
            return []

        result = None
        # Primary: Whisper + ffmpeg (supports WAV, MP3, WebM, OGG, M4A)
        try:
            result = self.model.transcribe(
                file_path,
                word_timestamps=True,
                language="ko",
            )
        except FileNotFoundError as e:
            print(f"[STT] ffmpeg not found, falling back to librosa: {e}")
        except Exception as e:
            print(f"[STT] ffmpeg transcribe failed, falling back to librosa: {e}")

        if result is None:
            try:
                audio = self._load_audio_librosa(file_path)
                result = self.model.transcribe(
                    audio,
                    word_timestamps=True,
                    language="ko",
                )
            except Exception as e:
                print(f"[STT] Transcription failed: {e}")
                return []

        stt_words = []
        for segment in result.get("segments", []):
            for word in segment.get("words", []) or []:
                stt_words.append({
                    "text": word["word"].strip(),
                    "start": word["start"],
                    "end": word["end"],
                })
        return stt_words

    def remap_stt_to_session_time(self, stt_words, segment_map):
        """Map word timestamps from concatenated client WAV back to original session time."""
        if not segment_map or not stt_words:
            return stt_words

        remapped = []
        for word in stt_words:
            mid = (word["start"] + word["end"]) / 2.0
            for mapping in segment_map:
                seg_duration = mapping["session_end"] - mapping["session_start"]
                local_end = mapping["local_start"] + seg_duration
                if mapping["local_start"] <= mid <= local_end:
                    remapped.append({
                        "text": word["text"],
                        "start": mapping["session_start"] + (word["start"] - mapping["local_start"]),
                        "end": mapping["session_start"] + (word["end"] - mapping["local_start"]),
                    })
                    break
        return remapped

    def map_text_to_chunks(self, chunks, stt_words):
        for chunk in chunks:
            chunk_text = []
            for word in stt_words:
                midpoint = (word["start"] + word["end"]) / 2.0
                if chunk["start"] <= midpoint <= chunk["end"]:
                    chunk_text.append(word["text"])
            chunk["text"] = " ".join(chunk_text)
        return chunks

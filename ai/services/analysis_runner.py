import os
import math
import librosa

from services.audio_processor import AudioProcessor
from services.stt_service import STTService
from services.bimodal_service import BimodalService
from services.voice_chain import VoiceChainService
from services.pipeline import (
    extract_emotion_peaks,
    build_analysis_response,
    chunks_to_segments,
    generate_emotion_timeline,
)
from services.progress import ProgressReporter


def run_analysis_pipeline(
    file_path: str,
    user_id: str = None,
    backend_url: str = "http://localhost:8080",
) -> dict:
    progress = ProgressReporter(user_id=user_id, backend_url=backend_url)
    progress.report(25)

    audio_processor = AudioProcessor()
    separated_audio = audio_processor.diarize_and_separate(file_path)

    stt_service = STTService()
    stt_words_full = stt_service.extract_text_with_timestamps(file_path)

    client_wav_path, segment_map = audio_processor.export_client_audio(
        file_path, separated_audio["client_segments"]
    )
    try:
        stt_words_client_local = stt_service.extract_text_with_timestamps(client_wav_path)
        stt_words_client = stt_service.remap_stt_to_session_time(stt_words_client_local, segment_map)
    finally:
        if os.path.exists(client_wav_path):
            os.remove(client_wav_path)

    progress.report(40)

    chunk_size = int(os.environ.get("BLOCK_DURATION_SECONDS", "5"))
    chunks = audio_processor.chunk_audio(separated_audio, file_path, chunk_size_sec=chunk_size)
    mapped_chunks = stt_service.map_text_to_chunks(chunks, stt_words_client)
    progress.report(50)

    bimodal_service = BimodalService(file_path=file_path)
    inferenced_chunks = bimodal_service.run_inference(mapped_chunks, file_path=file_path)
    progress.report(65)

    peaks = extract_emotion_peaks(inferenced_chunks)

    duration_sec = max(1, int(math.ceil(librosa.get_duration(path=file_path))))
    client_transcript = (
        " ".join(word["text"] for word in stt_words_client)
        if stt_words_client
        else " ".join(c.get("text", "") for c in inferenced_chunks)
    )

    segments = chunks_to_segments(inferenced_chunks, [])
    emotion_timeline = generate_emotion_timeline(
        duration_sec,
        segments,
        client_segments=separated_audio.get("client_segments"),
    ).model_dump()

    voice_chain = VoiceChainService()
    llm_result = voice_chain.analyze_chain(
        client_transcript,
        inferenced_chunks,
        peaks,
        emotion_timeline,
        diarization_confidence=separated_audio.get("confidence", "high"),
    )
    progress.report(90)

    result = build_analysis_response(
        duration_sec,
        inferenced_chunks,
        stt_words_full,
        llm_result,
        peaks,
        client_segments=separated_audio.get("client_segments"),
    )
    progress.report(100)
    return result

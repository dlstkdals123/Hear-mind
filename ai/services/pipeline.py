from typing import Any, Dict, List, Optional

from schemas import SegmentInput, EmotionTimeline, AudioMetrics
from services.voice_chain import VoiceChainService
from services.time_utils import format_time_range


def _dominant_emotion_label(emotions: Dict[str, float]) -> str:
    mapping = {
        "anger": "분노",
        "sadness": "슬픔",
        "happiness": "행복",
        "neutral": "중립",
    }
    key = max(emotions, key=lambda k: emotions.get(k, 0))
    return mapping.get(key, "중립")


def chunks_to_segments(chunks: List[Dict[str, Any]], peak_ranges: List[tuple]) -> List[SegmentInput]:
    segments = []
    for idx, chunk in enumerate(chunks):
        emotions = chunk.get("emotions", {})
        metrics_data = chunk.get("metrics")
        metrics = None
        if metrics_data:
            metrics = AudioMetrics(
                dB=metrics_data.get("dB", 0.0),
                pitch_mean_hz=metrics_data.get("pitch_mean_hz", 0.0),
                rate_wpm=metrics_data.get("rate_wpm", 0.0),
            )
        segments.append(
            SegmentInput(
                segment_id=idx + 1,
                speaker="내담자",
                text=chunk.get("text", ""),
                start=chunk.get("start", 0.0),
                end=chunk.get("end", 0.0),
                emotions={
                    "neutral": emotions.get("neutral", 0.0),
                    "happiness": emotions.get("happiness", 0.0),
                    "anger": emotions.get("anger", 0.0),
                    "sadness": emotions.get("sadness", 0.0),
                },
                metrics=metrics,
            )
        )
    return segments


def _build_client_mask(duration_sec: int, client_segments: Optional[List[Dict[str, Any]]]) -> List[int]:
    client_mask = [0] * duration_sec
    if not client_segments:
        return client_mask
    for seg in client_segments:
        start_idx = max(0, int(seg["start"]))
        end_idx = min(int(seg["end"]), duration_sec - 1)
        for i in range(start_idx, end_idx + 1):
            client_mask[i] = 1
    return client_mask


def generate_emotion_timeline(
    duration_sec: int,
    segments: List[SegmentInput],
    client_segments: Optional[List[Dict[str, Any]]] = None,
) -> EmotionTimeline:
    timeline = {
        "neutral": [0.0] * duration_sec,
        "happiness": [0.0] * duration_sec,
        "anger": [0.0] * duration_sec,
        "sadness": [0.0] * duration_sec,
    }
    client_mask = _build_client_mask(duration_sec, client_segments)

    for segment in segments:
        start_idx = max(0, int(segment.start))
        end_idx = min(int(segment.end), duration_sec - 1)
        for i in range(start_idx, end_idx + 1):
            if i < duration_sec and client_mask[i] == 1:
                timeline["neutral"][i] = segment.emotions.get("neutral", 0.0)
                timeline["happiness"][i] = segment.emotions.get("happiness", 0.0)
                timeline["anger"][i] = segment.emotions.get("anger", 0.0)
                timeline["sadness"][i] = segment.emotions.get("sadness", 0.0)

    return EmotionTimeline(**timeline, client_mask=client_mask)


def _voice_features_from_metrics(chunks: List[Dict[str, Any]], start: float, end: float) -> str:
    selected = [c for c in chunks if c["start"] >= start - 0.1 and c["end"] <= end + 0.1]
    if not selected:
        return ""
    avg_pitch = sum(c["metrics"]["pitch_mean_hz"] for c in selected) / len(selected)
    avg_rate = sum(c["metrics"]["rate_wpm"] for c in selected) / len(selected)
    features = []
    if avg_pitch > 200:
        features.append("목소리 톤 상승")
    elif avg_pitch < 120 and avg_pitch > 0:
        features.append("목소리 톤 저하")
    if avg_rate > 160:
        features.append("발화 속도 증가")
    elif avg_rate < 100 and avg_rate > 0:
        features.append("발화 속도 감소")
    features.append("호흡 불규칙 가능성")
    return ", ".join(features) if features else "음성 특징 변화 관찰"


def extract_emotion_peaks(chunks: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    voice_chain = VoiceChainService()
    peaks = voice_chain.aggregate_data(chunks)
    for peak in peaks:
        peak["voiceFeatures"] = _voice_features_from_metrics(
            chunks, peak.get("start_time", 0), peak.get("end_time", 0)
        )
        if "trigger" not in peak:
            peak["trigger"] = peak.get("trigger", "")
    return peaks


def compute_session_metrics(segments: List[SegmentInput]) -> Dict[str, float]:
    client_segments = [s for s in segments if s.metrics]
    if not client_segments:
        return {"avgPitchHz": 0.0, "avgRateWpm": 0.0, "emotionVariability": 0.0}

    avg_pitch = sum(s.metrics.pitch_mean_hz for s in client_segments) / len(client_segments)
    avg_rate = sum(s.metrics.rate_wpm for s in client_segments) / len(client_segments)

    variability_vals = []
    for s in client_segments:
        e = s.emotions
        vals = [e.get("neutral", 0), e.get("happiness", 0), e.get("anger", 0), e.get("sadness", 0)]
        variability_vals.append(max(vals) - min(vals))
    emotion_variability = sum(variability_vals) / len(variability_vals) if variability_vals else 0.0

    return {
        "avgPitchHz": round(avg_pitch, 1),
        "avgRateWpm": round(avg_rate, 1),
        "emotionVariability": round(emotion_variability, 1),
    }


def _overlap_duration(start: float, end: float, seg_start: float, seg_end: float) -> float:
    return max(0.0, min(end, seg_end) - max(start, seg_start))


def _speaker_for_utterance(utt: Dict[str, Any], client_segments: Optional[List[Dict[str, Any]]]) -> str:
    if not client_segments:
        return "상담사"
    client_overlap = sum(
        _overlap_duration(utt["start"], utt["end"], seg["start"], seg["end"])
        for seg in client_segments
    )
    total = utt["end"] - utt["start"]
    if total <= 0:
        return "상담사"
    return "내담자" if client_overlap / total > 0.5 else "상담사"


def _utterance_overlaps_peak(utt: Dict[str, Any], peaks: List[Dict[str, Any]]) -> bool:
    for peak in peaks:
        if _overlap_duration(
            utt["start"], utt["end"],
            peak.get("start_time", 0), peak.get("end_time", 0),
        ) > 0:
            return True
    return False


def build_scripts_from_stt(
    stt_words: List[Dict[str, Any]],
    chunks: List[Dict[str, Any]],
    peaks: List[Dict[str, Any]],
    client_segments: Optional[List[Dict[str, Any]]] = None,
) -> List[Dict[str, Any]]:
    utterances = []
    if stt_words:
        current = {"text": [], "start": stt_words[0]["start"], "end": stt_words[0]["end"]}
        for word in stt_words:
            gap = word["start"] - current["end"]
            if gap > 2.0 and current["text"]:
                utterances.append({
                    "text": " ".join(current["text"]).strip(),
                    "start": current["start"],
                    "end": current["end"],
                })
                current = {"text": [word["text"]], "start": word["start"], "end": word["end"]}
            else:
                current["text"].append(word["text"])
                current["end"] = word["end"]
        if current["text"]:
            utterances.append({
                "text": " ".join(current["text"]).strip(),
                "start": current["start"],
                "end": current["end"],
            })

    def chunk_for_time(t: float) -> Optional[Dict[str, Any]]:
        for c in chunks:
            if c["start"] <= t <= c["end"]:
                return c
        return None

    segments = []
    for idx, utt in enumerate(utterances):
        speaker = _speaker_for_utterance(utt, client_segments)
        is_client = speaker == "내담자"
        chunk = chunk_for_time(utt["start"]) if is_client else None
        is_peak = is_client and _utterance_overlaps_peak(utt, peaks)
        metrics = None
        db_list = []
        if chunk:
            db_list = [chunk["metrics"]["dB"]] * 10
            metrics = chunk["metrics"]
        segments.append({
            "segment_id": 100 + idx,
            "speaker": speaker,
            "isPeak": is_peak,
            "text": utt["text"],
            "start": int(utt["start"]),
            "segment_url": "",
            "dB_list": db_list,
            "metrics": metrics,
            "feedback": "",
        })

    if not segments and chunks:
        for idx, chunk in enumerate(chunks):
            segments.append({
                "segment_id": 100 + idx,
                "speaker": "내담자",
                "isPeak": False,
                "text": chunk.get("text", ""),
                "start": int(chunk["start"]),
                "segment_url": "",
                "dB_list": [chunk["metrics"]["dB"]] * 10,
                "metrics": chunk["metrics"],
                "feedback": "",
            })

    return [{"part": "상담 전체", "segments": segments}]


def build_analysis_response(
    duration_sec: int,
    chunks: List[Dict[str, Any]],
    stt_words: List[Dict[str, Any]],
    llm_result: Dict[str, Any],
    peaks: List[Dict[str, Any]],
    client_segments: Optional[List[Dict[str, Any]]] = None,
) -> Dict[str, Any]:
    segments = chunks_to_segments(chunks, [])
    emotion_timeline = generate_emotion_timeline(
        duration_sec, segments, client_segments=client_segments
    )
    metrics = compute_session_metrics(segments)

    summary_content = llm_result.get("summary_content", "")
    suggestions_items = llm_result.get("suggestions_items", [])
    if isinstance(suggestions_items, str):
        suggestions_items = [suggestions_items]

    peak_objects = []
    for p in peaks:
        peak_objects.append({
            "emotion": p.get("emotion", "분노"),
            "emoji": p.get("emoji", "😤"),
            "timeRange": p.get("timeRange", format_time_range(p.get("start_time", 0), p.get("end_time", 0))),
            "intensity": p.get("intensity", 0),
            "trigger": p.get("trigger", ""),
            "description": p.get("description", ""),
            "voiceFeatures": p.get("voiceFeatures", ""),
        })

    preview_text = " ".join(w["text"] for w in stt_words[:20])[:200] if stt_words else ""

    return {
        "duration_sec": duration_sec,
        "preview_text": preview_text,
        "emotionTimeline": emotion_timeline.model_dump(),
        "analysis": {
            "summary": {
                "title": "종합 분석",
                "content": summary_content,
                "metrics": metrics,
            },
            "emotionPeaks": {
                "title": "감정 피크 구간",
                "peaks": peak_objects,
            },
            "suggestions": {
                "title": "상담 제안",
                "items": suggestions_items,
            },
        },
        "scripts": build_scripts_from_stt(stt_words, chunks, peaks, client_segments=client_segments),
    }

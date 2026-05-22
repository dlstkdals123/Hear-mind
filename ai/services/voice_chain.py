from typing import List, Dict, Any, Optional
from datetime import datetime
from pathlib import Path
import os
import json

from langchain.prompts import PromptTemplate
from langchain.chains import LLMChain
from langchain.output_parsers import StructuredOutputParser, ResponseSchema

from services.llm_helper import get_chat_llm
from services.time_utils import format_time_range

PEAK_THRESHOLD = 60
PEAK_EMOJI = {"분노": "😤", "슬픔": "😢", "행복": "😊"}


def _dump_gpt_prompt_if_debug(prompt: PromptTemplate, **format_kwargs) -> None:
    if os.environ.get("DEBUG_GPT_PROMPT", "").lower() not in ("1", "true", "yes"):
        return
    out_dir = Path(__file__).resolve().parent.parent / "debug_output"
    out_dir.mkdir(exist_ok=True)
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    out_path = out_dir / f"gpt_prompt_{timestamp}.txt"
    out_path.write_text(prompt.format(**format_kwargs), encoding="utf-8")
    print(f"[VoiceChain] GPT prompt saved to {out_path}")


class VoiceChainService:
    def __init__(self):
        self.llm = get_chat_llm()

    def _dominant_peak_emotion(self, chunk: Dict[str, Any]) -> Optional[tuple]:
        emotions = chunk.get("emotions", {})
        candidates = [
            ("분노", emotions.get("anger", 0)),
            ("슬픔", emotions.get("sadness", 0)),
            ("행복", emotions.get("happiness", 0)),
        ]
        dominant, intensity = max(candidates, key=lambda x: x[1])
        if intensity <= PEAK_THRESHOLD:
            return None
        return dominant, intensity

    def aggregate_data(self, chunks: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        peaks = []
        current_peak = None

        for chunk in chunks:
            peak_info = self._dominant_peak_emotion(chunk)
            if peak_info is None:
                if current_peak is not None:
                    current_peak["timeRange"] = format_time_range(
                        current_peak["start_time"], current_peak["end_time"]
                    )
                    peaks.append(current_peak)
                    current_peak = None
                continue

            dominant, intensity = peak_info
            if current_peak is None:
                current_peak = {
                    "emotion": dominant,
                    "emoji": PEAK_EMOJI[dominant],
                    "start_time": chunk["start"],
                    "end_time": chunk["end"],
                    "intensity": intensity,
                    "trigger": f'"{chunk.get("text", "키워드")}" 언급',
                    "description": f"{dominant} 지수가 {int(intensity)}%까지 올랐습니다.",
                }
            elif current_peak["emotion"] == dominant:
                current_peak["end_time"] = chunk["end"]
                current_peak["intensity"] = max(current_peak["intensity"], intensity)
            else:
                current_peak["timeRange"] = format_time_range(
                    current_peak["start_time"], current_peak["end_time"]
                )
                peaks.append(current_peak)
                current_peak = {
                    "emotion": dominant,
                    "emoji": PEAK_EMOJI[dominant],
                    "start_time": chunk["start"],
                    "end_time": chunk["end"],
                    "intensity": intensity,
                    "trigger": f'"{chunk.get("text", "키워드")}" 언급',
                    "description": f"{dominant} 지수가 {int(intensity)}%까지 올랐습니다.",
                }

        if current_peak is not None:
            current_peak["timeRange"] = format_time_range(
                current_peak["start_time"], current_peak["end_time"]
            )
            peaks.append(current_peak)

        return peaks

    def _serialize_client_chunks(self, chunks: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        serialized = []
        for chunk in chunks:
            serialized.append({
                "time": format_time_range(chunk["start"], chunk["end"]),
                "start_sec": chunk["start"],
                "end_sec": chunk["end"],
                "text": chunk.get("text", ""),
                "emotions": chunk.get("emotions", {}),
            })
        return serialized

    def analyze_chain(
        self,
        client_transcript: str,
        client_chunks: List[Dict[str, Any]],
        emotion_peaks: List[Dict[str, Any]],
        emotion_timeline: Optional[Dict[str, Any]] = None,
        diarization_confidence: str = "high",
    ) -> Dict[str, Any]:
        response_schemas = [
            ResponseSchema(name="summary_content", description="A comprehensive analysis of the client's psychological state based on the flow of the 4 emotions (Neutral, Happy, Sad, Angry). Include major emotion changes with time references in Korean."),
            ResponseSchema(name="suggestions_items", description="A list of 2-4 suggestions for the counselor's next steps to help the client regulate emotions."),
            ResponseSchema(name="peak_descriptions", description="A JSON array of objects with keys: timeRange, description, voiceFeatures - enriched descriptions for each emotion peak interval in Korean.")
        ]
        output_parser = StructuredOutputParser.from_response_schemas(response_schemas)

        confidence_note = ""
        if diarization_confidence == "low":
            confidence_note = "\nNote: Speaker diarization confidence is LOW (fewer than 2 speakers detected). Treat client-only data with caution.\n"

        template = """
You are a professional psychological counselor analyst.
Below is the client's counseling data analyzed by a Bimodal (Audio+Text) AI model.
{confidence_note}
[Client Transcript]
{client_transcript}

[Client Segments]
Structured per-interval data: time range, transcribed text, and 4 emotion scores (neutral, happiness, anger, sadness as 0-100 percentages).
{client_segments}

[Emotion Timeline]
Per-second percentages (0-100) for each emotion. Keys: neutral, happiness, anger, sadness, client_mask.
Each array index is the second from the start of the session.
client_mask=1 means the client was speaking; client_mask=0 means non-client speech (counselor, silence) — ignore emotion values where client_mask=0.
{emotion_timeline}

[Emotion Peaks]
{emotion_peaks}

Based on this data, please write the following in Korean:
1. Comprehensive Analysis (summary_content): Summarize the client's psychological state using client segments, timeline (only client_mask=1 seconds), and peaks.
2. Counseling Suggestions (suggestions_items): Propose 2-4 approaches for the counselor.
3. Peak Descriptions (peak_descriptions): For each peak in the data, provide enriched description and voiceFeatures (e.g. voice trembling, irregular breathing).

{format_instructions}
"""
        prompt = PromptTemplate(
            input_variables=[
                "client_transcript", "client_segments", "emotion_timeline",
                "emotion_peaks", "confidence_note",
            ],
            partial_variables={"format_instructions": output_parser.get_format_instructions()},
            template=template
        )

        segments_str = json.dumps(self._serialize_client_chunks(client_chunks), ensure_ascii=False)
        timeline_str = json.dumps(emotion_timeline or {}, ensure_ascii=False)
        peaks_str = json.dumps(emotion_peaks, ensure_ascii=False)

        prompt_kwargs = {
            "client_transcript": client_transcript,
            "client_segments": segments_str,
            "emotion_timeline": timeline_str,
            "emotion_peaks": peaks_str,
            "confidence_note": confidence_note,
        }
        _dump_gpt_prompt_if_debug(prompt, **prompt_kwargs)

        if self.llm is None:
            parsed_output = _fallback_analysis(client_transcript, emotion_peaks)
        else:
            chain = LLMChain(llm=self.llm, prompt=prompt)
            try:
                result = chain.run(**prompt_kwargs)
                parsed_output = output_parser.parse(result)
            except Exception as e:
                print(f"[VoiceChain] LLM failed, using fallback: {e}")
                parsed_output = _fallback_analysis(client_transcript, emotion_peaks)

        try:
            peak_descs = json.loads(parsed_output.get("peak_descriptions", "[]"))
            if isinstance(peak_descs, list):
                for i, peak in enumerate(emotion_peaks):
                    if i < len(peak_descs):
                        desc = peak_descs[i]
                        if isinstance(desc, dict):
                            peak["description"] = desc.get("description", peak.get("description", ""))
                            peak["voiceFeatures"] = desc.get("voiceFeatures", peak.get("voiceFeatures", ""))
        except (json.JSONDecodeError, TypeError):
            pass

        parsed_output["emotion_peaks"] = emotion_peaks
        return parsed_output


def _fallback_analysis(client_transcript: str, emotion_peaks: List[Dict[str, Any]]) -> Dict[str, Any]:
    peak_summary = ", ".join(
        f"{p.get('timeRange', '')} {p.get('emotion', '')}" for p in emotion_peaks[:3]
    ) or "특이 피크 없음"
    preview = (client_transcript[:200] + "...") if len(client_transcript) > 200 else client_transcript or "음성 전사 없음"
    return {
        "summary_content": f"감정 분석이 완료되었습니다. 주요 피크 구간: {peak_summary}.\n\n내담자 전사 미리보기: {preview}",
        "suggestions_items": [
            "감정 피크 구간에서 내담자의 표현을 충분히 경청해 주세요.",
            "다음 회차에서 이번 상담의 감정 변화를 함께 돌아보세요.",
        ],
        "peak_descriptions": "[]",
    }

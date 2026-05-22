from pydantic import BaseModel, Field
from typing import List, Dict, Optional, Any

# --- Task 1: Voice Analysis Input Schemas ---
class AudioMetrics(BaseModel):
    dB: float
    pitch_mean_hz: float
    rate_wpm: float

class SegmentInput(BaseModel):
    segment_id: int
    speaker: str
    text: str
    start: float
    end: float
    emotions: Dict[str, float]  # neutral, happiness, anger, sadness
    metrics: Optional[AudioMetrics] = None

class VoiceAnalysisRequest(BaseModel):
    duration_sec: int
    segments: List[SegmentInput]

# --- Task 1: Voice Analysis Output Schemas ---
class EmotionTimeline(BaseModel):
    neutral: List[float]
    happiness: List[float]
    anger: List[float]
    sadness: List[float]
    client_mask: Optional[List[int]] = None

class EmotionPeak(BaseModel):
    emotion: str
    emoji: str
    timeRange: str
    intensity: float
    trigger: str
    description: str

class EmotionPeaksResponse(BaseModel):
    title: str = "감정 피크 구간"
    peaks: List[EmotionPeak]

class SummaryMetrics(BaseModel):
    avgPitchHz: float
    avgRateWpm: float
    emotionVariability: float

class Summary(BaseModel):
    title: str = "종합 분석"
    content: str
    metrics: SummaryMetrics

class Suggestions(BaseModel):
    title: str = "상담 제안"
    items: List[str]

class VoiceAnalysisData(BaseModel):
    summary: Summary
    emotionPeaks: EmotionPeaksResponse
    suggestions: Suggestions

class VoiceAnalysisResponse(BaseModel):
    emotionTimeline: EmotionTimeline
    analysis: VoiceAnalysisData

# --- Task 2: Client Report Input Schemas ---
class SessionData(BaseModel):
    session_id: int
    category_name: str = "기타"
    emotionTimeline: EmotionTimeline
    summary_content: str = ""
    emotion_peaks: List[Any] = Field(default_factory=list)
    session_number: Optional[int] = None
    name: Optional[str] = None

    model_config = {"extra": "allow"}

class ClientReportRequest(BaseModel):
    client_id: int
    sessions: List[SessionData]

# --- Task 2: Client Report Output Schemas ---
class TopicChart(BaseModel):
    labels: List[str]
    data: List[int]

class EmotionTrend(BaseModel):
    labels: List[str]
    neutral: List[float]
    anger: List[float]
    sadness: List[float]
    happiness: List[float]

class TopicPattern(BaseModel):
    color: str
    title: str
    emotions: str
    description: str

class ClientReportResponse(BaseModel):
    topicChart: TopicChart
    emotionTrend: EmotionTrend
    analysisText: str
    positiveChanges: List[str]
    attentionAreas: List[str]
    topicPatterns: List[TopicPattern]

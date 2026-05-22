from pydantic import BaseModel, Field
from typing import List, Dict, Optional, Any

# --- Voice analysis (pipeline) ---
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

class EmotionTimeline(BaseModel):
    neutral: List[float]
    happiness: List[float]
    anger: List[float]
    sadness: List[float]
    client_mask: Optional[List[int]] = None

# --- Client report (API response) ---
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

from fastapi import FastAPI, HTTPException, Body
from pydantic import BaseModel
from typing import List, Optional, Any
import uvicorn
import os

from dotenv import load_dotenv

load_dotenv()

from services.analysis_runner import run_analysis_pipeline
from services.report_chain import ReportChainService
from schemas import ClientReportResponse

app = FastAPI(title="HearMind AI Server", version="1.0.0")


class VoiceAnalyzeRequest(BaseModel):
    file_path: str
    user_id: Optional[str] = None
    backend_url: Optional[str] = "http://localhost:8080"


@app.post("/api/ai/voice/analyze")
def analyze_voice_sync(body: VoiceAnalyzeRequest):
    try:
        if not os.path.isfile(body.file_path):
            raise HTTPException(status_code=400, detail=f"File not found: {body.file_path}")
        result = run_analysis_pipeline(
            file_path=body.file_path,
            user_id=body.user_id,
            backend_url=body.backend_url or "http://localhost:8080",
        )
        return {"message": "Analysis completed successfully", "data": result}
    except HTTPException:
        raise
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@app.post("/api/ai/voice/analyze/legacy")
def analyze_voice_legacy(file_path: str, user_id: Optional[str] = None):
    return analyze_voice_sync(VoiceAnalyzeRequest(file_path=file_path, user_id=user_id))


@app.post("/api/ai/client/report", response_model=ClientReportResponse)
def analyze_client_report(request: dict = Body(...)):
    report_chain = ReportChainService()
    sessions_data = request.get("sessions", [])

    topic_chart, emotion_trend = report_chain.aggregate_data(sessions_data)
    llm_result = report_chain.map_reduce_chain(sessions_data)
    patterns = report_chain.extract_topic_patterns(sessions_data)

    return ClientReportResponse(
        topicChart=topic_chart,
        emotionTrend=emotion_trend,
        analysisText=llm_result.get("analysisText", ""),
        positiveChanges=llm_result.get("positiveChanges", []),
        attentionAreas=llm_result.get("attentionAreas", []),
        topicPatterns=patterns,
    )


if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)

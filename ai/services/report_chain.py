from typing import List, Dict, Any
from langchain.prompts import PromptTemplate
from langchain.chains import LLMChain, MapReduceDocumentsChain, ReduceDocumentsChain
from langchain.chains.combine_documents.stuff import StuffDocumentsChain
from langchain.schema import Document
from langchain.output_parsers import PydanticOutputParser
from pydantic import BaseModel, Field

from services.llm_helper import get_chat_llm

# Define Pydantic Models for Output Formatting
class ReportOutput(BaseModel):
    analysisText: str = Field(description="A comprehensive analysis text on the overall emotional trend.")
    positiveChanges: List[str] = Field(description="Array of 3 short sentences describing positive changes.")
    attentionAreas: List[str] = Field(description="Array of 3 short sentences describing areas requiring attention.")

class ReportChainService:
    def __init__(self):
        self.llm = get_chat_llm()

    def aggregate_data(self, sessions: List[Dict[str, Any]]) -> tuple:
        # Load all past Voice Analysis result data
        # Calculate the average of Neutral, Anger, Sadness, Happiness for each session
        emotion_trend = {
            "labels": [], "neutral": [], "anger": [], "sadness": [], "happiness": []
        }
        
        category_counts = {}
        
        for idx, session in enumerate(sessions):
            session_num = session.get("session_number") or (idx + 1)
            emotion_trend["labels"].append(f"{session_num}회")
            timeline = session.get("emotionTimeline", {})
            
            for emotion in ["neutral", "anger", "sadness", "happiness"]:
                arr = timeline.get(emotion, [0])
                avg_val = sum(arr) / max(1, len(arr))
                emotion_trend[emotion].append(round(avg_val, 1))
                
            cat = session.get("category_name") or session.get("name") or "기타"
            category_counts[cat] = category_counts.get(cat, 0) + 1
            
        sorted_cats = sorted(category_counts.items(), key=lambda x: x[1], reverse=True)[:4]
        topic_chart = {
            "labels": [k for k, v in sorted_cats],
            "data": [v for k, v in sorted_cats]
        }
        
        return topic_chart, emotion_trend

    def map_reduce_chain(self, sessions: List[Dict[str, Any]]) -> Dict[str, Any]:
        if self.llm is None or not sessions:
            return {
                "analysisText": "다회차 상담 데이터를 기반으로 감정 추이 분석이 준비되었습니다. OPENAI_API_KEY 설정 시 AI 종합 분석이 제공됩니다.",
                "positiveChanges": ["상담이 지속적으로 진행되고 있습니다."],
                "attentionAreas": ["세션별 감정 피크 구간을 지속적으로 모니터링하세요."],
            }

        docs = []
        for session in sessions:
            content = f"Summary: {session.get('summary_content') or session.get('summary', '')}\nPeaks: {session.get('emotion_peaks') or session.get('emotionPeaks', [])}"
            docs.append(Document(page_content=content))
            
        # Map Step
        map_template = "Compress the core emotional changes (based on Bimodal 4-class) and main counseling issues of this session into short sentences:\n{context}"
        map_prompt = PromptTemplate.from_template(map_template)
        map_chain = LLMChain(llm=self.llm, prompt=map_prompt)
        
        # Output Parser
        report_parser = PydanticOutputParser(pydantic_object=ReportOutput)
        
        # Reduce Step
        reduce_template = """
You are a long-term psychological counseling analyst. Below are the compressed summaries of multiple sessions:
{doc_summaries}

Based on this, combine them to perform a long-term analysis:
1. analysisText: Integrate the overall emotional trend.
2. positiveChanges: List positive improvements.
3. attentionAreas: List areas requiring future attention.

{format_instructions}
"""
        reduce_prompt = PromptTemplate(
            input_variables=["doc_summaries"],
            partial_variables={"format_instructions": report_parser.get_format_instructions()},
            template=reduce_template
        )
        reduce_chain = LLMChain(llm=self.llm, prompt=reduce_prompt)
        
        combine_documents_chain = StuffDocumentsChain(llm_chain=reduce_chain, document_variable_name="doc_summaries")
        reduce_documents_chain = ReduceDocumentsChain(
            combine_documents_chain=combine_documents_chain,
            collapse_documents_chain=combine_documents_chain,
            token_max=4000
        )
        map_reduce_chain = MapReduceDocumentsChain(
            llm_chain=map_chain,
            reduce_documents_chain=reduce_documents_chain,
            document_variable_name="context"
        )
        
        result_str = map_reduce_chain.run(docs)
        
        try:
            parsed = report_parser.parse(result_str)
            return parsed.dict()
        except Exception as e:
            print(f"[ReportChain] LLM parse failed: {e}")
            return {
                "analysisText": "다회차 상담 요약 분석을 생성하지 못했습니다.",
                "positiveChanges": [],
                "attentionAreas": [],
            }

    def extract_topic_patterns(self, sessions: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
        # Group all emotionPeaks from past sessions by category_name
        groups = {}
        for session in sessions:
            cat = session.get("category_name") or session.get("name") or "General"
            peaks = session.get("emotion_peaks") or session.get("emotionPeaks") or []
            if cat not in groups:
                groups[cat] = []
            groups[cat].extend(peaks)
            
        patterns = []
        for cat, peaks in groups.items():
            if not peaks:
                continue
                
            emotions = [p.get("emotion") for p in peaks if isinstance(p, dict)]
            if not emotions:
                continue
                
            dominant = max(set(emotions), key=emotions.count)
            
            # Map frontend UI color hex code based on dominant emotion
            color = "#ef4444" if dominant == "분노" else "#3b82f6" if dominant == "슬픔" else "#10b981" if dominant == "행복" else "#9ca3af"
            
            patterns.append({
                "color": color,
                "title": f"{cat} 관련 대화",
                "emotions": dominant,
                "description": f"{cat} 주제 대화 시 {dominant} 감정이 주로 나타났습니다."
            })
            
        return patterns

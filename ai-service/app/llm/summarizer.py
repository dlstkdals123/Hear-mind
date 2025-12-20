"""
LLM 요약기 (Mocked)
상담 요약, 감정 원인 분석, 코칭 팁 생성

NOTE: 현재는 Mock 구현
추후 LangChain + GPT/Gemini 연동 가능
"""

import random
from dataclasses import dataclass
from typing import List, Optional


@dataclass
class SummaryResult:
    """요약 결과"""
    summary: str
    emotion_causes: List[str]
    coaching_tips: List[dict]


# 더미 요약 템플릿
DUMMY_SUMMARIES = [
    "내담자는 학업 스트레스로 인한 불안과 우울감을 호소하고 있습니다. 부모님과의 소통 문제도 함께 언급되었으며, 전반적으로 압박감을 느끼고 있는 상태입니다.",
    "내담자는 대인관계에서의 어려움을 경험하고 있습니다. 친구들과의 갈등 상황이 스트레스의 주요 원인으로 파악되며, 자존감 저하가 동반되고 있습니다.",
    "내담자는 미래에 대한 불확실성으로 인해 불안을 느끼고 있습니다. 진로 결정에 대한 압박감이 크며, 주변의 기대에 부응하려는 부담감도 있습니다.",
]

DUMMY_CAUSES = [
    "학업 스트레스",
    "부모님과의 소통 문제",
    "대인관계 어려움",
    "미래에 대한 불안",
    "자존감 저하",
    "수면 부족",
    "과도한 기대감",
]

DUMMY_TIPS = [
    {"category": "공감", "tip": "내담자의 감정을 먼저 인정하고 공감해주세요."},
    {"category": "경청", "tip": "적극적 경청 기법을 활용하여 내담자가 충분히 표현할 수 있도록 해주세요."},
    {"category": "이완", "tip": "호흡 조절이나 이완 기법을 소개해볼 수 있습니다."},
    {"category": "강점 탐색", "tip": "내담자의 강점과 성공 경험을 함께 탐색해보세요."},
    {"category": "목표 설정", "tip": "작은 단계별 목표를 설정하여 성취감을 느낄 수 있도록 도와주세요."},
]


class LLMSummarizer:
    """
    LLM 기반 요약기 (Mocked)
    
    추후 구현 시:
        from langchain_openai import ChatOpenAI
        from langchain.prompts import ChatPromptTemplate
        
        llm = ChatOpenAI(model="gpt-4")
        prompt = ChatPromptTemplate.from_template(...)
        chain = prompt | llm
    """
    
    def __init__(self, api_key: Optional[str] = None):
        self.api_key = api_key
        self.llm = None
        
        if api_key:
            self._init_llm(api_key)
    
    def _init_llm(self, api_key: str):
        """
        LLM 초기화 (추후 구현)
        
        예시:
            from langchain_openai import ChatOpenAI
            self.llm = ChatOpenAI(api_key=api_key, model="gpt-4")
        """
        print(f"[Mock] LLM 초기화 (API Key 제공됨)")
    
    def summarize(
        self,
        transcripts: List[str],
        emotions: List[str],
        overall_emotion: str
    ) -> SummaryResult:
        """
        상담 내용 요약 (Mocked)
        
        Args:
            transcripts: 블록별 텍스트 리스트
            emotions: 블록별 감정 리스트
            overall_emotion: 전체 주요 감정
            
        Returns:
            SummaryResult: 요약 결과
        """
        # Mock 요약 생성
        summary = random.choice(DUMMY_SUMMARIES)
        
        # Mock 감정 원인 (2-4개 선택)
        emotion_causes = random.sample(DUMMY_CAUSES, k=random.randint(2, 4))
        
        # Mock 코칭 팁 (2-3개 선택)
        coaching_tips = random.sample(DUMMY_TIPS, k=random.randint(2, 3))
        
        return SummaryResult(
            summary=summary,
            emotion_causes=emotion_causes,
            coaching_tips=coaching_tips,
        )
    
    def determine_overall_emotion(self, emotions: List[str]) -> str:
        """
        전체 주요 감정 결정 (빈도 기반)
        """
        if not emotions:
            return "Neutral"
        
        # 감정별 빈도 계산
        emotion_counts = {}
        for emotion in emotions:
            emotion_counts[emotion] = emotion_counts.get(emotion, 0) + 1
        
        # 가장 빈번한 감정 반환
        return max(emotion_counts, key=emotion_counts.get)

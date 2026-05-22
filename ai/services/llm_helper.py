import os
from typing import Optional

from dotenv import load_dotenv
from langchain_openai import ChatOpenAI

_loaded = False


def _ensure_env():
    global _loaded
    if _loaded:
        return
    base = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    load_dotenv(os.path.join(base, ".env"))
    load_dotenv(os.path.join(base, "..", ".env"))
    _loaded = True


def get_chat_llm(temperature: float = 0.2, model_name: str = "gpt-4-turbo") -> Optional[ChatOpenAI]:
    _ensure_env()
    api_key = os.getenv("OPENAI_API_KEY", "")
    if not api_key or api_key.startswith("your_"):
        return None
    return ChatOpenAI(temperature=temperature, model_name=model_name, openai_api_key=api_key)

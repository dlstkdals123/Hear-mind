import os
import httpx
from typing import Optional


class ProgressReporter:
    def __init__(self, user_id: Optional[str] = None, backend_url: str = "http://localhost:8080"):
        self.user_id = user_id
        self.backend_url = backend_url.rstrip("/")

    def report(self, value: int) -> None:
        if not self.user_id:
            return
        try:
            url = f"{self.backend_url}/internal/progress/{self.user_id}"
            httpx.post(url, params={"value": str(value)}, timeout=5.0)
        except Exception as e:
            print(f"[Progress] Failed to report {value}: {e}")

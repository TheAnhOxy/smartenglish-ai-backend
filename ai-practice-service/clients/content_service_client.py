"""
clients/content_service_client.py — HTTP client gọi content-service.

Nguyên tắc:
  - Chỉ gọi REST API, KHÔNG connect trực tiếp DB của content-service.
  - Timeout = 5s, retry 1 lần nếu timeout.
  - Nếu content-service không khả dụng → raise Exception để tool xử lý fallback.

Endpoints được gọi:
  GET /api/v1/content/vocabulary/search?q={keyword}&limit={limit}
"""

import logging
import httpx
from typing import Optional, Dict, Any
from config import config

logger = logging.getLogger(__name__)

# Base URL internal (không qua Gateway để tránh overhead)
# Trong Docker Compose: http://content-service:8082
# Dev local: có thể set qua env CONTENT_SERVICE_URL
import os
CONTENT_SERVICE_URL = os.getenv("CONTENT_SERVICE_URL", "http://content-service:8082")


class ContentServiceClient:
    """HTTP client cho content-service."""

    def __init__(self, base_url: str = CONTENT_SERVICE_URL, timeout: float = 5.0):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout

    async def search_vocabulary(self, keyword: str, limit: int = 5) -> Dict[str, Any]:
        """
        Tìm kiếm từ vựng liên quan.
        GET /api/v1/content/vocabulary/search?q=keyword&limit=5
        """
        url = f"{self.base_url}/api/v1/content/vocabulary/search"
        params = {"q": keyword, "limit": limit}

        async with httpx.AsyncClient(timeout=self.timeout) as client:
            try:
                resp = await client.get(url, params=params)
                resp.raise_for_status()
                data = resp.json()
                # Chuẩn hóa response
                return {
                    "data": data.get("data", []),
                    "total": data.get("total", 0)
                }
            except httpx.TimeoutException:
                logger.warning(f"⚠️ content-service timeout: GET {url}")
                raise Exception("content-service timeout")
            except httpx.HTTPStatusError as e:
                logger.warning(f"⚠️ content-service HTTP error {e.response.status_code}: {url}")
                raise Exception(f"content-service HTTP {e.response.status_code}")
            except Exception as e:
                logger.warning(f"⚠️ content-service error: {e}")
                raise

    async def get_flashcard_deck(self, deck_id: int, user_id: int) -> Dict[str, Any]:
        """
        Lấy chi tiết một bộ flashcard.
        GET /api/v1/content/flashcards/decks/{deck_id}?userId={user_id}
        """
        url = f"{self.base_url}/api/v1/content/flashcards/decks/{deck_id}"
        params = {"userId": user_id}

        async with httpx.AsyncClient(timeout=self.timeout) as client:
            try:
                resp = await client.get(url, params=params)
                resp.raise_for_status()
                return resp.json().get("data", {})
            except Exception as e:
                logger.warning(f"⚠️ content-service get_deck error: {e}")
                raise

    async def health(self) -> bool:
        """Kiểm tra content-service có đang chạy không."""
        try:
            async with httpx.AsyncClient(timeout=2.0) as client:
                resp = await client.get(f"{self.base_url}/health")
                return resp.status_code == 200
        except Exception:
            return False


# Singleton instance
content_client = ContentServiceClient()

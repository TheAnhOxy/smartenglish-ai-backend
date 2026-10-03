"""
clients/learning_service_client.py — HTTP client gọi learning-service.

Nguyên tắc:
  - Chỉ gọi REST API, KHÔNG connect DB của learning-service.
  - Dùng để lấy: CEFR level, tiến độ học, streak, từ vựng gần đây.
  - Fallback an toàn nếu learning-service không khả dụng.

Endpoints được gọi:
  GET /api/v1/learning/users/{userId}/progress
  GET /api/v1/learning/users/{userId}/vocabulary/recent?limit=20
"""

import logging
import httpx
import os
from typing import Dict, Any

logger = logging.getLogger(__name__)

LEARNING_SERVICE_URL = os.getenv("LEARNING_SERVICE_URL", "http://learning-service:8083")


class LearningServiceClient:
    """HTTP client cho learning-service."""

    def __init__(self, base_url: str = LEARNING_SERVICE_URL, timeout: float = 5.0):
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout

    async def get_user_progress(self, user_id: int) -> Dict[str, Any]:
        """
        Lấy tiến độ học tổng thể của user.
        GET /api/v1/learning/users/{userId}/progress
        """
        url = f"{self.base_url}/api/v1/learning/users/{user_id}/progress"

        async with httpx.AsyncClient(timeout=self.timeout) as client:
            try:
                resp = await client.get(url)
                resp.raise_for_status()
                data = resp.json().get("data", {})
                return {
                    "userId": user_id,
                    "cefrLevel": data.get("cefrLevel", "B1"),
                    "currentTopic": data.get("currentTopic", "General English"),
                    "streakDays": data.get("streakDays", 0),
                    "totalWordsLearned": data.get("totalWordsLearned", 0),
                    "recentVocabulary": data.get("recentVocabulary", [])
                }
            except httpx.TimeoutException:
                logger.warning(f"⚠️ learning-service timeout for userId={user_id}")
                raise Exception("learning-service timeout")
            except httpx.HTTPStatusError as e:
                logger.warning(f"⚠️ learning-service HTTP {e.response.status_code} for userId={user_id}")
                raise Exception(f"learning-service HTTP {e.response.status_code}")
            except Exception as e:
                logger.warning(f"⚠️ learning-service error for userId={user_id}: {e}")
                raise

    async def get_recent_vocabulary(self, user_id: int, limit: int = 20) -> list:
        """
        Lấy từ vựng gần đây người dùng đã học.
        GET /api/v1/learning/users/{userId}/vocabulary/recent?limit=20
        """
        url = f"{self.base_url}/api/v1/learning/users/{user_id}/vocabulary/recent"
        params = {"limit": limit}

        async with httpx.AsyncClient(timeout=self.timeout) as client:
            try:
                resp = await client.get(url, params=params)
                resp.raise_for_status()
                return resp.json().get("data", [])
            except Exception as e:
                logger.warning(f"⚠️ learning-service recent vocab error: {e}")
                return []

    async def record_ai_practice(self, user_id: int, activity_type: str, score: float = None) -> None:
        """
        Ghi nhận hoạt động luyện tập AI vào learning-service (cho gamification).
        POST /api/v1/learning/users/{userId}/activities
        activity_type: "IMAGE_SCAN" | "PRONUNCIATION" | "ROLEPLAY" | "AI_CHAT"
        """
        url = f"{self.base_url}/api/v1/learning/users/{user_id}/activities"
        payload = {"activityType": activity_type, "score": score}

        async with httpx.AsyncClient(timeout=self.timeout) as client:
            try:
                await client.post(url, json=payload)
            except Exception as e:
                # Fire-and-forget — không raise, không block response
                logger.warning(f"⚠️ learning-service record_activity failed (non-critical): {e}")

    async def health(self) -> bool:
        """Kiểm tra learning-service có đang chạy không."""
        try:
            async with httpx.AsyncClient(timeout=2.0) as client:
                resp = await client.get(f"{self.base_url}/health")
                return resp.status_code == 200
        except Exception:
            return False


# Singleton instance
learning_client = LearningServiceClient()

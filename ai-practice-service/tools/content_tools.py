"""
tools/content_tools.py — Tools gọi sang content-service và learning-service.

Không truy cập DB trực tiếp — chỉ gọi REST API qua clients/.
Nếu service không khả dụng, trả về fallback an toàn.
"""

import logging
from typing import Optional

logger = logging.getLogger(__name__)


# ---------------------------------------------------------------------------
# Tool: get_related_flashcards
# ---------------------------------------------------------------------------

GET_FLASHCARDS_SCHEMA = {
    "name": "get_related_flashcards",
    "description": (
        "Lấy các thẻ flashcard liên quan đến từ/chủ đề người dùng đang hỏi từ content-service. "
        "Dùng để gợi ý ôn tập sau khi giải thích từ vựng."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "keyword": {
                "type": "string",
                "description": "Từ khóa hoặc từ vựng cần tìm flashcard liên quan"
            },
            "userId": {
                "type": "integer",
                "description": "SYSTEM-INJECTED — orchestrator tự điền, không để LLM sinh"
            },
            "limit": {
                "type": "integer",
                "default": 5,
                "description": "Số lượng flashcard tối đa cần lấy"
            }
        },
        "required": ["keyword"]
    }
}


async def handle_get_flashcards(keyword: str, userId: int = 1, limit: int = 5) -> dict:
    """Gọi content-service lấy flashcard liên quan."""
    try:
        from clients.content_service_client import content_client
        result = await content_client.search_vocabulary(keyword=keyword, limit=limit)
        return {
            "keyword": keyword,
            "flashcards": result.get("data", []),
            "total": result.get("total", 0)
        }
    except Exception as e:
        logger.warning(f"⚠️ content-service unavailable for keyword '{keyword}': {e}")
        # Fallback an toàn — không crash agent
        return {
            "keyword": keyword,
            "flashcards": [],
            "total": 0,
            "note": "Không thể tải flashcard lúc này"
        }


# ---------------------------------------------------------------------------
# Tool: get_user_learning_context
# ---------------------------------------------------------------------------

GET_USER_CONTEXT_SCHEMA = {
    "name": "get_user_learning_context",
    "description": (
        "SYSTEM-INJECTED — Lấy thông tin học tập của người dùng từ learning-service: "
        "trình độ CEFR hiện tại, chủ đề đang học, từ vựng đã học gần đây. "
        "Dùng để cá nhân hóa câu trả lời của Loxera AI."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "userId": {
                "type": "integer",
                "description": "SYSTEM-INJECTED — orchestrator tự điền, không để LLM sinh"
            }
        },
        "required": ["userId"]
    }
}


async def handle_get_user_context(userId: int) -> dict:
    """Lấy context học tập của user từ learning-service."""
    try:
        from clients.learning_service_client import learning_client
        result = await learning_client.get_user_progress(user_id=userId)
        return result
    except Exception as e:
        logger.warning(f"⚠️ learning-service unavailable for userId={userId}: {e}")
        # Fallback — Loxera vẫn hoạt động với default context
        return {
            "userId": userId,
            "cefrLevel": "B1",
            "currentTopic": "General English",
            "recentVocabulary": [],
            "streakDays": 0,
            "note": "Không thể tải thông tin học tập lúc này"
        }

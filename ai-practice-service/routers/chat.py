"""
routers/chat.py — AI Chatbot (Loxera) router.

Phase 2+ update: Delegate sang ChatAgent (function calling, user context).
API URL và schema giữ nguyên 100% — Mobile không cần sửa.
"""

import logging
from typing import Optional, List, Dict, Any
from fastapi import APIRouter, Query
from pydantic import BaseModel

from agents.chat_agent import chat_agent

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/chat", tags=["AI Chatbot (Loxera)"])


class AiChatRequest(BaseModel):
    message: str
    cefrLevel: Optional[str] = "Intermediate"
    topic: Optional[str] = "Tự do"
    history: Optional[List[Dict[str, Any]]] = []


@router.post("")
async def chat(request: AiChatRequest, userId: int = Query(1)):
    logger.info(f"🤖 [Loxera Chat] userId={userId} message='{request.message[:50]}...'")

    cefr_level = request.cefrLevel or "Intermediate"
    topic = request.topic or "Tự do"

    result = await chat_agent.chat(
        user_message=request.message,
        cefr_level=cefr_level,
        topic=topic,
        history=request.history or [],
        user_id=userId
    )

    return {
        "status": 200,
        "message": "Loxera AI phản hồi thành công" if result["success"] else "Loxera AI tạm thời không khả dụng",
        "data": result
    }

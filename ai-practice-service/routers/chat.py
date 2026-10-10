"""
routers/chat.py — AI Chatbot (Loxera) router.

Phase 2+ update: Delegate sang ChatAgent (function calling, user context).
API URL và schema giữ nguyên 100% — Mobile không cần sửa.
"""

import logging
from typing import Optional, List, Dict, Any
from fastapi import APIRouter, Depends
from pydantic import BaseModel, Field

from agents.chat_agent import chat_agent
from middleware.auth_middleware import CurrentIdentity, get_current_identity

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/chat", tags=["AI Chatbot (Loxera)"])


class AiChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=4000)
    cefrLevel: Optional[str] = Field(default="Intermediate", max_length=32)
    topic: Optional[str] = Field(default="Tự do", max_length=200)
    history: List[Dict[str, Any]] = Field(default_factory=list, max_length=20)


@router.post("")
async def chat(request: AiChatRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    logger.info("[Loxera Chat] userId=%s", identity.user_id)

    cefr_level = request.cefrLevel or "Intermediate"
    topic = request.topic or "Tự do"

    result = await chat_agent.chat(
        user_message=request.message,
        cefr_level=cefr_level,
        topic=topic,
        history=request.history or [],
        user_id=identity.user_id
    )

    return {
        "status": 200,
        "message": "Loxera AI phản hồi thành công" if result["success"] else "Loxera AI tạm thời không khả dụng",
        "data": result
    }

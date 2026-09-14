import logging
from typing import Optional, List, Dict, Any
from fastapi import APIRouter, Query
from pydantic import BaseModel

from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/chat", tags=["AI Chatbot (Loxera)"])

class AiChatRequest(BaseModel):
    message: str
    cefrLevel: Optional[str] = "Intermediate"
    topic: Optional[str] = "Tự do"
    history: Optional[List[Dict[str, Any]]] = []

def build_system_instruction(cefr_level: str, topic: str) -> str:
    return "\n".join([
        "You are \"Loxera AI\", a friendly, highly intelligent, proactive, and natural Personal AI English Tutor.",
        "Your mission is to help Vietnamese learners master English through natural, interactive conversation.",
        f"CURRENT LEARNER LEVEL: {cefr_level}",
        f"CURRENT FOCUS TOPIC: {topic}",
        "",
        "CRITICAL BEHAVIOR RULES:",
        "1. ALWAYS RESPOND DIRECTLY & NATURALLY in English (or Vietnamese when requested).",
        "2. DO NOT REPEAT THE USER'S QUESTION OR PROMPT IN YOUR RESPONSE. Answer directly!",
        "3. If the user asks about a word, explain that exact word with definition, IPA, Vietnamese translation, synonyms, collocations, and example sentences.",
        "4. If the user asks about a grammar topic, explain that topic thoroughly.",
        "5. Always end your response with a friendly, open-ended question to keep the dialogue flowing."
    ])

@router.post("")
def chat(request: AiChatRequest, userId: int = Query(1)):
    logger.info(f"🤖 [AI Chat] userId={userId} message='{request.message}'")

    cefr_level = request.cefrLevel or "Intermediate"
    topic = request.topic or "Tự do"
    system_instruction = build_system_instruction(cefr_level, topic)

    reply = gemini_service.chat(
        user_message=request.message,
        system_instruction=system_instruction,
        history=request.history
    )

    if reply:
        data = {
            "success": True,
            "reply": reply,
            "error": None
        }
        msg = "Loxera AI phản hồi thành công"
    else:
        data = {
            "success": False,
            "reply": "",
            "error": "Không thể kết nối với Loxera AI lúc này. Vui lòng thử lại sau."
        }
        msg = "Loxera AI tạm thời không khả dụng"

    return {
        "status": 200,
        "message": msg,
        "data": data
    }

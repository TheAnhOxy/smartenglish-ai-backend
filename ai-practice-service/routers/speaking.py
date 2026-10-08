"""
routers/speaking.py — Speaking Practice & AI Roleplay router.

Phase 2+ update:
  - /pronunciation/evaluate → delegate sang PronunciationAgent (AI feedback thật)
  - /roleplay/chat → delegate sang RoleplayAgent (grammar correction, Redis quota)
  - /pronunciation/history → endpoint MỚI (Phase 3) — lịch sử chấm điểm

Tất cả API URL cũ và schema giữ nguyên 100% — Mobile không cần sửa.
"""

import logging
import math
from typing import Optional, List, Dict, Any
from fastapi import APIRouter, Query, HTTPException, status
from pydantic import BaseModel

from database import execute_query
from agents.pronunciation_agent import pronunciation_agent
from agents.roleplay_agent import roleplay_agent
import services.redis_service as redis_svc

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/speaking", tags=["Speaking & AI Roleplay Practice"])


class PronunciationEvaluateRequest(BaseModel):
    sessionType: Optional[str] = "SINGLE_WORD"
    targetText: str
    targetIpa: Optional[str] = None
    audioBase64: Optional[str] = None


class RoleplayChatRequest(BaseModel):
    scenarioId: int
    userMessage: str
    userText: Optional[str] = None
    history: Optional[List[Dict[str, Any]]] = []
    isPremium: Optional[bool] = False


# ---------------------------------------------------------------------------
# POST /pronunciation/evaluate — Chấm điểm phát âm (PronunciationAgent)
# ---------------------------------------------------------------------------

@router.post("/pronunciation/evaluate", status_code=status.HTTP_201_CREATED)
async def evaluate_pronunciation(request: PronunciationEvaluateRequest, userId: int = Query(1)):
    logger.info(f"🎙️ [Pronunciation] userId={userId} target='{request.targetText}' type={request.sessionType}")

    result = await pronunciation_agent.evaluate(
        target_text=request.targetText,
        target_ipa=request.targetIpa,
        audio_base64=request.audioBase64,
        session_type=request.sessionType or "SINGLE_WORD",
        user_id=userId
    )

    return {
        "status": 201,
        "message": "Chấm điểm kết quả phát âm thành công",
        "data": result
    }


# ---------------------------------------------------------------------------
# GET /pronunciation/history — Lịch sử phiên chấm điểm (Phase 3 — endpoint MỚI)
# ---------------------------------------------------------------------------

@router.get("/pronunciation/history")
def get_pronunciation_history(
    userId: int = Query(1),
    limit: int = Query(10, ge=1, le=50),
    page: int = Query(0, ge=0)
):
    """Lịch sử các lượt chấm điểm phát âm. Endpoint mới — Mobile implement thêm khi cần."""
    offset = page * limit

    rows = execute_query(
        """
        SELECT id, user_id, target_text, target_ipa, session_type,
               overall_score, accuracy_score, stress_score, intonation_score,
               fluency_score, audio_duration, created_at
        FROM ai_practice.pronunciation_sessions
        WHERE user_id = %s
        ORDER BY created_at DESC
        LIMIT %s OFFSET %s;
        """,
        (userId, limit, offset),
        fetch_all=True
    ) or []

    count_row = execute_query(
        "SELECT COUNT(*) as total FROM ai_practice.pronunciation_sessions WHERE user_id = %s;",
        (userId,),
        fetch_one=True
    )
    total = count_row["total"] if count_row else 0

    sessions = [
        {
            "id": row["id"],
            "userId": row["user_id"],
            "targetText": row["target_text"],
            "targetIpa": row["target_ipa"],
            "sessionType": row["session_type"],
            "overallScore": float(row["overall_score"]) if row["overall_score"] else 0,
            "accuracyScore": float(row["accuracy_score"]) if row["accuracy_score"] else 0,
            "stressScore": float(row["stress_score"]) if row["stress_score"] else 0,
            "intonationScore": float(row["intonation_score"]) if row["intonation_score"] else 0,
            "fluencyScore": float(row["fluency_score"]) if row["fluency_score"] else 0,
            "audioDuration": float(row["audio_duration"]) if row["audio_duration"] else None,
            "createdAt": str(row["created_at"])
        }
        for row in rows
    ]

    return {
        "status": 200,
        "message": "Lấy lịch sử phiên chấm điểm phát âm thành công",
        "data": {
            "content": sessions,
            "page": page,
            "size": limit,
            "totalElements": total,
            "totalPages": math.ceil(total / limit) if total > 0 else 0
        }
    }


# ---------------------------------------------------------------------------
# GET /roleplay/scenarios — Danh sách kịch bản
# ---------------------------------------------------------------------------

@router.get("/roleplay/scenarios")
def get_roleplay_scenarios(cefrLevel: Optional[str] = None):
    query = """
        SELECT *
        FROM ai_practice.roleplay_scenarios
    """
    params = []
    if cefrLevel:
        query += " WHERE cefr_level = %s"
        params.append(cefrLevel)
    query += " ORDER BY id ASC;"

    rows = execute_query(query, tuple(params) if params else None, fetch_all=True) or []

    scenarios = [
        {
            "id": row["id"],
            "titleEn": row.get("title_en") or row.get("ai_persona") or "Untitled Scenario",
            "titleVi": row.get("title_vi") or row.get("title_en") or row.get("ai_persona"),
            "descriptionEn": row.get("description_en") or row.get("system_prompt"),
            "descriptionVi": row.get("description_vi") or row.get("description_en"),
            "aiPersona": row.get("ai_persona"),
            "openingLine": row.get("opening_line"),
            "systemPrompt": row.get("system_prompt"),
            "cefrLevel": row.get("cefr_level"),
            "isPremium": bool(row.get("is_premium", False)),
            "category": row.get("category"),
            "imageUrl": row.get("image_url") or "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=600&auto=format&fit=crop&q=80",
            "partnerName": row.get("partner_name") or row.get("ai_persona"),
            "partnerAvatarUrl": row.get("partner_avatar_url"),
            "partnerRole": row.get("partner_role"),
            "suggestedKeywords": row.get("suggested_keywords") or [],
            "userGuideText": row.get("user_guide_text"),
            "defaultVoice": row.get("default_voice") or "us_harper",
            "defaultSpeed": row.get("default_speed") or "normal",
        }
        for row in rows
    ]

    if not scenarios:
        scenarios = [
            {
                "id": 1, "aiPersona": "Lễ tân khách sạn (Mr. David)",
                "openingLine": "Good afternoon, welcome to Grand Hotel! How can I assist you today?",
                "systemPrompt": "You are a polite hotel receptionist. Help the user check-in.",
                "cefrLevel": "B1", "isPremium": False, "category": "Travel & Hospitality"
            },
            {
                "id": 2, "aiPersona": "Nhà tuyển dụng (Ms. Sarah)",
                "openingLine": "Hello, thank you for coming to this interview. Could you introduce yourself?",
                "systemPrompt": "You are a professional HR interviewer.",
                "cefrLevel": "B2", "isPremium": True, "category": "Career & Professional"
            }
        ]

    return {
        "status": 200,
        "message": "Lấy danh sách kịch bản AI Roleplay thành công",
        "data": scenarios
    }


# ---------------------------------------------------------------------------
# POST /roleplay/chat — Một lượt hội thoại (RoleplayAgent)
# ---------------------------------------------------------------------------

@router.post("/roleplay/chat")
async def chat_roleplay_turn(request: RoleplayChatRequest, userId: int = Query(1)):
    logger.info(f"🎭 [Roleplay] scenarioId={request.scenarioId} userId={userId}")

    try:
        result = await roleplay_agent.chat_turn(
            scenario_id=request.scenarioId,
            user_message=request.userMessage,
            user_id=userId,
            is_premium=bool(request.isPremium),
            history=request.history or [],
            user_text=request.userText
        )
        return {"status": 200, "message": "Phản hồi hội thoại AI Roleplay thành công", "data": result}

    except ValueError as e:
        # Quota exceeded
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(e))
    except Exception as e:
        logger.error(f"❌ RoleplayAgent error: {e}")
        raise HTTPException(status_code=500, detail="Lỗi hệ thống AI, vui lòng thử lại.")


# ---------------------------------------------------------------------------
# GET /roleplay/quota — Hạn mức chat hôm nay
# ---------------------------------------------------------------------------

@router.get("/roleplay/quota")
async def get_roleplay_quota(userId: int = Query(1), isPremium: bool = Query(False)):
    used = await redis_svc.get_daily_chats(userId)
    limit = 9999 if isPremium else 20
    remaining = 9999 if isPremium else max(0, limit - used)

    return {
        "status": 200,
        "message": "Lấy thông tin hạn mức luyện nói thành công",
        "data": {
            "userId": userId,
            "dailyLimit": limit,
            "usedDailyChats": used,
            "remainingDailyChats": remaining,
            "isPremium": isPremium
        }
    }

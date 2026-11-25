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
from fastapi import APIRouter, Depends, Query, HTTPException, status
from pydantic import BaseModel, Field

from database import execute_query
import base64
import binascii

from agents.chat_agent import chat_agent
from agents.pronunciation_agent import PronunciationError, pronunciation_agent
from agents.roleplay_agent import roleplay_agent
import services.redis_service as redis_svc
from middleware.auth_middleware import CurrentIdentity, get_current_identity

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/speaking", tags=["Speaking & AI Roleplay Practice"])


class PronunciationEvaluateRequest(BaseModel):
    sessionType: Optional[str] = Field(default="SINGLE_WORD", max_length=32)
    targetText: str = Field(min_length=1, max_length=2000)
    targetIpa: Optional[str] = Field(default=None, max_length=4000)
    audioBase64: Optional[str] = Field(default=None, max_length=5_000_000)
    audioMimeType: Optional[str] = Field(default="audio/mp4", max_length=40)


class TranscribeRequest(BaseModel):
    audioBase64: str = Field(min_length=100, max_length=5_000_000)
    audioMimeType: Optional[str] = Field(default="audio/mp4", max_length=40)


class RoleplayChatRequest(BaseModel):
    scenarioId: int = Field(gt=0)
    userMessage: Optional[str] = Field(default=None, max_length=4000)
    userText: Optional[str] = Field(default=None, max_length=4000)
    history: List[Dict[str, Any]] = Field(default_factory=list, max_length=20)
    learnerLevel: Optional[str] = Field(default=None, pattern="^(A1|A2|B1|B2|C1|C2)$")


# ---------------------------------------------------------------------------
# POST /pronunciation/evaluate — Chấm điểm phát âm (PronunciationAgent)
# ---------------------------------------------------------------------------

@router.post("/pronunciation/evaluate", status_code=status.HTTP_201_CREATED)
async def evaluate_pronunciation(request: PronunciationEvaluateRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    logger.info("[Pronunciation] userId=%s type=%s", identity.user_id, request.sessionType)

    try:
        result = await pronunciation_agent.evaluate(
            target_text=request.targetText,
            target_ipa=request.targetIpa,
            audio_base64=request.audioBase64,
            session_type=request.sessionType or "SINGLE_WORD",
            user_id=identity.user_id,
            audio_mime_type=request.audioMimeType or "audio/mp4",
        )
    except PronunciationError as error:
        raise HTTPException(status_code=error.status, detail=str(error))

    return {
        "status": 201,
        "message": "Chấm điểm kết quả phát âm thành công",
        "data": result
    }


# ---------------------------------------------------------------------------
# POST /transcribe — Giọng nói → chữ cho micro ở Hội thoại AI (iOS/Android không có Web Speech API)
# ---------------------------------------------------------------------------

@router.post("/transcribe")
async def transcribe_speech(request: TranscribeRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    try:
        audio = base64.b64decode(request.audioBase64.split(",", 1)[-1], validate=False)
    except (binascii.Error, ValueError):
        raise HTTPException(status_code=422, detail="Bản ghi âm bị lỗi. Hãy ghi âm lại.")
    if len(audio) > 3_000_000:
        raise HTTPException(status_code=422, detail="Bản ghi âm quá dài. Hãy nói ngắn gọn hơn.")
    mime = request.audioMimeType or "audio/mp4"
    if mime in ("audio/m4a", "audio/x-m4a"):
        mime = "audio/mp4"
    transcript, ai_failed = await chat_agent.transcribe_audio_detailed(audio, mime, timeout_seconds=25)
    if ai_failed:
        raise HTTPException(status_code=503, detail="AI nhận dạng giọng nói đang quá tải. Hãy thử lại sau ít phút.")
    if not transcript:
        raise HTTPException(status_code=422, detail="Không nghe rõ giọng nói. Hãy nói to và rõ hơn.")
    logger.info("[Transcribe] userId=%s chars=%s", identity.user_id, len(transcript))
    return {"status": 200, "message": "OK", "data": {"transcript": transcript}}


# ---------------------------------------------------------------------------
# GET /pronunciation/history — Lịch sử phiên chấm điểm (Phase 3 — endpoint MỚI)
# ---------------------------------------------------------------------------

@router.get("/pronunciation/history")
def get_pronunciation_history(
    identity: CurrentIdentity = Depends(get_current_identity),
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
        (identity.user_id, limit, offset),
        fetch_all=True
    ) or []

    count_row = execute_query(
        "SELECT COUNT(*) as total FROM ai_practice.pronunciation_sessions WHERE user_id = %s;",
        (identity.user_id,),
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
def get_roleplay_scenarios(
    cefrLevel: Optional[str] = Query(default=None, pattern="^(A1|A2|B1|B2|C1|C2)$"),
    identity: CurrentIdentity = Depends(get_current_identity),
):
    query = """
        SELECT *
        FROM ai_practice.roleplay_scenarios
        WHERE deleted_at IS NULL
    """
    params = []
    if cefrLevel:
        query += " AND cefr_level = %s"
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

    return {
        "status": 200,
        "message": "Lấy danh sách kịch bản AI Roleplay thành công",
        "data": scenarios
    }


# ---------------------------------------------------------------------------
# POST /roleplay/chat — Một lượt hội thoại (RoleplayAgent)
# ---------------------------------------------------------------------------

@router.post("/roleplay/chat")
async def chat_roleplay_turn(request: RoleplayChatRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    logger.info("[Roleplay] scenarioId=%s userId=%s", request.scenarioId, identity.user_id)
    if not (request.userMessage or request.userText or "").strip():
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Chưa nghe rõ, hãy nói lại.")

    try:
        result = await roleplay_agent.chat_turn(
            scenario_id=request.scenarioId,
            user_message=request.userMessage or request.userText or "",
            user_id=identity.user_id,
            is_premium=identity.is_premium,
            history=request.history or [],
            user_text=request.userText,
            learner_level=request.learnerLevel,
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
async def get_roleplay_quota(identity: CurrentIdentity = Depends(get_current_identity)):
    used = await redis_svc.get_daily_chats(identity.user_id)
    limit = 9999 if identity.is_premium else 20
    remaining = 9999 if identity.is_premium else max(0, limit - used)

    return {
        "status": 200,
        "message": "Lấy thông tin hạn mức luyện nói thành công",
        "data": {
            "userId": identity.user_id,
            "dailyLimit": limit,
            "usedDailyChats": used,
            "remainingDailyChats": remaining,
            "isPremium": identity.is_premium
        }
    }

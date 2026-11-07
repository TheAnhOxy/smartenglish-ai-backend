"""Unified tutor API. Plan and identity come only from the verified JWT."""
import asyncio
import base64
import binascii
import logging
from typing import Optional, List, Literal
from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field, model_validator
from agents.chat_agent import chat_agent
from middleware.auth_middleware import CurrentIdentity, get_current_identity
from services import redis_service

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/ai-practice/chat", tags=["AI Chatbot (Loxera)"])
FREE_DAILY_LIMIT = 15


class ChatHistoryTurn(BaseModel):
    role: Literal["user", "model", "assistant"]
    content: str = Field(min_length=1, max_length=4000)


class AiChatRequest(BaseModel):
    message: str = Field(default="", max_length=4000)
    cefrLevel: Optional[str] = Field(default="Intermediate", max_length=32)
    history: List[ChatHistoryTurn] = Field(default_factory=list, max_length=20)

    audioBase64: Optional[str] = Field(default=None, max_length=2_800_000)
    audioMimeType: Literal["audio/webm", "audio/mp4", "audio/m4a", "audio/wav", "audio/ogg"] = "audio/webm"

    @model_validator(mode="after")
    def validate_input(self):
        self.message = self.message.strip()
        if not self.message and not self.audioBase64:
            raise ValueError("Tin nhắn hoặc ghi âm không được để trống")
        if self.audioBase64:
            try:
                audio = base64.b64decode(self.audioBase64, validate=True)
                if not audio or len(audio) > 2_000_000:
                    raise ValueError("Bản ghi âm vượt quá giới hạn 2 MB")
            except (ValueError, binascii.Error):
                raise ValueError("Bản ghi âm không hợp lệ hoặc vượt quá 2 MB")
        return self



async def _quota_data(identity: CurrentIdentity) -> dict:
    used = 0 if identity.is_premium else await redis_service.get_daily_chat_messages(identity.user_id)
    return {"quota_used": used,
            "quota_limit": None if identity.is_premium else FREE_DAILY_LIMIT,
            "quota_exceeded": not identity.is_premium and used >= FREE_DAILY_LIMIT,
            "is_premium": identity.is_premium}


@router.get("/quota")
async def get_chat_quota(identity: CurrentIdentity = Depends(get_current_identity)):
    try:
        return {"status": 200, "message": "OK", "data": await _quota_data(identity)}
    except Exception:
        raise HTTPException(503, "Không thể kiểm tra lượt chat. Vui lòng thử lại.")


@router.post("")
async def chat(request: AiChatRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    reservation = None
    used = 0
    if not identity.is_premium:
        try:
            reservation, used = await redis_service.reserve_daily_chat_message(identity.user_id, FREE_DAILY_LIMIT)
        except Exception:
            raise HTTPException(503, "Không thể kiểm tra lượt chat. Vui lòng thử lại.")
        if reservation is None:
            return {"status": 200, "message": "Quota exceeded", "data": {
                "success": True,
                "reply": f"Bạn đã dùng hết {FREE_DAILY_LIMIT} tin nhắn miễn phí hôm nay 🌙\nNâng cấp gói để học không giới hạn → [Xem gói] hoặc quay lại vào ngày mai nhé!",
                "error": None, "quota_exceeded": True, "quota_used": used,
                "quota_limit": None if identity.is_premium else FREE_DAILY_LIMIT,
                    "is_premium": identity.is_premium}}
    succeeded = False
    try:
        transcript = request.message
        if request.audioBase64:
            transcript = await chat_agent.transcribe_audio(
                base64.b64decode(request.audioBase64), request.audioMimeType)
        if transcript:
            result = await chat_agent.chat(
                user_message=transcript, cefr_level=request.cefrLevel or "Intermediate",
                history=[turn.model_dump() for turn in request.history[-6:]],
                user_id=identity.user_id, is_premium=identity.is_premium)
        else:
            result = {"success": False, "reply": "Chưa nhận được giọng nói. Hãy ghi âm lại hoặc nhập câu hỏi.",
                      "error": "Không thể nhận dạng giọng nói"}
        if request.audioBase64:
            result = {**result, "transcript": transcript or ""}
        succeeded = bool(result.get("success") and result.get("reply"))
    finally:
        if reservation and not succeeded:
            # Shield cleanup if a disconnected client cancels its request.
            await asyncio.shield(redis_service.refund_daily_chat_message(reservation))
    # A successful 15th reply is a normal answer; quota_exceeded denotes a blocked call.
    try:
        metadata = await _quota_data(identity)
    except Exception:
        logger.warning("Quota refresh failed after chat; returning last known usage")
        metadata = {"quota_used": max(0, used - (0 if succeeded else 1)),
                    "quota_limit": None if identity.is_premium else FREE_DAILY_LIMIT,
                    "is_premium": identity.is_premium}
    metadata["quota_exceeded"] = False
    result = {**result, **metadata}
    return {"status": 200, "message": "OK" if succeeded else "Loxera AI tạm thời không khả dụng",
            "data": result}

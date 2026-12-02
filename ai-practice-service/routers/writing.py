"""Writing Checker: chấm bài viết bằng pipeline lai (LanguageTool + LLM + ERRANT + đặc trưng) — xem assessment/writing_pipeline.py."""
import asyncio
import logging
import uuid
from typing import Literal

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field, field_validator

from middleware.auth_middleware import CurrentIdentity, get_current_identity
from assessment import learner_errors, writing_pipeline
from assessment.settings import param
from services import redis_service

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/ai-practice/writing", tags=["AI Writing Checker"])

FREE_DAILY_LIMIT = 3

WritingType = Literal["essay", "email", "ielts_task1", "ielts_task2"]

TYPE_GUIDE = {
    "essay": "a short essay (200-300 words)",
    "email": "a business email (check formal/informal register)",
    "ielts_task1": "an IELTS Academic Writing Task 1 report describing a chart, table or process",
    "ielts_task2": "an IELTS Writing Task 2 opinion/discussion essay",
}

class WritingAnalyzeRequest(BaseModel):
    text: str = Field(min_length=1, max_length=5000)
    writingType: WritingType = "essay"

    @field_validator("text")
    @classmethod
    def validate_text(cls, value: str) -> str:
        value = value.strip()
        min_words = param("writing.min_words")
        if len(value.split()) < min_words:
            raise ValueError(f"Bài viết cần tối thiểu {min_words} từ để chấm")
        return value


@router.post("/analyze")
async def analyze_writing(request: WritingAnalyzeRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    reservation = None
    if not identity.is_premium:
        try:
            reservation, used = await redis_service.reserve_daily_writing_check(identity.user_id, FREE_DAILY_LIMIT)
        except Exception:
            raise HTTPException(503, "Không thể kiểm tra lượt chấm bài. Vui lòng thử lại.")
        if reservation is None:
            raise HTTPException(429, f"Bạn đã dùng hết {FREE_DAILY_LIMIT} lượt chấm bài miễn phí hôm nay. Nâng cấp gói để chấm không giới hạn.")

    succeeded = False
    try:
        result = await writing_pipeline.analyze(request.text, request.writingType, TYPE_GUIDE[request.writingType])
        if result is None:
            raise HTTPException(503, "AI chưa chấm được bài viết. Vui lòng thử lại.")
        succeeded = True
    finally:
        if reservation and not succeeded:
            await asyncio.shield(redis_service.refund_daily_chat_message(reservation))

    analysis_id = f"writing-{uuid.uuid4().hex[:16]}"
    await learner_errors.record(identity.user_id, "WRITING", analysis_id, [
        {"code": e["error_code"], "label_vi": e["category_vi"], "original": e["original"], "suggestion": e["suggestion"]}
        for e in result["errors"]
    ])
    quota_used = None if identity.is_premium else await redis_service.get_daily_writing_checks(identity.user_id)
    return {"status": 200, "message": "OK", "data": {
        **result,
        "analysis_id": analysis_id,
        "writing_type": request.writingType,
        "quota_used": quota_used,
        "quota_limit": None if identity.is_premium else FREE_DAILY_LIMIT,
    }}

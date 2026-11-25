"""Writing Checker: chấm bài viết tiếng Anh bằng Gemini, trả danh sách lỗi có vị trí, điểm theo tiêu chí và bản viết lại."""
import asyncio
import logging
import re
from typing import Literal, Optional

from fastapi import APIRouter, Depends, HTTPException
from pydantic import BaseModel, Field, field_validator

from middleware.auth_middleware import CurrentIdentity, get_current_identity
from services import redis_service
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/ai-practice/writing", tags=["AI Writing Checker"])

FREE_DAILY_LIMIT = 3
MAX_ERRORS = 30
ERROR_TYPES = {"spelling", "grammar", "word_choice"}

WritingType = Literal["essay", "email", "ielts_task1", "ielts_task2"]

TYPE_GUIDE = {
    "essay": "a short essay (200-300 words)",
    "email": "a business email (check formal/informal register)",
    "ielts_task1": "an IELTS Academic Writing Task 1 report describing a chart, table or process",
    "ielts_task2": "an IELTS Writing Task 2 opinion/discussion essay",
}

SYSTEM_PROMPT = """You are an experienced English writing examiner for Vietnamese learners.
Return ONLY a JSON object with this exact shape:
{
  "errors": [
    {"type": "spelling|grammar|word_choice",
     "original": "<exact substring copied from the learner's text>",
     "suggestion": "<corrected replacement for that substring>",
     "explanation_vi": "<short explanation in Vietnamese>",
     "severity": "minor|major"}
  ],
  "scores": {"task_achievement": 0-9, "coherence_cohesion": 0-9, "lexical_resource": 0-9, "grammatical_range": 0-9},
  "rewritten_text": "<the full text rewritten in natural, correct English, keeping the learner's ideas>",
  "summary_vi": "<2-3 sentences of overall feedback in Vietnamese>",
  "criteria_comments_vi": {"task_achievement": "<1 sentence>", "coherence_cohesion": "<1 sentence>", "lexical_resource": "<1 sentence>", "grammatical_range": "<1 sentence>"},
  "strengths_vi": ["<what the learner did well, Vietnamese>"],
  "improvements_vi": ["<concrete next step, Vietnamese>"]
}
Rules: "original" must appear verbatim in the learner's text and be as short as possible (a word or phrase).
Scores use IELTS bands in steps of 0.5. Do not invent errors; if the text is correct return an empty errors list.
Mark like a teacher: "major" for errors that change meaning or break basic grammar (tense, agreement, word order, wrong word),
"minor" for small slips (articles, prepositions, punctuation, awkward but understandable wording).
Give 1-3 strengths and 2-3 improvements."""


class WritingAnalyzeRequest(BaseModel):
    text: str = Field(min_length=1, max_length=5000)
    writingType: WritingType = "essay"

    @field_validator("text")
    @classmethod
    def validate_text(cls, value: str) -> str:
        value = value.strip()
        if len(value.split()) < 20:
            raise ValueError("Bài viết cần tối thiểu 20 từ để chấm")
        return value


def _band(value) -> float:
    try:
        num = float(value)
    except (TypeError, ValueError):
        return 0.0
    return max(0.0, min(9.0, round(num * 2) / 2))


def normalize_analysis(raw: dict, text: str) -> Optional[dict]:
    """Kiểm tra và chuẩn hoá kết quả Gemini: chỉ giữ lỗi có 'original' xuất hiện thật trong bài, gắn vị trí ký tự."""
    if not isinstance(raw, dict):
        return None
    errors = []
    used_ranges = []
    for item in (raw.get("errors") or [])[:MAX_ERRORS * 2]:
        if not isinstance(item, dict):
            continue
        original = str(item.get("original") or "").strip()
        suggestion = str(item.get("suggestion") or "").strip()
        if not original or not suggestion or original == suggestion:
            continue
        # Tìm vị trí đầu tiên chưa bị lỗi khác chiếm (bài có thể lặp cùng một cụm)
        start = -1
        for match in re.finditer(re.escape(original), text):
            if all(match.end() <= a or match.start() >= b for a, b in used_ranges):
                start = match.start()
                break
        if start < 0:
            continue
        end = start + len(original)
        used_ranges.append((start, end))
        err_type = str(item.get("type") or "grammar").lower()
        errors.append({
            "error_id": f"err-{len(errors) + 1}",
            "type": err_type if err_type in ERROR_TYPES else "grammar",
            "position_start": start,
            "position_end": end,
            "original": original,
            "suggestion": suggestion,
            "explanation_vi": str(item.get("explanation_vi") or "").strip(),
            "severity": "major" if str(item.get("severity")).lower() == "major" else "minor",
            "is_accepted": False,
        })
        if len(errors) >= MAX_ERRORS:
            break

    scores = raw.get("scores") if isinstance(raw.get("scores"), dict) else {}
    scoring = {k: _band(scores.get(k)) for k in ("task_achievement", "coherence_cohesion", "lexical_resource", "grammatical_range")}
    overall = round(sum(scoring.values()) / 4 * 2) / 2
    rewritten = str(raw.get("rewritten_text") or "").strip()
    if not rewritten:
        return None
    errors.sort(key=lambda e: e["position_start"])
    comments = raw.get("criteria_comments_vi") if isinstance(raw.get("criteria_comments_vi"), dict) else {}

    def _texts(value, limit=3):
        return [str(x).strip() for x in (value if isinstance(value, list) else []) if str(x).strip()][:limit]

    return {
        "errors": errors,
        "scoring_detail": scoring,
        "overall_band": overall,
        "rewritten_text": rewritten,
        "summary_vi": str(raw.get("summary_vi") or "").strip(),
        "criteria_comments_vi": {k: str(comments.get(k) or "").strip()[:300] for k in scoring},
        "strengths_vi": _texts(raw.get("strengths_vi")),
        "improvements_vi": _texts(raw.get("improvements_vi")),
    }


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
        prompt = f"Writing type: {TYPE_GUIDE[request.writingType]}.\nLearner's text:\n\"\"\"\n{request.text}\n\"\"\""
        raw = await asyncio.to_thread(gemini_service.generate_json, prompt, SYSTEM_PROMPT)
        result = normalize_analysis(raw, request.text) if raw else None
        if result is None:
            raise HTTPException(503, "AI chưa chấm được bài viết. Vui lòng thử lại.")
        succeeded = True
    finally:
        if reservation and not succeeded:
            await asyncio.shield(redis_service.refund_daily_chat_message(reservation))

    quota_used = None if identity.is_premium else await redis_service.get_daily_writing_checks(identity.user_id)
    return {"status": 200, "message": "OK", "data": {
        **result,
        "writing_type": request.writingType,
        "quota_used": quota_used,
        "quota_limit": None if identity.is_premium else FREE_DAILY_LIMIT,
    }}

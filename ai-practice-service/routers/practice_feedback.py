"""
routers/practice_feedback.py — Nhận xét AI sau mỗi buổi luyện tập và bản tổng quan cho tab Đánh giá.

POST /ai-practice/feedback/session  → AI chấm 1 buổi luyện (nghe/nói/đọc/viết/hội thoại/quiz), lưu lại
GET  /ai-practice/feedback/recent   → các nhận xét gần đây của học viên
GET  /ai-practice/feedback/overview → tổng hợp theo kỹ năng + nhận xét tổng quan (cache theo số buổi)
"""

import asyncio
import json
import logging
from typing import Any, List, Literal, Optional

from fastapi import APIRouter, Depends, HTTPException, Query
from pydantic import BaseModel, Field

from database import execute_query
from middleware.auth_middleware import CurrentIdentity, get_current_identity
from services import redis_service
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/feedback", tags=["Practice Feedback"])

Skill = Literal["LISTENING", "READING", "WRITING", "SPEAKING", "ROLEPLAY", "GRAMMAR", "VOCABULARY", "QUIZ"]

SKILL_LABEL = {
    "LISTENING": "Nghe hiểu", "READING": "Đọc hiểu", "WRITING": "Viết", "SPEAKING": "Phát âm & Nói",
    "ROLEPLAY": "Hội thoại", "GRAMMAR": "Ngữ pháp", "VOCABULARY": "Từ vựng", "QUIZ": "Quiz từ vựng",
}

# Học viên miễn phí: tối đa 15 lượt AI nhận xét mỗi ngày; Premium không giới hạn.
FREE_DAILY_FEEDBACK_LIMIT = 15

SESSION_SYSTEM_PROMPT = (
    "You are an expert English teacher for Vietnamese learners. You receive a summary of ONE practice "
    "session (skill, score, mistakes, transcript or answers). Evaluate it and reply ONLY with JSON:\n"
    "{\n"
    '  "overall_score": 0-100 integer,\n'
    '  "summary_vi": "1-2 câu nhận xét chung bằng tiếng Việt",\n'
    '  "vocabulary": {"score": 0-100 or null, "comment_vi": "...", "words_to_review": ["word", ...max 6]},\n'
    '  "pronunciation": {"score": 0-100 or null, "comment_vi": "..."},\n'
    '  "speaking": {"score": 0-100 or null, "comment_vi": "..."},\n'
    '  "grammar": {"score": 0-100 or null, "comment_vi": "..."},\n'
    '  "strengths_vi": ["...", max 3],\n'
    '  "improvements_vi": ["...", max 3],\n'
    '  "advice_vi": ["lời khuyên cụ thể, làm được ngay", exactly 3]\n'
    "}\n"
    "Use null for a dimension the session gives no evidence about (e.g. pronunciation in a reading test). "
    "Base every comment on the evidence; never invent mistakes. Write all *_vi fields in Vietnamese."
)

OVERVIEW_SYSTEM_PROMPT = (
    "You are an English learning coach. You receive per-skill statistics and recent AI feedback of ONE "
    "Vietnamese learner. Reply ONLY with JSON: "
    '{"summary_vi": "2-3 câu tổng quan", "focus_vi": ["ưu tiên luyện tập", max 3], '
    '"plan_vi": ["việc nên làm trong tuần tới", exactly 3]}. Write in Vietnamese, be specific and encouraging.'
)


class SessionFeedbackRequest(BaseModel):
    skill: Skill
    title: str = Field(default="", max_length=200)
    score: Optional[float] = Field(default=None, ge=0, le=100)
    cefrLevel: Optional[str] = Field(default=None, max_length=5)
    sourceId: Optional[str] = Field(default=None, max_length=80)
    details: str = Field(min_length=10, max_length=8000)


# ---------------------------------------------------------------------------
# Chuẩn hoá kết quả AI (hàm thuần, có test)
# ---------------------------------------------------------------------------

def _clamp_score(value: Any) -> Optional[int]:
    if value is None or isinstance(value, bool):
        return None
    try:
        return max(0, min(100, int(round(float(value)))))
    except (TypeError, ValueError):
        return None


def _text(value: Any, limit: int = 600) -> str:
    return str(value or "").strip()[:limit]


def _text_list(value: Any, limit: int, item_limit: int = 240) -> List[str]:
    if not isinstance(value, list):
        return []
    items = [_text(v, item_limit) for v in value if isinstance(v, (str, int, float))]
    return [v for v in items if v][:limit]


def _dimension(raw: Any, with_words: bool = False) -> Optional[dict]:
    if not isinstance(raw, dict):
        return None
    score = _clamp_score(raw.get("score"))
    comment = _text(raw.get("comment_vi"))
    if score is None and not comment:
        return None
    dim = {"score": score, "comment_vi": comment}
    if with_words:
        dim["words_to_review"] = _text_list(raw.get("words_to_review"), 6, 60)
    return dim


def normalize_session_feedback(raw: Any, fallback_score: Optional[float]) -> Optional[dict]:
    """Ép kết quả AI về đúng schema; thiếu nhận xét chung hoặc lời khuyên thì coi như hỏng."""
    if not isinstance(raw, dict):
        return None
    summary = _text(raw.get("summary_vi"))
    advice = _text_list(raw.get("advice_vi"), 3)
    if not summary or not advice:
        return None
    overall = _clamp_score(raw.get("overall_score"))
    if overall is None:
        overall = _clamp_score(fallback_score)
    return {
        "overall_score": overall,
        "summary_vi": summary,
        "vocabulary": _dimension(raw.get("vocabulary"), with_words=True),
        "pronunciation": _dimension(raw.get("pronunciation")),
        "speaking": _dimension(raw.get("speaking")),
        "grammar": _dimension(raw.get("grammar")),
        "strengths_vi": _text_list(raw.get("strengths_vi"), 3),
        "improvements_vi": _text_list(raw.get("improvements_vi"), 3),
        "advice_vi": advice,
    }


def aggregate_skills(rows: List[dict]) -> List[dict]:
    """Gộp các buổi luyện theo kỹ năng: số buổi, điểm trung bình, lời khuyên mới nhất."""
    by_skill: dict = {}
    for row in rows:  # rows đã sắp mới nhất trước
        skill = row["skill"]
        entry = by_skill.setdefault(skill, {
            "skill": skill, "label": SKILL_LABEL.get(skill, skill), "sessions": 0,
            "_scores": [], "last_practiced_at": row.get("created_at"),
            "latest_advice_vi": (row.get("feedback") or {}).get("advice_vi", [])[:1],
        })
        entry["sessions"] += 1
        score = _clamp_score(row.get("overall_score"))
        if score is not None:
            entry["_scores"].append(score)
    result = []
    for entry in by_skill.values():
        scores = entry.pop("_scores")
        entry["average_score"] = round(sum(scores) / len(scores)) if scores else None
        result.append(entry)
    result.sort(key=lambda e: e["sessions"], reverse=True)
    return result


# ---------------------------------------------------------------------------
# Lưu trữ
# ---------------------------------------------------------------------------

_SCHEMA_READY = False


def ensure_schema() -> None:
    """Tạo bảng nếu chưa có (service không dùng migration)."""
    global _SCHEMA_READY
    if _SCHEMA_READY:
        return
    execute_query("""
        CREATE TABLE IF NOT EXISTS ai_practice.practice_feedback (
            id BIGSERIAL PRIMARY KEY,
            user_id BIGINT NOT NULL,
            skill VARCHAR(20) NOT NULL,
            title VARCHAR(200),
            source_id VARCHAR(80),
            input_score NUMERIC(5,2),
            overall_score SMALLINT,
            feedback JSONB NOT NULL,
            created_at TIMESTAMPTZ NOT NULL DEFAULT now()
        )
    """)
    execute_query("""
        CREATE INDEX IF NOT EXISTS idx_practice_feedback_user_created
        ON ai_practice.practice_feedback (user_id, created_at DESC)
    """)
    _SCHEMA_READY = True


def _row_to_item(row: dict) -> dict:
    created = row.get("created_at")
    return {
        "id": row["id"],
        "skill": row["skill"],
        "skillLabel": SKILL_LABEL.get(row["skill"], row["skill"]),
        "title": row.get("title") or "",
        "overallScore": row.get("overall_score"),
        "createdAt": created.isoformat() if hasattr(created, "isoformat") else created,
        "feedback": row.get("feedback") or {},
    }


# ---------------------------------------------------------------------------
# API
# ---------------------------------------------------------------------------

@router.post("/session")
async def create_session_feedback(request: SessionFeedbackRequest,
                                  identity: CurrentIdentity = Depends(get_current_identity)):
    reservation = None
    if not identity.is_premium:
        try:
            reservation, _ = await redis_service.reserve_daily_feedback(identity.user_id, FREE_DAILY_FEEDBACK_LIMIT)
        except Exception:
            raise HTTPException(503, "Không thể kiểm tra lượt nhận xét. Vui lòng thử lại.")
        if reservation is None:
            raise HTTPException(429, f"Bạn đã dùng hết {FREE_DAILY_FEEDBACK_LIMIT} lượt AI nhận xét miễn phí hôm nay. "
                                     "Nâng cấp Premium để được nhận xét không giới hạn.")

    succeeded = False
    try:
        prompt = (
            f"Skill: {request.skill} ({SKILL_LABEL[request.skill]})\n"
            f"Session: {request.title or 'practice'}\n"
            f"Learner CEFR level: {request.cefrLevel or 'unknown'}\n"
            f"Score (0-100): {request.score if request.score is not None else 'n/a'}\n"
            f"Session details:\n\"\"\"\n{request.details}\n\"\"\""
        )
        raw = await asyncio.to_thread(gemini_service.generate_json, prompt, SESSION_SYSTEM_PROMPT, 2048)
        feedback = normalize_session_feedback(raw, request.score)
        if feedback is None:
            raise HTTPException(503, "AI chưa nhận xét được buổi luyện này. Vui lòng thử lại.")
        ensure_schema()
        row = await asyncio.to_thread(
            execute_query,
            """INSERT INTO ai_practice.practice_feedback
               (user_id, skill, title, source_id, input_score, overall_score, feedback)
               VALUES (%s, %s, %s, %s, %s, %s, %s::jsonb)
               RETURNING id, skill, title, overall_score, feedback, created_at""",
            (identity.user_id, request.skill, request.title, request.sourceId, request.score,
             feedback["overall_score"], json.dumps(feedback, ensure_ascii=False)),
            True,
        )
        succeeded = True
    finally:
        if reservation and not succeeded:
            await asyncio.shield(redis_service.refund_daily_chat_message(reservation))

    return {"status": 201, "message": "Đã nhận xét buổi luyện tập", "data": _row_to_item(row)}


@router.get("/recent")
async def recent_feedback(limit: int = Query(default=10, ge=1, le=50),
                          identity: CurrentIdentity = Depends(get_current_identity)):
    ensure_schema()
    rows = await asyncio.to_thread(
        execute_query,
        """SELECT id, skill, title, overall_score, feedback, created_at
           FROM ai_practice.practice_feedback WHERE user_id = %s
           ORDER BY created_at DESC LIMIT %s""",
        (identity.user_id, limit), False, True,
    )
    return {"status": 200, "message": "OK", "data": [_row_to_item(r) for r in rows or []]}


@router.get("/overview")
async def feedback_overview(identity: CurrentIdentity = Depends(get_current_identity)):
    ensure_schema()
    rows = await asyncio.to_thread(
        execute_query,
        """SELECT id, skill, title, overall_score, feedback, created_at
           FROM ai_practice.practice_feedback WHERE user_id = %s
           ORDER BY created_at DESC LIMIT 60""",
        (identity.user_id,), False, True,
    ) or []
    skills = aggregate_skills(rows)
    for entry in skills:
        last = entry.get("last_practiced_at")
        entry["last_practiced_at"] = last.isoformat() if hasattr(last, "isoformat") else last

    coach = None
    if rows:
        # Nhận xét tổng quan chỉ tạo lại khi có buổi luyện mới (khoá cache theo id buổi mới nhất)
        cache_key = f"feedback:overview:{identity.user_id}:{rows[0]['id']}"
        coach = await redis_service.get_json(cache_key)
        if coach is None:
            digest = {
                "skills": [{k: e[k] for k in ("label", "sessions", "average_score")} for e in skills],
                "recent": [{
                    "skill": SKILL_LABEL.get(r["skill"], r["skill"]),
                    "score": r.get("overall_score"),
                    "improvements": (r.get("feedback") or {}).get("improvements_vi", []),
                } for r in rows[:8]],
            }
            raw = await asyncio.to_thread(
                gemini_service.generate_json, json.dumps(digest, ensure_ascii=False), OVERVIEW_SYSTEM_PROMPT, 1024)
            if isinstance(raw, dict) and _text(raw.get("summary_vi")):
                coach = {
                    "summary_vi": _text(raw.get("summary_vi")),
                    "focus_vi": _text_list(raw.get("focus_vi"), 3),
                    "plan_vi": _text_list(raw.get("plan_vi"), 3),
                }
                await redis_service.set_json(cache_key, coach, 7 * 24 * 3600)

    return {"status": 200, "message": "OK", "data": {
        "totalSessions": len(rows),
        "skills": skills,
        "coach": coach,
        "recent": [_row_to_item(r) for r in rows[:5]],
    }}

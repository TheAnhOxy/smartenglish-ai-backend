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

from agents import coach_agent
from assessment import comprehension, learner_errors, learner_model
from assessment.settings import param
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
    "When a measured subskill breakdown is given, explain the wrong answers by subskill (cause + evidence from the question) "
    "and base advice on the weakest subskill. "
    "Base every comment on the evidence; never invent mistakes. Write all *_vi fields in Vietnamese."
)

COMPREHENSION_SKILLS = {"LISTENING", "READING"}


class ItemResult(BaseModel):
    """Kết quả một câu hỏi (Nghe/Đọc) để chẩn đoán kỹ năng con và cập nhật năng lực Elo/Rasch."""
    itemId: str = Field(min_length=1, max_length=60)
    part: Optional[str] = Field(default=None, max_length=20)
    question: Optional[str] = Field(default=None, max_length=500)
    correct: Optional[bool] = None  # None = bỏ trống
    cefrLevel: Optional[str] = Field(default=None, max_length=5)


class SessionFeedbackRequest(BaseModel):
    skill: Skill
    title: str = Field(default="", max_length=200)
    score: Optional[float] = Field(default=None, ge=0, le=100)
    cefrLevel: Optional[str] = Field(default=None, max_length=5)
    sourceId: Optional[str] = Field(default=None, max_length=80)
    details: str = Field(min_length=10, max_length=8000)
    items: Optional[List[ItemResult]] = Field(default=None, max_length=250)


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


def apply_measured_score(feedback: dict, measured: Optional[float]) -> dict:
    """Điểm đo được (đúng/sai trắc nghiệm, điểm phát âm, band viết quy đổi) luôn thắng điểm LLM tự cho.

    LLM chỉ chấm điểm tổng khi buổi luyện không có điểm đo (vd. hội thoại tự do) — chấm theo rubric."""
    measured_score = _clamp_score(measured)
    if measured_score is not None:
        feedback["llm_overall_score"] = feedback.get("overall_score")
        feedback["overall_score"] = measured_score
        feedback["score_source"] = "measured"
    else:
        feedback["score_source"] = "llm_rubric"
    return feedback


def subskill_breakdown(items: List[dict]) -> List[dict]:
    """Thống kê đúng/sai theo kỹ năng con (phân loại bằng luật), chưa đụng tới CSDL."""
    skipped_wrong = param("comprehension.skipped_counts_as_wrong")
    stats: dict = {}
    for it in items:
        if it.get("correct") is None and not skipped_wrong:
            continue
        sub, _ = comprehension.classify(it.get("question"), it.get("part"))
        s = stats.setdefault(sub, {"subskill": sub, "label_vi": comprehension.label(sub), "correct": 0, "total": 0})
        s["total"] += 1
        s["correct"] += int(bool(it.get("correct")))
    out = [{**s, "accuracy": round(100 * s["correct"] / s["total"])} for s in stats.values()]
    return sorted(out, key=lambda s: s["accuracy"])


def dedupe_rows(rows: List[dict]) -> List[dict]:
    """Giữ bản mới nhất cho mỗi (kỹ năng, sourceId); dòng không có sourceId giữ nguyên. rows: mới nhất trước."""
    seen = set()
    out = []
    for row in rows:
        source = row.get("source_id")
        if source:
            key = (row.get("skill"), source)
            if key in seen:
                continue
            seen.add(key)
        out.append(row)
    return out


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
    # Cùng một bài (cùng sourceId) đã được nhận xét: trả lại kết quả cũ, không gọi AI, không lưu thêm dòng trùng
    if request.sourceId:
        ensure_schema()
        existing = await asyncio.to_thread(
            execute_query,
            """SELECT id, skill, title, overall_score, feedback, created_at
               FROM ai_practice.practice_feedback
               WHERE user_id = %s AND skill = %s AND source_id = %s
               ORDER BY created_at DESC LIMIT 1""",
            (identity.user_id, request.skill, request.sourceId),
            True,
        )
        if existing:
            return {"status": 200, "message": "Buổi luyện này đã được nhận xét", "data": _row_to_item(existing)}

    reservation = None
    if not identity.is_premium:
        try:
            reservation, _ = await redis_service.reserve_daily_feedback(identity.user_id, FREE_DAILY_FEEDBACK_LIMIT)
        except Exception:
            raise HTTPException(503, "Không thể kiểm tra lượt nhận xét. Vui lòng thử lại.")
        if reservation is None:
            raise HTTPException(429, f"Bạn đã dùng hết {FREE_DAILY_FEEDBACK_LIMIT} lượt AI nhận xét miễn phí hôm nay. "
                                     "Nâng cấp Premium để được nhận xét không giới hạn.")

    items = [i.model_dump() for i in request.items or []]
    subskills = subskill_breakdown(items) if request.skill in COMPREHENSION_SKILLS and items else []

    succeeded = False
    try:
        evidence = ""
        if subskills:
            evidence = "Measured subskill breakdown (rule-based tagging): " + json.dumps(
                [{k: s[k] for k in ("label_vi", "correct", "total")} for s in subskills], ensure_ascii=False) + "\n"
        prompt = (
            f"Skill: {request.skill} ({SKILL_LABEL[request.skill]})\n"
            f"Session: {request.title or 'practice'}\n"
            f"Learner CEFR level: {request.cefrLevel or 'unknown'}\n"
            f"Score (0-100): {request.score if request.score is not None else 'n/a'}\n"
            f"{evidence}"
            f"Session details:\n\"\"\"\n{request.details}\n\"\"\""
        )
        raw = await asyncio.to_thread(gemini_service.generate_json, prompt, SESSION_SYSTEM_PROMPT, 2048)
        feedback = normalize_session_feedback(raw, request.score)
        if feedback is None:
            raise HTTPException(503, "AI chưa nhận xét được buổi luyện này. Vui lòng thử lại.")
        apply_measured_score(feedback, request.score)
        if subskills:
            feedback["subskills"] = subskills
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

    # Chỉ cập nhật năng lực Elo / kho lỗi SAU khi lưu thành công → thử lại sau lỗi AI không bị đếm hai lần
    if subskills and row:
        comp = await comprehension.process(identity.user_id, request.skill, items, request.cefrLevel)
        if comp:
            feedback["subskills"] = comp["subskills"]
            feedback["ability"] = comp["overall"]
            try:
                await asyncio.to_thread(
                    execute_query, "UPDATE ai_practice.practice_feedback SET feedback = %s::jsonb WHERE id = %s",
                    (json.dumps(feedback, ensure_ascii=False), row["id"]))
                row = {**row, "feedback": feedback}
            except Exception as error:
                logger.warning("feedback ability update failed: %s", type(error).__name__)
        await learner_errors.record(identity.user_id, request.skill, request.sourceId, [
            {"code": f"SUB:{t['subskill']}", "label_vi": comprehension.label(t["subskill"]),
             "original": next((i.get("question") or "" for i in items if str(i["itemId"]) == t["itemId"]), "")}
            for t in (comp["items"] if comp else []) if not t["correct"]
        ])

    return {"status": 201, "message": "Đã nhận xét buổi luyện tập", "data": _row_to_item(row)}


@router.get("/recent")
async def recent_feedback(limit: int = Query(default=10, ge=1, le=50),
                          identity: CurrentIdentity = Depends(get_current_identity)):
    ensure_schema()
    rows = await asyncio.to_thread(
        execute_query,
        """SELECT id, skill, title, source_id, overall_score, feedback, created_at
           FROM ai_practice.practice_feedback WHERE user_id = %s
           ORDER BY created_at DESC LIMIT %s""",
        (identity.user_id, limit * 3), False, True,
    )
    return {"status": 200, "message": "OK", "data": [_row_to_item(r) for r in dedupe_rows(rows or [])[:limit]]}


@router.get("/overview")
async def feedback_overview(identity: CurrentIdentity = Depends(get_current_identity)):
    ensure_schema()
    rows = await asyncio.to_thread(
        execute_query,
        """SELECT id, skill, title, source_id, overall_score, feedback, created_at
           FROM ai_practice.practice_feedback WHERE user_id = %s
           ORDER BY created_at DESC LIMIT 120""",
        (identity.user_id,), False, True,
    ) or []
    # Bỏ bản trùng của cùng một bài (dữ liệu cũ trước khi chặn lưu trùng) → điểm trung bình không bị lệch
    rows = dedupe_rows(rows)[:param("learner_model.history_limit")]
    skills = aggregate_skills(rows)
    enrich_skills(skills, rows)
    for entry in skills:
        last = entry.get("last_practiced_at")
        entry["last_practiced_at"] = last.isoformat() if hasattr(last, "isoformat") else last

    top_errors, abilities = await asyncio.gather(
        learner_errors.top_errors(identity.user_id, param("learner_model.top_errors_days"), param("learner_model.top_errors_limit")),
        comprehension.abilities(identity.user_id),
    )

    coach = None
    if rows:
        # Nhận xét tổng quan chỉ tạo lại khi có buổi luyện mới (khoá cache theo id buổi mới nhất)
        cache_key = f"feedback:coach:v2:{identity.user_id}:{rows[0]['id']}"
        coach = await redis_service.get_json(cache_key)
        if coach is None:
            snapshot = coach_snapshot(skills, rows, top_errors, abilities)
            coach = await coach_agent.coach(snapshot)
            if coach.get("method", {}).get("kind") == "agent":
                await redis_service.set_json(cache_key, coach, 7 * 24 * 3600)

    return {"status": 200, "message": "OK", "data": {
        "totalSessions": len(rows),
        "skills": skills,
        "coach": coach,
        "recent": [_row_to_item(r) for r in rows[:5]],
        "topErrors": top_errors,
        "abilities": abilities,
        "method": learner_model.method_description(),
    }}


def enrich_skills(skills: List[dict], rows: List[dict]) -> List[dict]:
    """Gắn mô hình người học (EWMA, CI, xu hướng, độ tin cậy) vào từng kỹ năng. rows: mới nhất trước."""
    for entry in skills:
        points = [{"score": r.get("overall_score"), "created_at": r.get("created_at")}
                  for r in reversed(rows) if r["skill"] == entry["skill"]]
        entry.update(learner_model.skill_model(points))
        entry["trend_direction"] = entry["trend"]["direction"]
        entry["slope_per_week"] = entry["trend"]["slope_per_week"]
    return skills


def coach_snapshot(skills: List[dict], rows: List[dict], top_errors: List[dict], abilities: dict) -> dict:
    """Dữ liệu (đã tính bằng thuật toán) mà các công cụ của Coach Agent được phép đọc."""
    return {
        "skills": [{
            "skill": e["skill"], "label": e["label"], "sessions": e["sessions"],
            "ewma_score": e.get("ewma_score"), "ci95": e.get("ci95"), "confidence": e.get("confidence"),
            "trend": {k: e["trend"][k] for k in ("direction", "slope_per_week")} if e.get("trend") else None,
        } for e in skills],
        "top_errors": [{k: e[k] for k in ("skill", "code", "label_vi", "count")} for e in top_errors],
        "abilities": {s: [{k: r[k] for k in ("subskill", "label_vi", "ability", "cefr", "attempts")} for r in rs]
                      for s, rs in abilities.items()},
        "recent": [{
            "skill": SKILL_LABEL.get(r["skill"], r["skill"]), "score": r.get("overall_score"),
            "improvements": (r.get("feedback") or {}).get("improvements_vi", [])[:2],
        } for r in rows[:8]],
    }

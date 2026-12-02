"""
assessment/learner_errors.py — Kho lỗi có cấu trúc của người học (mọi kỹ năng).

Mỗi lỗi lưu một mã chuẩn để đếm/gộp bằng SQL thay vì so chuỗi nhận xét của LLM:
  WRITING  : mã ERRANT, vd. R:VERB:TENSE, M:DET
  SPEAKING : mã lỗi phát âm, vd. PH:TH_STOPPING, WORD:WORD_MISSING
  LISTENING/READING : kỹ năng con trả lời sai, vd. SUB:INFERENCE
"""

import asyncio
import logging
from typing import Dict, List, Optional

from database import execute_query

logger = logging.getLogger(__name__)

_READY = False


def ensure_schema() -> None:
    global _READY
    if _READY:
        return
    execute_query("""
        CREATE TABLE IF NOT EXISTS ai_practice.learner_errors (
            id BIGSERIAL PRIMARY KEY,
            user_id BIGINT NOT NULL,
            skill VARCHAR(20) NOT NULL,
            error_code VARCHAR(60) NOT NULL,
            label_vi VARCHAR(200),
            original TEXT,
            suggestion TEXT,
            source_id VARCHAR(80),
            created_at TIMESTAMPTZ NOT NULL DEFAULT now()
        )
    """)
    execute_query("""
        CREATE INDEX IF NOT EXISTS idx_learner_errors_user_created
        ON ai_practice.learner_errors (user_id, created_at DESC)
    """)
    _READY = True


def _insert_many(user_id: int, skill: str, source_id: Optional[str], items: List[Dict]) -> None:
    ensure_schema()
    if source_id:  # chấm lại cùng một bài → thay lỗi cũ, không đếm trùng
        execute_query("DELETE FROM ai_practice.learner_errors WHERE user_id = %s AND skill = %s AND source_id = %s",
                      (user_id, skill, source_id))
    for it in items:
        execute_query(
            """INSERT INTO ai_practice.learner_errors (user_id, skill, error_code, label_vi, original, suggestion, source_id)
               VALUES (%s, %s, %s, %s, %s, %s, %s)""",
            (user_id, skill, str(it["code"])[:60], str(it.get("label_vi") or "")[:200],
             str(it.get("original") or "")[:500], str(it.get("suggestion") or "")[:500], source_id),
        )


async def record(user_id: int, skill: str, source_id: Optional[str], items: List[Dict]) -> None:
    """Ghi lỗi; lỗi DB không làm hỏng kết quả chấm trả cho học viên."""
    if not items:
        return
    try:
        await asyncio.to_thread(_insert_many, user_id, skill, source_id, items)
    except Exception as error:
        logger.warning("learner_errors insert failed: %s", type(error).__name__)


def top_errors_sync(user_id: int, days: int, limit: int, skill: Optional[str] = None) -> List[Dict]:
    ensure_schema()
    params: tuple = (user_id, days)
    skill_sql = ""
    if skill:
        skill_sql = " AND skill = %s"
        params += (skill,)
    rows = execute_query(
        f"""SELECT skill, error_code, MAX(label_vi) AS label_vi, COUNT(*) AS count,
                   MAX(created_at) AS last_seen,
                   (ARRAY_AGG(original ORDER BY created_at DESC))[1] AS example_original,
                   (ARRAY_AGG(suggestion ORDER BY created_at DESC))[1] AS example_suggestion
            FROM ai_practice.learner_errors
            WHERE user_id = %s AND created_at >= now() - make_interval(days => %s){skill_sql}
            GROUP BY skill, error_code
            ORDER BY count DESC, last_seen DESC
            LIMIT %s""",
        params + (limit,), False, True,
    ) or []
    out = []
    for r in rows:
        last = r.get("last_seen")
        out.append({
            "skill": r["skill"], "code": r["error_code"], "label_vi": r.get("label_vi") or r["error_code"],
            "count": int(r["count"]),
            "last_seen": last.isoformat() if hasattr(last, "isoformat") else last,
            "example": {"original": r.get("example_original") or "", "suggestion": r.get("example_suggestion") or ""},
        })
    return out


async def top_errors(user_id: int, days: int, limit: int, skill: Optional[str] = None) -> List[Dict]:
    try:
        return await asyncio.to_thread(top_errors_sync, user_id, days, limit, skill)
    except Exception as error:
        logger.warning("learner_errors query failed: %s", type(error).__name__)
        return []

"""
assessment/comprehension.py — Chẩn đoán Nghe/Đọc: kỹ năng con + ước lượng năng lực bằng Elo/Rasch.

1. Phân loại kỹ năng con của từng câu hỏi bằng luật (data/comprehension_subskills.json):
   luật từ khoá trên câu hỏi (vd. "most likely" → Suy luận) → nếu không khớp, mặc định theo Part TOEIC.
   Tất định và giải thích được: mỗi câu đi kèm lý do (luật nào khớp).
2. Mô hình Rasch (IRT 1 tham số): P(đúng) = 1 / (1 + e^-(θ − b)), θ = năng lực người học, b = độ khó câu.
3. Cập nhật trực tuyến kiểu Elo sau mỗi câu: θ ← θ + K_u (x − P), b ← b − K_i (x − P), x ∈ {0, 1};
   K giảm dần theo số lượt (ước lượng ổn định dần). b khởi tạo theo cấp CEFR của đề.
   So với % đúng thô: làm đúng câu khó được cộng nhiều hơn câu dễ → năng lực so sánh được giữa các đề.
4. Hiển thị: năng lực 0–100 = 100 × P(đúng một câu có độ khó tham chiếu), quy đổi CEFR theo ngưỡng θ.
"""

import asyncio
import logging
import math
import re
from typing import Dict, List, Optional, Tuple

from assessment.settings import load_data, param
from database import execute_query

logger = logging.getLogger(__name__)

OVERALL = "ALL"


# ---------------------------------------------------------------------------
# 1. Kỹ năng con
# ---------------------------------------------------------------------------

def classify(question: Optional[str], part: Optional[str]) -> Tuple[str, str]:
    """(mã kỹ năng con, lý do)."""
    data = load_data("comprehension_subskills.json")
    part = (part or "").upper()
    if part not in data["parts_without_keyword_rules"]:
        q = (question or "").lower()
        for rule in data["keyword_rules"]:
            for pattern in rule["patterns"]:
                if q and re.search(pattern, q):
                    return rule["subskill"], f"khớp luật '{pattern}'"
    if part in data["part_defaults"]:
        return data["part_defaults"][part], f"mặc định của {part}"
    return data["fallback"], "không khớp luật nào"


def label(subskill: str) -> str:
    return load_data("comprehension_subskills.json")["labels_vi"].get(subskill, subskill)


# ---------------------------------------------------------------------------
# 2–3. Rasch + cập nhật Elo (hàm thuần, có test)
# ---------------------------------------------------------------------------

def p_correct(theta: float, b: float) -> float:
    return 1.0 / (1.0 + math.exp(-(theta - b)))


def k_factor(base: float, minimum: float, decay: float, attempts: int) -> float:
    return max(minimum, base / (1 + attempts / decay))


def elo_update(theta: float, theta_n: int, b: float, b_n: int, correct: bool) -> Tuple[float, float, float]:
    """Trả (θ mới, b mới, P dự đoán trước khi cập nhật)."""
    p = p_correct(theta, b)
    x = 1.0 if correct else 0.0
    k_u = k_factor(param("comprehension.learner_k_base"), param("comprehension.learner_k_min"),
                   param("comprehension.learner_k_decay_attempts"), theta_n)
    k_i = k_factor(param("comprehension.item_k_base"), param("comprehension.item_k_min"),
                   param("comprehension.item_k_decay_attempts"), b_n)
    return theta + k_u * (x - p), b - k_i * (x - p), p


def ability_score(theta: float) -> int:
    return round(100 * p_correct(theta, param("comprehension.reference_difficulty")))


def cefr_of(theta: float) -> str:
    for row in param("comprehension.cefr_cutoffs"):
        if theta <= row["max_theta"]:
            return row["cefr"]
    return param("comprehension.cefr_cutoffs")[-1]["cefr"]


def initial_difficulty(cefr: Optional[str]) -> float:
    table = param("comprehension.initial_item_difficulty_by_cefr")
    return float(table.get((cefr or "").upper()[:2], 0.0))


def run_session(items: List[Dict], abilities: Dict[str, Tuple[float, int]], difficulties: Dict[str, Tuple[float, int]],
                cefr: Optional[str]) -> Dict:
    """Mô phỏng/áp dụng một buổi làm bài.

    items: [{itemId, part, question, correct (True/False/None)}]
    abilities: {subskill: (θ, số lượt)} hiện có (gồm "ALL"); difficulties: {itemId: (b, số lượt)}.
    Trả về trạng thái mới + thống kê kỹ năng con."""
    skipped_wrong = param("comprehension.skipped_counts_as_wrong")
    init_theta = param("comprehension.initial_ability")
    abil = dict(abilities)
    diff = dict(difficulties)
    stats: Dict[str, Dict] = {}
    tagged = []
    for it in items:
        correct = it.get("correct")
        if correct is None and not skipped_wrong:
            continue
        correct = bool(correct)
        sub, reason = classify(it.get("question"), it.get("part"))
        item_id = str(it["itemId"])
        b, b_n = diff.get(item_id, (initial_difficulty(it.get("cefrLevel") or cefr), 0))
        # Độ khó cập nhật theo năng lực TỔNG trước câu này (ổn định hơn năng lực từng kỹ năng con)
        theta_all, n_all = abil.get(OVERALL, (init_theta, 0))
        _, new_b, p = elo_update(theta_all, n_all, b, b_n, correct)
        for key in (sub, OVERALL):
            theta, n = abil.get(key, (init_theta, 0))
            new_theta, _, _ = elo_update(theta, n, b, b_n, correct)
            abil[key] = (new_theta, n + 1)
        diff[item_id] = (new_b, b_n + 1)
        s = stats.setdefault(sub, {"subskill": sub, "label_vi": label(sub), "correct": 0, "total": 0, "expected": 0.0})
        s["total"] += 1
        s["correct"] += int(correct)
        s["expected"] += p
        tagged.append({"itemId": item_id, "subskill": sub, "reason": reason, "correct": correct,
                       "p_expected": round(p, 3), "difficulty": round(b, 3)})
    breakdown = []
    for s in stats.values():
        theta, n = abil[s["subskill"]]
        breakdown.append({**s, "accuracy": round(100 * s["correct"] / s["total"]), "expected": round(s["expected"], 2),
                          "ability": ability_score(theta), "theta": round(theta, 3), "attempts": n})
    breakdown.sort(key=lambda s: s["accuracy"])
    theta_all, n_all = abil.get(OVERALL, (init_theta, 0))
    return {"abilities": abil, "difficulties": diff, "subskills": breakdown, "items": tagged,
            "overall": {"theta": round(theta_all, 3), "ability": ability_score(theta_all), "cefr": cefr_of(theta_all),
                        "attempts": n_all}}


# ---------------------------------------------------------------------------
# Lưu trữ
# ---------------------------------------------------------------------------

_READY = False


def ensure_schema() -> None:
    global _READY
    if _READY:
        return
    execute_query("""
        CREATE TABLE IF NOT EXISTS ai_practice.item_difficulty (
            item_id VARCHAR(80) PRIMARY KEY,
            skill VARCHAR(20) NOT NULL,
            subskill VARCHAR(40),
            difficulty DOUBLE PRECISION NOT NULL,
            attempts INT NOT NULL DEFAULT 0,
            updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
        )
    """)
    execute_query("""
        CREATE TABLE IF NOT EXISTS ai_practice.learner_ability (
            user_id BIGINT NOT NULL,
            skill VARCHAR(20) NOT NULL,
            subskill VARCHAR(40) NOT NULL,
            theta DOUBLE PRECISION NOT NULL,
            attempts INT NOT NULL DEFAULT 0,
            updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
            PRIMARY KEY (user_id, skill, subskill)
        )
    """)
    _READY = True


def _item_key(skill: str, item_id: str) -> str:
    return f"{skill}:{item_id}"[:80]


def _process_sync(user_id: int, skill: str, items: List[Dict], cefr: Optional[str]) -> Dict:
    ensure_schema()
    rows = execute_query("SELECT subskill, theta, attempts FROM ai_practice.learner_ability WHERE user_id = %s AND skill = %s",
                         (user_id, skill), False, True) or []
    abilities = {r["subskill"]: (float(r["theta"]), int(r["attempts"])) for r in rows}
    keys = [_item_key(skill, str(it["itemId"])) for it in items]
    diff_rows = execute_query("SELECT item_id, difficulty, attempts FROM ai_practice.item_difficulty WHERE item_id = ANY(%s)",
                              (keys,), False, True) or [] if keys else []
    difficulties = {r["item_id"].split(":", 1)[1]: (float(r["difficulty"]), int(r["attempts"])) for r in diff_rows}
    result = run_session(items, abilities, difficulties, cefr)
    for sub, (theta, n) in result["abilities"].items():
        execute_query(
            """INSERT INTO ai_practice.learner_ability (user_id, skill, subskill, theta, attempts, updated_at)
               VALUES (%s, %s, %s, %s, %s, now())
               ON CONFLICT (user_id, skill, subskill) DO UPDATE SET theta = EXCLUDED.theta,
                   attempts = EXCLUDED.attempts, updated_at = now()""",
            (user_id, skill, sub, theta, n))
    tagged = {t["itemId"]: t["subskill"] for t in result["items"]}
    for item_id, (b, n) in result["difficulties"].items():
        execute_query(
            """INSERT INTO ai_practice.item_difficulty (item_id, skill, subskill, difficulty, attempts, updated_at)
               VALUES (%s, %s, %s, %s, %s, now())
               ON CONFLICT (item_id) DO UPDATE SET difficulty = EXCLUDED.difficulty,
                   attempts = EXCLUDED.attempts, subskill = EXCLUDED.subskill, updated_at = now()""",
            (_item_key(skill, item_id), skill, tagged.get(item_id), b, n))
    return result


async def process(user_id: int, skill: str, items: List[Dict], cefr: Optional[str]) -> Optional[Dict]:
    try:
        return await asyncio.to_thread(_process_sync, user_id, skill, items, cefr)
    except Exception as error:
        logger.warning("comprehension processing failed: %s", type(error).__name__)
        return None


def abilities_sync(user_id: int) -> Dict[str, List[Dict]]:
    ensure_schema()
    rows = execute_query(
        "SELECT skill, subskill, theta, attempts FROM ai_practice.learner_ability WHERE user_id = %s ORDER BY skill, theta",
        (user_id,), False, True) or []
    out: Dict[str, List[Dict]] = {}
    for r in rows:
        theta = float(r["theta"])
        out.setdefault(r["skill"], []).append({
            "subskill": r["subskill"], "label_vi": "Tổng" if r["subskill"] == OVERALL else label(r["subskill"]),
            "theta": round(theta, 3), "ability": ability_score(theta), "cefr": cefr_of(theta), "attempts": int(r["attempts"]),
        })
    return out


async def abilities(user_id: int) -> Dict[str, List[Dict]]:
    try:
        return await asyncio.to_thread(abilities_sync, user_id)
    except Exception as error:
        logger.warning("ability query failed: %s", type(error).__name__)
        return {}

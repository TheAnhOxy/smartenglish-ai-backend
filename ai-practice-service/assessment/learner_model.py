"""
assessment/learner_model.py — Mô hình người học cho tab Đánh giá (thống kê, không dùng LLM).

- Mức hiện tại: EWMA (trung bình trượt hàm mũ) s_t = α·x_t + (1−α)·s_{t−1}: buổi gần đây nặng ký hơn,
  phản ánh tiến bộ nhanh hơn trung bình cộng nhưng vẫn ít nhiễu hơn "điểm buổi gần nhất".
- Độ bất định: khoảng tin cậy 95% của trung bình = ± z·s/√n (s = độ lệch chuẩn mẫu).
- Xu hướng: hồi quy tuyến tính bình phương tối thiểu điểm theo thời gian → hệ số góc (điểm/tuần) và
  thống kê t của hệ số góc; chỉ kết luận "tăng/giảm" khi |t| vượt ngưỡng và độ dốc đủ lớn.
- Độ tin cậy đánh giá: dựa trên số buổi và độ rộng khoảng tin cậy.
"""

import math
import statistics
from datetime import datetime
from typing import Dict, List, Optional

from assessment.settings import param


def ewma(scores: List[float], alpha: Optional[float] = None) -> Optional[float]:
    """scores theo thứ tự cũ → mới."""
    if not scores:
        return None
    a = alpha if alpha is not None else param("learner_model.ewma_alpha")
    level = scores[0]
    for x in scores[1:]:
        level = a * x + (1 - a) * level
    return round(level, 1)


def ci95(scores: List[float]) -> Optional[float]:
    if len(scores) < 2:
        return None
    return round(param("learner_model.ci_z") * statistics.stdev(scores) / math.sqrt(len(scores)), 1)


def _days(ts) -> Optional[float]:
    if ts is None:
        return None
    if isinstance(ts, str):
        try:
            ts = datetime.fromisoformat(ts.replace("Z", "+00:00"))
        except ValueError:
            return None
    return ts.timestamp() / 86400.0


def trend(points: List[Dict]) -> Dict:
    """points: [{score, created_at}] cũ → mới. Trả hệ số góc điểm/tuần, t, nhãn up/down/stable/None."""
    xs, ys = [], []
    for p in points:
        d = _days(p.get("created_at"))
        if d is not None and p.get("score") is not None:
            xs.append(d)
            ys.append(float(p["score"]))
    n = len(xs)
    if n < param("learner_model.trend_min_points"):
        return {"slope_per_week": None, "t_stat": None, "direction": None, "points": n}
    # Trục x: chỉ số buổi nếu các buổi cùng thời điểm (tránh chia 0), còn lại theo ngày
    if max(xs) - min(xs) < 1e-6:
        xs = list(range(n))
        unit = 1.0
    else:
        unit = 7.0
    mx, my = statistics.mean(xs), statistics.mean(ys)
    sxx = sum((x - mx) ** 2 for x in xs)
    slope = sum((x - mx) * (y - my) for x, y in zip(xs, ys)) / sxx
    resid = [y - (my + slope * (x - mx)) for x, y in zip(xs, ys)]
    dof = n - 2
    se = math.sqrt(sum(r * r for r in resid) / dof / sxx) if dof > 0 and sxx > 0 else 0.0
    t = slope / se if se > 0 else (math.inf if slope else 0.0)
    per_week = slope * unit
    significant = abs(t) >= param("learner_model.trend_t_threshold") and \
        abs(per_week) >= param("learner_model.trend_flat_points_per_week")
    direction = ("up" if per_week > 0 else "down") if significant else "stable"
    return {"slope_per_week": round(per_week, 2), "t_stat": None if math.isinf(t) else round(t, 2),
            "direction": direction, "points": n}


def confidence(n: int, ci: Optional[float]) -> str:
    if n >= param("learner_model.confidence_high_min_sessions") and ci is not None \
            and ci <= param("learner_model.confidence_high_max_ci"):
        return "high"
    if n >= param("learner_model.confidence_medium_min_sessions"):
        return "medium"
    return "low"


def band(score: Optional[float]) -> str:
    if score is None:
        return "none"
    for row in param("learner_model.band_cutoffs"):
        if score >= row["min"]:
            return row["band"]
    return param("learner_model.band_cutoffs")[-1]["band"]


def skill_model(points: List[Dict]) -> Dict:
    """points: các buổi của một kỹ năng, cũ → mới, mỗi buổi {score, created_at}."""
    scores = [float(p["score"]) for p in points if p.get("score") is not None]
    level = ewma(scores)
    ci = ci95(scores)
    tr = trend(points)
    return {
        "ewma_score": level,
        "mean_score": round(statistics.mean(scores), 1) if scores else None,
        "ci95": ci,
        "trend": tr,
        "confidence": confidence(len(scores), ci),
        "band": band(level),
        "scored_sessions": len(scores),
    }


def method_description() -> Dict:
    return {
        "level_vi": f"Mức hiện tại = EWMA với α = {param('learner_model.ewma_alpha')} (buổi mới nặng ký hơn).",
        "ci_vi": f"Khoảng tin cậy 95% = ± {param('learner_model.ci_z')} × độ lệch chuẩn / √số buổi.",
        "trend_vi": (f"Xu hướng = hệ số góc hồi quy tuyến tính (điểm/tuần); chỉ kết luận tăng/giảm khi |t| ≥ "
                     f"{param('learner_model.trend_t_threshold')} và |độ dốc| ≥ {param('learner_model.trend_flat_points_per_week')} điểm/tuần."),
        "ability_vi": "Nghe/Đọc: năng lực θ theo mô hình Rasch cập nhật kiểu Elo sau từng câu, quy ra 0–100 và CEFR.",
    }

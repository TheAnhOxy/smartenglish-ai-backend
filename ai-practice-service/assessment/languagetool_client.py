"""
assessment/languagetool_client.py — Lớp kiểm tra ngữ pháp/chính tả dựa trên luật (rule-based) bằng LanguageTool.

LanguageTool là hệ mã nguồn mở với hàng nghìn luật viết tay cho tiếng Anh. Ưu điểm: tất định, không ảo giác.
Nhược điểm: chỉ bắt được lỗi có luật mô tả (vd. bắt "He go" nhưng không bắt "yesterday ... buy").
Chạy self-host trong Docker (LANGUAGETOOL_URL). Chưa cấu hình hoặc lỗi → trả None, pipeline vẫn chạy
với LLM + ERRANT và ghi rõ trong phần "phương pháp" là lớp luật không khả dụng.
"""

import logging
from typing import Dict, List, Optional

import httpx

from assessment.settings import load_data, param
from config import config

logger = logging.getLogger(__name__)


def enabled() -> bool:
    return bool(config.LANGUAGETOOL_URL)


def _filter(matches: List[dict]) -> List[Dict]:
    ignored_cats = set(param("writing.languagetool.ignored_categories", []))
    ignored_rules = set(param("writing.languagetool.ignored_rules", []))
    cat_map = load_data("errant_labels_vi.json")["languagetool_categories"]
    out = []
    for m in matches:
        rule = m.get("rule") or {}
        cat = (rule.get("category") or {}).get("id", "")
        if cat in ignored_cats or rule.get("id") in ignored_rules:
            continue
        reps = [r.get("value") for r in (m.get("replacements") or []) if r.get("value") is not None]
        out.append({
            "offset": int(m.get("offset", 0)),
            "length": int(m.get("length", 0)),
            "rule_id": rule.get("id", ""),
            "category": cat,
            "errant_category": cat_map.get(cat, "UNK"),
            "message": m.get("message", ""),
            "replacements": reps[:3],
        })
    return out


async def check(text: str) -> Optional[List[Dict]]:
    """Trả danh sách lỗi theo luật (đã lọc lỗi trình bày), hoặc None nếu LanguageTool không khả dụng."""
    if not enabled():
        return None
    try:
        async with httpx.AsyncClient(timeout=param("writing.languagetool.timeout_seconds")) as client:
            resp = await client.post(
                config.LANGUAGETOOL_URL.rstrip("/") + "/v2/check",
                data={"language": param("writing.languagetool.language"), "text": text},
            )
            resp.raise_for_status()
            return _filter(resp.json().get("matches") or [])
    except Exception as error:
        logger.warning("LanguageTool unavailable: %s", type(error).__name__)
        return None

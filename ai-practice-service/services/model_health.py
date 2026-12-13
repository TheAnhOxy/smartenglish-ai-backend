"""
services/model_health.py — Bỏ qua tạm thời các model Gemini đang hỏng.

Đo thực tế trên prod: model hết quota free (429) hoặc bị Google gỡ (404) vẫn được thử ở MỌI request,
tốn thời gian tới mức model còn sống không kịp chạy. Ghi nhớ lỗi trong tiến trình và tạm bỏ qua.
"""

import time
from typing import Iterable, List

# 429 hết quota: thử lại sau 15 phút; 404 model không còn: bỏ qua 24 giờ;
# 503/504 quá tải tạm thời: bỏ qua 1 phút để lượt sau không mất 10-20s chờ model đang nghẽn
# 401/402 (key mobile: key sai / hết tiền): bỏ qua 10 phút → lùi ngay về Google AI Studio
_COOLDOWN_SECONDS = {429: 15 * 60, 404: 24 * 60 * 60, 503: 60, 504: 60, 401: 10 * 60, 402: 10 * 60}
_cooldown_until: dict = {}


def error_code(error: BaseException) -> int:
    code = getattr(error, "code", None) or getattr(error, "status_code", None)
    try:
        return int(code)
    except (TypeError, ValueError):
        return 0


def report_failure(model: str, error: BaseException) -> None:
    seconds = _COOLDOWN_SECONDS.get(error_code(error))
    if seconds:
        _cooldown_until[model] = time.monotonic() + seconds


def available(models: Iterable[str]) -> List[str]:
    """Model chưa bị tạm khoá (giữ thứ tự); nếu tất cả đều đang khoá thì trả nguyên danh sách để vẫn thử."""
    from services import llm_router
    models = list(models)
    if not llm_router.mobile_key_enabled():
        # Key mobile chỉ dành cho request của học viên (mobile); FE admin/teacher và tác vụ nền dùng key Google
        models = [m for m in models if not llm_router.is_mobile_model(m)]
    now = time.monotonic()
    usable = [m for m in models if _cooldown_until.get(m, 0) <= now]
    return usable or models


def reset() -> None:
    _cooldown_until.clear()

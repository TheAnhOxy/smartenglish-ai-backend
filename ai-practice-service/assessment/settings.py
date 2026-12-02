"""
assessment/settings.py — Nạp tham số và dữ liệu tri thức của pipeline đánh giá.

Không có ngưỡng/trọng số nào viết cứng trong code: mọi thứ nằm trong assessment/data/*.json.
- ASSESSMENT_PARAMS_PATH: đường dẫn file tham số khác (vd. để thực nghiệm so sánh cấu hình).
- ASSESSMENT_DATA_DIR: thư mục dữ liệu tri thức khác.
"""

import json
import os
from functools import lru_cache
from typing import Any

_DEFAULT_DIR = os.path.join(os.path.dirname(__file__), "data")


def data_dir() -> str:
    return os.getenv("ASSESSMENT_DATA_DIR", _DEFAULT_DIR)


@lru_cache(maxsize=None)
def load_data(name: str) -> dict:
    """Đọc một file JSON trong thư mục dữ liệu (bỏ các khoá chú thích bắt đầu bằng '_')."""
    with open(os.path.join(data_dir(), name), encoding="utf-8") as fh:
        raw = json.load(fh)
    return {k: v for k, v in raw.items() if not k.startswith("_")}


@lru_cache(maxsize=1)
def params() -> dict:
    path = os.getenv("ASSESSMENT_PARAMS_PATH") or os.path.join(data_dir(), "assessment_params.json")
    with open(path, encoding="utf-8") as fh:
        raw = json.load(fh)
    return {k: v for k, v in raw.items() if not k.startswith("_")}


def param(path: str, default: Any = None) -> Any:
    """Lấy tham số theo đường dẫn chấm, vd. param('writing.score_samples')."""
    node: Any = params()
    for key in path.split("."):
        if not isinstance(node, dict) or key not in node:
            return default
        node = node[key]
    return node


def reload() -> None:
    """Xoá cache (dùng trong test hoặc khi đổi file tham số lúc chạy)."""
    load_data.cache_clear()
    params.cache_clear()

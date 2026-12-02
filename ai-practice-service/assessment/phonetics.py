"""
assessment/phonetics.py — Chuyển chữ sang âm vị (G2P) bằng từ điển phát âm CMUdict (Carnegie Mellon, ~134 nghìn từ).

CMUdict dùng ký hiệu ARPAbet; nguyên âm có số trọng âm (0 = không nhấn, 1 = nhấn chính, 2 = nhấn phụ).
Từ không có trong từ điển → trả None: không đoán phiên âm (để không chấm sai).
"""

import re
import threading
from typing import Dict, List, Optional

_LOCK = threading.Lock()
_DICT: Optional[Dict[str, List[List[str]]]] = None
_AVAILABLE = True


def _load() -> Optional[Dict[str, List[List[str]]]]:
    global _DICT, _AVAILABLE
    if _DICT is not None or not _AVAILABLE:
        return _DICT
    with _LOCK:
        if _DICT is None and _AVAILABLE:
            try:
                import cmudict
                _DICT = cmudict.dict()
            except Exception:
                _AVAILABLE = False
    return _DICT


def available() -> bool:
    return _load() is not None


def _key(word: str) -> str:
    return re.sub(r"[^a-z']", "", word.lower().replace("’", "'"))


def pronunciations(word: str) -> List[List[str]]:
    d = _load()
    return [list(p) for p in d.get(_key(word), [])] if d else []


def pronunciation(word: str) -> Optional[List[str]]:
    """Cách phát âm đầu tiên (phổ biến nhất) kèm số trọng âm, vd. 'about' → ['AH0','B','AW1','T']."""
    prons = pronunciations(word)
    return prons[0] if prons else None


def strip_stress(phones: List[str]) -> List[str]:
    return [re.sub(r"\d", "", p) for p in phones]


def stress_pattern(phones: List[str]) -> str:
    """Mẫu trọng âm theo âm tiết, vd. 'beautiful' → '100'."""
    return "".join(p[-1] for p in phones if p[-1].isdigit())


def to_ipa(phones: List[str], ipa_map: Dict[str, str]) -> str:
    out = []
    for p in phones:
        base = re.sub(r"\d", "", p)
        mark = "ˈ" if p.endswith("1") else "ˌ" if p.endswith("2") else ""
        out.append(mark + ipa_map.get(base, base.lower()))
    return "/" + "".join(out) + "/"

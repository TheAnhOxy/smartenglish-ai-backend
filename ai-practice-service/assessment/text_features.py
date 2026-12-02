"""
assessment/text_features.py — Trích đặc trưng ngôn ngữ của bài viết bằng thuật toán tất định (không gọi LLM).

Đặc trưng (dùng làm bằng chứng cho LLM và để "kẹp" điểm band):
- Độ dài: số từ, số câu, số đoạn, độ dài câu trung bình và độ lệch chuẩn.
- Đa dạng từ vựng: TTR và MTLD (McCarthy & Jarvis, 2010) — MTLD ít phụ thuộc độ dài bài hơn TTR.
- Hồ sơ tần suất từ vựng (Lexical Frequency Profile, Laufer & Nation 1995): mỗi từ được xếp vào dải
  theo tần suất Zipf trong kho ngữ liệu tiếng Anh (thư viện wordfreq); từ càng hiếm càng "nâng cao".
- Liên kết: số từ nối theo chức năng (thêm ý, đối lập, nguyên nhân, trình tự, ví dụ, kết luận).
- Độ dễ đọc: Flesch Reading Ease và Flesch–Kincaid Grade.
"""

import re
import statistics
from typing import Dict, List, Optional

from assessment.settings import load_data, param

_WORD_RE = re.compile(r"[A-Za-z]+(?:['’][A-Za-z]+)*")
_SENT_SPLIT = re.compile(r"(?<=[.!?])\s+|\n+")


def words(text: str) -> List[str]:
    return [w.lower().replace("’", "'") for w in _WORD_RE.findall(text)]


def sentences(text: str) -> List[str]:
    return [s.strip() for s in _SENT_SPLIT.split(text) if s and _WORD_RE.search(s)]


def paragraphs(text: str) -> List[str]:
    return [p for p in re.split(r"\n\s*\n", text.strip()) if p.strip()]


# ---------------------------------------------------------------------------
# Đa dạng từ vựng
# ---------------------------------------------------------------------------

def ttr(tokens: List[str]) -> float:
    return round(len(set(tokens)) / len(tokens), 3) if tokens else 0.0


def _mtld_pass(tokens: List[str], threshold: float) -> float:
    factors, types, count = 0.0, set(), 0
    for tok in tokens:
        count += 1
        types.add(tok)
        if len(types) / count <= threshold:
            factors += 1
            types, count = set(), 0
    if count > 0:
        current = len(types) / count
        factors += (1 - current) / (1 - threshold) if current < 1 else 0
    return len(tokens) / factors if factors > 0 else float(len(tokens))


def mtld(tokens: List[str], threshold: Optional[float] = None) -> float:
    """MTLD hai chiều: số từ trung bình cần để TTR giảm xuống ngưỡng (mặc định 0.72)."""
    if not tokens:
        return 0.0
    th = threshold if threshold is not None else param("writing.mtld_threshold")
    return round((_mtld_pass(tokens, th) + _mtld_pass(list(reversed(tokens)), th)) / 2, 1)


# ---------------------------------------------------------------------------
# Hồ sơ tần suất từ vựng
# ---------------------------------------------------------------------------

def _zipf(word: str) -> Optional[float]:
    try:
        from wordfreq import zipf_frequency
    except ImportError:  # thư viện không có → bỏ qua đặc trưng này, không đoán
        return None
    return zipf_frequency(word, "en")


def frequency_profile(tokens: List[str]) -> Optional[Dict]:
    bands = param("writing.frequency_bands")
    if not tokens or _zipf("the") is None:
        return None
    counts = {b["band"]: 0 for b in bands}
    for tok in tokens:
        z = _zipf(tok)
        for b in bands:  # bands sắp từ phổ biến → hiếm
            if z >= b["min_zipf"]:
                counts[b["band"]] += 1
                break
    total = len(tokens)
    share = {k: round(v / total, 3) for k, v in counts.items()}
    advanced = sum(v for k, v in share.items() if k != bands[0]["band"] and k != bands[1]["band"])
    return {"bands": share, "advanced_ratio": round(advanced, 3)}


# ---------------------------------------------------------------------------
# Từ nối
# ---------------------------------------------------------------------------

def connectives(text: str) -> Dict:
    lowered = " " + re.sub(r"\s+", " ", text.lower()) + " "
    by_type: Dict[str, int] = {}
    found: List[str] = []
    for kind, items in load_data("connectives.json").items():
        n = 0
        for phrase in items:
            hits = len(re.findall(r"(?<![a-z])" + re.escape(phrase) + r"(?![a-z])", lowered))
            if hits:
                n += hits
                found.append(phrase)
        if n:
            by_type[kind] = n
    return {"total": sum(by_type.values()), "by_type": by_type, "variety": len(by_type), "examples": found[:10]}


# ---------------------------------------------------------------------------
# Độ dễ đọc
# ---------------------------------------------------------------------------

def syllables(word: str) -> int:
    """Đếm âm tiết: dùng CMUdict (số nguyên âm) nếu có từ, nếu không thì đếm cụm nguyên âm."""
    from assessment.phonetics import pronunciation
    phones = pronunciation(word)
    if phones:
        return max(1, sum(1 for p in phones if p[-1].isdigit()))
    w = word.lower()
    groups = re.findall(r"[aeiouy]+", w)
    n = len(groups)
    if w.endswith("e") and not w.endswith(("le", "ee")) and n > 1:
        n -= 1
    return max(1, n)


def readability(tokens: List[str], n_sentences: int) -> Optional[Dict]:
    if not tokens or not n_sentences:
        return None
    syl = sum(syllables(t) for t in tokens)
    wps = len(tokens) / n_sentences
    spw = syl / len(tokens)
    return {
        "flesch_reading_ease": round(206.835 - 1.015 * wps - 84.6 * spw, 1),
        "flesch_kincaid_grade": round(0.39 * wps + 11.8 * spw - 15.59, 1),
    }


# ---------------------------------------------------------------------------
# Tổng hợp
# ---------------------------------------------------------------------------

def extract(text: str) -> Dict:
    tokens = words(text)
    sents = sentences(text)
    lengths = [len(words(s)) for s in sents]
    return {
        "word_count": len(tokens),
        "sentence_count": len(sents),
        "paragraph_count": len(paragraphs(text)),
        "avg_sentence_length": round(statistics.mean(lengths), 1) if lengths else 0.0,
        "sentence_length_std": round(statistics.pstdev(lengths), 1) if len(lengths) > 1 else 0.0,
        "ttr": ttr(tokens),
        "mtld": mtld(tokens),
        "lexical_profile": frequency_profile(tokens),
        "connectives": connectives(text),
        "readability": readability(tokens, len(sents)),
    }

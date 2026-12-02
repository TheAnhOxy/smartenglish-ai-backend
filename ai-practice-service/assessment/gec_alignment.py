"""
assessment/gec_alignment.py — So sánh câu gốc với câu đã sửa để rút ra danh sách lỗi có vị trí và loại lỗi chuẩn.

Dùng ERRANT (ERRor ANnotation Toolkit, Bryant, Felice & Briscoe, ACL 2017) — công cụ chấm chuẩn của các
shared task sửa lỗi ngữ pháp BEA-2019 và CoNLL-2014:
  1. spaCy tách từ, gán từ loại (POS) và dạng gốc (lemma) cho cả hai câu.
  2. Căn chỉnh hai dãy token bằng thuật toán khoảng cách chỉnh sửa Damerau–Levenshtein có trọng số
     ngôn ngữ (chi phí thay thế thấp hơn khi hai từ cùng lemma/cùng từ loại).
  3. Gộp các thao tác liền kề thành "edit" và phân loại bằng luật: M/R/U (thiếu/sai/thừa) + loại
     (VERB:TENSE, DET, PREP, NOUN:NUM, SPELL, ...) — 25 loại.
Nhờ vậy loại lỗi do thuật toán quyết định, không phụ thuộc vào việc LLM tự gắn nhãn.
Không có ERRANT/spaCy → dùng difflib so khớp theo token, loại lỗi "UNK" (ghi rõ trong phần phương pháp).
"""

import difflib
import logging
import re
import threading
from typing import Dict, List, Optional

from assessment.settings import load_data

logger = logging.getLogger(__name__)

_LOCK = threading.Lock()
_ANNOTATOR = None
_AVAILABLE = True


def _annotator():
    global _ANNOTATOR, _AVAILABLE
    if _ANNOTATOR is not None or not _AVAILABLE:
        return _ANNOTATOR
    with _LOCK:
        if _ANNOTATOR is None and _AVAILABLE:
            try:
                import errant
                _ANNOTATOR = errant.load("en")
            except Exception as error:  # thiếu thư viện hoặc model spaCy
                logger.warning("ERRANT unavailable, falling back to difflib: %s", error)
                _AVAILABLE = False
    return _ANNOTATOR


def available() -> bool:
    return _annotator() is not None


def method_name() -> str:
    return "ERRANT (spaCy + Damerau-Levenshtein có trọng số ngôn ngữ)" if available() else "difflib (so khớp token)"


def split_code(code: str):
    op, _, cat = code.partition(":")
    return op, cat or "UNK"


def describe(code: str) -> Dict:
    """Nhãn tiếng Việt và nhóm hiển thị (spelling / grammar / word_choice) của một mã lỗi ERRANT."""
    labels = load_data("errant_labels_vi.json")
    op, cat = split_code(code)
    info = labels["categories"].get(cat, labels["categories"]["UNK"])
    return {
        "operation_vi": labels["operations"].get(op, ""),
        "label_vi": info["label_vi"],
        "group": info["group"],
        "category_vi": f"{labels['operations'].get(op, '')} {info['label_vi']}".strip(),
    }


def template_explanation(code: str, original: str, suggestion: str) -> str:
    d = describe(code)
    tmpl = load_data("errant_labels_vi.json")["explanation_template_vi"]
    return tmpl.format(operation=d["operation_vi"], label=d["label_vi"], original=original, suggestion=suggestion)


_PUNCT_START = re.compile(r"^[.,;:!?%)\]}'’]")


def _attach_prev(text: str, start: int, suggestion: str, joiner: str):
    prev = re.search(r"([\w'’-]+)[^\w]*$", text[:start])
    if not prev:
        return None
    word_end = prev.start(1) + len(prev.group(1))
    return prev.start(1), word_end, prev.group(1), f"{prev.group(1)}{joiner}{suggestion}"


def _attach_next(text: str, start: int, suggestion: str):
    nxt = re.match(r"[^\w]*?([\w'’-]+)", text[start:])
    if not nxt:
        return None
    s = start + nxt.start(1)
    return s, s + len(nxt.group(1)), nxt.group(1), f"{suggestion} {nxt.group(1)}".strip()


def _fit_span(text: str, start: int, end: int, original: str, suggestion: str):
    """Chuẩn hoá vùng sửa để (1) app tô sáng được và (2) áp sửa không để lại khoảng trắng thừa.

    - Thiếu (vùng rỗng): dấu câu gắn vào từ ĐỨNG TRƯỚC ("Hence" → "Hence,"), từ thường gắn vào từ kế tiếp
      ("market" → "the market"). Nhờ vậy lỗi trùng vị trí với LanguageTool được nhận ra là cùng một lỗi.
    - Thừa (gợi ý rỗng): nuốt thêm một khoảng trắng liền kề (dấu câu nuốt khoảng trắng phía trước, từ thường
      nuốt khoảng trắng phía sau) để "concept they will" → "concept will", không thành hai dấu cách."""
    if not original:
        first = (_attach_prev(text, start, suggestion, "") if _PUNCT_START.match(suggestion)
                 else _attach_next(text, start, suggestion)) or _attach_prev(text, start, suggestion, " ")
        return first if first else (start, end, original, suggestion)
    if not suggestion.strip():
        if _PUNCT_START.match(original) or end >= len(text) or not text[end].isspace():
            while start > 0 and text[start - 1] in " \t":
                start -= 1
        else:
            while end < len(text) and text[end] in " \t":
                end += 1
        return start, end, text[start:end], ""
    return start, end, original, suggestion


def _detok(s: str) -> str:
    """Ghép lại chuỗi token của ERRANT ('apples .' → 'apples.', "do n't" → "don't")."""
    s = re.sub(r"\s+([.,!?;:%)\]}])", r"\1", s)
    s = re.sub(r"([(\[{$])\s+", r"\1", s)
    return re.sub(r"\s+(n't|'s|'re|'ve|'ll|'d|'m)\b", r"\1", s)


def _finalize(raw: List[Dict], text: str) -> List[Dict]:
    """raw: edit theo vị trí gốc {s, t, c, code} (không chồng nhau). Gộp chỗ "thêm từ" với edit của chính từ nó
    sẽ gắn vào ("concern" vừa thiếu "are" vừa sai dạng → một edit "concern" → "are concerned"), rồi chuẩn hoá vùng."""
    raw = sorted(raw, key=lambda r: (r["s"], r["t"]))
    merged: List[Dict] = []
    i = 0
    while i < len(raw):
        r = dict(raw[i])
        if r["s"] == r["t"] and r["c"]:
            if _PUNCT_START.match(r["c"]):
                prev = merged[-1] if merged else None
                if prev and prev["t"] == r["s"] and prev["c"]:
                    prev["c"] += r["c"]
                    i += 1
                    continue
            elif i + 1 < len(raw) and raw[i + 1]["t"] > raw[i + 1]["s"] and not text[r["s"]:raw[i + 1]["s"]].strip() \
                    and raw[i + 1]["c"]:
                nxt = raw[i + 1]
                merged.append({"s": nxt["s"], "t": nxt["t"], "c": f"{r['c']} {nxt['c']}", "code": nxt["code"]})
                i += 2
                continue
        merged.append(r)
        i += 1
    out = []
    for r in merged:
        start, end, o_str, c_str = _fit_span(text, r["s"], r["t"], text[r["s"]:r["t"]], r["c"])
        out.append({"start": start, "end": end, "original": o_str, "suggestion": c_str, "code": r["code"]})
    return out


def _errant_edits(original: str, corrected: str, base: int, full_text: str) -> List[Dict]:
    ann = _annotator()
    orig = ann.parse(original, tokenise=True)
    cor = ann.parse(corrected, tokenise=True)
    raw = []
    for e in ann.annotate(orig, cor):
        if e.type == "noop":
            continue
        if e.o_start < e.o_end:
            s = orig[e.o_start].idx
            last = orig[e.o_end - 1]
            t = last.idx + len(last.text)
        else:
            s = t = orig[e.o_start].idx if e.o_start < len(orig) else len(original)
        # Vị trí theo đúng chữ gốc trong bài (giữ nguyên khoảng trắng) thay vì chuỗi token ghép lại
        raw.append({"s": base + s, "t": base + t, "c": _detok(e.c_str), "code": e.type})
    return _finalize(raw, full_text)


def _difflib_edits(original: str, corrected: str, base: int, full_text: str) -> List[Dict]:
    o_toks = [(m.group(), m.start()) for m in re.finditer(r"\S+", original)]
    c_toks = [m.group() for m in re.finditer(r"\S+", corrected)]
    sm = difflib.SequenceMatcher(None, [t for t, _ in o_toks], c_toks, autojunk=False)
    raw = []
    for tag, i1, i2, j1, j2 in sm.get_opcodes():
        if tag == "equal":
            continue
        if i1 < i2:
            s = o_toks[i1][1]
            t = o_toks[i2 - 1][1] + len(o_toks[i2 - 1][0])
        else:
            s = t = o_toks[i1][1] if i1 < len(o_toks) else len(original)
        c_str = " ".join(c_toks[j1:j2])
        op = "M" if s == t else "U" if not c_str else "R"
        raw.append({"s": base + s, "t": base + t, "c": c_str, "code": f"{op}:UNK"})
    return _finalize(raw, full_text)


def _paragraph_spans(text: str):
    return [(m.start(), m.group()) for m in re.finditer(r"[^\n]+", text)]


def align(original: str, corrected: str) -> List[Dict]:
    """Danh sách edit (vị trí ký tự trong bài gốc, đoạn gốc, gợi ý sửa, mã ERRANT).

    So theo từng dòng/đoạn khi số đoạn hai bên bằng nhau (nhanh hơn và căn chỉnh chính xác hơn)."""
    if not corrected or original.strip() == corrected.strip():
        return []
    fn = _errant_edits if available() else _difflib_edits
    o_parts, c_parts = _paragraph_spans(original), _paragraph_spans(corrected)
    pairs = list(zip(o_parts, c_parts)) if len(o_parts) == len(c_parts) else [((0, original), (0, corrected))]
    edits: List[Dict] = []
    for (base, o_par), (_, c_par) in pairs:
        if o_par.strip() != c_par.strip():
            edits.extend(fn(o_par, c_par, base, original))
    return sorted(edits, key=lambda e: e["start"])


def classify_single(text: str, start: int, end: int, replacement: str) -> str:
    """Mã ERRANT của một sửa đổi đơn lẻ (dùng để gắn loại cho lỗi chỉ LanguageTool phát hiện)."""
    if not available():
        return "R:UNK"
    left = text.rfind("\n", 0, start) + 1
    right = text.find("\n", end)
    right = len(text) if right < 0 else right
    seg = text[left:right]
    fixed = seg[: start - left] + replacement + seg[end - left:]
    edits = _errant_edits(seg, fixed, left, text)
    return edits[0]["code"] if edits else "R:UNK"

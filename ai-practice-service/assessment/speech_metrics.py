"""
assessment/speech_metrics.py — Chấm độ chính xác phát âm bằng thuật toán căn chỉnh (không dùng LLM).

Đầu vào: câu mục tiêu + bản chép lời "nghe mù" (ASR không biết câu mục tiêu).
  1. Căn chỉnh từ bằng Levenshtein có truy vết (dynamic programming): mỗi từ mục tiêu được ghép với từ nghe
     được → khớp / thay thế / thiếu / thừa. WER = (S + D + I) / N.
  2. G2P: chuyển mỗi từ sang âm vị bằng CMUdict, căn chỉnh âm vị của từ mục tiêu với từ nghe được → PER
     (Phoneme Error Rate) và danh sách âm bị nhầm (vd. TH → S khi "think" bị nghe thành "sink").
  3. Đối chiếu âm bị nhầm với kho lỗi điển hình của người Việt (data/l1_vietnamese_patterns.json) để
     sinh lời giải thích + cách sửa tất định.
  4. Độ chính xác = 100 × max(0, 1 − (Σ chi phí thay thế + D + I) / N), trong đó chi phí thay thế của một
     từ = khoảng cách âm vị chuẩn hoá (0..1) → nói gần đúng được điểm một phần, không bị tính sai cả từ.
Giới hạn: âm vị "nghe được" suy ra từ từ mà ASR nhận ra, nên chỉ phát hiện lỗi đủ lớn để đổi thành từ khác.
"""

import re
from typing import Callable, Dict, List, Optional, Sequence, Tuple

from assessment import phonetics
from assessment.settings import load_data


def norm_words(text: str) -> List[str]:
    return re.findall(r"[a-z0-9']+", (text or "").lower().replace("’", "'"))


# ---------------------------------------------------------------------------
# Levenshtein có truy vết (dùng chung cho mức từ và mức âm vị)
# ---------------------------------------------------------------------------

def align(ref: Sequence, hyp: Sequence, sub_cost: Callable[[object, object], float] = None) -> List[Tuple[str, object, object, float]]:
    """Trả về danh sách thao tác (op, phần tử ref, phần tử hyp, chi phí) với op ∈ match|sub|del|ins."""
    sub_cost = sub_cost or (lambda a, b: 0.0 if a == b else 1.0)
    n, m = len(ref), len(hyp)
    dp = [[0.0] * (m + 1) for _ in range(n + 1)]
    for i in range(1, n + 1):
        dp[i][0] = float(i)
    for j in range(1, m + 1):
        dp[0][j] = float(j)
    for i in range(1, n + 1):
        for j in range(1, m + 1):
            dp[i][j] = min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + sub_cost(ref[i - 1], hyp[j - 1]))
    ops = []
    i, j = n, m
    while i > 0 or j > 0:
        if i > 0 and j > 0:
            c = sub_cost(ref[i - 1], hyp[j - 1])
            if abs(dp[i][j] - (dp[i - 1][j - 1] + c)) < 1e-9:
                ops.append(("match" if c == 0 else "sub", ref[i - 1], hyp[j - 1], c))
                i, j = i - 1, j - 1
                continue
        if i > 0 and abs(dp[i][j] - (dp[i - 1][j] + 1)) < 1e-9:
            ops.append(("del", ref[i - 1], None, 1.0))
            i -= 1
        else:
            ops.append(("ins", None, hyp[j - 1], 1.0))
            j -= 1
    return list(reversed(ops))


def _edit_distance(a: Sequence, b: Sequence) -> float:
    return sum(op[3] for op in align(a, b))


def phones(word: str) -> Optional[List[str]]:
    p = phonetics.pronunciation(word)
    return phonetics.strip_stress(p) if p else None


def word_distance(a: str, b: str) -> float:
    """Khoảng cách 0..1 giữa hai từ: theo âm vị nếu cả hai có trong CMUdict, nếu không thì theo ký tự."""
    if a == b:
        return 0.0
    pa, pb = phones(a), phones(b)
    if pa and pb:
        # nhiều cách phát âm hợp lệ → lấy cặp gần nhất
        best = min(_edit_distance(phonetics.strip_stress(x), phonetics.strip_stress(y))
                   / max(len(x), len(y)) for x in phonetics.pronunciations(a) for y in phonetics.pronunciations(b))
        return round(min(1.0, best), 3)
    return round(min(1.0, _edit_distance(list(a), list(b)) / max(len(a), len(b))), 3)


# ---------------------------------------------------------------------------
# Nhận diện lỗi điển hình của người Việt
# ---------------------------------------------------------------------------

def _kb() -> Dict:
    return load_data("l1_vietnamese_patterns.json")


def classify_phone_ops(word: str, ops: List[Tuple[str, object, object, float]]) -> List[Dict]:
    kb = _kb()
    vowels = set(kb["vowels"])
    out = []
    n_ops = len(ops)
    target_seq = [o[1] for o in ops if o[1] is not None]
    for idx, (op, t, h, _) in enumerate(ops):
        if op == "sub":
            entry = next((e for e in kb["substitutions"] if e["target"] == t and h in e["heard"]), None)
            out.append({"code": entry["code"] if entry else f"SUB_{t}_{h}", "target": t, "heard": h,
                        "issue_vi": entry["issue_vi"] if entry else None, "tip_vi": entry["tip_vi"] if entry else None})
        elif op == "del":
            is_final = all(o[0] == "del" or o[1] is None for o in ops[idx + 1:]) and t not in vowels
            dels = kb["deletions"]
            if is_final and t in dels["final_s"]["phonemes"] and word.endswith("s"):
                e = dels["final_s"]
            elif is_final and t in dels["final_ed"]["phonemes"] and word.endswith("ed"):
                e = dels["final_ed"]
            elif is_final:
                e = dels["final_consonant"]
            else:
                pos = target_seq.index(t) if t in target_seq else -1
                neighbours = [target_seq[k] for k in (pos - 1, pos + 1) if 0 <= k < len(target_seq)]
                e = dels["consonant_cluster"] if t not in vowels and any(x not in vowels for x in neighbours) else None
            out.append({"code": e["code"] if e else f"DEL_{t}", "target": t, "heard": None,
                        "issue_vi": e["issue_vi"] if e else None, "tip_vi": e["tip_vi"] if e else None})
        elif op == "ins":
            e = kb["insertions"] if h in vowels else None
            out.append({"code": e["code"] if e else f"INS_{h}", "target": None, "heard": h,
                        "issue_vi": e["issue_vi"] if e else None, "tip_vi": e["tip_vi"] if e else None})
    return out


# ---------------------------------------------------------------------------
# Phân tích tổng hợp
# ---------------------------------------------------------------------------

def analyze(target_text: str, heard_text: str, single_word: bool = False) -> Dict:
    kb = _kb()
    ipa_map = kb["ipa"]
    target = norm_words(target_text)
    heard = norm_words(heard_text)
    if not target or not heard:
        return {"accuracy": 0.0, "wer": 1.0 if target else 0.0, "per": None, "words": [], "phone_errors": [],
                "counts": {"match": 0, "sub": 0, "del": len(target), "ins": len(heard)}, "g2p_coverage": 0.0}

    if single_word and len(target) == 1:
        # Đọc một từ: chọn từ nghe được gần nhất (ASR có thể chép thêm tiếng đệm)
        best = min(heard, key=lambda w: word_distance(target[0], w))
        word_ops = [("match" if best == target[0] else "sub", target[0], best, word_distance(target[0], best))]
    else:
        word_ops = align(target, heard, word_distance)

    counts = {k: sum(1 for o in word_ops if o[0] == k) for k in ("match", "sub", "del", "ins")}
    n = len(target)
    cost = sum(o[3] for o in word_ops)
    accuracy = round(max(0.0, 1 - cost / n) * 100, 1)
    wer = round((counts["sub"] + counts["del"] + counts["ins"]) / n, 3)

    words_out, phone_errors = [], []
    per_err, per_total, covered = 0, 0, 0
    for op, t, h, c in word_ops:
        entry = {"op": op, "target": t, "heard": h, "distance": c}
        if t is not None:
            tp = phonetics.pronunciation(t)
            if tp:
                covered += 1
                entry["target_ipa"] = phonetics.to_ipa(tp, ipa_map)
                entry["stress_pattern"] = phonetics.stress_pattern(tp)
                plain_t = phonetics.strip_stress(tp)
                per_total += len(plain_t)
                if op == "del":
                    per_err += len(plain_t)
                elif op in ("sub", "match") and h is not None:
                    hp = phones(h)
                    if hp:
                        entry["heard_ipa"] = phonetics.to_ipa(phonetics.pronunciation(h), ipa_map)
                        if op == "sub":
                            p_ops = align(plain_t, hp)
                            per_err += sum(1 for o in p_ops if o[0] != "match")
                            found = classify_phone_ops(t, p_ops)
                            for f in found:
                                f["word"] = t
                                f["heard_word"] = h
                            phone_errors.extend(found)
                    elif op == "sub":
                        per_err += len(plain_t)
        words_out.append(entry)

    return {
        "accuracy": accuracy,
        "wer": wer,
        "per": round(per_err / per_total, 3) if per_total else None,
        "counts": counts,
        "words": words_out,
        "phone_errors": phone_errors,
        "g2p_coverage": round(covered / n, 3),
    }


def to_feedback(analysis: Dict, limit: int = 4) -> List[Dict]:
    """Chuyển lỗi âm vị sang schema phonemeErrors của app: {phoneme, issue, correction}."""
    kb = _kb()
    ipa = kb["ipa"]
    out, seen = [], set()
    for e in analysis["phone_errors"]:
        if not e.get("issue_vi") or e["code"] in seen:
            continue
        seen.add(e["code"])
        sym = ipa.get(e["target"] or e["heard"] or "", "")
        heard_word = f" (\"{e['word']}\" nghe thành \"{e['heard_word']}\")" if e.get("heard_word") else ""
        out.append({"phoneme": f"/{sym}/" if sym else e["code"], "issue": e["issue_vi"] + heard_word,
                    "correction": e["tip_vi"], "code": e["code"], "source": "algorithm"})
        if len(out) >= limit:
            break
    return out


def word_level_errors(analysis: Dict) -> List[Dict]:
    """Lỗi mức từ để lưu vào learner_errors."""
    labels = _kb()["word_level"]
    code_of = {"del": "WORD_MISSING", "ins": "WORD_EXTRA", "sub": "WORD_SUBSTITUTED"}
    out = []
    for w in analysis["words"]:
        if w["op"] in code_of:
            code = code_of[w["op"]]
            out.append({"code": f"WORD:{code}", "label_vi": labels[code]["issue_vi"],
                        "original": w.get("target") or "", "suggestion": w.get("heard") or ""})
    for e in analysis["phone_errors"]:
        if e.get("issue_vi"):
            out.append({"code": f"PH:{e['code']}", "label_vi": e["issue_vi"][:200],
                        "original": e.get("word") or "", "suggestion": e.get("heard_word") or ""})
    return out

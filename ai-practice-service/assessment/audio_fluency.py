"""
assessment/audio_fluency.py — Đo độ trôi chảy trực tiếp từ tín hiệu âm thanh (không dùng LLM).

  1. Giải mã audio (m4a/aac/webm/wav) → PCM đơn kênh 16 kHz bằng PyAV (FFmpeg).
  2. VAD dựa trên năng lượng: chia khung 25 ms (bước 10 ms), tính năng lượng dB; ngưỡng thích nghi =
     max(nền nhiễu + X dB, đỉnh − Y dB). Nền nhiễu = phân vị thấp của năng lượng các khung.
  3. Gộp khung có tiếng thành đoạn nói; khoảng lặng giữa hai đoạn ≥ min_pause là một lần ngắt.
  4. Chỉ số: tốc độ nói (từ/phút trên toàn đoạn nói), tốc độ phát âm (từ/phút trên thời gian có tiếng),
     số lần ngắt, số lần ngắt dài, tỉ lệ thời gian ngắt.
  5. Điểm trôi chảy = 100 × hệ số tốc độ × (1 − phạt ngắt nghỉ).
Không giải mã được audio → trả None, hệ thống dùng điểm trôi chảy của LLM và ghi rõ trong "phương pháp".
"""

import io
import logging
from typing import Dict, List, Optional

from assessment.settings import param

logger = logging.getLogger(__name__)


def decode_pcm(audio: bytes, sample_rate: int):
    """Trả mảng numpy float32 [-1, 1] mono, hoặc None nếu không giải mã được."""
    try:
        import av
        import numpy as np
    except ImportError:
        return None
    try:
        container = av.open(io.BytesIO(audio))
        resampler = av.AudioResampler(format="s16", layout="mono", rate=sample_rate)
        chunks = []
        for frame in container.decode(audio=0):
            for out in resampler.resample(frame):
                chunks.append(out.to_ndarray().reshape(-1))
        for out in resampler.resample(None):
            chunks.append(out.to_ndarray().reshape(-1))
        container.close()
        if not chunks:
            return None
        return np.concatenate(chunks).astype("float32") / 32768.0
    except Exception as error:
        logger.info("Audio decode failed: %s", type(error).__name__)
        return None


def speech_segments(samples, sample_rate: int) -> List[List[float]]:
    import numpy as np
    cfg = param("speaking.vad")
    frame = int(sample_rate * cfg["frame_ms"] / 1000)
    hop = int(sample_rate * cfg["hop_ms"] / 1000)
    if len(samples) < frame:
        return []
    n = 1 + (len(samples) - frame) // hop
    idx = np.arange(frame)[None, :] + hop * np.arange(n)[:, None]
    energy = 10 * np.log10(np.mean(samples[idx] ** 2, axis=1) + 1e-10)
    noise = np.percentile(energy, cfg["noise_percentile"])
    threshold = max(noise + cfg["noise_factor_db"], energy.max() + cfg["peak_fraction_db"])
    voiced = energy > threshold
    hop_s = cfg["hop_ms"] / 1000
    frame_s = cfg["frame_ms"] / 1000
    segs: List[List[float]] = []
    start = None
    for i, v in enumerate(voiced):
        if v and start is None:
            start = i
        elif not v and start is not None:
            segs.append([start * hop_s, (i - 1) * hop_s + frame_s])
            start = None
    if start is not None:
        segs.append([start * hop_s, (n - 1) * hop_s + frame_s])
    merged: List[List[float]] = []
    for s in segs:  # khoảng lặng quá ngắn (giữa âm tiết) không tính là ngắt
        if merged and s[0] - merged[-1][1] < cfg["min_pause_s"]:
            merged[-1][1] = s[1]
        else:
            merged.append(s)
    return [s for s in merged if s[1] - s[0] >= cfg["min_speech_s"]]


def fluency_score(wpm: float, long_pauses: int, words: int, pause_ratio: float) -> float:
    f = param("speaking.fluency")
    if wpm < f["ideal_wpm_low"]:
        rate = max(0.0, (wpm - f["zero_wpm"]) / (f["ideal_wpm_low"] - f["zero_wpm"]))
    elif wpm > f["too_fast_wpm"]:
        rate = f["too_fast_factor"]
    else:
        rate = 1.0
    penalty = f["long_pause_penalty_per_10_words"] * long_pauses / max(1, words) * 10
    penalty += f["pause_ratio_penalty"] * max(0.0, pause_ratio - f["pause_ratio_free"])
    penalty = min(f["max_pause_penalty"], penalty)
    return round(100 * rate * (1 - penalty), 1)


def measure(audio: bytes, word_count: int) -> Optional[Dict]:
    cfg = param("speaking.vad")
    if word_count < param("speaking.fluency.min_words"):
        return None
    samples = decode_pcm(audio, cfg["sample_rate"])
    if samples is None:
        return None
    segs = speech_segments(samples, cfg["sample_rate"])
    if not segs:
        return None
    span = segs[-1][1] - segs[0][0]
    phonation = sum(s[1] - s[0] for s in segs)
    gaps = [segs[i + 1][0] - segs[i][1] for i in range(len(segs) - 1)]
    long_pauses = sum(1 for g in gaps if g >= cfg["long_pause_s"])
    pause_ratio = (span - phonation) / span if span > 0 else 0.0
    wpm = word_count / span * 60 if span > 0 else 0.0
    return {
        "duration_s": round(len(samples) / cfg["sample_rate"], 2),
        "speaking_span_s": round(span, 2),
        "phonation_time_s": round(phonation, 2),
        "speech_rate_wpm": round(wpm, 1),
        "articulation_rate_wpm": round(word_count / phonation * 60, 1) if phonation > 0 else 0.0,
        "pause_count": len(gaps),
        "long_pause_count": long_pauses,
        "mean_pause_s": round(sum(gaps) / len(gaps), 2) if gaps else 0.0,
        "pause_ratio": round(pause_ratio, 3),
        "fluency_score": fluency_score(wpm, long_pauses, word_count, pause_ratio),
    }

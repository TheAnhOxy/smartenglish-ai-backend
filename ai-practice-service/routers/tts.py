"""
Đọc văn bản thành giọng nói (dự phòng cho máy không có engine TTS: BlueStacks, Android thiếu Google TTS).

Dùng edge-tts (giọng neural Microsoft, miễn phí, không phải LLM). Mỗi câu chỉ tổng hợp một lần:
file mp3 được lưu trên đĩa theo hash (văn bản + giọng + tốc độ), lần sau trả thẳng từ đĩa.
"""
import hashlib
import logging
import os
import pathlib
import time

from fastapi import APIRouter, Depends, HTTPException, Query
from fastapi.responses import FileResponse

from middleware.auth_middleware import CurrentIdentity, get_current_identity

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/tts", tags=["Text to speech (fallback)"])

CACHE_DIR = pathlib.Path(os.getenv("TTS_CACHE_DIR", "/tmp/tts-cache"))
CACHE_MAX_FILES = int(os.getenv("TTS_CACHE_MAX_FILES", "3000"))
MAX_CHARS = 600

# Giọng cố định (whitelist) — client chỉ chọn chỉ số, không truyền tên giọng tuỳ ý
VOICES = [
    "en-US-AriaNeural",
    "en-US-GuyNeural",
    "en-US-JennyNeural",
    "en-US-ChristopherNeural",
]


def _rate_str(rate: float) -> str:
    # expo-speech rate 1.0 = bình thường → edge-tts "+0%"
    pct = round((max(0.5, min(1.5, rate)) - 1.0) * 100)
    return f"{pct:+d}%"


def _prune_cache() -> None:
    files = sorted(CACHE_DIR.glob("*.mp3"), key=lambda p: p.stat().st_mtime)
    for p in files[: max(0, len(files) - CACHE_MAX_FILES)]:
        p.unlink(missing_ok=True)


@router.get("")
async def text_to_speech(
    text: str = Query(..., min_length=1, max_length=MAX_CHARS),
    voice: int = Query(0, ge=0, lt=len(VOICES)),
    rate: float = Query(1.0, ge=0.5, le=1.5),
    _identity: CurrentIdentity = Depends(get_current_identity),
):
    clean = " ".join(text.split())
    if not clean:
        raise HTTPException(status_code=400, detail="Văn bản trống")
    voice_name, rate_s = VOICES[voice], _rate_str(rate)
    key = hashlib.sha256(f"{voice_name}|{rate_s}|{clean}".encode("utf-8")).hexdigest()
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    path = CACHE_DIR / f"{key}.mp3"

    if not path.exists():
        try:
            import edge_tts

            tmp = path.with_suffix(".part")
            started = time.perf_counter()
            await edge_tts.Communicate(clean, voice_name, rate=rate_s).save(str(tmp))
            if tmp.stat().st_size == 0:
                raise RuntimeError("edge-tts trả về file rỗng")
            tmp.replace(path)
            logger.info("TTS synthesized %d chars in %.2fs", len(clean), time.perf_counter() - started)
            _prune_cache()
        except Exception as exc:  # mạng tới Microsoft lỗi, giọng không có...
            logger.warning("TTS failed: %s", exc)
            raise HTTPException(status_code=502, detail="Không tạo được giọng đọc") from exc

    return FileResponse(path, media_type="audio/mpeg", headers={"Cache-Control": "private, max-age=86400"})

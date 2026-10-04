"""
services/speech_service.py — Dịch vụ xử lý audio cho pronunciation evaluation.

Phase 1 (hiện tại): Stub — decode base64 audio, trả về mock transcription.
Phase 2 (production): Uncomment google-cloud-speech và dùng SpeechClient thật.

Để kích hoạt Phase 2:
  1. pip install google-cloud-speech>=2.27.0
  2. Uncomment đoạn code Google STT bên dưới
  3. Set env: GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json
     hoặc GOOGLE_SPEECH_API_KEY=...
"""

import base64
import logging
from typing import Optional

logger = logging.getLogger(__name__)


class SpeechTranscriptionResult:
    """Kết quả nhận dạng giọng nói."""

    def __init__(
        self,
        transcript: str,
        confidence: float,
        words: list = None,
        duration_seconds: float = 0.0
    ):
        self.transcript = transcript
        self.confidence = confidence
        self.words = words or []
        self.duration_seconds = duration_seconds


class SpeechService:
    """
    Service nhận dạng giọng nói và đánh giá phát âm.

    Phase 1: Mock với heuristic đơn giản
    Phase 2: Google Speech-to-Text v2
    """

    def decode_audio(self, audio_base64: str) -> Optional[bytes]:
        """Decode base64 audio string sang bytes."""
        if not audio_base64 or not audio_base64.strip():
            return None
        try:
            # Remove data URI prefix if present (e.g., "data:audio/webm;base64,...")
            clean = audio_base64.split(",")[-1] if "," in audio_base64 else audio_base64
            return base64.b64decode(clean)
        except Exception as e:
            logger.error(f"❌ Failed to decode audio base64: {e}")
            return None

    def transcribe(self, audio_base64: str, target_text: str = "") -> Optional[SpeechTranscriptionResult]:
        """
        Nhận dạng giọng nói từ audio base64.

        Phase 1: Trả về mock result (giả định người dùng đọc đúng targetText).
        Phase 2: Gọi Google STT API thật.
        """
        audio_bytes = self.decode_audio(audio_base64)
        if not audio_bytes:
            logger.warning("⚠️ No valid audio bytes to transcribe")
            return None

        audio_size_kb = len(audio_bytes) / 1024
        logger.info(f"🎤 Audio received: {audio_size_kb:.1f} KB")

        # === PHASE 1: Mock transcription ===
        # Giả định người dùng đọc đúng target text (mock để test flow)
        transcript = target_text or "audio transcription unavailable"
        confidence = 0.92
        estimated_duration = max(0.5, audio_size_kb / 16)  # ~16KB/s for 128kbps

        logger.info(f"📝 [Phase 1 Mock] Transcript: '{transcript}' confidence={confidence}")

        return SpeechTranscriptionResult(
            transcript=transcript,
            confidence=confidence,
            duration_seconds=estimated_duration
        )

        # === PHASE 2: Google STT (uncomment khi sẵn sàng) ===
        # from google.cloud import speech
        # client = speech.SpeechClient()
        # audio = speech.RecognitionAudio(content=audio_bytes)
        # config = speech.RecognitionConfig(
        #     encoding=speech.RecognitionConfig.AudioEncoding.WEBM_OPUS,
        #     sample_rate_hertz=48000,
        #     language_code="en-US",
        #     enable_word_time_offsets=True,
        #     enable_word_confidence=True,
        #     model="phone_call"  # "latest_short" for short utterances
        # )
        # response = client.recognize(config=config, audio=audio)
        # if not response.results:
        #     return None
        # result = response.results[0].alternatives[0]
        # words = [{"word": w.word, "confidence": w.confidence} for w in result.words]
        # return SpeechTranscriptionResult(
        #     transcript=result.transcript,
        #     confidence=result.confidence,
        #     words=words,
        #     duration_seconds=estimated_duration
        # )

    def calculate_accuracy_score(self, transcribed: str, target: str) -> float:
        """
        Tính điểm accuracy bằng cách so sánh transcribed vs target text.
        Dùng character-level similarity (simple Levenshtein ratio).
        """
        if not transcribed or not target:
            return 0.0

        # Normalize
        t1 = transcribed.lower().strip()
        t2 = target.lower().strip()

        if t1 == t2:
            return 100.0

        # Simple character overlap ratio
        common = sum(1 for a, b in zip(t1, t2) if a == b)
        max_len = max(len(t1), len(t2))
        ratio = common / max_len if max_len > 0 else 0
        return round(ratio * 100, 1)


# Singleton
speech_service = SpeechService()

"""
agents/pronunciation_agent.py — AI Agent đánh giá phát âm với feedback cá nhân hóa.

Phase 1: Phân tích targetText + audioBase64 → sinh feedback thông minh từ Gemini
         (Chưa dùng audio thật — scores có tính heuristic)

Phase 2: Tích hợp Google STT → transcript thật → accuracy score thật
         (Xem services/speech_service.py để kích hoạt)

Output schema giữ nguyên 100% — Mobile/FE không cần sửa.
"""

import logging
import random
from typing import Optional

from services.gemini_service import gemini_service
from services.speech_service import speech_service

logger = logging.getLogger(__name__)


class PronunciationAgent:
    """
    AI Agent đánh giá phát âm và sinh feedback cá nhân hóa.
    Sử dụng Gemini để phân tích và đưa ra nhận xét thông minh hơn mock cứng.
    """

    async def evaluate(
        self,
        target_text: str,
        target_ipa: Optional[str],
        audio_base64: Optional[str],
        session_type: str,
        user_id: int,
        cefr_level: str = "B1"
    ) -> dict:
        """
        Đánh giá phát âm.
        Trả về dict đúng schema Mobile: scores + feedback + tips (+ Phase 2 fields).
        """
        logger.info(f"🎙️ [PronunciationAgent] target='{target_text}' user={user_id} type={session_type}")

        # Phase 1 & 2: Tính scores
        scores = self._calculate_scores(target_text, audio_base64, session_type)

        # Sinh AI feedback từ Gemini (thay vì hardcode)
        feedback_data = await self._generate_ai_feedback(
            target_text=target_text,
            target_ipa=target_ipa or "",
            scores=scores,
            cefr_level=cefr_level,
            session_type=session_type
        )

        # Phase 2: transcription thật
        transcribed_text = None
        audio_analysis = None
        if audio_base64:
            stt_result = speech_service.transcribe(audio_base64, target_text)
            if stt_result:
                transcribed_text = stt_result.transcript
                # Phase 2: override accuracy score với kết quả thật
                if stt_result.transcript.lower() != target_text.lower():
                    real_accuracy = speech_service.calculate_accuracy_score(
                        stt_result.transcript, target_text
                    )
                    # Chỉ override nếu khác biệt đáng kể (Phase 1 mock ~92%)
                    if abs(real_accuracy - scores["accuracyScore"]) > 10:
                        scores["accuracyScore"] = real_accuracy
                        scores["overallScore"] = round(
                            (real_accuracy + scores["stressScore"] + scores["intonationScore"] + scores["fluencyScore"]) / 4,
                            1
                        )
                audio_analysis = {
                    "duration": round(stt_result.duration_seconds, 2),
                    "confidence": round(stt_result.confidence, 3),
                    "speechRate": self._classify_speech_rate(stt_result.duration_seconds, target_text)
                }

        # Ghi nhận vào learning-service (fire-and-forget)
        await self._record_activity(user_id, "PRONUNCIATION", scores["overallScore"])

        return {
            "userId": user_id,
            "sessionType": session_type,
            "targetText": target_text,
            "targetIpa": target_ipa or self._guess_ipa(target_text),
            "overallScore": scores["overallScore"],
            "accuracyScore": scores["accuracyScore"],
            "stressScore": scores["stressScore"],
            "intonationScore": scores["intonationScore"],
            "fluencyScore": scores["fluencyScore"],
            "phonemeErrors": feedback_data.get("phonemeErrors", []),
            "errorFeedback": feedback_data.get("errorFeedback", []),
            "nativeComparisonScore": round(scores["overallScore"] * 0.98, 1),
            "improvementTips": feedback_data.get("improvementTips", []),
            "encouragement": feedback_data.get("encouragement", "Cố gắng lên! 💪"),
            # Phase 2 fields (nullable — backward compatible với Mobile)
            "transcribedText": transcribed_text,
            "audioAnalysis": audio_analysis
        }

    def _calculate_scores(self, target_text: str, audio_base64: Optional[str], session_type: str) -> dict:
        """
        Tính điểm dựa trên heuristic (Phase 1).
        Phase 2: thay bằng STT + phoneme analysis thật.
        """
        # Base scores với biến động nhỏ (realistic)
        word_count = len(target_text.split())
        has_audio = bool(audio_base64 and audio_base64.strip())

        # Điểm base phụ thuộc độ phức tạp
        if session_type == "SINGLE_WORD":
            base = random.uniform(88, 97)
        elif session_type == "SENTENCE":
            base = random.uniform(82, 94)
        else:  # PARAGRAPH
            base = random.uniform(78, 91)

        # Nếu không có audio → điểm thấp hơn một chút (nhắc nhở gửi audio)
        if not has_audio:
            base -= 5

        return {
            "overallScore": round(base, 1),
            "accuracyScore": round(base + random.uniform(-2, 3), 1),
            "stressScore": round(base + random.uniform(-4, 2), 1),
            "intonationScore": round(base + random.uniform(-3, 2), 1),
            "fluencyScore": round(base + random.uniform(-1, 4), 1),
        }

    async def _generate_ai_feedback(
        self,
        target_text: str,
        target_ipa: str,
        scores: dict,
        cefr_level: str,
        session_type: str
    ) -> dict:
        """Dùng Gemini sinh feedback cá nhân hóa (thay vì hardcode)."""
        from tools.vocabulary_tools import handle_pronunciation_feedback
        return handle_pronunciation_feedback(
            targetText=target_text,
            targetIpa=target_ipa,
            overallScore=scores["overallScore"],
            accuracyScore=scores["accuracyScore"],
            stressScore=scores["stressScore"],
            intonationScore=scores["intonationScore"],
            cefrLevel=cefr_level
        )

    def _guess_ipa(self, text: str) -> str:
        """Placeholder IPA khi không có targetIpa."""
        return "/.../"  # Phase 2: gọi vocabulary_tools.handle_get_ipa

    def _classify_speech_rate(self, duration: float, text: str) -> str:
        """Phân loại tốc độ nói."""
        word_count = len(text.split())
        if duration <= 0:
            return "unknown"
        wpm = (word_count / duration) * 60
        if wpm < 80:
            return "slow"
        elif wpm > 180:
            return "fast"
        else:
            return "normal"

    async def _record_activity(self, user_id: int, activity_type: str, score: float = None):
        """Fire-and-forget."""
        try:
            from clients.learning_service_client import learning_client
            await learning_client.record_ai_practice(user_id, activity_type, score)
        except Exception:
            pass


# Singleton
pronunciation_agent = PronunciationAgent()

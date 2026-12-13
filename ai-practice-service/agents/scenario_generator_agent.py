"""
scenario_generator_agent.py — AI Agent sinh kịch bản Roleplay tự động.

Admin gửi { topic, cefrLevel, isPremium } → Gemini trả về kịch bản hoàn chỉnh
với structured output (Pydantic schema), đảm bảo không bao giờ nhận JSON sai format.

Flow:
  1. Nhận input từ Admin (topic, cefrLevel, isPremium, language)
  2. Build prompt hướng dẫn Gemini tạo kịch bản chất lượng cao
  3. Gọi Gemini với response_schema=GeneratedScenarioOutput (structured output)
  4. Validate kết quả qua Pydantic
  5. Trả về dict chuẩn để router lưu DB và response cho Admin FE
"""

import logging
from typing import List, Optional

from pydantic import BaseModel, Field
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)


# ---------------------------------------------------------------------------
# Pydantic schema — Gemini phải trả đúng cấu trúc này
# ---------------------------------------------------------------------------

class GeneratedScenarioOutput(BaseModel):
    aiPersona: str = Field(
        description="Tên và vai trò của AI trong kịch bản. Ví dụ: 'Hotel Receptionist (Ms. Emily Chen)'"
    )
    openingLine: str = Field(
        description="Câu chào/mở đầu đầu tiên của AI persona khi cuộc hội thoại bắt đầu. Bằng tiếng Anh."
    )
    systemPrompt: str = Field(
        description=(
            "Hướng dẫn đầy đủ cho AI persona. Bao gồm: vai trò, tính cách, phong cách nói chuyện, "
            "mục tiêu dạy học, và cách phản hồi người dùng. Tiếng Anh. Độ dài 3-5 câu."
        )
    )
    category: str = Field(
        description=(
            "Danh mục kịch bản. Chọn một trong: "
            "'Travel & Hospitality', 'Career & Professional', 'Shopping & Services', "
            "'Healthcare & Emergency', 'Education & Academic', 'Daily Life', 'Business & Finance'"
        )
    )
    difficultyNote: str = Field(
        description=(
            "Ghi chú ngắn về độ khó CEFR và những điểm ngôn ngữ chính học viên sẽ luyện tập. "
            "Tiếng Việt. Ví dụ: 'Trình độ B2 - Luyện từ vựng chuyên ngành HR và cách diễn đạt lịch sự'"
        )
    )
    suggestedVocab: List[str] = Field(
        description="Danh sách 5-8 từ vựng quan trọng mà học viên sẽ gặp trong kịch bản này."
    )
    estimatedTurns: int = Field(
        default=10,
        description="Số lượt hội thoại ước tính cho một phiên luyện tập hoàn chỉnh (thường 8-15)."
    )


# ---------------------------------------------------------------------------
# Agent class
# ---------------------------------------------------------------------------

class ScenarioGeneratorAgent:
    """
    AI Agent dùng Gemini để tự động sinh kịch bản Roleplay.
    Sử dụng structured output → đảm bảo JSON hợp lệ 100%.
    """

    GENERATION_PROMPT_TEMPLATE = """
You are an expert English language curriculum designer for Vietnamese learners.
Create a high-quality, realistic English conversation roleplay scenario for an English learning app.

REQUIREMENTS:
- Topic: {topic}
- CEFR Level: {cefr_level}
- Premium Content: {is_premium}
- Language of instruction: English

PERSONA GUIDELINES:
- Create a realistic, professional persona with a full name and specific role
- The persona should be warm, patient, and helpful to language learners
- Speech style should match the CEFR level (simpler for A1-A2, more sophisticated for B2-C2)

SYSTEM PROMPT GUIDELINES:
- Include the persona's role, personality, and teaching approach
- Specify how to correct learner mistakes (gently, with encouragement)
- End each AI turn with a question or prompt to encourage the learner to speak more

OPENING LINE GUIDELINES:
- Natural, in-character greeting that sets the scene immediately
- Should immediately immerse the learner in the scenario

VOCABULARY:
- Choose words that are practical and commonly used in real situations for this topic
- Appropriate difficulty for the CEFR level specified

Generate a complete, production-ready roleplay scenario now.
"""

    def run(self, topic: str, cefr_level: str, is_premium: bool = False) -> Optional[dict]:
        """
        Sinh kịch bản Roleplay bằng Gemini structured output.

        Args:
            topic: Chủ đề kịch bản (e.g., "Hotel Check-in", "Job Interview")
            cefr_level: Trình độ CEFR ("A1", "A2", "B1", "B2", "C1", "C2")
            is_premium: Kịch bản premium hay không

        Returns:
            dict với đầy đủ thông tin kịch bản, hoặc None nếu thất bại
        """
        logger.info(f"🎭 [ScenarioGeneratorAgent] Generating scenario: topic='{topic}' cefr='{cefr_level}' premium={is_premium}")

        prompt = self.GENERATION_PROMPT_TEMPLATE.format(
            topic=topic,
            cefr_level=cefr_level,
            is_premium="Yes (advanced vocabulary and complex scenarios allowed)" if is_premium else "No (keep accessible)"
        )

        # Thử từng Gemini model theo thứ tự ưu tiên trong config
        from config import config
        from google import genai
        from services import llm_router
        from services import model_health
        from google.genai import types
        import json

        client = llm_router.make_client(api_key=config.GEMINI_API_KEY, http_options=types.HttpOptions(api_version="v1beta"))

        for model in model_health.available(config.GEMINI_MULTIMODAL_MODELS):
            try:
                logger.info(f"🔮 Trying model '{model}' for scenario generation...")

                response = client.models.generate_content(
                    model=model,
                    contents=[prompt],
                    config=types.GenerateContentConfig(
                        temperature=0.8,          # Sáng tạo hơn một chút
                        top_p=0.95,
                        max_output_tokens=2048,
                        response_mime_type="application/json",
                        response_schema=GeneratedScenarioOutput,
                    )
                )

                if response and response.text:
                    # Parse và validate qua Pydantic
                    generated: GeneratedScenarioOutput = GeneratedScenarioOutput.model_validate_json(response.text)

                    logger.info(f"✨ Scenario generated successfully with model '{model}': '{generated.aiPersona}'")

                    return {
                        "aiPersona": generated.aiPersona,
                        "openingLine": generated.openingLine,
                        "systemPrompt": generated.systemPrompt,
                        "cefrLevel": cefr_level,
                        "isPremium": is_premium,
                        "category": generated.category,
                        "difficultyNote": generated.difficultyNote,
                        "suggestedVocab": generated.suggestedVocab,
                        "estimatedTurns": generated.estimatedTurns,
                        "aiGeneratedBy": model,
                        "topic": topic
                    }

            except Exception as e:
                logger.warning(f"⚠️ Model '{model}' scenario generation failed: {e}")
                continue

        # Fallback nếu tất cả Gemini model đều thất bại
        logger.error(f"❌ All Gemini models failed for scenario generation. Returning template fallback.")
        return self._fallback_scenario(topic, cefr_level, is_premium)

    def _fallback_scenario(self, topic: str, cefr_level: str, is_premium: bool) -> dict:
        """Fallback template khi Gemini không khả dụng."""
        return {
            "aiPersona": f"English Practice Partner (Topic: {topic})",
            "openingLine": f"Hello! I'm here to help you practice English about {topic}. Shall we begin?",
            "systemPrompt": (
                f"You are a friendly English conversation partner helping a Vietnamese learner practice {topic}. "
                f"The learner's CEFR level is {cefr_level}. "
                "Be patient, encouraging, and correct mistakes gently. "
                "Always end your turn with a question to keep the conversation flowing."
            ),
            "cefrLevel": cefr_level,
            "isPremium": is_premium,
            "category": "Daily Life",
            "difficultyNote": f"Kịch bản {cefr_level} — Luyện tập hội thoại về chủ đề {topic}",
            "suggestedVocab": ["practice", "conversation", "fluency", "vocabulary", "pronunciation"],
            "estimatedTurns": 10,
            "aiGeneratedBy": "fallback-template",
            "topic": topic
        }


# Singleton instance
scenario_generator_agent = ScenarioGeneratorAgent()

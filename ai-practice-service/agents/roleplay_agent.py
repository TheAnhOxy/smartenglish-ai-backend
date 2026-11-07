"""
agents/roleplay_agent.py — AI Agent quản lý hội thoại Roleplay.

Tính năng:
  - Kiểm tra và cập nhật quota Redis (atomic)
  - Load scenario từ cache Redis (TTL 5 phút) hoặc DB
  - Gọi Gemini với persona system prompt
  - Tùy chọn check grammar + suggest better phrasing qua tool calls
  - Ghi nhận hoạt động vào learning-service (fire-and-forget)
"""

import logging
from typing import Optional, List, Dict, Any

from services.gemini_service import gemini_service
import services.redis_service as redis_svc
from database import execute_query

logger = logging.getLogger(__name__)

# Grammar check chỉ bật khi user đã dùng >= 3 lượt (để không làm gián đoạn lượt đầu)
GRAMMAR_CHECK_MIN_TURNS = 3


class RoleplayAgent:
    """
    AI Agent điều phối một lượt hội thoại Roleplay.
    Xử lý: quota → scenario → persona → AI reply → grammar tool → response.
    """

    async def chat_turn(
        self,
        scenario_id: int,
        user_message: str,
        user_id: int,
        is_premium: bool,
        history: List[Dict[str, Any]],
        user_text: Optional[str] = None,
    ) -> dict:
        """
        Xử lý một lượt hội thoại.
        Trả về dict đúng schema Mobile: reply, grammarCorrection, betterPhrasing, quota info.
        """
        # 1. Kiểm tra quota
        daily_limit = 9999 if is_premium else 20
        used_today = await redis_svc.get_daily_chats(user_id)

        if not is_premium and used_today >= daily_limit:
            raise ValueError(
                "Bạn đã dùng hết 20 lượt chat AI luyện nói miễn phí trong ngày. "
                "Hãy nâng cấp Premium để đàm thoại không giới hạn!"
            )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]

        # 2. Load scenario (Redis cache → DB)
        scenario = await self._load_scenario(scenario_id)
        system_prompt_text = scenario.get("system_prompt", "You are a friendly English conversation partner.")
        ai_persona = scenario.get("ai_persona", "AI Partner")
        cefr_level = scenario.get("cefr_level", "B1")

        # 3. Build system instruction với persona
        system_instruction = (
            f"You are playing the role of: {ai_persona}.\n"
            f"Roleplay Instructions: {system_prompt_text}\n"
            f"Learner CEFR Level: {cefr_level}\n"
            "Keep your response natural, short (2-4 sentences), engaging, and in character. "
            "Always end with a question or statement that prompts the learner to reply. "
            "If the learner makes a significant grammar mistake, subtly model the correct form "
            "in your response without explicitly pointing it out.\n"
            "IMPORTANT: At the very end of your response on a new line, add exactly:\n"
            "[SUGGESTIONS]: Option 1 | Option 2 | Option 3 | Option 4\n"
            "where each option is a short, natural expression or phrase the learner could use to reply to your question."
        )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]

        # 4. Gọi Gemini chat
        msg_to_send = user_text or user_message
        reply = gemini_service.chat(
            user_message=msg_to_send,
            system_instruction=system_instruction,
            history=history
        )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]

        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]

        # 5. Tùy chọn: Check grammar (chỉ sau vài lượt đầu, không làm annoying)
        grammar_correction = None
        better_phrasing = None

        if len(history) >= GRAMMAR_CHECK_MIN_TURNS and msg_to_send and len(msg_to_send) > 5:
            grammar_correction, better_phrasing = await self._run_grammar_tools(
                text=msg_to_send,
                cefr_level=cefr_level,
                context=f"{ai_persona} roleplay"
            )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]

        # 6. Tăng quota (chỉ Free user)
        if not is_premium:
            new_used = await redis_svc.increment_daily_chats(user_id)
        else:
            new_used = used_today

        remaining = 9999 if is_premium else max(0, daily_limit - new_used)

        # 7. Fire-and-forget ghi nhận learning-service
        await self._record_activity(user_id, "ROLEPLAY")

        return {
            "scenarioId": scenario_id,
            "aiPersona": ai_persona,
            "reply": reply or "That sounds interesting! Tell me more about it.",
            "aiResponseText": reply or "That sounds interesting! Tell me more about it.",
            "suggestedReplies": suggested_replies,
            "suggestedKeywords": suggested_replies,
            "grammarCorrection": grammar_correction,
            "betterPhrasing": better_phrasing,
            "dailyLimit": daily_limit,
            "usedDailyChats": new_used,
            "remainingDailyChats": remaining
        }

    async def _load_scenario(self, scenario_id: int) -> dict:
        """Load scenario từ Redis cache hoặc DB."""
        cached = await redis_svc.get_cached_scenario(scenario_id)
        if cached:
            logger.debug(f"📋 Scenario {scenario_id} loaded from Redis cache")
            return cached

        row = execute_query(
            "SELECT * FROM ai_practice.roleplay_scenarios WHERE id = %s;",
            (scenario_id,),
            fetch_one=True
        )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]
        if row:
            data = dict(row)
            await redis_svc.set_cached_scenario(scenario_id, data)
            return data

        # Fallback nếu không tìm thấy scenario
        logger.warning(f"⚠️ Scenario {scenario_id} not found, using default")
        return {
            "system_prompt": "You are a friendly English conversation partner.",
            "ai_persona": "AI Partner",
            "cefr_level": "B1"
        }

    async def _run_grammar_tools(
        self, text: str, cefr_level: str, context: str
    ):
        """Chạy grammar check và phrasing suggestion song song."""
        grammar_correction = None
        better_phrasing = None
        try:
            from tools.grammar_tools import handle_check_grammar, handle_suggest_phrasing

            # Grammar check
            grammar_result = handle_check_grammar(
                text=text, cefrLevel=cefr_level, context=context
            )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]
            if grammar_result.get("hasError") and grammar_result.get("severity") in ("moderate", "major"):
                corrected = grammar_result.get("correctedText")
                explanation = grammar_result.get("explanation", "")
                if corrected:
                    grammar_correction = f"{corrected}" + (f" ({explanation})" if explanation else "")

            # Phrasing suggestion (chỉ khi không có lỗi ngữ pháp nghiêm trọng)
            if not grammar_correction:
                phrasing_result = handle_suggest_phrasing(
                    originalText=text, context=context, cefrLevel=cefr_level
                )
        suggested_replies = []
        if reply and "[SUGGESTIONS]:" in reply:
            _parts = reply.split("[SUGGESTIONS]:")
            reply = _parts[0].strip()
            if len(_parts) > 1:
                suggested_replies = [s.strip().strip('"').strip("'") for s in _parts[1].split("|") if s.strip()]
                better = phrasing_result.get("betterPhrasing")
                why = phrasing_result.get("whyBetter", "")
                if better and better.strip().lower() != text.strip().lower():
                    better_phrasing = better + (f" — {why}" if why else "")

        except Exception as e:
            logger.warning(f"⚠️ Grammar tools failed (non-critical): {e}")

        return grammar_correction, better_phrasing

    async def _record_activity(self, user_id: int, activity_type: str):
        """Fire-and-forget."""
        try:
            from clients.learning_service_client import learning_client
            await learning_client.record_ai_practice(user_id, activity_type)
        except Exception:
            pass


# Singleton
roleplay_agent = RoleplayAgent()

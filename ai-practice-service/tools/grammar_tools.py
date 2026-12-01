"""
tools/grammar_tools.py — Tool handlers cho ngữ pháp, diễn đạt, và sinh kịch bản.

Tất cả handler gọi Gemini để phân tích và đưa ra gợi ý.
"""

import logging
import json
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)


# ---------------------------------------------------------------------------
# Tool: check_grammar
# ---------------------------------------------------------------------------

CHECK_GRAMMAR_SCHEMA = {
    "name": "check_grammar",
    "description": (
        "Phát hiện lỗi ngữ pháp trong câu tiếng Anh và đề xuất sửa. "
        "Dùng trong Roleplay để nhẹ nhàng chỉnh sửa câu của người học sau khi AI trả lời."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "text": {"type": "string", "description": "Câu tiếng Anh của người học cần kiểm tra"},
            "cefrLevel": {
                "type": "string",
                "description": "Trình độ CEFR — điều chỉnh độ khắt khe khi chấm",
                "enum": ["A1", "A2", "B1", "B2", "C1", "C2"],
                "default": "B1"
            },
            "context": {
                "type": "string",
                "description": "Ngữ cảnh hội thoại (e.g., 'hotel check-in', 'job interview')"
            }
        },
        "required": ["text"]
    }
}


def handle_check_grammar(text: str, cefrLevel: str = "B1", context: str = "") -> dict:
    """Kiểm tra ngữ pháp và trả về correction nếu cần."""
    prompt = (
        f"Check the grammar of this English sentence from a Vietnamese learner (CEFR: {cefrLevel}):\n"
        f'Sentence: "{text}"\n'
        f"Context: {context or 'English conversation practice'}\n\n"
        "Return JSON:\n"
        "{\n"
        '  "hasError": true/false,\n'
        '  "correctedText": "Corrected sentence or null if no error",\n'
        '  "errorType": "tense/article/preposition/word-order/vocabulary/none",\n'
        '  "explanation": "Short Vietnamese explanation of the error (or null if no error)",\n'
        '  "severity": "minor/moderate/major/none"\n'
        "}\n"
        "Be encouraging. For A1-B1 level, only flag significant errors."
        " Return ONLY the JSON."
    )

    reply = gemini_service.chat(user_message=prompt)
    if not reply:
        return {"hasError": False, "correctedText": None, "errorType": "none",
                "explanation": None, "severity": "none"}
    try:
        clean = reply.strip().strip("```json").strip("```").strip()
        return json.loads(clean)
    except Exception:
        return {"hasError": False, "correctedText": None, "errorType": "none",
                "explanation": None, "severity": "none"}


# ---------------------------------------------------------------------------
# Tool: suggest_better_phrasing
# ---------------------------------------------------------------------------

SUGGEST_PHRASING_SCHEMA = {
    "name": "suggest_better_phrasing",
    "description": (
        "Gợi ý cách diễn đạt tự nhiên và địa phương hơn cho câu của người học. "
        "Khác check_grammar — tool này tập trung vào sự tự nhiên, fluency, không chỉ đúng sai."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "originalText": {
                "type": "string",
                "description": "Câu gốc của người học"
            },
            "context": {
                "type": "string",
                "description": "Ngữ cảnh tình huống (e.g., 'casual chat', 'formal job interview')"
            },
            "cefrLevel": {
                "type": "string",
                "description": "Trình độ người học",
                "default": "B1"
            }
        },
        "required": ["originalText"]
    }
}


def handle_suggest_phrasing(originalText: str, context: str = "", cefrLevel: str = "B1") -> dict:
    """Gợi ý diễn đạt tự nhiên hơn."""
    prompt = (
        f"A Vietnamese English learner (CEFR: {cefrLevel}) said:\n"
        f'"{originalText}"\n'
        f"Context: {context or 'English conversation'}\n\n"
        "Suggest a more natural, native-sounding way to say this. Return JSON:\n"
        "{\n"
        '  "originalText": "...",\n'
        '  "betterPhrasing": "More natural version",\n'
        '  "alternativePhrasing": "Another option (or null)",\n'
        '  "whyBetter": "Short Vietnamese explanation of why this sounds more natural",\n'
        '  "nativeNote": "Cultural or usage note (optional, or null)"\n'
        "}\n"
        "Return ONLY the JSON."
    )

    reply = gemini_service.chat(user_message=prompt)
    if not reply:
        return {"originalText": originalText, "betterPhrasing": None,
                "alternativePhrasing": None, "whyBetter": None, "nativeNote": None}
    try:
        clean = reply.strip().strip("```json").strip("```").strip()
        return json.loads(clean)
    except Exception:
        return {"originalText": originalText, "betterPhrasing": reply[:150],
                "alternativePhrasing": None, "whyBetter": None, "nativeNote": None}


# ---------------------------------------------------------------------------
# review_utterance: sửa ngữ pháp + gợi ý cách nói khác trong MỘT lần gọi Gemini
# ---------------------------------------------------------------------------

REVIEW_SYSTEM = (
    "You review one spoken English sentence from a Vietnamese learner in a roleplay. Reply ONLY with JSON, no markdown:\n"
    "{\n"
    '  "hasError": true|false,\n'
    '  "correctedText": "the corrected sentence, or null if no error",\n'
    '  "explanation": "short Vietnamese explanation of the error, or null",\n'
    '  "alternatives": ["natural way to say the same thing", "another natural option"],\n'
    '  "whyBetter": "short Vietnamese note on why the alternatives sound natural"\n'
    "}\n"
    "Always give exactly 2 alternatives that keep the learner's meaning, fit the situation and the CEFR level "
    "(e.g. 'how are you' -> 'How are you doing?', 'How's it going?'). Ignore filler words (uh, um) and "
    "speech-recognition noise. For A1-B1 only flag errors that change meaning or sound clearly wrong."
)


def _clean_list(value, limit: int) -> list:
    if not isinstance(value, list):
        return []
    out = []
    for item in value:
        if isinstance(item, str) and item.strip() and item.strip() not in out:
            out.append(item.strip()[:200])
    return out[:limit]


def handle_review_utterance(text: str, cefrLevel: str = "B1", context: str = "") -> dict:
    """Một lần gọi: lỗi ngữ pháp (nếu có) + 2 cách nói khác. Lỗi AI → trả rỗng, không chặn hội thoại."""
    empty = {"hasError": False, "correctedText": None, "explanation": None, "alternatives": [], "whyBetter": None}
    prompt = (
        f"Learner CEFR level: {cefrLevel}\n"
        f"Situation: {context or 'English conversation practice'}\n"
        f'Learner said: "{text}"'
    )
    data = gemini_service.generate_json(prompt, REVIEW_SYSTEM, 700)
    if not isinstance(data, dict):
        return empty
    corrected = data.get("correctedText")
    has_error = bool(data.get("hasError")) and isinstance(corrected, str) and corrected.strip() != ""
    alternatives = [a for a in _clean_list(data.get("alternatives"), 3) if a.lower() != text.strip().lower()]
    return {
        "hasError": has_error,
        "correctedText": corrected.strip() if has_error else None,
        "explanation": data.get("explanation") if has_error and isinstance(data.get("explanation"), str) else None,
        "alternatives": alternatives[:2],
        "whyBetter": data.get("whyBetter") if isinstance(data.get("whyBetter"), str) else None,
    }


# ---------------------------------------------------------------------------
# Tool: generate_roleplay_scenario (dùng trong admin generate-ai endpoint)
# ---------------------------------------------------------------------------

GENERATE_SCENARIO_SCHEMA = {
    "name": "generate_roleplay_scenario",
    "description": (
        "AI sinh kịch bản hội thoại Roleplay hoàn chỉnh cho Admin. "
        "Trả về aiPersona, openingLine, systemPrompt, category và vocabulary gợi ý."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "topic": {
                "type": "string",
                "description": "Chủ đề kịch bản, ví dụ 'Hotel Check-in', 'Coffee Shop Order'"
            },
            "cefrLevel": {
                "type": "string",
                "enum": ["A1", "A2", "B1", "B2", "C1", "C2"],
                "description": "Trình độ CEFR mục tiêu"
            },
            "isPremium": {
                "type": "boolean",
                "default": False,
                "description": "Cho phép nội dung phức tạp hơn nếu Premium"
            }
        },
        "required": ["topic", "cefrLevel"]
    }
}


def handle_generate_scenario(topic: str, cefrLevel: str, isPremium: bool = False) -> dict:
    """Wrapper gọi ScenarioGeneratorAgent — dùng cho tool calling."""
    from agents.scenario_generator_agent import scenario_generator_agent
    result = scenario_generator_agent.run(topic=topic, cefr_level=cefrLevel, is_premium=isPremium)
    return result or {"error": "Không thể sinh kịch bản lúc này"}

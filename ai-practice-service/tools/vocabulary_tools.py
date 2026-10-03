"""
tools/vocabulary_tools.py — Tool handlers cho từ vựng, IPA, pronunciation feedback.

Tất cả handler đều gọi Gemini API (không hardcode dữ liệu).
Schema JSON theo format Gemini function calling.
"""

import logging
from typing import Optional
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)


# ---------------------------------------------------------------------------
# Tool: lookup_word_definition
# ---------------------------------------------------------------------------

LOOKUP_WORD_SCHEMA = {
    "name": "lookup_word_definition",
    "description": (
        "Tra cứu chi tiết một từ tiếng Anh: định nghĩa, IPA (US), nghĩa tiếng Việt, "
        "part of speech, synonyms, collocations, và 2 ví dụ câu thực tế."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "word": {"type": "string", "description": "Từ tiếng Anh cần tra cứu"},
            "cefrLevel": {
                "type": "string",
                "description": "Trình độ CEFR của người học — điều chỉnh độ phức tạp ví dụ",
                "enum": ["A1", "A2", "B1", "B2", "C1", "C2"]
            }
        },
        "required": ["word"]
    }
}


def handle_lookup_word(word: str, cefrLevel: str = "B1") -> dict:
    """Gọi Gemini để tra cứu từ với structured output."""
    prompt = (
        f"Look up the English word: '{word}'\n"
        f"Learner CEFR level: {cefrLevel}\n\n"
        "Provide a JSON object with exactly these fields:\n"
        "{\n"
        '  "word": "...",\n'
        '  "ipaUs": "/.../ (US pronunciation)",\n'
        '  "partOfSpeech": "noun/verb/adjective/...",\n'
        '  "definition": "Clear English definition suitable for the CEFR level",\n'
        '  "vietnameseTranslation": "Nghĩa tiếng Việt",\n'
        '  "synonyms": ["word1", "word2", "word3"],\n'
        '  "collocations": ["common phrase 1", "common phrase 2"],\n'
        '  "exampleSentences": [\n'
        '    {"en": "Example sentence 1", "vi": "Bản dịch câu 1"},\n'
        '    {"en": "Example sentence 2", "vi": "Bản dịch câu 2"}\n'
        "  ]\n"
        "}\n"
        "Return ONLY the JSON object, no other text."
    )

    import json
    reply = gemini_service.chat(user_message=prompt)
    if not reply:
        return {"error": f"Không thể tra cứu từ '{word}'"}

    try:
        # Gemini đôi khi wrap trong ```json ... ```
        clean = reply.strip()
        if clean.startswith("```"):
            clean = clean.split("```")[1]
            if clean.startswith("json"):
                clean = clean[4:]
        return json.loads(clean.strip())
    except Exception:
        # Trả fallback nếu parse JSON thất bại
        return {
            "word": word,
            "ipaUs": "/.../",
            "partOfSpeech": "unknown",
            "definition": reply[:200] if reply else "Không có định nghĩa",
            "vietnameseTranslation": "",
            "synonyms": [],
            "collocations": [],
            "exampleSentences": []
        }


# ---------------------------------------------------------------------------
# Tool: get_ipa_transcription
# ---------------------------------------------------------------------------

GET_IPA_SCHEMA = {
    "name": "get_ipa_transcription",
    "description": "Lấy phiên âm IPA (US và UK) của một từ hoặc cụm từ tiếng Anh.",
    "input_schema": {
        "type": "object",
        "properties": {
            "text": {"type": "string", "description": "Từ hoặc cụm từ cần phiên âm"}
        },
        "required": ["text"]
    }
}


def handle_get_ipa(text: str) -> dict:
    """Lấy IPA cho từ/cụm từ."""
    prompt = (
        f"Provide the IPA transcription for: '{text}'\n"
        "Return JSON: "
        '{"text": "...", "ipaUs": "/.../ (US)", "ipaUk": "/.../ (UK)", '
        '"syllables": "syl-la-bles", "stressNote": "stress on syllable X"}\n'
        "Return ONLY the JSON."
    )
    import json
    reply = gemini_service.chat(user_message=prompt)
    if not reply:
        return {"text": text, "ipaUs": "/.../", "ipaUk": "/.../"}
    try:
        clean = reply.strip().strip("```json").strip("```").strip()
        return json.loads(clean)
    except Exception:
        return {"text": text, "ipaUs": "/.../", "ipaUk": "/.../", "raw": reply[:100]}


# ---------------------------------------------------------------------------
# Tool: get_pronunciation_feedback
# ---------------------------------------------------------------------------

GET_PRONUNCIATION_FEEDBACK_SCHEMA = {
    "name": "get_pronunciation_feedback",
    "description": (
        "Sinh phản hồi chi tiết và cá nhân hóa về phát âm dựa trên từ/câu mục tiêu và điểm số. "
        "Trả về errorFeedback, phonemeErrors, và improvementTips phù hợp với trình độ người học."
    ),
    "input_schema": {
        "type": "object",
        "properties": {
            "targetText": {"type": "string", "description": "Từ/câu mục tiêu cần phát âm"},
            "targetIpa": {"type": "string", "description": "IPA của targetText (nếu có)"},
            "overallScore": {"type": "number", "description": "Điểm tổng thể 0-100"},
            "accuracyScore": {"type": "number"},
            "stressScore": {"type": "number"},
            "intonationScore": {"type": "number"},
            "cefrLevel": {"type": "string", "description": "Trình độ người học"}
        },
        "required": ["targetText", "overallScore"]
    }
}


def handle_pronunciation_feedback(
    targetText: str,
    overallScore: float,
    targetIpa: str = "",
    accuracyScore: float = 0,
    stressScore: float = 0,
    intonationScore: float = 0,
    cefrLevel: str = "B1"
) -> dict:
    """Sinh feedback phát âm thông minh từ Gemini."""
    import json

    score_desc = "xuất sắc" if overallScore >= 90 else ("tốt" if overallScore >= 75 else ("trung bình" if overallScore >= 60 else "cần cải thiện"))

    prompt = (
        f"A Vietnamese English learner (CEFR: {cefrLevel}) just practiced pronouncing: '{targetText}'\n"
        f"IPA: {targetIpa or 'not provided'}\n"
        f"Scores: Overall={overallScore}, Accuracy={accuracyScore}, Stress={stressScore}, Intonation={intonationScore}\n"
        f"Performance level: {score_desc}\n\n"
        "Generate personalized pronunciation feedback in Vietnamese. Return JSON:\n"
        "{\n"
        '  "errorFeedback": ["feedback sentence 1 in Vietnamese", "..."],\n'
        '  "phonemeErrors": [{"phoneme": "/æ/", "issue": "vấn đề", "correction": "cách sửa"}],\n'
        '  "improvementTips": ["tip 1 in Vietnamese", "tip 2", "tip 3"],\n'
        '  "encouragement": "Short encouraging message in Vietnamese"\n'
        "}\n"
        "Return ONLY the JSON."
    )

    reply = gemini_service.chat(user_message=prompt)
    if not reply:
        return {
            "errorFeedback": [f"Bạn đã phát âm '{targetText}' với điểm {overallScore:.1f}/100."],
            "phonemeErrors": [],
            "improvementTips": ["Hãy luyện tập thêm với các từ tương tự."],
            "encouragement": "Cố gắng lên! 💪"
        }
    try:
        clean = reply.strip().strip("```json").strip("```").strip()
        return json.loads(clean)
    except Exception:
        return {
            "errorFeedback": [f"Phát âm '{targetText}': {reply[:100]}"],
            "phonemeErrors": [],
            "improvementTips": [],
            "encouragement": "Tiếp tục luyện tập nhé!"
        }

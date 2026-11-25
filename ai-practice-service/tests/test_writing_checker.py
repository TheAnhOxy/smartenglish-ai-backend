import os
import unittest

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from pydantic import ValidationError
from routers.writing import WritingAnalyzeRequest, normalize_analysis

TEXT = "Yesterday I go to the market and buyed some apple. I go home later."


class NormalizeAnalysisTest(unittest.TestCase):
    def test_keeps_only_errors_found_in_text_and_sets_positions(self):
        raw = {
            "errors": [
                {"type": "grammar", "original": "buyed", "suggestion": "bought", "explanation_vi": "Quá khứ của buy", "severity": "major"},
                {"type": "grammar", "original": "not in text", "suggestion": "x"},
                {"type": "unknown", "original": "apple", "suggestion": "apples"},
            ],
            "scores": {"task_achievement": 6.3, "coherence_cohesion": "7", "lexical_resource": 12, "grammatical_range": None},
            "rewritten_text": "Yesterday I went to the market and bought some apples.",
            "summary_vi": "Cần chú ý thì quá khứ.",
        }
        result = normalize_analysis(raw, TEXT)
        self.assertEqual([e["original"] for e in result["errors"]], ["buyed", "apple"])
        first = result["errors"][0]
        self.assertEqual(TEXT[first["position_start"]:first["position_end"]], "buyed")
        self.assertEqual(result["errors"][1]["type"], "grammar")  # loại lạ → grammar
        self.assertEqual(result["scoring_detail"], {
            "task_achievement": 6.5, "coherence_cohesion": 7.0, "lexical_resource": 9.0, "grammatical_range": 0.0})

    def test_repeated_phrase_maps_to_distinct_positions(self):
        raw = {"errors": [
            {"original": "I go", "suggestion": "I went"},
            {"original": "I go", "suggestion": "I went"},
        ], "rewritten_text": "ok"}
        result = normalize_analysis(raw, TEXT)
        starts = [e["position_start"] for e in result["errors"]]
        self.assertEqual(len(set(starts)), 2)

    def test_missing_rewrite_is_rejected(self):
        self.assertIsNone(normalize_analysis({"errors": []}, TEXT))
        self.assertIsNone(normalize_analysis("not a dict", TEXT))


class RequestValidationTest(unittest.TestCase):
    def test_requires_twenty_words(self):
        with self.assertRaises(ValidationError):
            WritingAnalyzeRequest(text="too short text", writingType="essay")
        ok = WritingAnalyzeRequest(text=" ".join(["word"] * 20), writingType="email")
        self.assertEqual(ok.writingType, "email")


if __name__ == "__main__":
    unittest.main()


def test_detailed_feedback_fields_are_cleaned():
    text = "Yesterday I go to the market and buy some apple for my family because they like apples very much."
    result = normalize_analysis({
        "errors": [{"type": "grammar", "original": "go", "suggestion": "went", "severity": "major"}],
        "scores": {"task_achievement": 6},
        "rewritten_text": "Yesterday I went to the market.",
        "criteria_comments_vi": {"task_achievement": "Đủ ý", "unknown": "x"},
        "strengths_vi": ["Ý rõ ràng", "", 3],
        "improvements_vi": "not a list",
    }, text)
    assert result["errors"][0]["severity"] == "major"
    assert set(result["criteria_comments_vi"]) == {"task_achievement", "coherence_cohesion", "lexical_resource", "grammatical_range"}
    assert result["criteria_comments_vi"]["task_achievement"] == "Đủ ý"
    assert result["strengths_vi"] == ["Ý rõ ràng", "3"]
    assert result["improvements_vi"] == []

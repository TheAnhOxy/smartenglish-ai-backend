"""Kiểm thử pipeline chấm Viết lai: đặc trưng, ERRANT, hợp nhất luật ↔ LLM, trần điểm, self-consistency."""
import asyncio
import os
import unittest
from unittest import mock

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from pydantic import ValidationError

from assessment import gec_alignment, languagetool_client, text_features, writing_pipeline as wp
from routers.writing import WritingAnalyzeRequest

TEXT = ("Yesterday I go to the market and buyed some apple. I think shopping is good because it make me happy.\n"
        "In conclusion, I like market very much and I go there every weeks.")
CORRECTED = ("Yesterday I went to the market and bought some apples. I think shopping is good because it makes me happy.\n"
             "In conclusion, I like the market very much and I go there every week.")
LLM_RAW = {
    "corrected_text": CORRECTED,
    "errors": [
        {"original": "buyed", "suggestion": "bought", "explanation_vi": "Quá khứ của buy là bought", "severity": "major"},
        {"original": "không có trong bài", "suggestion": "x"},
    ],
    "scores": {"task_achievement": 6, "coherence_cohesion": 6.5, "lexical_resource": 6, "grammatical_range": 7},
    "rewritten_text": "Yesterday I went to the market...",
    "summary_vi": "Cần chú ý thì quá khứ.",
    "criteria_comments_vi": {"task_achievement": "Đủ ý", "unknown": "x"},
    "strengths_vi": ["Ý rõ ràng", "", 3],
    "improvements_vi": "not a list",
}
RULE_HITS = [{"offset": 12, "length": 2, "rule_id": "HE_VERB_AGR", "category": "GRAMMAR", "errant_category": "UNK",
              "message": "verb agreement", "replacements": ["went"]}]


def run_pipeline(llm_results, rule_hits=RULE_HITS, text=TEXT, writing_type="essay", split=None):
    """llm_results = [kết quả lượt chính, mẫu chấm phụ 1, mẫu chấm phụ 2...].
    Nhận diện lượt theo prompt (không theo thứ tự gọi: các lượt chạy song song nên thứ tự không cố định).
    Khi tách lượt (writing.llm_split), mọi lượt chính cùng nhận "kết quả lượt chính" và chỉ giữ trường được giao."""
    main, samples = llm_results[0], iter(llm_results[1:])

    def fake_llm(prompt, system, *a, **k):
        if '"corrected_text"' in system or '"rewritten_text"' in system:
            return main
        return next(samples)

    async def fake_check(t):
        return rule_hits if t == text else []

    real_param = wp.param

    def param(path, default=None):
        if split is not None and path == "writing.llm_split.enabled":
            return split
        return real_param(path, default)

    with mock.patch.object(wp.gemini_service, "generate_json_meta", side_effect=fake_llm), \
            mock.patch.object(languagetool_client, "check", fake_check), \
            mock.patch.object(wp, "param", param):
        return asyncio.run(wp.analyze(text, writing_type, "a short essay"))


class AlignmentTest(unittest.TestCase):
    def test_errant_classifies_standard_error_types(self):
        codes = {(e["original"], e["code"]) for e in gec_alignment.align(TEXT, CORRECTED)}
        self.assertIn(("go", "R:VERB:TENSE"), codes)
        self.assertIn(("buyed", "R:VERB:INFL"), codes)
        self.assertIn(("apple", "R:NOUN:NUM"), codes)
        self.assertIn(("make", "R:VERB:SVA"), codes)

    def test_positions_point_to_original_text(self):
        for e in gec_alignment.align(TEXT, CORRECTED):
            self.assertEqual(TEXT[e["start"]:e["end"]], e["original"])

    def test_missing_word_is_attached_to_next_word(self):
        edits = gec_alignment.align("I like market.", "I like the market.")
        self.assertEqual(edits[0]["code"], "M:DET")
        self.assertEqual((edits[0]["original"], edits[0]["suggestion"]), ("market", "the market"))

    def test_deletion_leaves_no_double_space(self):
        """Lỗi tìm ra qua thực nghiệm JFLEG: xoá từ/dấu câu để lại hai dấu cách."""
        for src, cor, expected in [
            ("Others who do not have this concept they will sell wood.", "Others who do not have this concept will sell wood.",
             "Others who do not have this concept will sell wood."),
            ("Video is convenient , but , if teachers care .", "Video is convenient, but if teachers care.",
             "Video is convenient , but if teachers care ."),
        ]:
            edits = gec_alignment.align(src, cor)
            fixed = wp.apply_edits(src, [{"position_start": e["start"], "position_end": e["end"], "suggestion": e["suggestion"]}
                                         for e in edits])
            self.assertEqual(fixed, expected)
            self.assertNotIn("  ", fixed)

    def test_missing_punctuation_attaches_to_previous_word(self):
        """Dấu phẩy thiếu gắn vào từ trước → trùng vị trí với gợi ý LanguageTool, không thành ", ,"."""
        edits = gec_alignment.align("Hence from the start it grows.", "Hence, from the start it grows.")
        self.assertEqual((edits[0]["original"], edits[0]["suggestion"], edits[0]["code"]), ("Hence", "Hence,", "M:PUNCT"))
        hits = [{"offset": 0, "length": 5, "rule_id": "COMMA", "category": "PUNCTUATION", "errant_category": "PUNCT",
                 "message": "comma", "replacements": ["Hence,"]}]
        merged = wp.merge_errors("Hence from the start it grows.", edits, [], hits)
        self.assertEqual(len(merged), 1)
        self.assertEqual(merged[0]["source"], "both")

    def test_insertion_merges_with_edit_of_same_word(self):
        """Lỗi tìm ra qua JFLEG: "concern" vừa thiếu "are" vừa sai dạng → phải ra "are concerned", không phải "are concern"."""
        src = "if teachers concern about students"
        edits = gec_alignment.align(src, "if teachers are concerned about students")
        fixed = wp.apply_edits(src, [{"position_start": e["start"], "position_end": e["end"], "suggestion": e["suggestion"]}
                                     for e in edits])
        self.assertEqual(fixed, "if teachers are concerned about students")
        self.assertEqual(len(edits), 1)

    def test_llm_listed_duplicate_with_other_anchor_is_dropped(self):
        """Lỗi tìm ra trên production: LLM liệt kê "and I" → ", and I" trùng với edit "happy" → "happy," → "happy,, and I"."""
        src = "it make me happy and I meet many friend there."
        cor = "it makes me happy, and I meet many friends there."
        items = [{"original": "and I", "suggestion": ", and I", "explanation_vi": "Thêm dấu phẩy", "severity": "minor"}]
        merged = wp.merge_errors(src, gec_alignment.align(src, cor), items, [])
        self.assertEqual(wp.apply_edits(src, merged), cor)

    def test_identical_text_has_no_edits(self):
        self.assertEqual(gec_alignment.align(TEXT, TEXT), [])


class FeaturesTest(unittest.TestCase):
    def test_features_are_measured(self):
        f = text_features.extract(TEXT)
        self.assertEqual(f["word_count"], 33)
        self.assertEqual(f["paragraph_count"], 1)
        self.assertGreater(f["mtld"], 0)
        self.assertIn("conclusion", f["connectives"]["by_type"])
        self.assertIsNotNone(f["readability"])

    def test_mtld_lower_for_repetitive_text(self):
        varied = text_features.words("The quick brown fox jumps over a lazy dog while birds sing near green trees today")
        repetitive = text_features.words("the dog the dog the dog the dog the dog the dog the dog the dog")
        self.assertGreater(text_features.mtld(varied), text_features.mtld(repetitive))


class PipelineTest(unittest.TestCase):
    """Chạy ở chế độ cấu hình hiện hành (tách lượt). SingleCallPipelineTest chạy lại y hệt ở chế độ một lượt (cũ)."""
    SPLIT = None

    def run_pipeline(self, *args, **kwargs):
        return run_pipeline(*args, split=self.SPLIT, **kwargs)

    def test_merges_rule_and_llm_sources(self):
        sample = ({"scores": {"task_achievement": 5.5, "coherence_cohesion": 6, "lexical_resource": 6, "grammatical_range": 6.5}}, "m")
        result = self.run_pipeline([(LLM_RAW, "gemini-test"), sample, sample])
        by_original = {e["original"]: e for e in result["errors"]}
        self.assertEqual(by_original["go"]["source"], "both")  # luật và LLM cùng bắt
        self.assertEqual(by_original["buyed"]["source"], "llm")
        self.assertEqual(by_original["buyed"]["explanation_vi"], "Quá khứ của buy là bought")
        self.assertTrue(by_original["apple"]["explanation_vi"])  # không có lời giải thích LLM → mẫu theo mã lỗi
        self.assertNotIn("không có trong bài", by_original)  # LLM trích sai văn bản → bị loại
        for e in result["errors"]:
            self.assertEqual(TEXT[e["position_start"]:e["position_end"]], e["original"])
        self.assertEqual(result["method"]["agreement"]["both"], 1)
        self.assertEqual(result["method"]["pipeline"][2]["model"], "gemini-test")

    def test_scores_use_median_then_feature_caps(self):
        sample = ({"scores": {"task_achievement": 5.5, "coherence_cohesion": 6, "lexical_resource": 6, "grammatical_range": 6.5}}, "m")
        result = self.run_pipeline([(LLM_RAW, "m"), sample, sample])
        self.assertEqual(result["method"]["llm_median"]["grammatical_range"], 6.5)
        # 33 từ / yêu cầu 150 từ và mật độ lỗi cao → bị giới hạn, có ghi lý do
        self.assertEqual(result["scoring_detail"]["task_achievement"], 5.0)
        self.assertLess(result["scoring_detail"]["grammatical_range"], 6.5)
        reasons = {a["criterion"] for a in result["method"]["adjustments"]}
        self.assertEqual(reasons, {"task_achievement", "grammatical_range"})
        self.assertEqual(result["method"]["score_samples"], 3)

    def test_failed_extra_samples_still_return_result(self):
        result = self.run_pipeline([(LLM_RAW, "m"), (None, None), (None, None)], rule_hits=None)
        self.assertEqual(result["method"]["score_samples"], 1)
        self.assertEqual(result["method"]["consistency"], "unknown")
        self.assertEqual(result["method"]["pipeline"][1]["status"], "unavailable")

    def test_llm_failure_returns_none(self):
        self.assertIsNone(self.run_pipeline([(None, None), (None, None), (None, None)]))

    def test_output_fields_are_cleaned(self):
        result = self.run_pipeline([(LLM_RAW, "m"), (None, None), (None, None)])
        self.assertEqual(set(result["criteria_comments_vi"]), set(wp.CRITERIA))
        self.assertEqual(result["criteria_comments_vi"]["task_achievement"], "Đủ ý")
        self.assertEqual(result["strengths_vi"], ["Ý rõ ràng", "3"])
        self.assertEqual(result["improvements_vi"], [])


class SingleCallPipelineTest(PipelineTest):
    """Logic cũ (một lượt LLM, writing.llm_split.enabled = false) phải cho đúng kết quả như trước."""
    SPLIT = False


class SplitPipelineTest(unittest.TestCase):
    """Tách lượt chính thành nhiều lượt song song: mỗi lượt chỉ được giao (và chỉ giữ) đúng trường của mình."""

    def test_prompts_ask_only_assigned_fields(self):
        parts = wp.param("writing.llm_split.parts")
        all_fields = [f for fields in parts.values() for f in fields]
        self.assertEqual(sorted(all_fields), sorted(wp.FIELD_SPECS))  # đủ mọi trường, không trùng
        gec = wp.system_prompt_for(parts["gec"])
        review = wp.system_prompt_for(parts["review"])
        self.assertIn('"corrected_text"', gec)
        self.assertNotIn('"rewritten_text"', gec)
        self.assertNotIn("band descriptors", gec)
        self.assertIn('"rewritten_text"', review)
        self.assertIn("band descriptors", review)
        self.assertNotIn('"corrected_text"', review)

    def test_single_prompt_still_has_every_field(self):
        prompt = wp.gec_system_prompt()
        for field in wp.FIELD_SPECS:
            self.assertIn(f'"{field}"', prompt)
        self.assertIn("Every edit in corrected_text must also appear in errors", prompt)

    def test_review_failure_keeps_corrections(self):
        gec_only = {k: LLM_RAW[k] for k in ("corrected_text", "errors")}
        raw, model = wp.merge_part_results([(gec_only, "m1"), (None, None)],
                                           [["corrected_text", "errors"], ["scores", "rewritten_text"]])
        self.assertEqual((raw["corrected_text"], model), (CORRECTED, "m1"))
        self.assertNotIn("scores", raw)

    def test_gec_failure_fails_whole_analysis(self):
        self.assertEqual(wp.merge_part_results([(None, None), (LLM_RAW, "m2")],
                                               [["corrected_text", "errors"], ["scores"]]), (None, None))

    def test_parts_keep_only_their_fields(self):
        raw, _ = wp.merge_part_results([({"corrected_text": "A", "scores": {"x": 1}}, "m"), ({"scores": {"y": 2}}, "m")],
                                       [["corrected_text"], ["scores"]])
        self.assertEqual(raw, {"corrected_text": "A", "scores": {"y": 2}})


class ScoringTest(unittest.TestCase):
    def test_ielts_rounding(self):
        self.assertEqual(wp.round_band(6.25), 6.5)
        self.assertEqual(wp.round_band(6.75), 7.0)
        self.assertEqual(wp.round_band(6.1), 6.0)
        self.assertEqual(wp.round_band(12), 9.0)

    def test_consistency_levels(self):
        same = {c: 6.0 for c in wp.CRITERIA}
        self.assertEqual(wp.combine_scores([same, same, same], {})["consistency"], "high")
        spread = [{c: 5.0 for c in wp.CRITERIA}, {c: 6.0 for c in wp.CRITERIA}, {c: 7.0 for c in wp.CRITERIA}]
        combined = wp.combine_scores(spread, {})
        self.assertEqual(combined["consistency"], "low")
        self.assertEqual(combined["overall_band"], 6.0)


class RequestValidationTest(unittest.TestCase):
    def test_requires_minimum_words(self):
        with self.assertRaises(ValidationError):
            WritingAnalyzeRequest(text="too short text", writingType="essay")
        ok = WritingAnalyzeRequest(text=" ".join(["word"] * 20), writingType="email")
        self.assertEqual(ok.writingType, "email")


if __name__ == "__main__":
    unittest.main()

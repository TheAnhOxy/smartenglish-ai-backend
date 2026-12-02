"""Kiểm thử Nghe/Đọc (kỹ năng con, Elo/Rasch), mô hình người học (EWMA, CI, hồi quy) và Coach Agent (tool + verifier)."""
import asyncio
import os
import unittest
from datetime import datetime, timedelta, timezone
from types import SimpleNamespace
from unittest import mock

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from agents import coach_agent
from assessment import comprehension as comp, learner_model as lm
from routers import practice_feedback as pf


class SubskillTest(unittest.TestCase):
    def test_keyword_rules_then_part_default(self):
        self.assertEqual(comp.classify("What will the man most likely do next?", "PART_3")[0], "PREDICTION")
        self.assertEqual(comp.classify("What does the woman imply about the schedule?", "PART_3")[0], "INFERENCE")
        self.assertEqual(comp.classify("What is the purpose of the email?", "PART_7")[0], "GIST")
        self.assertEqual(comp.classify("The word 'cover' in paragraph 2 is closest in meaning to", "PART_7")[0], "VOCAB_IN_CONTEXT")
        self.assertEqual(comp.classify("What is NOT mentioned about the hotel?", "PART_7")[0], "NOT_TRUE")
        self.assertEqual(comp.classify("Look at the graphic. Which gate?", "PART_4")[0], "GRAPHIC")
        # Part 5 không áp luật từ khoá ("what" trong câu không có nghĩa là hỏi chi tiết)
        self.assertEqual(comp.classify("I know what you ____", "PART_5")[0], "SENTENCE_COMPLETION")
        self.assertEqual(comp.classify(None, None)[0], "OTHER")


class EloTest(unittest.TestCase):
    def test_rasch_probability(self):
        self.assertAlmostEqual(comp.p_correct(0, 0), 0.5)
        self.assertGreater(comp.p_correct(1, 0), comp.p_correct(0, 0))

    def test_correct_on_hard_item_gains_more_than_on_easy_item(self):
        hard, _, _ = comp.elo_update(0.0, 0, 2.0, 0, True)
        easy, _, _ = comp.elo_update(0.0, 0, -2.0, 0, True)
        self.assertGreater(hard, easy)
        self.assertGreater(easy, 0)

    def test_item_gets_harder_when_answered_wrong(self):
        _, b, _ = comp.elo_update(0.0, 0, 0.0, 0, False)
        self.assertGreater(b, 0)

    def test_k_factor_decays(self):
        self.assertGreater(comp.k_factor(0.4, 0.1, 20, 0), comp.k_factor(0.4, 0.1, 20, 100))

    def test_session_updates_subskill_and_overall(self):
        items = [{"itemId": "q1", "part": "PART_3", "question": "What does the man imply?", "correct": False},
                 {"itemId": "q2", "part": "PART_3", "question": "What does the woman suggest?", "correct": False},
                 {"itemId": "q3", "part": "PART_1", "question": "", "correct": True},
                 {"itemId": "q4", "part": "PART_2", "question": "", "correct": None}]
        r = comp.run_session(items, {}, {}, "B1")
        subs = {s["subskill"]: s for s in r["subskills"]}
        self.assertEqual(subs["INFERENCE"]["accuracy"], 0)
        self.assertEqual(subs["PHOTO_DESCRIPTION"]["accuracy"], 100)
        self.assertEqual(subs["QUESTION_RESPONSE"]["total"], 1)  # bỏ trống tính là sai
        self.assertLess(subs["INFERENCE"]["ability"], subs["PHOTO_DESCRIPTION"]["ability"])
        self.assertEqual(r["overall"]["attempts"], 4)
        self.assertIn(r["overall"]["cefr"], {"A1", "A2", "B1", "B2", "C1"})

    def test_elo_recovers_true_ability_ordering(self):
        """Mô phỏng: người giỏi hơn (θ thật cao hơn) phải được ước lượng cao hơn sau đủ nhiều câu."""
        import random
        rng = random.Random(7)
        items = {f"i{k}": rng.uniform(-2, 2) for k in range(60)}
        estimates = {}
        for true_theta in (-1.0, 0.0, 1.5):
            abil, diff = {}, {}
            for _ in range(4):
                batch = [{"itemId": i, "part": "PART_5", "question": "",
                          "correct": rng.random() < comp.p_correct(true_theta, b)} for i, b in items.items()]
                res = comp.run_session(batch, abil, diff, "B1")
                abil = res["abilities"]
            estimates[true_theta] = abil["ALL"][0]
        self.assertLess(estimates[-1.0], estimates[0.0])
        self.assertLess(estimates[0.0], estimates[1.5])


class LearnerModelTest(unittest.TestCase):
    def test_ewma_weights_recent_sessions(self):
        self.assertGreater(lm.ewma([40, 40, 40, 90]), sum([40, 40, 40, 90]) / 4)
        self.assertIsNone(lm.ewma([]))

    def test_ci_shrinks_with_more_sessions(self):
        self.assertGreater(lm.ci95([60, 80]), lm.ci95([60, 80] * 10))
        self.assertIsNone(lm.ci95([70]))

    def test_trend_detects_steady_improvement(self):
        now = datetime(2026, 11, 1, tzinfo=timezone.utc)
        pts = [{"score": 50 + 3 * i, "created_at": now + timedelta(days=3 * i)} for i in range(8)]
        tr = lm.trend(pts)
        self.assertEqual(tr["direction"], "up")
        self.assertAlmostEqual(tr["slope_per_week"], 7.0, delta=0.1)

    def test_noisy_flat_series_is_stable(self):
        now = datetime(2026, 11, 1, tzinfo=timezone.utc)
        pts = [{"score": s, "created_at": (now + timedelta(days=i)).isoformat()} for i, s in enumerate([70, 60, 75, 62, 71, 66])]
        self.assertEqual(lm.trend(pts)["direction"], "stable")

    def test_too_few_points_gives_no_trend(self):
        self.assertIsNone(lm.trend([{"score": 50, "created_at": None}])["direction"])

    def test_confidence(self):
        self.assertEqual(lm.confidence(10, 5), "high")
        self.assertEqual(lm.confidence(3, 30), "medium")
        self.assertEqual(lm.confidence(1, None), "low")


class SessionScoringTest(unittest.TestCase):
    def test_measured_score_overrides_llm(self):
        fb = pf.apply_measured_score({"overall_score": 90}, 61.6)
        self.assertEqual((fb["overall_score"], fb["llm_overall_score"], fb["score_source"]), (62, 90, "measured"))
        self.assertEqual(pf.apply_measured_score({"overall_score": 70}, None)["score_source"], "llm_rubric")

    def test_subskill_breakdown(self):
        out = pf.subskill_breakdown([{"itemId": "1", "part": "PART_7", "question": "What is suggested about Ms. Lee?", "correct": False},
                                     {"itemId": "2", "part": "PART_7", "question": "When will the store open?", "correct": True}])
        self.assertEqual([s["subskill"] for s in out], ["INFERENCE", "DETAIL"])


SNAPSHOT = {
    "skills": [
        {"skill": "LISTENING", "label": "Nghe hiểu", "sessions": 4, "ewma_score": 58.2, "ci95": 9.1, "confidence": "medium",
         "trend": {"direction": "down", "slope_per_week": -4.5}},
        {"skill": "WRITING", "label": "Viết", "sessions": 3, "ewma_score": 74.0, "ci95": 5.0, "confidence": "medium",
         "trend": {"direction": "stable", "slope_per_week": 0.4}},
    ],
    "top_errors": [{"skill": "WRITING", "code": "R:VERB:TENSE", "label_vi": "Dùng sai thì của động từ", "count": 7}],
    "abilities": {"LISTENING": [{"subskill": "INFERENCE", "label_vi": "Suy luận", "ability": 31, "cefr": "A2", "attempts": 9},
                                {"subskill": "ALL", "label_vi": "Tổng", "ability": 52, "cefr": "B1", "attempts": 30}]},
    "recent": [],
}


class VerifierTest(unittest.TestCase):
    def test_accepts_numbers_from_tools(self):
        coach = {"summary_vi": "Nghe hiểu 58 điểm, Viết 74 điểm.", "focus_vi": ["Lỗi thì lặp 7 lần"], "plan_vi": ["Làm 3 bài"],
                 "evidence": [{"claim_vi": "x", "tool": "get_skill_summary"}]}
        calls = [("get_skill_summary", {"skills": SNAPSHOT["skills"]}), ("get_top_errors", {"errors": SNAPSHOT["top_errors"]})]
        self.assertEqual(coach_agent.verify(coach, calls), [])

    def test_rejects_invented_numbers_and_uncalled_tools(self):
        coach = {"summary_vi": "Bạn đạt 95 điểm nghe.", "focus_vi": [], "plan_vi": [],
                 "evidence": [{"claim_vi": "x", "tool": "get_top_errors"}]}
        problems = coach_agent.verify(coach, [("get_skill_summary", {"skills": SNAPSHOT["skills"]})])
        self.assertTrue(any("95" in p for p in problems))
        self.assertTrue(any("get_top_errors" in p for p in problems))

    def test_fallback_is_built_from_data(self):
        fb = coach_agent.fallback_coach(SNAPSHOT)
        self.assertIn("Viết", fb["summary_vi"])
        self.assertIn("Nghe hiểu", fb["summary_vi"])
        self.assertTrue(any("7 lần" in f for f in fb["focus_vi"]))
        self.assertEqual(len(fb["plan_vi"]), 3)
        self.assertEqual(coach_agent.verify(fb, [("learner_model", SNAPSHOT)]), [])


def _part(text=None, call=None):
    return SimpleNamespace(text=text, function_call=call, thought=False)


def _resp(*parts):
    return SimpleNamespace(candidates=[SimpleNamespace(content=SimpleNamespace(role="model", parts=list(parts)))])


class AgentLoopTest(unittest.TestCase):
    def run_agent(self, responses):
        seq = iter(responses)

        async def fake_generate(**kwargs):
            return next(seq)

        client = SimpleNamespace(aio=SimpleNamespace(models=SimpleNamespace(generate_content=fake_generate)))
        with mock.patch.object(coach_agent.gemini_service, "client", client), \
                mock.patch.object(coach_agent.model_health, "available", return_value=["gemini-test"]), \
                mock.patch.object(coach_agent.types.Part, "from_function_response",
                                  side_effect=lambda name, response: SimpleNamespace(function_response=SimpleNamespace(id=None))):
            return asyncio.run(coach_agent.coach(SNAPSHOT))

    def test_agent_calls_tools_then_answers(self):
        call = SimpleNamespace(name="get_skill_summary", args={}, id=None)
        final = '{"summary_vi": "Viết đạt 74 điểm, Nghe hiểu 58.2 điểm.", "focus_vi": ["Nghe hiểu giảm 4.5 điểm/tuần"], ' \
                '"plan_vi": ["a", "b", "c"], "evidence": [{"claim_vi": "x", "tool": "get_skill_summary"}]}'
        result = self.run_agent([_resp(_part(call=call)), _resp(_part(text=final))])
        self.assertEqual(result["method"]["kind"], "agent")
        self.assertEqual(result["method"]["tools_called"], ["get_skill_summary"])

    def test_agent_hallucination_falls_back_after_one_retry(self):
        call = SimpleNamespace(name="get_skill_summary", args={}, id=None)
        bad = '{"summary_vi": "Bạn đạt 99 điểm.", "focus_vi": [], "plan_vi": [], "evidence": []}'
        result = self.run_agent([_resp(_part(call=call)), _resp(_part(text=bad)), _resp(_part(text=bad))])
        self.assertEqual(result["method"]["kind"], "rule_fallback")
        self.assertIn("Viết", result["summary_vi"])


if __name__ == "__main__":
    unittest.main()

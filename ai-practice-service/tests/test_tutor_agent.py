import asyncio
import os
import unittest
from unittest import mock

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost', 'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from agents import tutor_agent as ta
from services import model_health


def run(coro):
    return asyncio.run(coro)


class PlannerTest(unittest.TestCase):
    def _plan(self, message, data):
        from services.gemini_service import gemini_service
        with mock.patch.object(gemini_service, "generate_json", return_value=data) as gen:
            intent = run(ta.plan(message, []))
        return intent, gen

    def test_uses_llm_plan_and_keeps_only_terms_in_message(self):
        intent, gen = self._plan("Phân biệt affect và effect cho tôi với",
                                 {"intent": "compare", "terms": ["affect", "effect", "impact"]})
        self.assertEqual(intent.kind, "compare")
        self.assertEqual(intent.words, ["affect", "effect"])  # "impact" không có trong câu → bỏ
        self.assertIn("Latest message: Phân biệt affect và effect", gen.call_args.args[0])

    def test_invalid_or_failed_plan_falls_back_to_general(self):
        self.assertEqual(self._plan("xin chào", {"intent": "hack", "terms": "x"})[0].kind, "general")
        self.assertEqual(self._plan("xin chào", None)[0].kind, "general")
        self.assertEqual(self._plan("xin chào", None)[0].words, [])


class PromptTest(unittest.TestCase):
    def test_grounding_and_template(self):
        intent = ta.Intent("compare", ["affect", "effect"])
        prompt = ta.build_prompt(intent, "B1", "General", [{"word": "affect", "ipa": "/əˈfekt/", "pos": "verb", "vi": "ảnh hưởng"}])
        self.assertIn('"affect" and "effect"', prompt)
        self.assertIn("VERIFIED DICTIONARY DATA", prompt)
        self.assertIn("IPA (US): /əˈfekt/", prompt)
        self.assertIn("Learner level: B1", prompt)

    def test_clean_reply_rejects_empty_and_leaks(self):
        self.assertIsNone(ta.clean_reply(""))
        self.assertIsNone(ta.clean_reply("ok"))
        self.assertIsNone(ta.clean_reply("TASK: Distinguish the words ..."))
        self.assertEqual(ta.clean_reply("**affect** là động từ, **effect** là danh từ."), "**affect** là động từ, **effect** là danh từ.")


class FallbackTest(unittest.TestCase):
    def setUp(self):
        model_health.reset()

    def tearDown(self):
        model_health.reset()

    def test_skips_failing_and_empty_models_then_answers(self):
        agent = ta.TutorAgent.__new__(ta.TutorAgent)
        err = Exception("quota"); err.code = 429
        calls = []

        async def fake_call(model, system, history, message, timeout):
            calls.append((model, timeout))
            if model == "m1":
                raise err
            if model == "m2":
                return None  # rỗng / lộ prompt
            return "**affect** (v) ảnh hưởng tới; **effect** (n) kết quả."

        agent._call = fake_call
        with mock.patch.object(ta.config, "GEMINI_MODELS", ["m1", "m2", "m3"]), \
                mock.patch.object(ta, "plan", new=mock.AsyncMock(return_value=ta.Intent("compare", ["affect", "effect"]))), \
                mock.patch.object(ta, "lookup_dictionary", new=mock.AsyncMock(return_value=[])) as lookup:
            res = run(agent.reply("Phân biệt affect và effect", "B1", []))
        lookup.assert_awaited_once_with(["affect", "effect"])
        self.assertTrue(res["success"])
        self.assertEqual(res["model"], "m3")
        self.assertEqual(res["intent"], "compare")
        self.assertTrue(all(t <= 11 for _, t in calls))  # mỗi model có giới hạn thời gian riêng
        # model hết quota bị bỏ qua ở lượt sau
        self.assertNotIn("m1", model_health.available(["m1", "m2", "m3"])[:1])

    def test_all_failed_returns_error(self):
        agent = ta.TutorAgent.__new__(ta.TutorAgent)
        agent._call = mock.AsyncMock(side_effect=Exception("down"))
        with mock.patch.object(ta.config, "GEMINI_MODELS", ["m1"]), \
                mock.patch.object(ta, "plan", new=mock.AsyncMock(return_value=ta.Intent("general"))):
            res = run(agent.reply("hello there friend", "B1", []))
        self.assertFalse(res["success"])
        self.assertIn("Không thể kết nối", res["error"])


if __name__ == "__main__":
    unittest.main()

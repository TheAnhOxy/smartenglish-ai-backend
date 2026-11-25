import asyncio
import base64
import os
import unittest
from unittest import mock

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from fastapi import HTTPException

from agents import pronunciation_agent as pa
from middleware.auth_middleware import CurrentIdentity
from routers import speaking

USER = CurrentIdentity(user_id=9001, role="STUDENT", plan="FREE")
AUDIO = base64.b64encode(b"\x00" * 4000).decode()
GOOD = {
    "stress": 70, "intonation": 90, "fluency": 120,
    "phonemeErrors": [{"phoneme": "/h/", "issue": "Thiếu hơi", "correction": "Bật hơi"}, "x"],
    "errorFeedback": ["Âm /h/ yếu", 3], "improvementTips": ["a", "b", "c", "d"],
    "encouragement": "Tốt lắm",
}
TARGET = "I have a reservation under the name David."


def run(coro):
    return asyncio.run(coro)


class AccuracyTest(unittest.TestCase):
    def test_exact_sentence_is_100_wrong_sentence_is_low(self):
        self.assertEqual(pa.word_accuracy("i have a reservation under the name david", TARGET), 100.0)
        self.assertLess(pa.word_accuracy("Could you recommend a good restaurant nearby?", TARGET), 30)

    def test_single_word_uses_characters(self):
        self.assertEqual(pa.word_accuracy("Think.", "think"), 100.0)
        self.assertLess(pa.word_accuracy("sink", "think"), 80)
        self.assertEqual(pa.word_accuracy("", "think"), 0.0)

    def test_parse_json_text_handles_markdown_fence(self):
        self.assertEqual(pa.parse_json_text('```json\n{"a": 1}\n```'), {"a": 1})
        self.assertIsNone(pa.parse_json_text("no json"))


class NormalizeTest(unittest.TestCase):
    def test_accuracy_comes_from_transcript_not_ai(self):
        result = pa.normalize_assessment(GOOD, TARGET, TARGET)
        self.assertEqual(result["accuracyScore"], 100.0)
        self.assertEqual(result["fluencyScore"], 100.0)
        self.assertEqual(result["overallScore"], 93.3)
        self.assertEqual(len(result["phonemeErrors"]), 1)
        self.assertEqual(result["errorFeedback"], ["Âm /h/ yếu"])
        self.assertEqual(len(result["improvementTips"]), 3)

    def test_wrong_sentence_caps_every_score(self):
        result = pa.normalize_assessment(GOOD, "Could you recommend a good restaurant nearby?", TARGET)
        self.assertLess(result["overallScore"], 40)
        self.assertLessEqual(result["fluencyScore"], result["accuracyScore"] + 25)

    def test_ai_failure_or_missing_scores_is_503(self):
        for raw in (None, "text", {**GOOD, "stress": "n/a"}):
            with self.assertRaises(pa.PronunciationError) as ctx:
                pa.normalize_assessment(raw, TARGET, TARGET)
            self.assertEqual(ctx.exception.status, 503)


class EvaluateEndpointTest(unittest.TestCase):
    def test_no_audio_returns_422_without_calling_ai(self):
        with mock.patch.object(pa, "_ask_gemini") as ask:
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.evaluate_pronunciation(
                    speaking.PronunciationEvaluateRequest(targetText="hello"), USER))
        self.assertEqual(ctx.exception.status_code, 422)
        ask.assert_not_called()

    def test_tiny_audio_is_rejected(self):
        req = speaking.PronunciationEvaluateRequest(targetText="hello", audioBase64=base64.b64encode(b"x" * 10).decode())
        with self.assertRaises(HTTPException) as ctx:
            run(speaking.evaluate_pronunciation(req, USER))
        self.assertEqual(ctx.exception.status_code, 422)

    def test_silence_is_422_and_scoring_is_skipped(self):
        req = speaking.PronunciationEvaluateRequest(targetText=TARGET, audioBase64=AUDIO)
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=(None, False))),                 mock.patch.object(pa, "_ask_gemini") as ask:
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.evaluate_pronunciation(req, USER))
        self.assertEqual(ctx.exception.status_code, 422)
        ask.assert_not_called()

    def test_blind_transcript_then_scoring(self):
        req = speaking.PronunciationEvaluateRequest(targetText=TARGET, audioBase64=AUDIO, audioMimeType="audio/x-m4a")
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=(TARGET, False))) as tr,                 mock.patch.object(pa, "_ask_gemini", return_value=GOOD) as ask,                 mock.patch.object(pa.PronunciationAgent, "_record_activity", new=mock.AsyncMock()):
            res = run(speaking.evaluate_pronunciation(req, USER))
        self.assertEqual(tr.call_args.args[1], "audio/mp4")
        audio, mime, prompt = ask.call_args.args
        self.assertEqual(len(audio), 4000)
        self.assertIn("actually said: " + TARGET, prompt)
        self.assertEqual(res["data"]["accuracyScore"], 100.0)
        self.assertEqual(res["data"]["transcribedText"], TARGET)

    def test_gemini_down_returns_503(self):
        req = speaking.PronunciationEvaluateRequest(targetText="hello", audioBase64=AUDIO)
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=("hello", False))),                 mock.patch.object(pa, "_ask_gemini", return_value=None):
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.evaluate_pronunciation(req, USER))
        self.assertEqual(ctx.exception.status_code, 503)


class TranscribeEndpointTest(unittest.TestCase):
    def test_ai_down_is_503_not_speak_louder(self):
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=(None, True))):
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.transcribe_speech(speaking.TranscribeRequest(audioBase64=AUDIO), USER))
        self.assertEqual(ctx.exception.status_code, 503)
        self.assertIn("quá tải", ctx.exception.detail)

    def test_pronunciation_ai_down_is_503(self):
        req = speaking.PronunciationEvaluateRequest(targetText="hello", audioBase64=AUDIO)
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=(None, True))):
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.evaluate_pronunciation(req, USER))
        self.assertEqual(ctx.exception.status_code, 503)

    def test_returns_transcript(self):
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=("I have a reservation", False))) as tr:
            res = run(speaking.transcribe_speech(speaking.TranscribeRequest(audioBase64=AUDIO, audioMimeType="audio/m4a"), USER))
        self.assertEqual(res["data"]["transcript"], "I have a reservation")
        self.assertEqual(tr.call_args.args[1], "audio/mp4")
        self.assertEqual(tr.call_args.kwargs["timeout_seconds"], 25)

    def test_unintelligible_is_422(self):
        with mock.patch.object(speaking.chat_agent, "transcribe_audio_detailed", new=mock.AsyncMock(return_value=(None, False))):
            with self.assertRaises(HTTPException) as ctx:
                run(speaking.transcribe_speech(speaking.TranscribeRequest(audioBase64=AUDIO), USER))
        self.assertEqual(ctx.exception.status_code, 422)



class ModelHealthTest(unittest.TestCase):
    def setUp(self):
        from services import model_health
        self.mh = model_health
        model_health.reset()

    def tearDown(self):
        self.mh.reset()

    def _err(self, code):
        e = Exception("x")
        e.code = code
        return e

    def test_quota_and_missing_models_are_skipped(self):
        self.mh.report_failure("a", self._err(429))
        self.mh.report_failure("b", self._err(404))
        self.mh.report_failure("c", self._err(500))
        self.mh.report_failure("e", self._err(503))  # quá tải: tạm bỏ qua 1 phút
        self.assertEqual(self.mh.available(["a", "b", "c", "d", "e"]), ["c", "d"])

    def test_all_blocked_still_returns_list(self):
        self.mh.report_failure("a", self._err(429))
        self.assertEqual(self.mh.available(["a"]), ["a"])


class TranscribeDetailedTest(unittest.TestCase):
    def setUp(self):
        from services import model_health
        model_health.reset()

    def _agent_with(self, responses):
        from agents.chat_agent import ChatAgent
        agent = ChatAgent.__new__(ChatAgent)
        calls = iter(responses)

        async def gen(**kwargs):
            item = next(calls)
            if isinstance(item, Exception):
                raise item
            return mock.Mock(text=item)

        agent.client = mock.Mock()
        agent.client.aio.models.generate_content = gen
        return agent

    def test_falls_back_to_next_model(self):
        err = Exception("quota"); err.code = 429
        agent = self._agent_with([err, "Hello there"])
        with mock.patch("agents.chat_agent.config.GEMINI_MULTIMODAL_MODELS", ["m1", "m2"]):
            self.assertEqual(run(agent.transcribe_audio_detailed(b"x", "audio/mp4")), ("Hello there", False))

    def test_no_speech_vs_ai_failure(self):
        from agents.chat_agent import NO_SPEECH
        with mock.patch("agents.chat_agent.config.GEMINI_MULTIMODAL_MODELS", ["m1"]):
            self.assertEqual(run(self._agent_with([NO_SPEECH]).transcribe_audio_detailed(b"x", "audio/mp4")), (None, False))
            self.assertEqual(run(self._agent_with([Exception("down")]).transcribe_audio_detailed(b"x", "audio/mp4")), (None, True))


if __name__ == "__main__":
    unittest.main()


class ReviewUtteranceTest(unittest.TestCase):
    def test_alternatives_always_given_and_errors_only_when_real(self):
        from tools import grammar_tools as gt
        with mock.patch.object(gt.gemini_service, "generate_json", return_value={
            "hasError": False, "correctedText": None, "explanation": None,
            "alternatives": ["How are you doing?", "How's it going?", "how are you"], "whyBetter": "Tự nhiên hơn",
        }):
            r = gt.handle_review_utterance("how are you")
        self.assertFalse(r["hasError"])
        self.assertEqual(r["alternatives"], ["How are you doing?", "How's it going?"])

    def test_ai_down_returns_empty_without_raising(self):
        from tools import grammar_tools as gt
        with mock.patch.object(gt.gemini_service, "generate_json", return_value=None):
            r = gt.handle_review_utterance("I has a car")
        self.assertEqual(r["alternatives"], [])
        self.assertFalse(r["hasError"])


class GenerateJsonRetryTest(unittest.TestCase):
    def test_retries_once_on_overload(self):
        from services import model_health
        from services.gemini_service import gemini_service as gs
        model_health.reset()
        err = Exception("503 UNAVAILABLE high demand"); err.code = 503
        ok = mock.Mock(text='{"ok": true}')
        calls = iter([err, ok])

        def gen(**kwargs):
            item = next(calls)
            if isinstance(item, Exception):
                raise item
            return item

        with mock.patch("services.gemini_service.config.GEMINI_MODELS", ["m1"]), \
                mock.patch.object(gs.client.models, "generate_content", side_effect=gen), \
                mock.patch("services.gemini_service.time.sleep"):
            self.assertEqual(gs.generate_json("p", "s", 50), {"ok": True})
        model_health.reset()

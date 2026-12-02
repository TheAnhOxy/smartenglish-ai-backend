import asyncio
import datetime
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

from middleware.auth_middleware import CurrentIdentity
from routers import practice_feedback as pf
from services import redis_service

FREE = CurrentIdentity(user_id=7001, role="STUDENT", plan="FREE")
GOOD_AI = {
    "overall_score": 72.6,
    "summary_vi": "Bạn nghe tốt ý chính nhưng hay sót số liệu.",
    "vocabulary": {"score": 80, "comment_vi": "Vốn từ ổn", "words_to_review": ["schedule", "receipt", 3]},
    "pronunciation": {"score": None, "comment_vi": ""},
    "speaking": None,
    "grammar": {"score": 140, "comment_vi": "Chia thì đúng"},
    "strengths_vi": ["Nắm ý chính", "", "Tốc độ ổn", "thừa"],
    "improvements_vi": ["Ghi chú số liệu khi nghe"],
    "advice_vi": ["Nghe lại đoạn 2", "Luyện chép chính tả 10 phút", "Học 5 từ chủ đề du lịch", "thừa"],
}


def run(coro):
    return asyncio.run(coro)


class NormalizeTest(unittest.TestCase):
    def test_clamps_scores_and_drops_empty_dimensions(self):
        fb = pf.normalize_session_feedback(GOOD_AI, None)
        self.assertEqual(fb["overall_score"], 73)
        self.assertEqual(fb["grammar"]["score"], 100)
        self.assertIsNone(fb["pronunciation"])
        self.assertIsNone(fb["speaking"])
        self.assertEqual(fb["vocabulary"]["words_to_review"], ["schedule", "receipt", "3"])
        self.assertEqual(fb["strengths_vi"], ["Nắm ý chính", "Tốc độ ổn", "thừa"])
        self.assertEqual(len(fb["advice_vi"]), 3)

    def test_uses_session_score_when_ai_has_none(self):
        raw = {**GOOD_AI, "overall_score": "n/a"}
        self.assertEqual(pf.normalize_session_feedback(raw, 55.4)["overall_score"], 55)

    def test_rejects_missing_summary_or_advice(self):
        self.assertIsNone(pf.normalize_session_feedback({**GOOD_AI, "summary_vi": " "}, 50))
        self.assertIsNone(pf.normalize_session_feedback({**GOOD_AI, "advice_vi": []}, 50))
        self.assertIsNone(pf.normalize_session_feedback("not json", 50))


class AggregateTest(unittest.TestCase):
    def test_groups_by_skill_with_average_and_latest_advice(self):
        now = datetime.datetime(2026, 11, 24, tzinfo=datetime.timezone.utc)
        rows = [
            {"skill": "LISTENING", "overall_score": 80, "created_at": now, "feedback": {"advice_vi": ["mới nhất"]}},
            {"skill": "SPEAKING", "overall_score": None, "created_at": now, "feedback": {}},
            {"skill": "LISTENING", "overall_score": 61, "created_at": now, "feedback": {"advice_vi": ["cũ"]}},
        ]
        skills = pf.aggregate_skills(rows)
        self.assertEqual(skills[0]["skill"], "LISTENING")
        self.assertEqual(skills[0]["sessions"], 2)
        self.assertEqual(skills[0]["average_score"], 70)
        self.assertEqual(skills[0]["latest_advice_vi"], ["mới nhất"])
        self.assertIsNone(skills[1]["average_score"])


class SessionEndpointTest(unittest.TestCase):
    def setUp(self):
        redis_service._redis_client = None
        redis_service._FALLBACK_COUNTS.clear()
        pf._SCHEMA_READY = True
        self.req = pf.SessionFeedbackRequest(skill="LISTENING", title="Bài nghe 1", score=60,
                                             details="Sai câu 3 (đáp án B), câu 5 nghe nhầm số 15/50")

    def test_saves_feedback_and_returns_item(self):
        row = {"id": 1, "skill": "LISTENING", "title": "Bài nghe 1", "overall_score": 73,
               "feedback": pf.normalize_session_feedback(GOOD_AI, 60),
               "created_at": datetime.datetime(2026, 11, 24, tzinfo=datetime.timezone.utc)}
        with mock.patch.object(pf.gemini_service, "generate_json", return_value=GOOD_AI), \
             mock.patch.object(pf, "execute_query", return_value=row) as db:
            res = run(pf.create_session_feedback(self.req, FREE))
        self.assertEqual(res["data"]["skillLabel"], "Nghe hiểu")
        self.assertEqual(res["data"]["overallScore"], 73)
        self.assertIn("INSERT INTO ai_practice.practice_feedback", db.call_args[0][0])

    def test_ai_failure_returns_503_and_refunds_quota(self):
        with mock.patch.object(pf.gemini_service, "generate_json", return_value=None), \
             mock.patch.object(pf, "execute_query") as db:
            with self.assertRaises(HTTPException) as ctx:
                run(pf.create_session_feedback(self.req, FREE))
        self.assertEqual(ctx.exception.status_code, 503)
        db.assert_not_called()
        self.assertEqual(sum(redis_service._FALLBACK_COUNTS.values()), 0)

    def test_same_source_returns_existing_without_ai_or_new_row(self):
        req = pf.SessionFeedbackRequest(skill="WRITING", title="Luyện viết với AI", score=89, sourceId="writing-120-8-3",
                                        details="Bài viết 120 từ, band 8, 3 lỗi nhỏ")
        old = {"id": 9, "skill": "WRITING", "title": "Luyện viết với AI", "overall_score": 89,
               "feedback": pf.normalize_session_feedback(GOOD_AI, 89),
               "created_at": datetime.datetime(2026, 11, 26, tzinfo=datetime.timezone.utc)}
        with mock.patch.object(pf.gemini_service, "generate_json") as ai, \
             mock.patch.object(pf, "execute_query", return_value=old) as db:
            res = run(pf.create_session_feedback(req, FREE))
        self.assertEqual(res["data"]["id"], 9)
        ai.assert_not_called()
        self.assertEqual(db.call_count, 1)
        self.assertNotIn("INSERT", db.call_args[0][0])

    def test_dedupe_keeps_latest_per_source(self):
        rows = [
            {"id": 5, "skill": "WRITING", "source_id": "w1"},
            {"id": 4, "skill": "WRITING", "source_id": "w1"},
            {"id": 3, "skill": "READING", "source_id": "w1"},
            {"id": 2, "skill": "WRITING", "source_id": None},
            {"id": 1, "skill": "WRITING", "source_id": None},
        ]
        self.assertEqual([r["id"] for r in pf.dedupe_rows(rows)], [5, 3, 2, 1])

    def test_free_user_daily_limit(self):
        key = redis_service._feedback_quota_key(FREE.user_id)
        redis_service._FALLBACK_COUNTS[key] = pf.FREE_DAILY_FEEDBACK_LIMIT
        with self.assertRaises(HTTPException) as ctx:
            run(pf.create_session_feedback(self.req, FREE))
        self.assertEqual(ctx.exception.status_code, 429)


if __name__ == "__main__":
    unittest.main()

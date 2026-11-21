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

from fastapi import HTTPException

from middleware.auth_middleware import CurrentIdentity
from routers import image_scan
from routers.image_scan import FREE_DAILY_SCAN_LIMIT, ImageScanRequest, analyze_image
from services import redis_service

FREE = CurrentIdentity(user_id=9001, role="STUDENT", plan="FREE")
PREMIUM = CurrentIdentity(user_id=9002, role="STUDENT", plan="PREMIUM_MONTHLY")
REQ = ImageScanRequest(imageBase64="aGVsbG8=", source="CAMERA")


def run(coro):
    return asyncio.run(coro)


class ScanQuotaTest(unittest.TestCase):
    def setUp(self):
        redis_service._redis_client = None
        redis_service._FALLBACK_COUNTS.clear()
        self.analyze = mock.patch.object(
            image_scan.vision_agent, "analyze",
            new=mock.AsyncMock(return_value={"id": 1, "detectedObjects": []}),
        )
        self.agent = self.analyze.start()

    def tearDown(self):
        self.analyze.stop()

    def test_free_user_is_blocked_after_daily_limit(self):
        for i in range(FREE_DAILY_SCAN_LIMIT):
            res = run(analyze_image(REQ, FREE))
            self.assertEqual(res["data"]["quota_used"], i + 1)
            self.assertEqual(res["data"]["quota_limit"], FREE_DAILY_SCAN_LIMIT)
        with self.assertRaises(HTTPException) as ctx:
            run(analyze_image(REQ, FREE))
        self.assertEqual(ctx.exception.status_code, 429)
        self.assertEqual(self.agent.await_count, FREE_DAILY_SCAN_LIMIT)

    def test_failed_scan_refunds_the_slot(self):
        self.agent.side_effect = HTTPException(422, "AI không nhận diện được ảnh")
        with self.assertRaises(HTTPException):
            run(analyze_image(REQ, FREE))
        self.assertEqual(run(redis_service.get_daily_scans(FREE.user_id)), 0)

    def test_premium_is_unlimited_and_not_counted(self):
        for _ in range(FREE_DAILY_SCAN_LIMIT + 3):
            res = run(analyze_image(REQ, PREMIUM))
        self.assertIsNone(res["data"]["quota_limit"])
        self.assertEqual(run(redis_service.get_daily_scans(PREMIUM.user_id)), 0)


if __name__ == "__main__":
    unittest.main()

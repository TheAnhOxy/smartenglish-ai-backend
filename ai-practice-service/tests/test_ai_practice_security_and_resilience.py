import os
import unittest
from unittest.mock import patch, MagicMock, AsyncMock

# Ensure required env vars are present before config import
os.environ.setdefault("JWT_SECRET", "a_very_long_valid_secret_key_exceeding_32_characters_12345")
os.environ.setdefault("GEMINI_API_KEY", "mock_gemini_key_for_testing_123456789")
os.environ.setdefault("DB_HOST", "localhost")
os.environ.setdefault("DB_USER", "testuser")
os.environ.setdefault("DB_PASSWORD", "testpassword123")

from jose import jwt
from fastapi import HTTPException

from config import config
from middleware.auth_middleware import (
    CurrentIdentity,
    get_current_identity,
    require_admin_role,
)
from agents.roleplay_agent import RoleplayAgent
from routers.speaking import get_roleplay_quota, chat_roleplay_turn, RoleplayChatRequest


class TestAiPracticeSecurityAndResilience(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        self.secret = config.JWT_SECRET

    def _create_token(self, sub="101", role="STUDENT", plan="FREE", secret=None):
        payload = {"sub": str(sub), "role": role, "plan": plan}
        return jwt.encode(payload, secret or self.secret, algorithm="HS256")

    # =========================================================================
    # 1. JWT Identity Tests
    # =========================================================================
    async def test_missing_authorization_header_raises_401(self):
        with self.assertRaises(HTTPException) as ctx:
            await get_current_identity(authorization=None)
        self.assertEqual(ctx.exception.status_code, 401)
        self.assertEqual(ctx.exception.detail, "Yêu cầu đăng nhập")

    async def test_malformed_authorization_header_raises_401(self):
        with self.assertRaises(HTTPException) as ctx:
            await get_current_identity(authorization="Basic invalid_format")
        self.assertEqual(ctx.exception.status_code, 401)
        self.assertEqual(ctx.exception.detail, "Yêu cầu đăng nhập")

    async def test_invalid_signature_raises_401(self):
        token = self._create_token(sub="101", secret="wrong_secret_at_least_32_characters_long_123")
        with self.assertRaises(HTTPException) as ctx:
            await get_current_identity(authorization=f"Bearer {token}")
        self.assertEqual(ctx.exception.status_code, 401)
        self.assertIn("Phiên đăng nhập không hợp lệ", ctx.exception.detail)

    async def test_corrupted_token_raises_401(self):
        with self.assertRaises(HTTPException) as ctx:
            await get_current_identity(authorization="Bearer corrupted.jwt.token")
        self.assertEqual(ctx.exception.status_code, 401)
        self.assertIn("Phiên đăng nhập không hợp lệ", ctx.exception.detail)

    async def test_valid_student_identity_extracted(self):
        token = self._create_token(sub="205", role="STUDENT", plan="FREE")
        identity = await get_current_identity(authorization=f"Bearer {token}")
        self.assertEqual(identity.user_id, 205)
        self.assertEqual(identity.role, "STUDENT")
        self.assertEqual(identity.plan, "FREE")
        self.assertFalse(identity.is_admin)
        self.assertFalse(identity.is_premium)

    async def test_valid_premium_identity_extracted(self):
        token = self._create_token(sub="305", role="STUDENT", plan="VIP")
        identity = await get_current_identity(authorization=f"Bearer {token}")
        self.assertEqual(identity.user_id, 305)
        self.assertTrue(identity.is_premium)
        self.assertFalse(identity.is_admin)

    async def test_admin_role_check_passes_for_admin(self):
        token = self._create_token(sub="999", role="ADMIN", plan="FREE")
        identity = await get_current_identity(authorization=f"Bearer {token}")
        self.assertTrue(identity.is_admin)

        checked_identity = await require_admin_role(identity)
        self.assertEqual(checked_identity.user_id, 999)

    async def test_admin_role_check_fails_for_student_with_403(self):
        student_identity = CurrentIdentity(user_id=101, role="STUDENT", plan="FREE")
        with self.assertRaises(HTTPException) as ctx:
            await require_admin_role(student_identity)
        self.assertEqual(ctx.exception.status_code, 403)
        self.assertEqual(ctx.exception.detail, "Chỉ Admin mới có quyền truy cập")

    async def test_admin_role_check_fails_for_teacher_with_403(self):
        teacher_identity = CurrentIdentity(user_id=505, role="TEACHER", plan="FREE")
        with self.assertRaises(HTTPException) as ctx:
            await require_admin_role(teacher_identity)
        self.assertEqual(ctx.exception.status_code, 403)
        self.assertEqual(ctx.exception.detail, "Chỉ Admin mới có quyền truy cập")

    async def test_java_hmac_algorithms_are_accepted(self):
        # JJWT signWith selects HS384/HS512 for longer keys, unlike HS256-only clients.
        for algorithm in ('HS256', 'HS384', 'HS512'):
            token = jwt.encode({'sub': '205', 'role': 'STUDENT', 'plan': 'FREE'},
                               self.secret, algorithm=algorithm)
            identity = await get_current_identity(authorization=f'Bearer {token}')
            self.assertEqual(identity.user_id, 205)

    # =========================================================================
    # 2. Quota & Limits Tests
    # =========================================================================
    @patch("services.redis_service.get_daily_chats", new_callable=AsyncMock)
    async def test_roleplay_quota_free_user(self, mock_get_daily_chats):
        mock_get_daily_chats.return_value = 8
        free_identity = CurrentIdentity(user_id=101, role="STUDENT", plan="FREE")

        res = await get_roleplay_quota(identity=free_identity)
        data = res["data"]
        self.assertEqual(data["userId"], 101)
        self.assertEqual(data["dailyLimit"], 20)
        self.assertEqual(data["usedDailyChats"], 8)
        self.assertEqual(data["remainingDailyChats"], 12)
        self.assertFalse(data["isPremium"])

    @patch("services.redis_service.get_daily_chats", new_callable=AsyncMock)
    async def test_roleplay_quota_free_user_exhausted(self, mock_get_daily_chats):
        mock_get_daily_chats.return_value = 25  # Exceeded 20
        free_identity = CurrentIdentity(user_id=101, role="STUDENT", plan="FREE")

        res = await get_roleplay_quota(identity=free_identity)
        data = res["data"]
        self.assertEqual(data["remainingDailyChats"], 0)

    @patch("services.redis_service.get_daily_chats", new_callable=AsyncMock)
    async def test_roleplay_quota_premium_user(self, mock_get_daily_chats):
        mock_get_daily_chats.return_value = 50
        premium_identity = CurrentIdentity(user_id=202, role="STUDENT", plan="PREMIUM")

        res = await get_roleplay_quota(identity=premium_identity)
        data = res["data"]
        self.assertEqual(data["userId"], 202)
        self.assertEqual(data["dailyLimit"], 9999)
        self.assertEqual(data["remainingDailyChats"], 9999)
        self.assertTrue(data["isPremium"])

    @patch("services.redis_service.get_daily_chats", new_callable=AsyncMock)
    async def test_roleplay_agent_blocks_free_user_exceeding_quota(self, mock_get_daily_chats):
        mock_get_daily_chats.return_value = 20  # Limit reached
        agent = RoleplayAgent()

        with self.assertRaises(ValueError) as ctx:
            await agent.chat_turn(
                scenario_id=1,
                user_message="Hello!",
                user_id=101,
                is_premium=False,
                history=[],
            )
        self.assertIn("Bạn đã dùng hết 20 lượt chat", str(ctx.exception))

    @patch("services.redis_service.get_daily_chats", new_callable=AsyncMock)
    @patch.object(RoleplayAgent, "_load_scenario", new_callable=AsyncMock)
    @patch("services.gemini_service.gemini_service.chat")
    @patch.object(RoleplayAgent, "_record_activity", new_callable=AsyncMock)
    async def test_roleplay_agent_allows_premium_user_past_free_quota(
        self, mock_record, mock_gemini_chat, mock_load_scenario, mock_get_daily_chats
    ):
        mock_get_daily_chats.return_value = 50
        mock_load_scenario.return_value = {
            "system_prompt": "You are a barista.",
            "ai_persona": "Barista",
            "cefr_level": "A2",
        }
        mock_gemini_chat.return_value = "What kind of coffee would you like today?"

        agent = RoleplayAgent()
        result = await agent.chat_turn(
            scenario_id=1,
            user_message="I would like coffee.",
            user_id=202,
            is_premium=True,
            history=[],
        )
        self.assertEqual(result["reply"], "What kind of coffee would you like today?")
        self.assertEqual(result["dailyLimit"], 9999)
        self.assertEqual(result["remainingDailyChats"], 9999)

    # =========================================================================
    # 3. AI Resilience & Error Boundary Tests
    # =========================================================================
    @patch("agents.roleplay_agent.roleplay_agent.chat_turn", new_callable=AsyncMock)
    async def test_chat_roleplay_turn_quota_exceeded_returns_403(self, mock_chat_turn):
        mock_chat_turn.side_effect = ValueError("Hết lượt chat")
        identity = CurrentIdentity(user_id=101, role="STUDENT", plan="FREE")
        req = RoleplayChatRequest(scenarioId=1, userMessage="Hi")

        with self.assertRaises(HTTPException) as ctx:
            await chat_roleplay_turn(request=req, identity=identity)
        self.assertEqual(ctx.exception.status_code, 403)
        self.assertEqual(ctx.exception.detail, "Hết lượt chat")

    @patch("agents.roleplay_agent.roleplay_agent.chat_turn", new_callable=AsyncMock)
    async def test_chat_roleplay_turn_external_timeout_returns_500_gracefully(self, mock_chat_turn):
        mock_chat_turn.side_effect = TimeoutError("External Gemini API timed out after 12s")
        identity = CurrentIdentity(user_id=101, role="STUDENT", plan="FREE")
        req = RoleplayChatRequest(scenarioId=1, userMessage="Hi")

        with self.assertRaises(HTTPException) as ctx:
            await chat_roleplay_turn(request=req, identity=identity)
        self.assertEqual(ctx.exception.status_code, 500)
        self.assertEqual(ctx.exception.detail, "Lỗi hệ thống AI, vui lòng thử lại.")


if __name__ == "__main__":
    unittest.main()

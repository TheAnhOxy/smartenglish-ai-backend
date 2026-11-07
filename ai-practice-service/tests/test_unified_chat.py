import os
import asyncio
import datetime
import unittest
from types import SimpleNamespace
from unittest.mock import AsyncMock, patch

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from google.genai import types
from agents.chat_agent import ChatAgent
from middleware.auth_middleware import CurrentIdentity
from routers import chat as router
from services import redis_service as quota


class UnifiedChatTests(unittest.IsolatedAsyncioTestCase):
    async def test_free_quota_blocks_sixteenth_and_refunds_failed_reply(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', new_callable=AsyncMock
        ) as llm:
            quota._FALLBACK_COUNTS.clear()
            identity = CurrentIdentity(123, 'STUDENT', 'FREE')
            llm.return_value = {'success': True, 'reply': 'Bài tập nhé', 'error': None}
            request = router.AiChatRequest(message='Explain present perfect')
            for _ in range(15):
                response = await router.chat(request, identity)
            self.assertEqual(response['data']['quota_used'], 15)
            blocked = await router.chat(request, identity)
            self.assertTrue(blocked['data']['quota_exceeded'])
            self.assertIn('15', blocked['data']['reply'])
            self.assertNotIn('[QUOTA_EXCEEDED', blocked['data']['reply'])
            self.assertEqual(llm.await_count, 15)
            quota._FALLBACK_COUNTS.clear()
            llm.return_value = {'success': False, 'reply': 'Thử lại', 'error': 'failed'}
            failed = await router.chat(request, identity)
            self.assertEqual(failed['data']['quota_used'], 0)

    async def test_premium_is_unlimited_and_separate_from_roleplay(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', new_callable=AsyncMock,
            return_value={'success': True, 'reply': 'OK', 'error': None}
        ):
            quota._FALLBACK_COUNTS.clear()
            await quota.increment_daily_chats(123)
            self.assertEqual(await quota.get_daily_chat_messages(123), 0)
            response = await router.chat(router.AiChatRequest(message='Hello'),
                                         CurrentIdentity(123, 'STUDENT', 'PREMIUM'))
            self.assertIsNone(response['data']['quota_limit'])
            self.assertEqual(await quota.get_daily_chat_messages(123), 0)

    async def test_llm_tools_are_sent_back_for_natural_language_reply(self):
        agent = ChatAgent()
        call_content = types.Content(role='model', parts=[
            types.Part.from_function_call(name='get_related_flashcards',
                                         args={'keyword': 'work', 'limit': 3})
        ])
        generated = AsyncMock(side_effect=[
            SimpleNamespace(candidates=[SimpleNamespace(content=call_content)]),
            SimpleNamespace(candidates=[SimpleNamespace(content=types.Content(
                role='model', parts=[types.Part.from_text(text='Hãy ôn từ work nhé!')]
            ))]),
        ])
        with patch.object(agent.client.aio.models, 'generate_content', generated), patch.object(
            agent, '_dispatch_tool', AsyncMock(return_value={'flashcards': []})
        ) as dispatch:
            original = agent._build_contents([], 'work')
            reply = await agent._run_with_tools('test-model', 'Tutor', original, 123, 'B1')
            self.assertEqual(reply, 'Hãy ôn từ work nhé!')
            self.assertEqual(len(original), 1, 'Model retries must not mutate shared history')
            self.assertEqual(generated.await_count, 2)
            self.assertTrue(generated.call_args_list[0].kwargs['config'].tools)
            dispatch.assert_awaited_once_with('get_related_flashcards',
                                             {'keyword': 'work', 'limit': 3}, 123, 'B1')
            self.assertIsNotNone(generated.call_args.kwargs['contents'][-1].parts[0].function_response)
            self.assertEqual(generated.call_args.kwargs['contents'][-1].role, 'user')

    async def test_concurrent_requests_cannot_bypass_quota(self):
        async def answer(**kwargs):
            await asyncio.sleep(0)
            return {'success': True, 'reply': 'OK', 'error': None}
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', AsyncMock(side_effect=answer)
        ) as llm:
            quota._FALLBACK_COUNTS.clear()
            responses = await asyncio.gather(*[
                router.chat(router.AiChatRequest(message='Hello'),
                            CurrentIdentity(200, 'STUDENT', 'BASIC')) for _ in range(25)
            ])
            self.assertEqual(llm.await_count, 15)
            self.assertEqual(sum(r['data']['quota_exceeded'] for r in responses), 10)
            self.assertEqual(await quota.get_daily_chat_messages(200), 15)

    async def test_exception_refunds_reservation(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', AsyncMock(side_effect=RuntimeError('boom'))
        ):
            quota._FALLBACK_COUNTS.clear()
            with self.assertRaises(RuntimeError):
                await router.chat(router.AiChatRequest(message='Hello'),
                                  CurrentIdentity(210, 'STUDENT', 'STARTER'))
            self.assertEqual(await quota.get_daily_chat_messages(210), 0)

    async def test_redis_failure_does_not_call_llm(self):
        from fastapi import HTTPException
        with patch.object(quota, 'reserve_daily_chat_message', AsyncMock(side_effect=OSError())), patch.object(
            router.chat_agent, 'chat', AsyncMock()
        ) as llm:
            with self.assertRaises(HTTPException) as error:
                await router.chat(router.AiChatRequest(message='Hello'),
                                  CurrentIdentity(220, 'STUDENT', 'FREE'))
            self.assertEqual(error.exception.status_code, 503)
            llm.assert_not_awaited()

    async def test_fallback_model_trims_history_and_uses_unified_prompt(self):
        agent = ChatAgent()
        with patch.object(agent, '_get_user_context', AsyncMock(return_value={'currentTopic': 'Work'})), patch.object(
            agent, '_record_activity', AsyncMock()
        ), patch.object(agent, '_run_with_tools', AsyncMock(side_effect=[RuntimeError('first model'), 'Bài tập'])) as run, patch(
            'agents.chat_agent.config.GEMINI_MODELS', ['primary', 'fallback']
        ):
            result = await agent.chat('Hello', 'A2', [
                {'role': 'user' if i % 2 == 0 else 'model', 'content': str(i)} for i in range(12)
            ], 123)
            self.assertTrue(result['success'])
            self.assertEqual(run.await_count, 2)
            self.assertEqual(len(run.call_args.kwargs['contents']), 7)
            prompt = run.call_args.kwargs['system_prompt']
            self.assertIn('Vietnamese by default', prompt)
            self.assertIn('A2', prompt)
            self.assertIn('Work', prompt)

    async def test_tools_override_forged_identity_and_clamp_limit(self):
        agent = ChatAgent()
        with patch('tools.content_tools.handle_get_flashcards', AsyncMock(return_value={})) as cards:
            await agent._dispatch_tool('get_related_flashcards', {
                'keyword': 'work', 'limit': 1000, 'userId': 9999, 'extra': 'ignored'
            }, 123, 'B1')
            cards.assert_awaited_once_with(keyword='work', limit=5, userId=123)
        with patch('tools.vocabulary_tools.handle_lookup_word', return_value={}) as lookup:
            await agent._dispatch_tool('lookup_word_definition', {
                'word': 'work', 'cefrLevel': 'C2', 'userId': 9999
            }, 123, 'A1')
            lookup.assert_called_once_with(word='work', cefrLevel='A1')

    async def test_quota_read_and_vietnam_date(self):
        with patch.object(quota, '_redis_client', None):
            quota._FALLBACK_COUNTS.clear()
            await quota.increment_daily_chat_messages(300)
            response = await router.get_chat_quota(CurrentIdentity(300, 'STUDENT', 'FREE'))
            self.assertEqual(response['data']['quota_used'], 1)
            self.assertEqual(response['data']['quota_limit'], 15)
            today = datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=7))).date()
            self.assertEqual(quota._chat_quota_key(300), f'chat:quota:300:{today}')
            self.assertGreater(quota._chat_ttl(), 0)
            self.assertLessEqual(quota._chat_ttl(), 86400)

    async def test_late_quota_read_failure_still_returns_successful_answer(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', AsyncMock(return_value={'success': True, 'reply': 'Bài tập'})
        ), patch.object(quota, 'get_daily_chat_messages', AsyncMock(side_effect=OSError())):
            quota._FALLBACK_COUNTS.clear()
            response = await router.chat(router.AiChatRequest(message='Hello'),
                                         CurrentIdentity(999, 'STUDENT', 'FREE'))
            self.assertTrue(response['data']['success'])
            self.assertEqual(response['data']['reply'], 'Bài tập')
            self.assertEqual(response['data']['quota_used'], 1)

    async def test_http_contract_requires_jwt_and_ignores_client_plan(self):
        from fastapi import FastAPI
        from fastapi.testclient import TestClient
        from jose import jwt
        from config import config
        app = FastAPI()
        app.include_router(router.router, prefix='/api/v1')
        token = jwt.encode({'sub': '500', 'role': 'STUDENT', 'plan': 'FREE'},
                           config.JWT_SECRET, algorithm='HS256')
        with TestClient(app) as client, patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'chat', AsyncMock(return_value={'success': True, 'reply': 'OK'})
        ):
            quota._FALLBACK_COUNTS.clear()
            self.assertEqual(client.post('/api/v1/ai-practice/chat', json={'message': 'Hi'}).status_code, 401)
            headers = {'Authorization': f'Bearer {token}'}
            self.assertEqual(client.post('/api/v1/ai-practice/chat', json={'message': '   '},
                                         headers=headers).status_code, 422)
            response = client.post('/api/v1/ai-practice/chat', headers=headers, json={
                'message': 'Hi', 'userPlan': 'PREMIUM', 'topic': 'Grammar', 'history': []})
            self.assertEqual(response.status_code, 200)
            self.assertEqual(response.json()['data']['quota_limit'], 15)
            restored = client.get('/api/v1/ai-practice/chat/quota', headers=headers)
            self.assertEqual(restored.json()['data']['quota_used'], 1)

    async def test_audio_is_transcribed_and_charged_once(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'transcribe_audio', AsyncMock(return_value='Hello tutor'), create=True
        ) as transcribe, patch.object(router.chat_agent, 'chat',
            AsyncMock(return_value={'success': True, 'reply': 'Xin chào'})) as llm:
            quota._FALLBACK_COUNTS.clear()
            request = router.AiChatRequest(audioBase64='YXVkaW8=', audioMimeType='audio/webm')
            response = await router.chat(request, CurrentIdentity(123, 'STUDENT', 'FREE'))
            self.assertEqual(response['data']['transcript'], 'Hello tutor')
            self.assertEqual(response['data']['quota_used'], 1)
            self.assertEqual(llm.call_args.kwargs['user_message'], 'Hello tutor')
            transcribe.assert_awaited_once()

    async def test_failed_transcription_refunds_quota(self):
        with patch.object(quota, '_redis_client', None), patch.object(
            router.chat_agent, 'transcribe_audio', AsyncMock(return_value=None), create=True
        ), patch.object(router.chat_agent, 'chat', AsyncMock()) as llm:
            quota._FALLBACK_COUNTS.clear()
            request = router.AiChatRequest(audioBase64='YXVkaW8=', audioMimeType='audio/webm')
            response = await router.chat(request, CurrentIdentity(123, 'STUDENT', 'FREE'))
            self.assertFalse(response['data']['success'])
            self.assertEqual(response['data']['quota_used'], 0)
            llm.assert_not_awaited()


if __name__ == '__main__':
    unittest.main()

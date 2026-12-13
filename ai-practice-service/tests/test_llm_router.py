"""Lớp định tuyến gateway: dịch google-genai ↔ OpenAI chat format (hàm thuần, không gọi mạng)."""
import asyncio
import json
import unittest
from unittest import mock

from google.genai import types
from pydantic import BaseModel

from services import llm_router, model_health
from services.llm_router import GatewayError, build_payload, to_messages, to_response


class ToMessagesTest(unittest.TestCase):
    def test_system_history_and_roles(self):
        contents = [
            types.Content(role="user", parts=[types.Part.from_text(text="Hi")]),
            types.Content(role="model", parts=[types.Part.from_text(text="Hello!")]),
            types.Content(role="user", parts=[types.Part.from_text(text="How are you?")]),
        ]
        msgs = to_messages(contents, "Be brief.")
        self.assertEqual([m["role"] for m in msgs], ["system", "user", "assistant", "user"])
        self.assertEqual(msgs[0]["content"], "Be brief.")
        self.assertEqual(msgs[2]["content"], "Hello!")

    def test_audio_and_image_parts(self):
        contents = [types.Content(role="user", parts=[
            types.Part.from_bytes(data=b"abc", mime_type="audio/mp4"),
            types.Part.from_text(text="Transcribe"),
        ])]
        block = to_messages(contents)[0]["content"]
        self.assertEqual(block[0], {"type": "input_audio", "input_audio": {"data": "YWJj", "format": "m4a"}})
        self.assertEqual(block[1], {"type": "text", "text": "Transcribe"})

        image = to_messages([types.Part.from_bytes(data=b"abc", mime_type="image/jpeg"), "Describe"])[0]["content"]
        self.assertEqual(image[0]["image_url"]["url"], "data:image/jpeg;base64,YWJj")
        self.assertEqual(image[1]["text"], "Describe")

    def test_plain_string_contents(self):
        self.assertEqual(to_messages("hi"), [{"role": "user", "content": "hi"}])

    def test_tool_call_round_trip(self):
        call = types.Content(role="model", parts=[types.Part(function_call=types.FunctionCall(
            id="call_1", name="get_top_errors", args={"skill": "WRITING"}))])
        part = types.Part.from_function_response(name="get_top_errors", response={"errors": []})
        part.function_response.id = "call_1"
        msgs = to_messages([types.Content(role="user", parts=[types.Part.from_text(text="go")]), call,
                            types.Content(role="user", parts=[part])])
        self.assertEqual(msgs[1]["tool_calls"][0]["function"]["name"], "get_top_errors")
        self.assertEqual(json.loads(msgs[1]["tool_calls"][0]["function"]["arguments"]), {"skill": "WRITING"})
        self.assertEqual(msgs[2], {"role": "tool", "tool_call_id": "call_1", "content": '{"errors": []}'})


class BuildPayloadTest(unittest.TestCase):
    def test_json_mode_limits_and_model_prefix(self):
        cfg = types.GenerateContentConfig(temperature=0.2, max_output_tokens=300,
                                          response_mime_type="application/json", system_instruction="SYS")
        p = build_payload("mobile:google/gemini-3.5-flash-lite", "x", cfg)
        self.assertEqual(p["model"], "google/gemini-3.5-flash-lite")
        self.assertEqual(p["response_format"], {"type": "json_object"})
        self.assertEqual((p["temperature"], p["max_tokens"]), (0.2, 300))
        self.assertEqual(p["messages"][0], {"role": "system", "content": "SYS"})
        self.assertIn("google-ai-studio", p["provider"]["order"])

    def test_pydantic_schema_becomes_json_hint(self):
        class Out(BaseModel):
            word: str

        p = build_payload("mobile:m", "x", types.GenerateContentConfig(response_mime_type="application/json", response_schema=Out))
        self.assertIn('"word"', p["messages"][0]["content"])
        self.assertEqual(p["response_format"], {"type": "json_object"})

    def test_tools_and_tool_choice(self):
        tools = [types.Tool(function_declarations=[types.FunctionDeclaration(
            name="get_skill_summary", description="d", parameters={"type": "object", "properties": {}})])]
        none = types.ToolConfig(function_calling_config=types.FunctionCallingConfig(mode="NONE"))
        p = build_payload("mobile:m", "x", types.GenerateContentConfig(tools=tools, tool_config=none))
        self.assertEqual(p["tools"][0]["function"]["name"], "get_skill_summary")
        self.assertEqual(p["tools"][0]["function"]["parameters"]["type"], "object")
        self.assertEqual(p["tool_choice"], "none")


class ToResponseTest(unittest.TestCase):
    def test_text_and_usage(self):
        r = to_response({"model": "google/gemini-3.5-flash-lite", "choices": [{"message": {"content": "Hello"}}],
                         "usage": {"prompt_tokens": 10, "completion_tokens": 7, "total_tokens": 17,
                                   "completion_tokens_details": {"reasoning_tokens": 2}}})
        self.assertEqual(r.text, "Hello")
        self.assertEqual((r.usage_metadata.prompt_token_count, r.usage_metadata.candidates_token_count,
                          r.usage_metadata.thoughts_token_count), (10, 5, 2))

    def test_json_fences_stripped(self):
        r = to_response({"choices": [{"message": {"content": '```json\n{"a": 1}\n```'}}]}, json_mode=True)
        self.assertEqual(json.loads(r.text), {"a": 1})

    def test_json_trailing_commas_repaired(self):
        """Đo thực tế qua gateway: ~1/2 câu trả lời JSON có dấu phẩy thừa trước ] hoặc }."""
        raw = '{\n  "advice_vi": [\n    "Đọc lại bài, nhất là \'focus on\'",\n  ],\n  "score": 61,\n}'
        r = to_response({"choices": [{"message": {"content": raw}}]}, json_mode=True)
        self.assertEqual(json.loads(r.text), {"advice_vi": ["Đọc lại bài, nhất là 'focus on'"], "score": 61})

    def test_comma_inside_string_is_kept(self):
        raw = '{"tip": "Use \\"a, ]\\" carefully", "n": 1,}'
        r = to_response({"choices": [{"message": {"content": raw}}]}, json_mode=True)
        self.assertEqual(json.loads(r.text)["tip"], 'Use "a, ]" carefully')

    def test_tool_calls(self):
        r = to_response({"choices": [{"message": {"content": None, "tool_calls": [
            {"id": "c1", "type": "function", "function": {"name": "get_top_errors", "arguments": '{"skill":"SPEAKING"}'}}]}}]})
        call = r.candidates[0].content.parts[0].function_call
        self.assertEqual((call.id, call.name, call.args), ("c1", "get_top_errors", {"skill": "SPEAKING"}))

    def test_error_body_raises_with_code(self):
        with self.assertRaises(GatewayError) as ctx:
            to_response({"error": {"code": 402, "message": "Insufficient credits"}})
        self.assertEqual(model_health.error_code(ctx.exception), 402)


class RoutingTest(unittest.TestCase):
    def setUp(self):
        model_health.reset()
        self._token = llm_router.set_mobile_key_enabled(True)

    def tearDown(self):
        llm_router.reset_mobile_key_enabled(self._token)

    def test_google_models_go_to_google_and_mobile_models_to_gateway(self):
        client = llm_router.make_client(api_key="test-key")
        fake = types.GenerateContentResponse(candidates=[types.Candidate(content=types.Content(
            role="model", parts=[types.Part(text="from-gateway")]))])
        with mock.patch.object(client._google.models, "generate_content", return_value="from-google") as google, \
                mock.patch.object(llm_router._GatewayTransport, "generate", return_value=fake) as router:
            self.assertEqual(client.models.generate_content(model="gemini-3.5-flash-lite", contents="x"), "from-google")
            self.assertEqual(client.models.generate_content(model="mobile:google/gemini-3.5-flash-lite", contents="x").text,
                             "from-gateway")
        google.assert_called_once()
        router.assert_called_once()

    def test_async_routing(self):
        client = llm_router.make_client(api_key="test-key")
        fake = types.GenerateContentResponse(candidates=[types.Candidate(content=types.Content(
            role="model", parts=[types.Part(text="ok")]))])

        async def run():
            with mock.patch.object(llm_router._GatewayTransport, "agenerate", mock.AsyncMock(return_value=fake)):
                return await client.aio.models.generate_content(model="mobile:google/gemini-3.5-flash-lite", contents="x")

        self.assertEqual(asyncio.run(run()).text, "ok")

    def test_out_of_credit_puts_model_on_cooldown(self):
        model_health.report_failure("mobile:google/gemini-3.5-flash-lite", GatewayError(402, "no credit"))
        self.assertEqual(model_health.available(["mobile:google/gemini-3.5-flash-lite", "gemini-3.5-flash-lite"]),
                         ["gemini-3.5-flash-lite"])


class MobileOnlyTest(unittest.TestCase):
    """Key mobile chỉ dùng cho AI của mobile (học viên); FE admin/teacher luôn dùng key Gemini."""

    MODELS = ["mobile:google/gemini-3.5-flash-lite", "gemini-3.5-flash-lite", "gemma-4-31b-it"]

    def setUp(self):
        model_health.reset()

    def test_default_request_skips_mobile_models(self):
        self.assertEqual(model_health.available(self.MODELS), ["gemini-3.5-flash-lite", "gemma-4-31b-it"])

    def test_student_request_puts_mobile_model_first(self):
        token = llm_router.set_mobile_key_enabled(True)
        try:
            self.assertEqual(model_health.available(self.MODELS)[0], "mobile:google/gemini-3.5-flash-lite")
        finally:
            llm_router.reset_mobile_key_enabled(token)

    def test_direct_call_outside_student_request_is_refused(self):
        client = llm_router.make_client(api_key="test-key")
        with mock.patch.object(llm_router._GatewayTransport, "generate") as router:
            with self.assertRaises(llm_router.MobileKeyNotAllowed) as ctx:
                client.models.generate_content(model="mobile:google/gemini-3.5-flash-lite", contents="x")
        router.assert_not_called()
        model_health.report_failure("mobile:google/gemini-3.5-flash-lite", ctx.exception)  # không bị khoá model
        token = llm_router.set_mobile_key_enabled(True)
        try:
            self.assertIn("mobile:google/gemini-3.5-flash-lite", model_health.available(self.MODELS))
        finally:
            llm_router.reset_mobile_key_enabled(token)

    def test_is_student_request_by_jwt_role(self):
        from jose import jwt
        from config import config
        from middleware.auth_middleware import is_student_request

        def bearer(role):
            return "Bearer " + jwt.encode({"sub": "1", "role": role}, config.JWT_SECRET or "secret", algorithm="HS256")

        with mock.patch.object(config, "JWT_SECRET", config.JWT_SECRET or "secret"):
            self.assertTrue(is_student_request(bearer("STUDENT"), "/ai-practice/speaking/roleplay/chat"))
            self.assertFalse(is_student_request(bearer("ADMIN"), "/ai-practice/speaking/roleplay/chat"))
            self.assertFalse(is_student_request(bearer("TEACHER"), "/ai-practice/writing/analyze"))
            self.assertFalse(is_student_request(bearer("STUDENT"), "/ai-practice/admin/scenarios/generate-ai"))
            self.assertFalse(is_student_request("Bearer broken", "/ai-practice/chat"))
            self.assertFalse(is_student_request(None, "/ai-practice/chat"))


if __name__ == "__main__":
    unittest.main()

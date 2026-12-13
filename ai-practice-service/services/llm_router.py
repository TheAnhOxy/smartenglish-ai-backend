"""
services/llm_router.py — Định tuyến lời gọi LLM theo tên model, giữ nguyên giao diện google-genai.

- Model có tiền tố "or:" (vd "or:google/gemini-3.5-flash-lite") → gọi qua OpenRouter (trả phí theo lượt,
  vẫn là Gemini do Google phục vụ — ghim nhà cung cấp Google AI Studio / Vertex).
- Model còn lại → gọi thẳng Google AI Studio bằng google-genai như cũ.

Các agent vẫn gọi `client.models.generate_content(...)` / `client.aio.models.generate_content(...)` và nhận về
`types.GenerateContentResponse`, nên vòng lặp model dự phòng (services/model_health.py) tự lùi từ OpenRouter
về Google khi OpenRouter lỗi (hết tiền 402, quá tải 429/5xx...).
"""

import asyncio
import base64
import json
import logging
import os
from contextvars import ContextVar
from types import SimpleNamespace
from typing import Any, Dict, List, Optional

import httpx
from google import genai
from google.genai import types

logger = logging.getLogger(__name__)

PREFIX = "or:"
_URL = "https://openrouter.ai/api/v1/chat/completions"

# OpenRouter chỉ dành cho AI của app mobile (học viên). Mặc định TẮT: request của admin/teacher (FE web),
# tác vụ nền… luôn dùng key Google AI Studio. main.py bật cờ này cho từng request của học viên.
_openrouter_enabled: ContextVar[bool] = ContextVar("openrouter_enabled", default=False)


def openrouter_enabled() -> bool:
    return _openrouter_enabled.get()


def set_openrouter_enabled(enabled: bool):
    """Trả token để reset sau request."""
    return _openrouter_enabled.set(enabled)


def reset_openrouter_enabled(token) -> None:
    _openrouter_enabled.reset(token)

_AUDIO_FORMATS = {
    "audio/mp4": "m4a", "audio/m4a": "m4a", "audio/x-m4a": "m4a", "audio/aac": "aac",
    "audio/mpeg": "mp3", "audio/mp3": "mp3", "audio/wav": "wav", "audio/x-wav": "wav", "audio/wave": "wav",
    "audio/ogg": "ogg", "audio/flac": "flac", "audio/webm": "webm", "audio/aiff": "aiff",
}


def is_openrouter(model: str) -> bool:
    return isinstance(model, str) and model.startswith(PREFIX)


class OpenRouterError(Exception):
    """Lỗi từ OpenRouter; `code` = mã HTTP để model_health tạm bỏ qua model (429, 402, 5xx...)."""

    def __init__(self, code: int, message: str):
        super().__init__(f"{code} {message}")
        self.code = code


# ---------------------------------------------------------------------------
# google-genai → OpenAI chat format (hàm thuần, có test)
# ---------------------------------------------------------------------------

def _as_contents(contents: Any) -> List[types.Content]:
    """Chuẩn hoá `contents` như google-genai: str / Part / Content / list hỗn hợp → list[Content]."""
    if contents is None:
        return []
    if not isinstance(contents, list):
        contents = [contents]
    result: List[types.Content] = []
    loose: List[types.Part] = []
    for item in contents:
        if isinstance(item, types.Content):
            if loose:
                result.append(types.Content(role="user", parts=loose))
                loose = []
            result.append(item)
        elif isinstance(item, types.Part):
            loose.append(item)
        elif isinstance(item, str):
            loose.append(types.Part.from_text(text=item))
        else:
            raise TypeError(f"Unsupported content item: {type(item).__name__}")
    if loose:
        result.append(types.Content(role="user", parts=loose))
    return result


def _part_to_block(part: types.Part) -> Optional[Dict[str, Any]]:
    if part.text is not None and not part.thought:
        return {"type": "text", "text": part.text}
    blob = part.inline_data
    if blob is not None and blob.data is not None:
        mime = (blob.mime_type or "").lower()
        data = base64.b64encode(blob.data).decode()
        if mime.startswith("image/"):
            return {"type": "image_url", "image_url": {"url": f"data:{mime};base64,{data}"}}
        if mime.startswith("audio/"):
            return {"type": "input_audio", "input_audio": {"data": data, "format": _AUDIO_FORMATS.get(mime, mime.split("/")[-1])}}
    return None


def _system_text(system: Any) -> Optional[str]:
    if system is None:
        return None
    if isinstance(system, str):
        return system
    if isinstance(system, types.Content):
        return "\n".join(p.text for p in system.parts or [] if p.text)
    if isinstance(system, list):
        return "\n".join(_system_text(s) or "" for s in system)
    return str(system)


def to_messages(contents: Any, system: Any = None) -> List[Dict[str, Any]]:
    messages: List[Dict[str, Any]] = []
    system_text = _system_text(system)
    if system_text:
        messages.append({"role": "system", "content": system_text})
    for content in _as_contents(contents):
        parts = content.parts or []
        calls = [p.function_call for p in parts if p.function_call]
        responses = [p.function_response for p in parts if p.function_response]
        if responses:
            for r in responses:
                messages.append({"role": "tool", "tool_call_id": r.id or r.name,
                                 "content": json.dumps(r.response, ensure_ascii=False, default=str)})
            continue
        blocks = [b for b in (_part_to_block(p) for p in parts) if b]
        if content.role == "model":
            msg: Dict[str, Any] = {"role": "assistant", "content": "".join(b["text"] for b in blocks if b["type"] == "text") or None}
            if calls:
                msg["tool_calls"] = [{"id": c.id or c.name, "type": "function",
                                      "function": {"name": c.name, "arguments": json.dumps(c.args or {}, ensure_ascii=False)}}
                                     for c in calls]
            messages.append(msg)
        else:
            if len(blocks) == 1 and blocks[0]["type"] == "text":
                messages.append({"role": "user", "content": blocks[0]["text"]})
            elif blocks:
                messages.append({"role": "user", "content": blocks})
    return messages


def _schema_json(schema: Any) -> Optional[dict]:
    if schema is None:
        return None
    if isinstance(schema, dict):
        return schema
    # types.Schema cũng là pydantic model → phải kiểm tra trước, nếu không sẽ lấy nhầm schema của chính lớp Schema
    if isinstance(schema, types.Schema):
        return schema.model_dump(exclude_none=True, mode="json")
    if isinstance(schema, type) and hasattr(schema, "model_json_schema"):
        return schema.model_json_schema()
    return None


def _lower_types(node: Any) -> Any:
    """types.Schema dùng "OBJECT"/"STRING"; JSON schema chuẩn cần chữ thường."""
    if isinstance(node, dict):
        return {k: (v.lower() if k == "type" and isinstance(v, str) else _lower_types(v)) for k, v in node.items()}
    if isinstance(node, list):
        return [_lower_types(v) for v in node]
    return node


def _tools(config: types.GenerateContentConfig) -> Optional[List[Dict[str, Any]]]:
    out = []
    for tool in config.tools or []:
        for fd in getattr(tool, "function_declarations", None) or []:
            params = fd.parameters_json_schema or _schema_json(fd.parameters) or {"type": "object", "properties": {}}
            out.append({"type": "function", "function": {
                "name": fd.name, "description": fd.description or "", "parameters": _lower_types(params)}})
    return out or None


def build_payload(model: str, contents: Any, config: Optional[types.GenerateContentConfig]) -> Dict[str, Any]:
    config = config or types.GenerateContentConfig()
    system = config.system_instruction
    schema = _schema_json(config.response_schema) or (config.response_json_schema if isinstance(config.response_json_schema, dict) else None)
    if schema:
        hint = "Reply ONLY with a JSON object that follows this JSON schema:\n" + json.dumps(schema, ensure_ascii=False)
        system = f"{_system_text(system)}\n\n{hint}" if system else hint
    payload: Dict[str, Any] = {
        "model": model[len(PREFIX):],
        "messages": to_messages(contents, system),
        "provider": {"order": _provider_order(), "allow_fallbacks": True},
        "usage": {"include": True},
    }
    if config.temperature is not None:
        payload["temperature"] = config.temperature
    if config.top_p is not None:
        payload["top_p"] = config.top_p
    if config.max_output_tokens:
        payload["max_tokens"] = config.max_output_tokens
    if config.response_mime_type == "application/json" or schema:
        payload["response_format"] = {"type": "json_object"}
    tools = _tools(config)
    if tools:
        payload["tools"] = tools
        mode = None
        fcc = config.tool_config.function_calling_config if config.tool_config else None
        if fcc and fcc.mode:
            mode = str(fcc.mode.value if hasattr(fcc.mode, "value") else fcc.mode).upper()
        payload["tool_choice"] = "none" if mode == "NONE" else ("required" if mode == "ANY" else "auto")
    return payload


def _provider_order() -> List[str]:
    raw = os.getenv("OPENROUTER_PROVIDER_ORDER", "google-ai-studio,google-vertex")
    return [p.strip() for p in raw.split(",") if p.strip()]


# ---------------------------------------------------------------------------
# OpenAI chat format → types.GenerateContentResponse
# ---------------------------------------------------------------------------

def _strip_fences(text: str) -> str:
    """Một số lần model bọc JSON trong ```json ... ``` dù đã yêu cầu json_object."""
    stripped = text.strip()
    if stripped.startswith("```"):
        stripped = stripped.split("\n", 1)[1] if "\n" in stripped else stripped[3:]
        if stripped.rstrip().endswith("```"):
            stripped = stripped.rstrip()[:-3]
    return stripped.strip()


def _drop_trailing_commas(text: str) -> str:
    """Bỏ dấu phẩy đứng ngay trước } hoặc ] — chỉ ngoài chuỗi (giữ nguyên "a, ]" trong nội dung)."""
    out: List[str] = []
    in_string = escaped = False
    for i, ch in enumerate(text):
        if in_string:
            out.append(ch)
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == '"':
                in_string = False
            continue
        if ch == '"':
            in_string = True
        elif ch == ",":
            rest = text[i + 1:].lstrip()
            if rest[:1] in ("}", "]"):
                continue
        out.append(ch)
    return "".join(out)


def _repair_json(text: str) -> str:
    """Chế độ json_object qua OpenRouter không ép cú pháp chặt như Gemini gốc: đo thực tế ~1/2 câu trả lời
    có dấu phẩy thừa trước } hoặc ]. Sửa rồi trả JSON chuẩn; không sửa được thì giữ nguyên để caller xử lý."""
    text = _strip_fences(text)
    try:
        json.loads(text)
        return text
    except ValueError:
        pass
    start, end = text.find("{"), text.rfind("}")
    candidate = text[start:end + 1] if 0 <= start < end else text
    for fixed in (candidate, _drop_trailing_commas(candidate)):
        try:
            return json.dumps(json.loads(fixed), ensure_ascii=False)
        except ValueError:
            continue
    return text


def to_response(data: Dict[str, Any], json_mode: bool = False) -> types.GenerateContentResponse:
    if data.get("error"):
        err = data["error"]
        raise OpenRouterError(int(err.get("code") or 502) if str(err.get("code") or "").isdigit() else 502,
                              str(err.get("message") or err)[:300])
    choices = data.get("choices") or []
    if not choices:
        raise OpenRouterError(502, "empty choices")
    choice = choices[0]
    if choice.get("error"):
        err = choice["error"]
        code = err.get("code")
        raise OpenRouterError(int(code) if str(code or "").isdigit() else 502, str(err.get("message") or err)[:300])
    msg = choice.get("message") or {}
    parts: List[types.Part] = []
    content = msg.get("content")
    if isinstance(content, list):
        content = "".join(c.get("text", "") for c in content if isinstance(c, dict))
    if content and json_mode:
        content = _repair_json(content)
    if content:
        parts.append(types.Part(text=content))
    for tc in msg.get("tool_calls") or []:
        fn = tc.get("function") or {}
        try:
            args = json.loads(fn.get("arguments") or "{}")
        except ValueError:
            args = {}
        parts.append(types.Part(function_call=types.FunctionCall(id=tc.get("id"), name=fn.get("name"), args=args)))
    usage = data.get("usage") or {}
    reasoning = ((usage.get("completion_tokens_details") or {}).get("reasoning_tokens")) or 0
    completion = usage.get("completion_tokens") or 0
    return types.GenerateContentResponse(
        candidates=[types.Candidate(content=types.Content(role="model", parts=parts))],
        model_version=data.get("model"),
        usage_metadata=types.GenerateContentResponseUsageMetadata(
            prompt_token_count=usage.get("prompt_tokens"),
            candidates_token_count=max(completion - reasoning, 0),
            thoughts_token_count=reasoning,
            total_token_count=usage.get("total_tokens"),
        ),
    )


def _check_status(response: httpx.Response) -> Dict[str, Any]:
    try:
        data = response.json()
    except ValueError:
        data = {}
    if response.status_code >= 400:
        err = data.get("error") if isinstance(data, dict) else None
        message = (err or {}).get("message") if isinstance(err, dict) else response.text[:300]
        raise OpenRouterError(response.status_code, str(message)[:300])
    return data


def _headers() -> Dict[str, str]:
    return {
        "Authorization": f"Bearer {os.getenv('OPENROUTER_API_KEY', '').strip()}",
        "Content-Type": "application/json",
        "X-Title": "SmartEnglish AI",
    }


class _OpenRouterTransport:
    def __init__(self, timeout_seconds: float):
        self.timeout = timeout_seconds
        self._sync: Optional[httpx.Client] = None
        self._async: Dict[int, httpx.AsyncClient] = {}

    def generate(self, model: str, contents: Any, config: Optional[types.GenerateContentConfig]) -> types.GenerateContentResponse:
        if self._sync is None:
            self._sync = httpx.Client(timeout=self.timeout)
        payload = build_payload(model, contents, config)
        res = self._sync.post(_URL, headers=_headers(), json=payload)
        return to_response(_check_status(res), json_mode="response_format" in payload)

    async def agenerate(self, model: str, contents: Any, config: Optional[types.GenerateContentConfig]) -> types.GenerateContentResponse:
        loop_id = id(asyncio.get_running_loop())
        client = self._async.get(loop_id)
        if client is None or client.is_closed:
            client = self._async[loop_id] = httpx.AsyncClient(timeout=self.timeout)
        payload = build_payload(model, contents, config)
        res = await client.post(_URL, headers=_headers(), json=payload)
        return to_response(_check_status(res), json_mode="response_format" in payload)


class OpenRouterNotAllowed(Exception):
    """Model OpenRouter bị gọi ngoài request của học viên (code 0 → model_health không khoá model)."""
    code = 0


def _guard() -> None:
    if not openrouter_enabled():
        raise OpenRouterNotAllowed("OpenRouter is reserved for mobile (student) requests")


class _Models:
    def __init__(self, google_models, transport: _OpenRouterTransport):
        self._google = google_models
        self._transport = transport

    def generate_content(self, *, model: str, contents: Any, config: Optional[types.GenerateContentConfig] = None):
        if is_openrouter(model):
            _guard()
            return self._transport.generate(model, contents, config)
        return self._google.generate_content(model=model, contents=contents, config=config)


class _AsyncModels:
    def __init__(self, google_models, transport: _OpenRouterTransport):
        self._google = google_models
        self._transport = transport

    async def generate_content(self, *, model: str, contents: Any, config: Optional[types.GenerateContentConfig] = None):
        if is_openrouter(model):
            _guard()
            return await self._transport.agenerate(model, contents, config)
        return await self._google.generate_content(model=model, contents=contents, config=config)


class RoutingClient:
    """Thay cho genai.Client: cùng thuộc tính `.models` và `.aio.models`."""

    def __init__(self, api_key: str, http_options: Optional[types.HttpOptions] = None):
        self._google = genai.Client(api_key=api_key, http_options=http_options)
        timeout_ms = getattr(http_options, "timeout", None) or 30000
        transport = _OpenRouterTransport(timeout_seconds=max(timeout_ms / 1000, 5))
        self.models = _Models(self._google.models, transport)
        self.aio = SimpleNamespace(models=_AsyncModels(self._google.aio.models, transport))


def make_client(api_key: str, http_options: Optional[types.HttpOptions] = None) -> RoutingClient:
    return RoutingClient(api_key=api_key, http_options=http_options)

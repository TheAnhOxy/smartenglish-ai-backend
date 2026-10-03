"""tools/__init__.py — Tool Registry cho SmartEnglish AI Agents.

Mỗi tool có:
  - JSON schema (để đưa cho Gemini function calling)
  - Python handler (được dispatch khi LLM gọi tool)

Cách dùng trong agent:
    from tools import TOOL_REGISTRY
    schemas = TOOL_REGISTRY.get_schemas(["check_grammar", "lookup_word_definition"])
    result  = await TOOL_REGISTRY.dispatch("check_grammar", {"text": "I goes to school"})
"""

import logging
from typing import Any, Callable, Dict, List, Optional

logger = logging.getLogger(__name__)


class ToolRegistry:
    """Registry quản lý tất cả tool: schema + handler function."""

    def __init__(self):
        self._tools: Dict[str, Dict] = {}  # name → {schema, handler}

    def register(self, schema: dict, handler: Callable):
        """Đăng ký một tool với schema và handler."""
        name = schema["name"]
        self._tools[name] = {"schema": schema, "handler": handler}
        logger.debug(f"🔧 Tool registered: {name}")

    def get_schemas(self, names: Optional[List[str]] = None) -> List[dict]:
        """Trả về danh sách JSON schema để đưa cho Gemini.
        Nếu names=None, trả về tất cả tool.
        """
        if names is None:
            return [v["schema"] for v in self._tools.values()]
        return [self._tools[n]["schema"] for n in names if n in self._tools]

    async def dispatch(self, name: str, args: dict) -> Any:
        """Gọi handler của tool theo tên, trả về kết quả."""
        if name not in self._tools:
            logger.error(f"❌ Tool '{name}' not found in registry")
            return {"error": f"Tool '{name}' không tồn tại"}
        try:
            handler = self._tools[name]["handler"]
            import inspect
            if inspect.iscoroutinefunction(handler):
                result = await handler(**args)
            else:
                result = handler(**args)
            logger.debug(f"✅ Tool '{name}' dispatched successfully")
            return result
        except Exception as e:
            logger.error(f"❌ Tool '{name}' execution error: {e}")
            return {"error": str(e)}


# Global singleton
TOOL_REGISTRY = ToolRegistry()


def _bootstrap():
    """Đăng ký tất cả tools vào registry khi module được import."""
    from tools.vocabulary_tools import (
        LOOKUP_WORD_SCHEMA, handle_lookup_word,
        GET_IPA_SCHEMA, handle_get_ipa,
        GET_PRONUNCIATION_FEEDBACK_SCHEMA, handle_pronunciation_feedback,
    )
    from tools.grammar_tools import (
        CHECK_GRAMMAR_SCHEMA, handle_check_grammar,
        SUGGEST_PHRASING_SCHEMA, handle_suggest_phrasing,
        GENERATE_SCENARIO_SCHEMA, handle_generate_scenario,
    )
    from tools.content_tools import (
        GET_FLASHCARDS_SCHEMA, handle_get_flashcards,
        GET_USER_CONTEXT_SCHEMA, handle_get_user_context,
    )

    TOOL_REGISTRY.register(LOOKUP_WORD_SCHEMA, handle_lookup_word)
    TOOL_REGISTRY.register(GET_IPA_SCHEMA, handle_get_ipa)
    TOOL_REGISTRY.register(GET_PRONUNCIATION_FEEDBACK_SCHEMA, handle_pronunciation_feedback)
    TOOL_REGISTRY.register(CHECK_GRAMMAR_SCHEMA, handle_check_grammar)
    TOOL_REGISTRY.register(SUGGEST_PHRASING_SCHEMA, handle_suggest_phrasing)
    TOOL_REGISTRY.register(GENERATE_SCENARIO_SCHEMA, handle_generate_scenario)
    TOOL_REGISTRY.register(GET_FLASHCARDS_SCHEMA, handle_get_flashcards)
    TOOL_REGISTRY.register(GET_USER_CONTEXT_SCHEMA, handle_get_user_context)

    logger.info(f"🔧 Tool Registry loaded: {len(TOOL_REGISTRY._tools)} tools registered")


_bootstrap()

"""
redis_service.py — Dịch vụ Redis cho SmartEnglish AI Practice Service.
Thay thế _DAILY_CHAT_COUNTS (in-memory dict, không an toàn khi multi-process Docker)
bằng Redis INCR atomic — đúng mọi môi trường.

Key pattern:
  roleplay:quota:{userId}:{YYYY-MM-DD}  → TTL hết lúc 23:59:59 cuối ngày
  scenario:cache:{scenarioId}           → TTL 5 phút, cache kịch bản roleplay
"""

import logging
import datetime
import json
from typing import Optional

logger = logging.getLogger(__name__)

# Redis client singleton — sẽ được init trong lifespan của main.py
_redis_client = None


def _get_redis():
    """Trả về redis client. Raise nếu chưa init."""
    if _redis_client is None:
        raise RuntimeError("Redis chưa được khởi tạo. Gọi init_redis() trước.")
    return _redis_client


async def init_redis(url: str = "redis://localhost:6379"):
    """Khởi tạo Redis async connection. Gọi trong lifespan startup."""
    global _redis_client
    try:
        import redis.asyncio as aioredis
        _redis_client = await aioredis.from_url(
            url,
            encoding="utf-8",
            decode_responses=True,
            socket_connect_timeout=5,
            socket_timeout=5
        )
        # Ping để verify connection
        await _redis_client.ping()
        logger.info("✅ Redis connection established successfully.")
    except Exception as e:
        logger.warning(f"⚠️ Redis unavailable: {e}. Falling back to in-memory quota.")
        _redis_client = None


async def close_redis():
    """Đóng Redis connection. Gọi trong lifespan shutdown."""
    global _redis_client
    if _redis_client is not None:
        await _redis_client.close()
        _redis_client = None
        logger.info("🛑 Redis connection closed.")


def _quota_key(user_id: int) -> str:
    """Key Redis cho quota hôm nay của user."""
    today = datetime.date.today().isoformat()
    return f"roleplay:quota:{user_id}:{today}"


def _seconds_until_midnight() -> int:
    """Số giây còn lại đến cuối ngày hôm nay (để set TTL)."""
    now = datetime.datetime.now()
    midnight = datetime.datetime.combine(now.date() + datetime.timedelta(days=1), datetime.time.min)
    return max(1, int((midnight - now).total_seconds()))


# ---------------------------------------------------------------------------
# Fallback in-memory (khi Redis không có sẵn)
# ---------------------------------------------------------------------------
_FALLBACK_COUNTS: dict = {}


def _fallback_key(user_id: int) -> str:
    return f"{user_id}:{datetime.date.today().isoformat()}"


def _fallback_get(user_id: int) -> int:
    return _FALLBACK_COUNTS.get(_fallback_key(user_id), 0)


def _fallback_inc(user_id: int) -> int:
    k = _fallback_key(user_id)
    _FALLBACK_COUNTS[k] = _FALLBACK_COUNTS.get(k, 0) + 1
    return _FALLBACK_COUNTS[k]


# ---------------------------------------------------------------------------
# Public API — gọi từ routers/speaking.py
# ---------------------------------------------------------------------------

async def get_daily_chats(user_id: int) -> int:
    """Lấy số lượt chat đã dùng hôm nay của user."""
    if _redis_client is None:
        return _fallback_get(user_id)
    try:
        val = await _redis_client.get(_quota_key(user_id))
        return int(val) if val else 0
    except Exception as e:
        logger.warning(f"⚠️ Redis get error: {e}. Using fallback.")
        return _fallback_get(user_id)


async def increment_daily_chats(user_id: int) -> int:
    """
    Tăng số lượt chat của user thêm 1 (atomic INCR).
    Trả về số lượt HIỆN TẠI sau khi tăng.
    Tự set TTL hết vào cuối ngày nếu là lần đầu trong ngày.
    """
    if _redis_client is None:
        return _fallback_inc(user_id)
    try:
        key = _quota_key(user_id)
        pipe = _redis_client.pipeline()
        pipe.incr(key)
        pipe.expire(key, _seconds_until_midnight())
        results = await pipe.execute()
        return results[0]  # Giá trị sau INCR
    except Exception as e:
        logger.warning(f"⚠️ Redis INCR error: {e}. Using fallback.")
        return _fallback_inc(user_id)


async def reset_daily_chats(user_id: int) -> None:
    """Reset quota (dùng cho testing hoặc admin override)."""
    if _redis_client is None:
        k = _fallback_key(user_id)
        _FALLBACK_COUNTS.pop(k, None)
        return
    try:
        await _redis_client.delete(_quota_key(user_id))
    except Exception as e:
        logger.warning(f"⚠️ Redis DELETE error: {e}")


# ---------------------------------------------------------------------------
# Scenario cache — tránh query DB liên tục khi roleplay
# ---------------------------------------------------------------------------

async def get_cached_scenario(scenario_id: int) -> Optional[dict]:
    """Lấy kịch bản từ cache Redis (TTL 5 phút)."""
    if _redis_client is None:
        return None
    try:
        val = await _redis_client.get(f"scenario:cache:{scenario_id}")
        if val:
            return json.loads(val)
        return None
    except Exception as e:
        logger.warning(f"⚠️ Redis scenario cache GET error: {e}")
        return None


async def set_cached_scenario(scenario_id: int, scenario_data: dict, ttl: int = 300) -> None:
    """Lưu kịch bản vào cache Redis (default TTL = 5 phút)."""
    if _redis_client is None:
        return
    try:
        await _redis_client.setex(
            f"scenario:cache:{scenario_id}",
            ttl,
            json.dumps(scenario_data, ensure_ascii=False)
        )
    except Exception as e:
        logger.warning(f"⚠️ Redis scenario cache SET error: {e}")


async def health_check() -> dict:
    """Kiểm tra kết nối Redis — dùng cho endpoint /health."""
    if _redis_client is None:
        return {"redis": "FALLBACK_IN_MEMORY", "connected": False}
    try:
        await _redis_client.ping()
        return {"redis": "UP", "connected": True}
    except Exception:
        return {"redis": "DOWN", "connected": False}


# Tutor quota is separate from roleplay. Use Vietnam dates on every worker/container.
_CHAT_TZ = datetime.timezone(datetime.timedelta(hours=7))
_RESERVE_CHAT = """
local used = tonumber(redis.call('GET', KEYS[1]) or '0')
if used >= tonumber(ARGV[1]) then return {0, used} end
used = redis.call('INCR', KEYS[1])
redis.call('EXPIRE', KEYS[1], ARGV[2])
return {1, used}
"""
_REFUND_CHAT = """
local used = tonumber(redis.call('GET', KEYS[1]) or '0')
if used > 0 then return redis.call('DECR', KEYS[1]) end
return 0
"""


def _chat_quota_key(user_id: int) -> str:
    return f"chat:quota:{user_id}:{datetime.datetime.now(_CHAT_TZ).date().isoformat()}"


def _chat_ttl() -> int:
    now = datetime.datetime.now(_CHAT_TZ)
    tomorrow = datetime.datetime.combine(now.date() + datetime.timedelta(days=1),
                                         datetime.time.min, tzinfo=_CHAT_TZ)
    return max(1, int((tomorrow - now).total_seconds()))


async def get_daily_chat_messages(user_id: int) -> int:
    key = _chat_quota_key(user_id)
    if _redis_client is None:
        return _FALLBACK_COUNTS.get(key, 0)
    # Do not switch to a fresh counter during Redis outages: fail closed instead.
    return int(await _redis_client.get(key) or 0)


async def reserve_daily_chat_message(user_id: int, limit: int):
    """Atomically reserve a slot; refund failures using the original day's key."""
    key = _chat_quota_key(user_id)
    if _redis_client is None:
        used = _FALLBACK_COUNTS.get(key, 0)
        if used >= limit:
            return None, used
        _FALLBACK_COUNTS[key] = used + 1
        return key, used + 1
    allowed, used = await _redis_client.eval(_RESERVE_CHAT, 1, key, limit, _chat_ttl())
    return (key if allowed else None), int(used)


async def refund_daily_chat_message(key: str) -> None:
    if _redis_client is None:
        _FALLBACK_COUNTS[key] = max(0, _FALLBACK_COUNTS.get(key, 0) - 1)
        return
    await _redis_client.eval(_REFUND_CHAT, 1, key)


async def increment_daily_chat_messages(user_id: int) -> int:
    key = _chat_quota_key(user_id)
    if _redis_client is None:
        _FALLBACK_COUNTS[key] = _FALLBACK_COUNTS.get(key, 0) + 1
        return _FALLBACK_COUNTS[key]
    pipe = _redis_client.pipeline()
    pipe.incr(key)
    pipe.expire(key, _chat_ttl())
    return int((await pipe.execute())[0])


def _writing_quota_key(user_id: int) -> str:
    return f"writing:quota:{user_id}:{datetime.datetime.now(_CHAT_TZ).date().isoformat()}"


async def get_daily_writing_checks(user_id: int) -> int:
    key = _writing_quota_key(user_id)
    if _redis_client is None:
        return _FALLBACK_COUNTS.get(key, 0)
    return int(await _redis_client.get(key) or 0)


async def reserve_daily_writing_check(user_id: int, limit: int):
    """Giữ chỗ 1 lượt chấm bài viết trong ngày (atomic); hoàn lại bằng refund_daily_chat_message(key) nếu chấm lỗi."""
    key = _writing_quota_key(user_id)
    if _redis_client is None:
        used = _FALLBACK_COUNTS.get(key, 0)
        if used >= limit:
            return None, used
        _FALLBACK_COUNTS[key] = used + 1
        return key, used + 1
    allowed, used = await _redis_client.eval(_RESERVE_CHAT, 1, key, limit, _chat_ttl())
    return (key if allowed else None), int(used)


def _scan_quota_key(user_id: int) -> str:
    return f"scan:quota:{user_id}:{datetime.datetime.now(_CHAT_TZ).date().isoformat()}"


async def get_daily_scans(user_id: int) -> int:
    key = _scan_quota_key(user_id)
    if _redis_client is None:
        return _FALLBACK_COUNTS.get(key, 0)
    return int(await _redis_client.get(key) or 0)


async def reserve_daily_scan(user_id: int, limit: int):
    """Giữ chỗ 1 lượt quét ảnh trong ngày (atomic); hoàn lại bằng refund_daily_chat_message(key) nếu quét lỗi."""
    key = _scan_quota_key(user_id)
    if _redis_client is None:
        used = _FALLBACK_COUNTS.get(key, 0)
        if used >= limit:
            return None, used
        _FALLBACK_COUNTS[key] = used + 1
        return key, used + 1
    allowed, used = await _redis_client.eval(_RESERVE_CHAT, 1, key, limit, _chat_ttl())
    return (key if allowed else None), int(used)


def _feedback_quota_key(user_id: int) -> str:
    return f"feedback:quota:{user_id}:{datetime.datetime.now(_CHAT_TZ).date().isoformat()}"


async def reserve_daily_feedback(user_id: int, limit: int):
    """Giữ chỗ 1 lượt AI nhận xét buổi luyện (atomic); hoàn lại bằng refund_daily_chat_message(key) nếu lỗi."""
    key = _feedback_quota_key(user_id)
    if _redis_client is None:
        used = _FALLBACK_COUNTS.get(key, 0)
        if used >= limit:
            return None, used
        _FALLBACK_COUNTS[key] = used + 1
        return key, used + 1
    allowed, used = await _redis_client.eval(_RESERVE_CHAT, 1, key, limit, _chat_ttl())
    return (key if allowed else None), int(used)


_FALLBACK_JSON: dict = {}


async def get_json(key: str):
    """Đọc giá trị JSON đã cache; Redis lỗi thì coi như chưa có cache."""
    try:
        if _redis_client is None:
            return _FALLBACK_JSON.get(key)
        raw = await _redis_client.get(key)
        return json.loads(raw) if raw else None
    except Exception as e:
        logger.warning(f"⚠️ Redis get_json error: {e}")
        return None


async def set_json(key: str, value, ttl: int) -> None:
    try:
        if _redis_client is None:
            _FALLBACK_JSON[key] = value
            return
        await _redis_client.setex(key, ttl, json.dumps(value, ensure_ascii=False))
    except Exception as e:
        logger.warning(f"⚠️ Redis set_json error: {e}")

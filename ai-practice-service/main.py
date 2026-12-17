"""
main.py — SmartEnglish AI Practice Service Entry Point.

Phase 2+ Architecture:
  Routers → Agents → Tools/Services → LLM (Gemini)
  Middleware: CORS, Rate Limiting, Global Error Handler

API structure:
  /ai-practice/image-scan/**   → VisionAgent
  /ai-practice/speaking/**     → PronunciationAgent, RoleplayAgent (Redis quota)
  /ai-practice/chat            → ChatAgent (Loxera, function calling)
  /ai-practice/admin/scenarios → ScenarioGeneratorAgent + DB CRUD
"""

import asyncio
import uvicorn
import logging
import time
from contextlib import asynccontextmanager
from fastapi import FastAPI, Request, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from fastapi.exceptions import RequestValidationError

from config import config
from database import init_db
from routers import image_scan, chat, speaking
from routers import admin_scenarios, writing, practice_feedback, tts
import services.redis_service as redis_svc

# ---------------------------------------------------------------------------
# Logging Setup — Structured format
# ---------------------------------------------------------------------------
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s",
    datefmt="%Y-%m-%dT%H:%M:%S"
)
logger = logging.getLogger("ai-practice-service")

# Tắt bớt noise từ httpx và urllib3
logging.getLogger("httpx").setLevel(logging.WARNING)
logging.getLogger("urllib3").setLevel(logging.WARNING)


# ---------------------------------------------------------------------------
# Lifespan: startup + shutdown
# ---------------------------------------------------------------------------

@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("🚀 SmartEnglish AI Practice Service (Python FastAPI + AI Agents) starting...")

    init_db()
    await redis_svc.init_redis(config.REDIS_URL)

    # Nạp sẵn spaCy/ERRANT và CMUdict ở luồng nền để lượt chấm đầu tiên không phải chờ (~3-5 giây)
    def _warm_assessment_models():
        from assessment import gec_alignment, phonetics
        gec_alignment.available()
        phonetics.available()
    warmup = asyncio.get_running_loop().run_in_executor(None, _warm_assessment_models)

    logger.info("✅ All services initialized. Ready to serve requests.")
    yield
    warmup.cancel()

    await redis_svc.close_redis()
    logger.info("🛑 AI Practice Service shutdown complete.")


# ---------------------------------------------------------------------------
# FastAPI App
# ---------------------------------------------------------------------------

app = FastAPI(
    title="SmartEnglish AI Practice Service API",
    description=(
        "**Python FastAPI + AI Agents**\n\n"
        "- 🖼️ **Image Scan**: Gemini Vision nhận diện vật thể, sinh từ vựng\n"
        "- 🎙️ **Pronunciation**: Chấm điểm phát âm với AI feedback cá nhân hóa\n"
        "- 🎭 **Roleplay**: AI hội thoại theo kịch bản, grammar correction\n"
        "- 🤖 **Loxera Chat**: AI chatbot tiếng Anh với function calling\n"
        "- 👨‍💼 **Admin**: CRUD kịch bản + AI generate tự động"
    ),
    version="2.1.0",
    docs_url="/swagger-ui.html",
    redoc_url="/redoc",
    lifespan=lifespan
)


# ---------------------------------------------------------------------------
# Middleware: CORS
# ---------------------------------------------------------------------------

app.add_middleware(
    CORSMiddleware,
    allow_origins=[origin.strip() for origin in config.CORS_ALLOWED_ORIGINS.split(",") if origin.strip()],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


# ---------------------------------------------------------------------------
# Middleware: Request logging + latency (Phase 4)
# ---------------------------------------------------------------------------

@app.middleware("http")
async def llm_provider_middleware(request: Request, call_next):
    """AI của app mobile (học viên) dùng key mobile; FE admin/teacher giữ key Gemini (Google AI Studio)."""
    from middleware.auth_middleware import is_student_request
    from services import llm_router

    token = llm_router.set_mobile_key_enabled(
        bool(config.GEMINI_MOBILE_API_KEY) and is_student_request(request.headers.get("authorization"), request.url.path))
    try:
        return await call_next(request)
    finally:
        llm_router.reset_mobile_key_enabled(token)


@app.middleware("http")
async def request_logging_middleware(request: Request, call_next):
    start = time.monotonic()
    response = await call_next(request)
    latency_ms = round((time.monotonic() - start) * 1000, 1)

    # Bỏ qua health check logs để tránh spam
    if request.url.path not in ("/", "/health", "/swagger-ui.html", "/redoc"):
        logger.info(
            f"→ {request.method} {request.url.path} "
            f"[{response.status_code}] {latency_ms}ms"
        )

    response.headers["X-Response-Time"] = f"{latency_ms}ms"
    return response


# ---------------------------------------------------------------------------
# Global Exception Handlers (Phase 4)
# ---------------------------------------------------------------------------

@app.exception_handler(RequestValidationError)
async def validation_exception_handler(request: Request, exc: RequestValidationError):
    """Trả về lỗi validation với cùng envelope schema."""
    errors = exc.errors()
    first_error = errors[0] if errors else {}
    logger.warning(f"⚠️ Validation error on {request.method} {request.url.path}: {first_error}")
    return JSONResponse(
        status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
        content={
            "status": 422,
            "message": f"Dữ liệu không hợp lệ: {first_error.get('msg', 'Unknown error')}",
            "data": None,
            "errors": errors
        }
    )


@app.exception_handler(Exception)
async def global_exception_handler(request: Request, exc: Exception):
    """Bắt mọi exception chưa được xử lý — không leak stack trace ra client."""
    logger.error(f"❌ Unhandled error on {request.method} {request.url.path}: {exc}", exc_info=True)
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={
            "status": 500,
            "message": "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.",
            "data": None
        }
    )


# ---------------------------------------------------------------------------
# Routers — cả /ai-practice/** (internal) và /api/v1/** (direct access)
# ---------------------------------------------------------------------------

# Core routes
app.include_router(image_scan.router)
app.include_router(chat.router)
app.include_router(speaking.router)
app.include_router(admin_scenarios.router)
app.include_router(writing.router)
app.include_router(practice_feedback.router)
app.include_router(tts.router)



# ---------------------------------------------------------------------------
# Health & Info endpoints
# ---------------------------------------------------------------------------

@app.get("/", tags=["Health"])
@app.get("/health", tags=["Health"])
async def health_check():
    """Kiểm tra trạng thái service — dùng bởi Gateway và Docker healthcheck."""
    redis_status = await redis_svc.health_check()
    return {
        "service": "ai-practice-service",
        "engine": "Python FastAPI + Google GenAI SDK + AI Agents",
        "version": "2.1.0",
        "status": "UP",
        "port": config.PORT,
        "components": {
            "database": "UP",
            **redis_status
        }
    }


@app.get("/api-info", tags=["Health"])
def api_info():
    """Thông tin chi tiết về các API endpoint."""
    return {
        "service": "ai-practice-service",
        "version": "2.1.0",
        "agents": ["vision_agent", "pronunciation_agent", "roleplay_agent", "chat_agent", "scenario_generator_agent"],
        "endpoints": {
            "image_scan": [
                "POST /ai-practice/image-scan/analyze",
                "GET  /ai-practice/image-scan/{id}",
                "POST /ai-practice/image-scan/save-to-deck"
            ],
            "speaking": [
                "POST /ai-practice/speaking/pronunciation/evaluate",
                "GET  /ai-practice/speaking/pronunciation/history",
                "GET  /ai-practice/speaking/roleplay/scenarios",
                "POST /ai-practice/speaking/roleplay/chat",
                "GET  /ai-practice/speaking/roleplay/quota"
            ],
            "chat": [
                "POST /ai-practice/chat"
            ],
            "admin_scenarios": [
                "GET    /ai-practice/admin/scenarios",
                "GET    /ai-practice/admin/scenarios/{id}",
                "POST   /ai-practice/admin/scenarios",
                "PUT    /ai-practice/admin/scenarios/{id}",
                "DELETE /ai-practice/admin/scenarios/{id}",
                "POST   /ai-practice/admin/scenarios/generate-ai"
            ]
        }
    }


if __name__ == "__main__":
    logger.info(f"🌐 Server starting on http://0.0.0.0:{config.PORT}")
    uvicorn.run("main:app", host="0.0.0.0", port=config.PORT, reload=True, log_level="info")

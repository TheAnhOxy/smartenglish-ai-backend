import uvicorn
import logging
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from config import config
from database import init_db
from routers import image_scan, chat, speaking

# Logging Setup
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("ai-practice-service")

@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("🚀 Starting SmartEnglish AI Practice Service (Python FastAPI Edition)...")
    init_db()
    yield
    logger.info("🛑 Shutting down AI Practice Service.")

app = FastAPI(
    title="SmartEnglish AI Practice Service API",
    description="Python FastAPI implementation for AI Vision Image Scanning, AI Chatbot (Loxera), and Speaking Practice.",
    version="2.0.0",
    docs_url="/swagger-ui.html",
    redoc_url="/redoc",
    lifespan=lifespan
)

# CORS Middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Include Routers (supports both /ai-practice and /api/v1/ai-practice directly)
app.include_router(image_scan.router)
app.include_router(chat.router)
app.include_router(speaking.router)

app.include_router(image_scan.router, prefix="/api/v1")
app.include_router(chat.router, prefix="/api/v1")
app.include_router(speaking.router, prefix="/api/v1")

@app.get("/")
def health_check():
    return {
        "service": "ai-practice-service",
        "engine": "Python FastAPI + Google GenAI SDK",
        "status": "UP",
        "port": config.PORT
    }

if __name__ == "__main__":
    logger.info(f"🌐 Server starting on http://0.0.0.0:{config.PORT}")
    uvicorn.run("main:app", host="0.0.0.0", port=config.PORT, reload=True)

import os
from dotenv import load_dotenv

load_dotenv()
# Try parent directory .env if not found locally
parent_env = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".env"))
if os.path.exists(parent_env):
    load_dotenv(parent_env)

class Config:
    PORT: int = int(os.getenv("PORT", os.getenv("SERVER_PORT", "8084")))
    GEMINI_API_KEY: str = os.getenv("GEMINI_API_KEY", "")
    JWT_SECRET: str = os.getenv("JWT_SECRET", "SmartEnglishAISecretKeyForJWTSigningMustBe256BitsLongMinimum123456789")
    CORS_ALLOWED_ORIGINS: str = os.getenv(
        "CORS_ALLOWED_ORIGINS",
        "http://localhost:5173,http://127.0.0.1:5173,http://localhost:19006",
    )
    DB_HOST: str = os.getenv("DB_HOST", "ep-long-base-b3dzhceu-pooler.c-4.ap-southeast-1.aws.neon.tech")
    DB_PORT: int = int(os.getenv("DB_PORT", "5432"))
    DB_NAME: str = os.getenv("DB_NAME", "ai-practice-service")
    DB_USER: str = os.getenv("DB_USER", "neondb_owner")
    DB_PASSWORD: str = os.getenv("DB_PASSWORD", "npg_FGroDAhm0P5J")
    DB_SCHEMA: str = os.getenv("DB_SCHEMA", "ai_practice")

    # Redis — hỗ trợ cả REDIS_URL và SPRING_DATA_REDIS_HOST (khi chạy trong Docker)
    _redis_host = os.getenv("SPRING_DATA_REDIS_HOST", "localhost")
    _redis_port = os.getenv("SPRING_DATA_REDIS_PORT", "6379")
    REDIS_URL: str = os.getenv("REDIS_URL", f"redis://{_redis_host}:{_redis_port}")

    # Priority models for Gemini (gemini-2.5-flash is ultra fast and stable)
    _models_env = os.getenv("GEMINI_MODELS", "gemini-2.5-flash,gemini-2.5-flash-lite,gemini-2.0-flash,gemini-1.5-flash")
    GEMINI_MODELS: list[str] = [m.strip() for m in _models_env.split(",") if m.strip()]

config = Config()

if not config.JWT_SECRET:
    raise RuntimeError("JWT_SECRET is required")
if not config.DB_PASSWORD:
    raise RuntimeError("DB_PASSWORD is required")


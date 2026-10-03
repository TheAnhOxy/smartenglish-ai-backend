import os
from dotenv import load_dotenv

load_dotenv()
# Try parent directory .env if not found locally
parent_env = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".env"))
if os.path.exists(parent_env):
    load_dotenv(parent_env)

class Config:
    PORT: int = int(os.getenv("PORT", os.getenv("SERVER_PORT", "8084")))
    GEMINI_API_KEY: str = os.getenv("GEMINI_API_KEY", "AQ.Ab8RN6K4bxDrTUPJ9zn0IwptPzorMhalGMBFhboVxwr3dj6TLg")
    DB_HOST: str = os.getenv("DB_HOST", "ep-rapid-waterfall-ayjeild4-pooler.c-5.us-east-2.aws.neon.tech")
    DB_PORT: int = int(os.getenv("DB_PORT", "5432"))
    DB_NAME: str = os.getenv("DB_NAME", "ai-practice-service")
    DB_USER: str = os.getenv("DB_USER", "neondb_owner")
    DB_PASSWORD: str = os.getenv("DB_PASSWORD", "npg_srqvEuja3lH6")
    DB_SCHEMA: str = os.getenv("DB_SCHEMA", "ai_practice")

    # Redis — hỗ trợ cả REDIS_URL và SPRING_DATA_REDIS_HOST (khi chạy trong Docker)
    _redis_host = os.getenv("SPRING_DATA_REDIS_HOST", "localhost")
    _redis_port = os.getenv("SPRING_DATA_REDIS_PORT", "6379")
    REDIS_URL: str = os.getenv("REDIS_URL", f"redis://{_redis_host}:{_redis_port}")

    # Priority models for Gemini (flash-lite models respond in <1.5s, reliable and fast)
    GEMINI_MODELS: list[str] = [
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-2.5-flash",
        "gemini-3.7-flash",
        "gemini-3.5-flash",
    ]

config = Config()


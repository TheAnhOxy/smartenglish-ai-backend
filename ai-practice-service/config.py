import os
from dotenv import load_dotenv

load_dotenv()

class Config:
    PORT: int = int(os.getenv("PORT", "8084"))
    GEMINI_API_KEY: str = os.getenv("GEMINI_API_KEY", "AQ.Ab8RN6LsQMArM9Gg7D13IYdMKpbssZZyJl_QQrsxHylUEhZzqw")
    DB_HOST: str = os.getenv("DB_HOST", "ep-rapid-waterfall-ayjeild4-pooler.c-5.us-east-2.aws.neon.tech")
    DB_PORT: int = int(os.getenv("DB_PORT", "5432"))
    DB_NAME: str = os.getenv("DB_NAME", "ai-practice-service")
    DB_USER: str = os.getenv("DB_USER", "neondb_owner")
    DB_PASSWORD: str = os.getenv("DB_PASSWORD", "npg_srqvEuja3lH6")
    DB_SCHEMA: str = os.getenv("DB_SCHEMA", "ai_practice")

    # Priority models for Gemini (gemini-3.1-flash-lite has highest quota: 15 RPM, 500 RPD)
    GEMINI_MODELS: list[str] = [
        "gemini-3.1-flash-lite",
        "gemini-3.7-flash",
        "gemini-3.5-flash",
        "gemini-2.5-flash"
    ]

config = Config()

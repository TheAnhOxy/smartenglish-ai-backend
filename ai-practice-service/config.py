import os
from dotenv import load_dotenv

load_dotenv()
# Try parent directory .env if not found locally
parent_env = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".env"))
if os.path.exists(parent_env):
    load_dotenv(parent_env)


class Config:
    PORT: int = int(os.getenv("PORT", os.getenv("SERVER_PORT", "8084")))
    GEMINI_API_KEY: str = os.getenv("GEMINI_API_KEY", "").strip()
    JWT_SECRET: str = os.getenv("JWT_SECRET", "").strip()
    CORS_ALLOWED_ORIGINS: str = os.getenv(
        "CORS_ALLOWED_ORIGINS",
        "http://localhost:5173,http://127.0.0.1:5173,http://localhost:19006,https://smartenglish-admin.vercel.app,https://smartenglish-teacher.vercel.app",
    )
    DB_HOST: str = os.getenv("DB_HOST", "").strip()
    DB_PORT: int = int(os.getenv("DB_PORT", "5432"))
    DB_NAME: str = os.getenv("DB_NAME", os.getenv("AI_PRACTICE_DB_NAME", "ai-practice-service")).strip()
    DB_USER: str = os.getenv("DB_USER", os.getenv("DB_USERNAME", "")).strip()
    DB_PASSWORD: str = os.getenv("DB_PASSWORD", "").strip()
    DB_SCHEMA: str = os.getenv("DB_SCHEMA", "ai_practice").strip()

    # Redis - hỗ trợ cả REDIS_URL và SPRING_DATA_REDIS_HOST (khi chạy trong Docker)
    _redis_host = os.getenv("SPRING_DATA_REDIS_HOST", "localhost").strip()
    _redis_port = os.getenv("SPRING_DATA_REDIS_PORT", "6379").strip()
    REDIS_URL: str = os.getenv("REDIS_URL", f"redis://{_redis_host}:{_redis_port}").strip()

    # Thứ tự model Gemini (đo trên prod, API v1beta): 3.5-flash-lite nhanh (~2-3s) kể cả với audio;
    # 2.5-flash ổn nhưng gói free chỉ 20 lượt/ngày; 3.5-flash hay quá tải (504).
    # Không dùng gemini-2.5-flash-lite: Google đã ngừng cho tài khoản mới (404).
    _models_env = os.getenv(
        "GEMINI_MODELS",
        # Xếp theo hạn mức gói free (bảng AI Studio) + độ ổn định đo trên prod:
        #  1) Khỏe & nhiều lượt: 3.5 / 3.1 Flash Lite — 500 lượt/ngày, 250K token/phút
        #  2) Mạnh nhưng ít lượt: 3.8 / 3.5 / 2.5 Flash — 20 lượt/ngày
        #  3) Lưới an toàn: Gemma 4 — 14.4K lượt/ngày nhưng chỉ 16K token/phút, chỉ dùng cho tác vụ chữ
        # Model hết lượt (429) tự bị bỏ qua 15 phút → tự chuyển sang model kế tiếp (services/model_health.py).
        "gemini-3.5-flash-lite,gemini-3.1-flash-lite,gemini-flash-lite-latest,"
        "gemini-3.8-flash,gemini-3.5-flash,gemini-2.5-flash,gemini-3.7-flash,gemini-flash-latest,"
        "gemma-4-26b-a4b-it,gemma-4-31b-it",
    )
    # Key mobile — gateway Gemini (trả phí theo lượt, vẫn là Gemini do Google phục vụ): có key thì các model này đứng đầu danh sách,
    # model Google AI Studio (gói free) phía sau làm dự phòng. Không có key = hành vi cũ.
    GEMINI_MOBILE_API_KEY: str = os.getenv("GEMINI_MOBILE_API_KEY", "").strip()
    _mobile_models = [
        "mobile:" + m.strip() for m in os.getenv("GEMINI_MOBILE_MODELS", "google/gemini-3.5-flash-lite").split(",") if m.strip()
    ] if GEMINI_MOBILE_API_KEY else []
    GEMINI_MODELS: list[str] = _mobile_models + [m.strip() for m in _models_env.split(",") if m.strip()]
    # Lớp luật ngữ pháp (LanguageTool self-host). Để trống = tắt lớp này, pipeline vẫn chạy LLM + ERRANT.
    LANGUAGETOOL_URL: str = os.getenv("LANGUAGETOOL_URL", "").strip()
    # Tác vụ có audio / hình ảnh / gọi công cụ: bỏ Gemma (không chắc hỗ trợ)
    GEMINI_MULTIMODAL_MODELS: list[str] = [m for m in GEMINI_MODELS if not m.startswith("gemma")]


config = Config()

missing_vars = []
for var_name, val in [
    ("JWT_SECRET", config.JWT_SECRET),
    ("GEMINI_API_KEY", config.GEMINI_API_KEY),
    ("DB_HOST", config.DB_HOST),
    ("DB_USER", config.DB_USER),
    ("DB_PASSWORD", config.DB_PASSWORD),
]:
    if not val:
        missing_vars.append(var_name)

if missing_vars:
    raise RuntimeError(
        f"Missing required environment variables: {', '.join(missing_vars)}"
    )

if len(config.JWT_SECRET) < 32 or "CHANGE_ME" in config.JWT_SECRET:
    raise RuntimeError(
        "JWT_SECRET must be at least 32 characters and must not contain placeholder 'CHANGE_ME'"
    )

for var_name, val in [
    ("DB_PASSWORD", config.DB_PASSWORD),
    ("GEMINI_API_KEY", config.GEMINI_API_KEY),
]:
    if "CHANGE_ME" in val:
        raise RuntimeError(
            f"{var_name} must be changed from placeholder 'CHANGE_ME'"
        )

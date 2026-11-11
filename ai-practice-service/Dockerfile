# =====================================================================
# SmartEnglish AI Practice Service — Python FastAPI Dockerfile
# Multi-stage build, non-root user, health check
# =====================================================================

# Stage 1: Build dependencies (cache layer)
FROM python:3.12-slim AS builder

WORKDIR /build

# Install build dependencies
RUN apt-get update && apt-get install -y --no-install-recommends \
    gcc libpq-dev \
    && rm -rf /var/lib/apt/lists/*

# Copy và install requirements (layer cache — chỉ rebuild nếu requirements.txt thay đổi)
COPY requirements.txt .
RUN pip install --no-cache-dir --prefix=/install -r requirements.txt


# =====================================================================
# Stage 2: Runtime — image tối thiểu
# =====================================================================
FROM python:3.12-slim

WORKDIR /app

# Chỉ install runtime lib (không cần gcc)
RUN apt-get update && apt-get install -y --no-install-recommends \
    libpq5 curl \
    && rm -rf /var/lib/apt/lists/*

# Non-root user (security best practice)
RUN groupadd -r appgroup && useradd -r -g appgroup -d /app appuser

# Copy installed packages từ builder vào /usr/local
COPY --from=builder /install /usr/local

# Copy source code
COPY --chown=appuser:appgroup . .

# Chuyển sang non-root
USER appuser

# Port service
EXPOSE 8084

# Health check — Gateway dùng để biết service đã sẵn sàng
HEALTHCHECK --interval=20s --timeout=10s --start-period=30s --retries=5 \
    CMD curl -fsS http://localhost:8084/health || exit 1

# Entrypoint — không dùng reload trong production
# Số worker chỉnh qua UVICORN_WORKERS (mặc định 1 để tiết kiệm RAM trên EC2)
ENV UVICORN_WORKERS=1
CMD ["sh", "-c", "exec uvicorn main:app --host 0.0.0.0 --port 8084 --workers ${UVICORN_WORKERS} --log-level info --access-log"]
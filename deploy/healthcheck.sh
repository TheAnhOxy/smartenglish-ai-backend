#!/usr/bin/env bash
# =====================================================================
# Kiểm tra sức khoẻ toàn bộ SmartEnglish trên EC2
#   ./healthcheck.sh [timeout_giây]   (mặc định 600)
# =====================================================================
set -uo pipefail
cd "$(dirname "$0")"
TIMEOUT=${1:-600}

SERVICES=(smartenglish-redis smartenglish-kafka smartenglish-discovery-service
  smartenglish-auth-service smartenglish-content-service smartenglish-notification-service
  smartenglish-payment-service smartenglish-social-service smartenglish-teacher-service
  smartenglish-learning-service smartenglish-ai-practice-service smartenglish-api-gateway)

deadline=$((SECONDS + TIMEOUT))
while :; do
  pending=()
  for c in "${SERVICES[@]}"; do
    s=$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$c" 2>/dev/null || echo missing)
    [ "$s" = "healthy" ] || pending+=("$c=$s")
  done
  [ ${#pending[@]} -eq 0 ] && break
  if [ $SECONDS -ge $deadline ]; then
    echo "KHÔNG healthy sau ${TIMEOUT}s: ${pending[*]}"
    exit 1
  fi
  echo "Đang chờ: ${pending[*]}"
  sleep 15
done
echo "✔ Tất cả container healthy"

echo "==> Eureka: số instance đã đăng ký"
curl -s -H 'Accept: application/json' http://127.0.0.1:8761/eureka/apps \
  | grep -o '"app":"[A-Z-]*"' | sort -u || true

echo "==> Qua gateway (127.0.0.1:8080)"
curl -fsS -o /dev/null -w "gateway /actuator/health → %{http_code}\n" http://127.0.0.1:8080/actuator/health || exit 1
curl -sS -o /dev/null -w "ai-practice /api/v1/ai-practice/health → %{http_code}\n" http://127.0.0.1:8080/api/v1/ai-practice/health || true

echo "==> Qua Caddy (cổng 80)"
curl -sS -o /dev/null -w "caddy / → %{http_code}\n" http://127.0.0.1/ || true

echo "==> RAM"
free -h | sed -n '1,3p'
docker stats --no-stream --format 'table {{.Name}}\t{{.MemUsage}}\t{{.CPUPerc}}'

#!/usr/bin/env bash
# =====================================================================
# Deploy / rollback SmartEnglish trên EC2
#   ./deploy.sh                 → deploy tag :latest
#   ./deploy.sh <git-sha>       → deploy đúng phiên bản (tag = git SHA)
#   ./deploy.sh --rollback      → quay về tag đã chạy trước đó
# Yêu cầu: .env (chmod 600) cùng thư mục, EC2 có IAM Role đọc ECR
# =====================================================================
set -euo pipefail
cd "$(dirname "$0")"

COMPOSE="docker compose -f docker-compose.prod.yml --env-file .env"
STATE_CURRENT=.deployed_tag
STATE_PREVIOUS=.previous_tag

[ -f .env ] || { echo "Thiếu file .env"; exit 1; }
REGISTRY=$(grep -E '^REGISTRY=' .env | cut -d= -f2- | tr -d '\r')

if [ "${1:-}" = "--rollback" ]; then
  [ -f "$STATE_PREVIOUS" ] || { echo "Không có phiên bản trước để rollback"; exit 1; }
  TAG=$(cat "$STATE_PREVIOUS")
  echo "==> ROLLBACK về tag $TAG"
else
  TAG=${1:-latest}
fi

case "$REGISTRY" in
  ghcr.io/*)
    # GHCR: PAT read:packages lưu ở ~/.ghcr (chmod 600), dòng 1 = username, dòng 2 = token
    if [ -f "$HOME/.ghcr" ]; then
      echo "==> Đăng nhập GHCR"
      sed -n 2p "$HOME/.ghcr" | docker login ghcr.io -u "$(sed -n 1p "$HOME/.ghcr")" --password-stdin >/dev/null
    else
      echo "==> Không có ~/.ghcr — dùng phiên docker login hiện có"
    fi
    ;;
  *.dkr.ecr.*)
    AWS_REGION_ECR=$(echo "$REGISTRY" | cut -d. -f4)
    echo "==> Đăng nhập ECR ($AWS_REGION_ECR)"
    aws ecr get-login-password --region "$AWS_REGION_ECR" | docker login --username AWS --password-stdin "${REGISTRY%%/*}"
    ;;
esac

echo "==> Pull images tag=$TAG"
IMAGE_TAG=$TAG $COMPOSE pull

echo "==> Khởi động (thứ tự theo depends_on + healthcheck)"
IMAGE_TAG=$TAG $COMPOSE up -d --remove-orphans

# Ghi nhận phiên bản để rollback
if [ "${1:-}" != "--rollback" ] && [ -f "$STATE_CURRENT" ] && [ "$(cat $STATE_CURRENT)" != "$TAG" ]; then
  cp "$STATE_CURRENT" "$STATE_PREVIOUS"
fi
echo "$TAG" > "$STATE_CURRENT"

echo "==> Chờ health check (tối đa 10 phút)..."
./healthcheck.sh 600 || {
  echo "!! Health check thất bại. Xem log: $COMPOSE logs --tail=200 <service>"
  echo "!! Rollback: ./deploy.sh --rollback"
  exit 1
}

echo "==> Dọn image cũ (giữ image đang dùng)"
docker image prune -f >/dev/null
echo "Deploy thành công: tag=$TAG"

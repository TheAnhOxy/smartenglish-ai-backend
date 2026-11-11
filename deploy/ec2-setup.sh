#!/usr/bin/env bash
# =====================================================================
# Chạy MỘT LẦN trên EC2 Ubuntu 24.04 (sudo bash ec2-setup.sh)
# - Cài Docker Engine + compose plugin + AWS CLI
# - Tạo swap 4 GB (dự phòng khi JVM khởi động đồng loạt)
# - Giới hạn log Docker, bật UFW (22/80/443)
# =====================================================================
set -euo pipefail

APP_DIR=/opt/smartenglish
APP_USER=${SUDO_USER:-ubuntu}

echo "==> Cập nhật hệ thống"
apt-get update -y
apt-get upgrade -y

echo "==> Cài Docker Engine (repo chính thức)"
if ! command -v docker >/dev/null; then
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -y
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
usermod -aG docker "$APP_USER"

echo "==> Giới hạn log Docker toàn cục"
cat > /etc/docker/daemon.json <<'EOF'
{
  "log-driver": "json-file",
  "log-opts": { "max-size": "10m", "max-file": "3" }
}
EOF
systemctl restart docker
systemctl enable docker

echo "==> Cài AWS CLI v2 (để đăng nhập ECR bằng IAM Role)"
if ! command -v aws >/dev/null; then
  apt-get install -y unzip
  curl -fsSL "https://awscli.amazonaws.com/awscli-exe-linux-x86_64.zip" -o /tmp/awscliv2.zip
  unzip -q /tmp/awscliv2.zip -d /tmp
  /tmp/aws/install
  rm -rf /tmp/aws /tmp/awscliv2.zip
fi

echo "==> Tạo swap 4G"
if ! swapon --show | grep -q /swapfile; then
  fallocate -l 4G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi
sysctl -w vm.swappiness=10
grep -q '^vm.swappiness' /etc/sysctl.conf || echo 'vm.swappiness=10' >> /etc/sysctl.conf

echo "==> Firewall (UFW) — lưu ý: Security Group mới là lớp chặn chính"
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable

echo "==> Thư mục ứng dụng $APP_DIR"
mkdir -p "$APP_DIR"
chown -R "$APP_USER":"$APP_USER" "$APP_DIR"

echo "Xong. Đăng xuất rồi SSH lại để nhóm docker có hiệu lực."

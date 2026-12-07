"""
Tạo 7 Neon project mới (1 project / 1 database của microservice) bằng Neon CLI, rồi ghi ENV kết nối
ra file new-db.env (để dán vào .env trên EC2 và dùng cho migrate.py).

Chạy (Windows, Git Bash hoặc PowerShell):
    set NEON_API_KEY=<API key tạo ở Neon Console > Account settings > API keys>
    python create_projects.py --region aws-ap-southeast-1 --pg-version 17

Không xóa / không động vào project cũ. Chạy lại an toàn: project đã có (cùng tên) sẽ được dùng lại.
"""
import argparse
import json
import os
import shutil
import subprocess
import sys
from urllib.parse import unquote, urlparse

# ENV prefix (trùng tên biến trong deploy/docker-compose.prod.yml) → tên database (giữ nguyên tên cũ)
SERVICES = {
    "AUTH": "auth_db",
    "CONTENT": "content_db",
    "LEARNING": "learning_db",
    "PAYMENT": "payment_db",
    "NOTIFICATION": "notification_db",
    "TEACHER": "teacher_db",
    "AI_PRACTICE": "ai-practice-service",
}


def neon(*args: str) -> dict | list:
    npx = shutil.which("npx") or shutil.which("npx.cmd")
    if not npx:
        sys.exit("Cần Node.js (npx) để chạy Neon CLI")
    cmd = [npx, "-y", "neonctl@latest", *args, "--output", "json"]
    res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8")
    if res.returncode != 0:
        sys.exit(f"Lỗi neonctl {' '.join(args)}:\n{res.stderr or res.stdout}")
    return json.loads(res.stdout or "{}")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--region", default="aws-ap-southeast-1", help="vd. aws-ap-southeast-1 (Singapore), aws-ap-southeast-2 (Sydney)")
    ap.add_argument("--pg-version", default="17")
    ap.add_argument("--prefix", default="smartenglish")
    ap.add_argument("--out", default="new-db.env")
    a = ap.parse_args()
    if not os.environ.get("NEON_API_KEY"):
        sys.exit("Thiếu NEON_API_KEY")

    existing = neon("projects", "list")
    projects = existing.get("projects", existing) if isinstance(existing, dict) else existing
    by_name = {p["name"]: p for p in projects}

    lines = ["# ENV database mới — dán vào .env trên EC2 (KHÔNG commit file này)"]
    for prefix, db in SERVICES.items():
        name = f"{a.prefix}-{prefix.lower().replace('_', '-')}"
        if name in by_name:
            project_id = by_name[name]["id"]
            print(f"• Dùng lại project {name} ({project_id})")
        else:
            created = neon("projects", "create", "--name", name, "--region-id", a.region, "--pg-version", a.pg_version)
            project_id = created["project"]["id"]
            print(f"✓ Đã tạo project {name} ({project_id})")

        dbs = neon("databases", "list", "--project-id", project_id)
        if not any(d.get("name") == db for d in (dbs if isinstance(dbs, list) else dbs.get("databases", []))):
            neon("databases", "create", "--project-id", project_id, "--name", db)
            print(f"  ✓ Tạo database {db}")

        # Endpoint trực tiếp (không qua pooler): Flyway/Hibernate cần session thường, Hikari đã tự pool
        uri = neon("connection-string", "--project-id", project_id, "--database-name", db)
        uri = uri if isinstance(uri, str) else uri.get("connection_string") or uri.get("uri") or ""
        u = urlparse(uri)
        lines += [
            f"{prefix}_DB_HOST={u.hostname}",
            f"{prefix}_DB_NAME={db}",
            f"{prefix}_DB_USERNAME={unquote(u.username or '')}",
            f"{prefix}_DB_PASSWORD={unquote(u.password or '')}",
        ]

    with open(a.out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print(f"\nĐã ghi {a.out}. File chứa mật khẩu — không commit, không gửi lên chat.")


if __name__ == "__main__":
    main()

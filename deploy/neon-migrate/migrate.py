"""
Migrate 7 database từ Neon project cũ (SmartEnglishAI-Lexora) sang 7 Neon project mới.

    python migrate.py dump      # backup toàn bộ DB cũ ra backups/<thời gian>/*.dump (pg_dump -Fc)
    python migrate.py restore   # nạp từng file dump vào DB mới tương ứng (pg_restore)
    python migrate.py verify    # đối soát: số dòng từng bảng, sequence, index, constraint, trigger, function, view
    python migrate.py all       # dump → restore → verify

Cấu hình đọc từ 2 file (không commit):
  old-db.env : OLD_DB_HOST, OLD_DB_USERNAME, OLD_DB_PASSWORD   (project cũ, dùng chung cho 7 DB)
  new-db.env : <SERVICE>_DB_HOST/_NAME/_USERNAME/_PASSWORD     (do create_projects.py sinh ra)

An toàn:
  - Chỉ ĐỌC từ DB cũ, không xóa / sửa gì ở project cũ.
  - restore dừng nếu DB đích đã có bảng (tránh nạp 2 lần) — thêm --force để bỏ qua kiểm tra này.
  - File dump được giữ lại trong backups/ (bản sao lưu).
"""
import argparse
import datetime as dt
import os
import pathlib
import subprocess
import sys

import psycopg2

# In tiếng Việt đúng trên console Windows
for _s in (sys.stdout, sys.stderr):
    try:
        _s.reconfigure(encoding="utf-8")
    except AttributeError:
        pass

ROOT = pathlib.Path(__file__).resolve().parent
PG_BIN = pathlib.Path(os.environ.get("PG_BIN", r"C:\Program Files\PostgreSQL\17\bin"))

SERVICES = {
    "AUTH": "auth_db",
    "CONTENT": "content_db",
    "LEARNING": "learning_db",
    "PAYMENT": "payment_db",
    "NOTIFICATION": "notification_db",
    "TEACHER": "teacher_db",
    "AI_PRACTICE": "ai-practice-service",
}
SYSTEM_SCHEMAS = ("pg_catalog", "information_schema", "pg_toast")


def load_env(name: str) -> dict:
    path = ROOT / name
    if not path.exists():
        sys.exit(f"Thiếu {path}")
    env = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            k, v = line.split("=", 1)
            env[k.strip()] = v.strip().strip('"').strip("'")
    return env


def tool(name: str) -> str:
    exe = PG_BIN / (name + (".exe" if os.name == "nt" else ""))
    return str(exe) if exe.exists() else name


def source(old: dict, db: str) -> dict:
    return {"host": old["OLD_DB_HOST"], "port": old.get("OLD_DB_PORT", "5432"), "user": old["OLD_DB_USERNAME"],
            "password": old["OLD_DB_PASSWORD"], "dbname": db}


def target(new: dict, prefix: str) -> dict:
    return {
        "host": new[f"{prefix}_DB_HOST"],
        "port": new.get(f"{prefix}_DB_PORT", "5432"),
        "user": new[f"{prefix}_DB_USERNAME"],
        "password": new[f"{prefix}_DB_PASSWORD"],
        "dbname": new.get(f"{prefix}_DB_NAME") or SERVICES[prefix],
    }


def pg_env(c: dict) -> dict:
    e = dict(os.environ)
    e.update(PGHOST=c["host"], PGPORT=str(c["port"]), PGUSER=c["user"], PGPASSWORD=c["password"], PGDATABASE=c["dbname"], PGSSLMODE=os.environ.get("DB_SSLMODE", "require"))
    return e


def connect(c: dict):
    return psycopg2.connect(host=c["host"], port=c["port"], user=c["user"], password=c["password"], dbname=c["dbname"], sslmode=os.environ.get("DB_SSLMODE", "require"), connect_timeout=30)


# ---------------------------------------------------------------------------

def do_dump(old: dict, only: list[str]) -> pathlib.Path:
    out = ROOT / "backups" / dt.datetime.now().strftime("%Y%m%d-%H%M%S")
    out.mkdir(parents=True, exist_ok=True)
    for prefix in only:
        db = SERVICES[prefix]
        f = out / f"{db}.dump"
        print(f"⇣ pg_dump {db} → {f.name}")
        res = subprocess.run(
            [tool("pg_dump"), "--format=custom", "--no-owner", "--no-acl", "--verbose", "--file", str(f)],
            env=pg_env(source(old, db)), capture_output=True, text=True, encoding="utf-8", errors="replace",
        )
        if res.returncode != 0:
            sys.exit(f"pg_dump {db} thất bại:\n{res.stderr[-2000:]}")
        print(f"  ✓ {f.stat().st_size / 1024:.0f} KB")
    (ROOT / "backups" / "LATEST").write_text(str(out), encoding="utf-8")
    return out


def target_has_tables(c: dict) -> int:
    with connect(c) as conn, conn.cursor() as cur:
        cur.execute("SELECT count(*) FROM pg_tables WHERE schemaname NOT IN %s", (SYSTEM_SCHEMAS,))
        return cur.fetchone()[0]


def do_restore(new: dict, only: list[str], force: bool) -> None:
    latest = ROOT / "backups" / "LATEST"
    if not latest.exists():
        sys.exit("Chưa có bản dump — chạy `python migrate.py dump` trước")
    folder = pathlib.Path(latest.read_text(encoding="utf-8").strip())
    for prefix in only:
        db = SERVICES[prefix]
        t = target(new, prefix)
        f = folder / f"{db}.dump"
        n = target_has_tables(t)
        if n and not force:
            sys.exit(f"DB đích {prefix} đã có {n} bảng — dừng để tránh nạp trùng (dùng --force nếu chắc chắn).")
        print(f"⇡ pg_restore {f.name} → {t['host']}/{t['dbname']}")
        res = subprocess.run(
            [tool("pg_restore"), "--no-owner", "--no-acl", "--jobs=2", "--dbname", t["dbname"], str(f)],
            env=pg_env(t), capture_output=True, text=True, encoding="utf-8", errors="replace",
        )
        # pg_restore trả mã ≠ 0 cả khi chỉ có cảnh báo không quan trọng (vd. COMMENT ON EXTENSION) — đối soát ở bước verify
        warn = [l for l in res.stderr.splitlines() if "error" in l.lower()]
        print("  ✓ xong" if not warn else "  ⚠ " + "\n  ⚠ ".join(warn[:8]))


# ---------------------------------------------------------------------------

INVENTORY_SQL = {
    "tables": "SELECT count(*) FROM pg_tables WHERE schemaname NOT IN %(sys)s",
    "views": "SELECT count(*) FROM pg_views WHERE schemaname NOT IN %(sys)s",
    "indexes": "SELECT count(*) FROM pg_indexes WHERE schemaname NOT IN %(sys)s",
    "constraints": """SELECT count(*) FROM pg_constraint c JOIN pg_namespace n ON n.oid = c.connamespace
                      WHERE n.nspname NOT IN %(sys)s""",
    "sequences": "SELECT count(*) FROM pg_sequences WHERE schemaname NOT IN %(sys)s",
    "triggers": """SELECT count(*) FROM pg_trigger t JOIN pg_class c ON c.oid = t.tgrelid JOIN pg_namespace n ON n.oid = c.relnamespace
                   WHERE NOT t.tgisinternal AND n.nspname NOT IN %(sys)s""",
    "functions": """SELECT count(*) FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
                    WHERE n.nspname NOT IN %(sys)s AND p.prokind IN ('f','p')
                      AND NOT EXISTS (SELECT 1 FROM pg_depend d WHERE d.objid = p.oid AND d.deptype = 'e')""",
    "extensions": "SELECT count(*) FROM pg_extension WHERE extname <> 'plpgsql'",
}


def snapshot(c: dict) -> dict:
    snap: dict = {"objects": {}, "rows": {}, "seq": {}}
    with connect(c) as conn, conn.cursor() as cur:
        for k, q in INVENTORY_SQL.items():
            cur.execute(q, {"sys": SYSTEM_SCHEMAS})
            snap["objects"][k] = cur.fetchone()[0]
        cur.execute("SELECT schemaname, tablename FROM pg_tables WHERE schemaname NOT IN %s ORDER BY 1, 2", (SYSTEM_SCHEMAS,))
        for schema, table in cur.fetchall():
            cur.execute(f'SELECT count(*) FROM "{schema}"."{table}"')
            snap["rows"][f"{schema}.{table}"] = cur.fetchone()[0]
        cur.execute("SELECT schemaname, sequencename, last_value FROM pg_sequences WHERE schemaname NOT IN %s", (SYSTEM_SCHEMAS,))
        for schema, name, last in cur.fetchall():
            snap["seq"][f"{schema}.{name}"] = last
    return snap


def do_verify(old: dict, new: dict, only: list[str]) -> bool:
    all_ok = True
    for prefix in only:
        db = SERVICES[prefix]
        a = snapshot(source(old, db))
        b = snapshot(target(new, prefix))
        problems = []
        for k, v in a["objects"].items():
            if b["objects"].get(k) != v:
                problems.append(f"{k}: cũ {v} ≠ mới {b['objects'].get(k)}")
        for t, n in a["rows"].items():
            if b["rows"].get(t) != n:
                problems.append(f"bảng {t}: cũ {n} dòng ≠ mới {b['rows'].get(t)}")
        for s, v in a["seq"].items():
            if b["seq"].get(s) != v:
                problems.append(f"sequence {s}: cũ {v} ≠ mới {b['seq'].get(s)}")
        total = sum(a["rows"].values())
        objs = ", ".join(f"{k} {v}" for k, v in a["objects"].items())
        if problems:
            all_ok = False
            print(f"✗ {prefix} ({db}): {len(problems)} sai khác")
            for p in problems[:20]:
                print(f"    - {p}")
        else:
            print(f"✓ {prefix} ({db}): khớp {len(a['rows'])} bảng / {total} dòng · {objs}")
    return all_ok


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("step", choices=["dump", "restore", "verify", "all"])
    ap.add_argument("--only", nargs="*", choices=list(SERVICES), help="chỉ chạy cho một số service")
    ap.add_argument("--force", action="store_true")
    a = ap.parse_args()
    only = a.only or list(SERVICES)
    old = load_env("old-db.env") if a.step in ("dump", "verify", "all") else {}
    new = load_env("new-db.env") if a.step in ("restore", "verify", "all") else {}
    if a.step in ("dump", "all"):
        do_dump(old, only)
    if a.step in ("restore", "all"):
        do_restore(new, only, a.force)
    if a.step in ("verify", "all"):
        ok = do_verify(old, new, only)
        print("\nKẾT QUẢ:", "TẤT CẢ KHỚP — có thể chuyển ENV sang DB mới" if ok else "CÓ SAI KHÁC — KHÔNG chuyển ENV, kiểm tra lại")
        sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()

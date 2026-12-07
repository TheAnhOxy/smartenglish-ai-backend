# -*- coding: utf-8 -*-
"""
Tải file audio đã tạo (toeic_audio.py) lên Cloudflare R2 rồi ghi audioUrl vào database.

Thư mục vào (mỗi thư mục con có manifest.json do toeic_audio.py sinh ra):
  <root>/exam<ID>/   → content.exams.questions[*].audioUrl, audioDurationSec (theo questionNumber)
  <root>/lessons/    → content.listening_lessons.audio_url, duration_sec, duration (theo id)

Khóa trên R2: audio/exams/<ID>/<file>, audio/listening/<file>.
Trước khi ghi, dữ liệu cũ được lưu vào <root>/_backup/ để khôi phục khi cần.

Dùng: python publish_audio.py <root> <đường_dẫn_.env> [--dry-run]
Cần: pip install boto3 psycopg2-binary
Biến .env: DB_HOST, DB_PORT, DB_USERNAME, DB_PASSWORD, CLOUDFLARE_R2_ACCOUNT_ID, CLOUDFLARE_R2_BUCKET_NAME,
           CLOUDFLARE_R2_ACCESS_KEY_ID, CLOUDFLARE_R2_SECRET_ACCESS_KEY, CLOUDFLARE_R2_PUBLIC_URL
"""
import json, pathlib, re, sys

import boto3
import psycopg2
from psycopg2.extras import Json


def read_env(path: pathlib.Path) -> dict:
    env = {}
    for line in path.read_text(encoding='utf-8').splitlines():
        m = re.match(r'^([A-Z0-9_]+)=(.*)$', line.strip())
        if m:
            env[m.group(1)] = m.group(2).strip().strip('"')
    return env


def mmss(sec: float) -> str:
    s = int(round(sec))
    return f'{s // 60:02d}:{s % 60:02d}'


def main():
    sys.stdout.reconfigure(encoding='utf-8')
    root, env_path = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    dry = '--dry-run' in sys.argv[3:]
    env = read_env(env_path)
    public = env['CLOUDFLARE_R2_PUBLIC_URL'].rstrip('/')
    bucket = env['CLOUDFLARE_R2_BUCKET_NAME']
    s3 = boto3.client(
        's3',
        endpoint_url=f"https://{env['CLOUDFLARE_R2_ACCOUNT_ID']}.r2.cloudflarestorage.com",
        aws_access_key_id=env['CLOUDFLARE_R2_ACCESS_KEY_ID'],
        aws_secret_access_key=env['CLOUDFLARE_R2_SECRET_ACCESS_KEY'],
        region_name='auto',
    )
    # content_db nằm ở Neon project riêng của content-service (CONTENT_DB_*); chưa có thì dùng DB_* chung
    db = psycopg2.connect(host=env.get('CONTENT_DB_HOST') or env['DB_HOST'], port=env.get('DB_PORT') or 5432,
                          dbname=env.get('CONTENT_DB_NAME') or 'content_db',
                          user=env.get('CONTENT_DB_USERNAME') or env['DB_USERNAME'],
                          password=env.get('CONTENT_DB_PASSWORD') or env['DB_PASSWORD'], sslmode='require')
    backup = root / '_backup'
    backup.mkdir(exist_ok=True)

    def upload(file: pathlib.Path, key: str) -> str:
        if not dry:
            s3.upload_file(str(file), bucket, key, ExtraArgs={
                'ContentType': 'audio/mpeg', 'CacheControl': 'public, max-age=31536000, immutable'})
        return f'{public}/{key}'

    with db, db.cursor() as cur:
        for folder in sorted(root.glob('exam*')):
            if not (folder / 'manifest.json').exists():
                print(f'{folder.name}: chưa tạo xong, bỏ qua', flush=True)
                continue
            exam_id = int(folder.name[4:])
            manifest = json.loads((folder / 'manifest.json').read_text(encoding='utf-8'))
            urls = {}
            for file in sorted({v['file'] for v in manifest.values()}):
                urls[file] = upload(folder / file, f'audio/exams/{exam_id}/{file}')
            cur.execute('select questions from content.exams where id = %s for update', (exam_id,))
            questions = cur.fetchone()[0] or []
            (backup / f'exam{exam_id}_questions.json').write_text(json.dumps(questions, ensure_ascii=False), encoding='utf-8')
            changed = 0
            for q in questions:
                entry = manifest.get(str(q.get('questionNumber')))
                if entry:
                    q['audioUrl'] = urls[entry['file']]
                    q['audioDurationSec'] = entry['durationSec']
                    changed += 1
            if not dry:
                cur.execute('update content.exams set questions = %s, updated_at = now() where id = %s',
                            (Json(questions), exam_id))
            print(f'exam {exam_id}: {len(urls)} files, {changed} questions', flush=True)

        lessons = root / 'lessons'
        if lessons.exists():
            manifest = json.loads((lessons / 'manifest.json').read_text(encoding='utf-8'))
            cur.execute('select id, audio_url, duration_sec, duration from content.listening_lessons where id = any(%s)',
                        ([int(k) for k in manifest],))
            (backup / 'lessons.json').write_text(json.dumps(cur.fetchall(), ensure_ascii=False, default=str), encoding='utf-8')
            for lesson_id, entry in manifest.items():
                url = upload(lessons / entry['file'], f"audio/listening/{entry['file']}")
                if not dry:
                    cur.execute('update content.listening_lessons set audio_url = %s, duration_sec = %s, duration = %s, '
                                'updated_at = now() where id = %s',
                                (url, int(round(entry['durationSec'])), mmss(entry['durationSec']), int(lesson_id)))
            print(f'lessons: {len(manifest)} files', flush=True)
        if dry:
            db.rollback()
            print('dry run: nothing uploaded or written')


if __name__ == '__main__':
    main()

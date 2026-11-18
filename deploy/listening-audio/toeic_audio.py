# -*- coding: utf-8 -*-
"""
Tạo file MP3 phần nghe TOEIC (Part 1–4) từ audioScript/câu hỏi trong bảng content.exams.

- Part 1, 2: mỗi câu một file ("Number N." + câu hỏi + các phương án A–D, có khoảng nghỉ).
- Part 3, 4: mỗi cụm câu một file (lời dẫn "Questions X through Y..." + hội thoại/bài nói
  + đọc lần lượt từng câu hỏi), dùng chung cho mọi câu trong cụm.
- Giọng neural Microsoft (edge-tts), xoay vòng giọng Mỹ/Anh/Úc/Canada như đề thật.

Bài nghe luyện tập: python toeic_audio.py lessons <lessons.json> <thư_mục_ra> [id ...]
  lessons.json: [{id, transcript, voice_config, accent}] từ bảng content.listening_lessons.
Dùng: python toeic_audio.py <exam_id> <questions.json> <thư_mục_ra> [--script-only] [số_câu ...]
  --script-only: đề không theo cấu trúc TOEIC (ví dụ bài kiểm tra đầu vào): chỉ đọc audioScript
  của từng câu có audioScript, mỗi người nói một giọng, không có lời dẫn.
  questions.json: mảng câu hỏi của đề (cột questions trong content.exams, hoặc data.questions
  của GET /api/v1/content/exams/{id}).
Kết quả: các file .mp3 và manifest.json (questionNumber → tên file, thời lượng).
Cần: pip install edge-tts imageio-ffmpeg

Sau khi nghe lại và duyệt, tải các file lên kho lưu trữ (R2) rồi ghi audioUrl/audioDurationSec
cho từng câu theo manifest.json.
"""
import asyncio, json, os, re, subprocess, sys, tempfile, pathlib

import edge_tts
import imageio_ffmpeg

FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()
RATE = 24000  # Hz, mono, s16le

NARRATOR = 'en-US-AndrewNeural'
MALE = ['en-US-GuyNeural', 'en-GB-RyanNeural', 'en-AU-WilliamMultilingualNeural', 'en-CA-LiamNeural']
FEMALE = ['en-US-JennyNeural', 'en-GB-SoniaNeural', 'en-AU-NatashaNeural', 'en-CA-ClaraNeural']


def silence(sec: float) -> bytes:
    return b'\x00\x00' * int(RATE * sec)


async def tts_pcm(text: str, voice: str, rate: str = '-5%') -> bytes:
    """Đọc text bằng giọng voice → PCM s16le 24 kHz mono."""
    text = text.strip()
    if not text:
        return b''
    with tempfile.TemporaryDirectory() as d:
        mp3 = os.path.join(d, 'a.mp3')
        # Dịch vụ giọng đọc đôi khi chặn tạm khi gọi liên tục: chờ lâu dần rồi thử lại
        for attempt in range(6):
            try:
                await edge_tts.Communicate(text, voice, rate=rate).save(mp3)
                break
            except Exception:
                if attempt == 5:
                    raise
                await asyncio.sleep(5 * (attempt + 1))
        out = subprocess.run([FFMPEG, '-v', 'error', '-i', mp3, '-f', 's16le', '-ac', '1', '-ar', str(RATE), '-'],
                             capture_output=True, check=True)
        return out.stdout


def encode_mp3(pcm: bytes, path: str) -> None:
    subprocess.run([FFMPEG, '-v', 'error', '-y', '-f', 's16le', '-ac', '1', '-ar', str(RATE), '-i', '-',
                    '-codec:a', 'libmp3lame', '-b:a', '64k', path], input=pcm, check=True)


def option_text(o: dict) -> str:
    return (o.get('text') or o.get('label') or '').strip()


SPEAKER_RE = re.compile(r'^\s*[\(\[]?\s*(Man|Woman|Male|Female|M|W|Narrator|Announcer|Speaker)\s*(\d*)\s*[\)\]]?\s*[:\-–—]\s*(.*)$', re.I)


INLINE_SPEAKER_RE = re.compile(r'([.?!"”…])\s+(?=(?:Man|Woman|Male|Female|Narrator|Announcer|Speaker)\s*\d*\s*:)')


def dialogue_lines(script: str):
    """Tách hội thoại thành [(vai, câu)]. vai: ('m'|'w'|'n', số thứ tự người nói)."""
    out = []
    text = script.replace('\\n', '\n')
    # Kịch bản viết liền một dòng ("Man: ... Woman: ..."): xuống dòng trước mỗi nhãn người nói giữa câu
    text = INLINE_SPEAKER_RE.sub(r'\1\n', text)
    text = re.sub(r'^\s*["“]|["”]\s*$', '', text)
    for raw in text.split('\n'):
        line = raw.strip()
        if not line:
            continue
        m = SPEAKER_RE.match(line)
        if m:
            who = m.group(1).lower()
            idx = int(m.group(2) or 1)
            role = 'w' if who in ('woman', 'female', 'w') else ('m' if who in ('man', 'male', 'm') else 'n')
            out.append(((role, idx), m.group(3).strip()))
        elif out:
            out[-1] = (out[-1][0], out[-1][1] + ' ' + line)
        else:
            out.append((('n', 1), line))
    return out


def voices_for(seed: int):
    return MALE[seed % len(MALE)], FEMALE[(seed + 1) % len(FEMALE)], MALE[(seed + 2) % len(MALE)], FEMALE[(seed + 3) % len(FEMALE)]


async def build_part1(q: dict) -> bytes:
    n = q['questionNumber']
    m1, w1, _, _ = voices_for(n)
    voice = m1 if n % 2 else w1
    pcm = await tts_pcm(f'Number {n}. Look at the picture marked number {n} in your test book.', NARRATOR)
    pcm += silence(1.2)
    for o in q.get('options') or []:
        pcm += await tts_pcm(f"{o.get('key')}. {option_text(o)}", voice)
        pcm += silence(1.0)
    return pcm


async def build_part2(q: dict) -> bytes:
    n = q['questionNumber']
    m1, w1, m2, _ = voices_for(n)
    asker, answerer = (m1, w1) if n % 2 else (w1, m2)
    pcm = await tts_pcm(f'Number {n}.', NARRATOR) + silence(0.6)
    pcm += await tts_pcm(q.get('questionText') or '', asker) + silence(1.2)
    for o in q.get('options') or []:
        pcm += await tts_pcm(f"{o.get('key')}. {option_text(o)}", answerer)
        pcm += silence(1.0)
    return pcm


async def build_cluster(qs: list, part: str) -> bytes:
    first, last = qs[0]['questionNumber'], qs[-1]['questionNumber']
    kind = 'conversation' if part == '3' else 'talk'
    script = qs[0].get('audioScript') or ''
    m1, w1, m2, w2 = voices_for(first)
    pcm = await tts_pcm(f'Questions {first} through {last} refer to the following {kind}.', NARRATOR) + silence(1.0)
    single = m1 if first % 2 else w1
    for (role, idx), text in dialogue_lines(script):
        if role == 'w':
            voice = w1 if idx == 1 else w2
        elif role == 'm':
            voice = m1 if idx == 1 else m2
        else:
            voice = single
        pcm += await tts_pcm(text, voice) + silence(0.5)
    pcm += silence(1.0)
    for q in qs:
        pcm += await tts_pcm(f"Number {q['questionNumber']}. {q.get('questionText') or ''}", NARRATOR)
        pcm += silence(1.5)
    return pcm


async def build_script_only(q: dict) -> bytes:
    n = q['questionNumber']
    m1, w1, m2, w2 = voices_for(n)
    pcm = b''
    for (role, idx), text in dialogue_lines(q.get('audioScript') or ''):
        if role == 'w':
            voice = w1 if idx == 1 else w2
        elif role == 'm':
            voice = m1 if idx == 1 else m2
        else:
            voice = NARRATOR
        pcm += await tts_pcm(text, voice) + silence(0.5)
    return pcm


US_VOICES = {'male': ['en-US-GuyNeural', 'en-US-AndrewNeural'], 'female': ['en-US-JennyNeural', 'en-US-AriaNeural']}
UK_VOICES = {'male': ['en-GB-RyanNeural', 'en-GB-ThomasNeural'], 'female': ['en-GB-SoniaNeural', 'en-GB-LibbyNeural']}
OPTION_RE = re.compile(r'^\s*\(?([A-D])\)?\s*[:.)]\s*(.*)$')
NAMED_RE = re.compile(r"^\s*([A-Za-z][A-Za-z .'-]{0,24}?)\s*:\s*(.*)$")


def lesson_voices(lesson: dict) -> tuple:
    """Giọng cho từng người nói theo voice_config của bài (tên → giới tính) và giọng Mỹ/Anh."""
    cfg = lesson.get('voice_config') or {}
    pool = UK_VOICES if 'UK' in str(lesson.get('accent') or '').upper() else US_VOICES
    used = {'male': 0, 'female': 0}
    by_name = {}
    first = None
    for i in (1, 2, 3, 4):
        name = cfg.get(f'speaker{i}Name')
        if not name:
            continue
        gender = 'female' if str(cfg.get(f'speaker{i}Gender', '')).lower() == 'female' else 'male'
        voice = pool[gender][used[gender] % len(pool[gender])]
        used[gender] += 1
        by_name[name.strip().lower()] = voice
        first = first or voice
    by_name.setdefault('woman', pool['female'][0])
    by_name.setdefault('man', pool['male'][0])
    return by_name, first or pool['male'][0]


async def build_lesson(lesson: dict) -> bytes:
    """Bài nghe luyện tập: mỗi người nói một giọng theo voice_config; dòng đáp án A–D và "Question:" do người dẫn đọc."""
    by_name, lead = lesson_voices(lesson)
    pcm = b''
    for raw in (lesson.get('transcript') or '').replace('\\n', '\n').split('\n'):
        line = raw.strip()
        if not line:
            continue
        opt = OPTION_RE.match(line)
        if opt:
            pcm += await tts_pcm(f'{opt.group(1)}. {opt.group(2)}', lead) + silence(0.9)
            continue
        named = NAMED_RE.match(line)
        if named and named.group(2).strip():
            name = named.group(1).strip().lower()
            voice = by_name.get(name, lead)
            pcm += await tts_pcm(named.group(2), voice) + silence(0.5)
        else:
            pcm += await tts_pcm(line, lead) + silence(0.5)
    return pcm


async def run_lessons(src: pathlib.Path, out_dir: pathlib.Path, only: set) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    manifest = {}
    for lesson in json.loads(src.read_text(encoding='utf-8')):
        if only and int(lesson['id']) not in only:
            continue
        if not (lesson.get('transcript') or '').strip():
            continue
        pcm = await build_lesson(lesson)
        name = f"lesson{lesson['id']}.mp3"
        encode_mp3(pcm, str(out_dir / name))
        manifest[lesson['id']] = {'file': name, 'durationSec': round(len(pcm) / 2 / RATE, 1)}
        print(name, manifest[lesson['id']]['durationSec'], 's', flush=True)
    pathlib.Path(out_dir, 'manifest.json').write_text(json.dumps(manifest, indent=1), encoding='utf-8')


def clusters(questions: list):
    """Part 3/4: gom các câu liền nhau có cùng audioScript."""
    units, cur = [], []
    for q in questions:
        part = str(q.get('part'))
        if part in ('3', '4') and cur and str(cur[-1].get('part')) == part and (q.get('audioScript') or '') == (cur[-1].get('audioScript') or ''):
            cur.append(q)
            continue
        if cur:
            units.append(cur)
        cur = [q]
    if cur:
        units.append(cur)
    return units


async def main():
    if sys.argv[1] == 'lessons':
        await run_lessons(pathlib.Path(sys.argv[2]), pathlib.Path(sys.argv[3]), {int(x) for x in sys.argv[4:]})
        return
    exam_id, src, out_dir = int(sys.argv[1]), pathlib.Path(sys.argv[2]), pathlib.Path(sys.argv[3])
    script_only = '--script-only' in sys.argv[4:]
    only = {int(x) for x in sys.argv[4:] if x != '--script-only'}
    out_dir.mkdir(parents=True, exist_ok=True)
    data = json.loads(src.read_text(encoding='utf-8'))
    if isinstance(data, dict):
        data = (data.get('data') or data).get('questions') or []
    for q in data:
        try:
            q['questionNumber'] = int(q.get('questionNumber'))
        except (TypeError, ValueError):
            pass
    if script_only:
        manifest = {}
        for q in sorted(data, key=lambda q: q['questionNumber']):
            n = q['questionNumber']
            if not q.get('audioScript') or (only and n not in only):
                continue
            pcm = await build_script_only(q)
            name = f'exam{exam_id}_q{n}.mp3'
            encode_mp3(pcm, str(out_dir / name))
            manifest[n] = {'file': name, 'durationSec': round(len(pcm) / 2 / RATE, 1)}
            print(name, manifest[n]['durationSec'], 's', flush=True)
        pathlib.Path(out_dir, 'manifest.json').write_text(json.dumps(manifest, indent=1), encoding='utf-8')
        return
    listening = sorted((q for q in data if str(q.get('part')) in ('1', '2', '3', '4')), key=lambda q: q['questionNumber'])
    manifest = {}
    for unit in clusters(listening):
        nums = [q['questionNumber'] for q in unit]
        if only and not (set(nums) & only):
            continue
        part = str(unit[0].get('part'))
        name = f'exam{exam_id}_p{part}_q{nums[0]}' + (f'-{nums[-1]}' if len(nums) > 1 else '') + '.mp3'
        existing = out_dir / name
        if existing.exists() and existing.stat().st_size > 0:
            # Chạy lại sau khi lỗi giữa chừng: giữ file đã tạo, chỉ đo lại thời lượng
            pcm = subprocess.run([FFMPEG, '-v', 'error', '-i', str(existing), '-f', 's16le', '-ac', '1', '-ar', str(RATE), '-'],
                                 capture_output=True, check=True).stdout
            for n in nums:
                manifest[n] = {'file': name, 'durationSec': round(len(pcm) / 2 / RATE, 1)}
            continue
        if part == '1':
            pcm = await build_part1(unit[0])
        elif part == '2':
            pcm = await build_part2(unit[0])
        else:
            pcm = await build_cluster(unit, part)
        encode_mp3(pcm, str(out_dir / name))
        for n in nums:
            manifest[n] = {'file': name, 'durationSec': round(len(pcm) / 2 / RATE, 1)}
        print(name, manifest[nums[0]]['durationSec'], 's', flush=True)
    pathlib.Path(out_dir, 'manifest.json').write_text(json.dumps(manifest, indent=1), encoding='utf-8')


if __name__ == '__main__':
    asyncio.run(main())

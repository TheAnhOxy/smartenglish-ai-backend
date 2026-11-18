# -*- coding: utf-8 -*-
"""
Kiểm tra file audio đã tạo có đọc đúng nội dung câu hỏi / đáp án không (chống gắn nhầm hoặc file "giả").

Cách làm: nhận dạng giọng nói từng file (faster-whisper, chạy trên máy) rồi so với lời cần đọc dựng lại từ dữ liệu câu hỏi:
  - Part 1: "Number N" + 4 đáp án;  Part 2: "Number N" + câu hỏi + 3 đáp án
  - Part 3/4: hội thoại/bài nói (audioScript) + các câu hỏi của cụm
  - Bài thi chỉ có kịch bản (đề xếp lớp): audioScript;  Bài luyện nghe: transcript
Một file ĐẠT khi: nghe được >= 85% số từ cần đọc, đúng số câu được đọc ("Number N"), và thời lượng hợp lý.

Dùng: python verify_audio.py <thư_mục_audio> <thư_mục_json>
  <thư_mục_audio>/exam<ID>/manifest.json, <thư_mục_audio>/lessons/manifest.json
  <thư_mục_json>/exam_<ID>.json (mảng câu hỏi), <thư_mục_json>/lessons.json
Kết quả: in bảng tóm tắt và ghi <thư_mục_audio>/verify_report.json
Cần: pip install faster-whisper
"""
import json, pathlib, re, subprocess, sys

import imageio_ffmpeg
import numpy as np
from faster_whisper import WhisperModel

FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()

THRESHOLD = 0.85
WORD_RE = re.compile(r"[a-z0-9]+(?:'[a-z]+)?")
NUM_WORDS = {'one': '1', 'two': '2', 'three': '3', 'four': '4', 'five': '5', 'six': '6', 'seven': '7',
             'eight': '8', 'nine': '9', 'ten': '10'}
SPEAKER_LABEL = re.compile(r'\b(Man|Woman|Male|Female|Narrator|Announcer|Speaker)\s*\d*\s*:', re.I)


# Số và nhãn đáp án được nhận dạng nhiều cách ("five dollars" / "$5", "A." / "8."): bỏ qua khi so khớp
NUMBER_WORDS = set(NUM_WORDS) | {'zero', 'eleven', 'twelve', 'thirteen', 'fourteen', 'fifteen', 'sixteen', 'seventeen',
                                 'eighteen', 'nineteen', 'twenty', 'thirty', 'forty', 'fifty', 'sixty', 'seventy',
                                 'eighty', 'ninety', 'hundred', 'thousand', 'million', 'first', 'second', 'third',
                                 'dollars', 'dollar', 'percent', 'a', 'b', 'c', 'd'}


def words(text: str) -> list:
    out = []
    for w in WORD_RE.findall(text.lower().replace('’', "'").replace('-', ' ')):
        if w in NUMBER_WORDS or w.isdigit() or re.fullmatch(r'\d+(st|nd|rd|th|s)', w):
            continue
        out.append(w)
    return out


def recall(expected: str, heard: str) -> float:
    """Tỉ lệ từ cần đọc xuất hiện trong lời nghe được (đếm theo số lần, không theo thứ tự)."""
    exp, got = words(expected), words(heard)
    if not exp:
        return 1.0
    pool = {}
    for w in got:
        pool[w] = pool.get(w, 0) + 1
    hit = 0
    for w in exp:
        if pool.get(w, 0) > 0:
            pool[w] -= 1
            hit += 1
    return hit / len(exp)


def opt_text(o: dict) -> str:
    return (o.get('text') or o.get('label') or '').strip()


def expected_for(qs: list, script_only: bool) -> str:
    q = qs[0]
    part = str(q.get('part'))
    if script_only:
        return SPEAKER_LABEL.sub(' ', q.get('audioScript') or '')
    n = q['questionNumber']
    if part == '1':
        return f'Number {n}. ' + ' '.join(opt_text(o) for o in q.get('options') or [])
    if part == '2':
        return f'Number {n}. {q.get("questionText") or ""} ' + ' '.join(opt_text(o) for o in q.get('options') or [])
    script = SPEAKER_LABEL.sub(' ', q.get('audioScript') or '')
    return script + ' ' + ' '.join(f"Number {x['questionNumber']}. {x.get('questionText') or ''}" for x in qs)


def spoken_numbers(heard: str) -> set:
    """Số câu được đọc rõ: "Number N", "Questions A through B" / "Questions A-B"."""
    text = heard.lower()
    found = {int(m) for m in re.findall(r'\b(?:number|questions?)\s+(\d{1,3})\b', text)}
    found |= {int(m) for m in re.findall(r'\bquestions?\s+\d{1,3}\s*(?:through|to|-)\s*(\d{1,3})\b', text)}
    return found


def loose_numbers(heard: str) -> set:
    """Thêm cả "N." / "N-" đầu câu (whisper hay bỏ chữ Number) — chỉ dùng để xác nhận đã đọc số câu."""
    text = heard.lower()
    return spoken_numbers(heard) | {int(m) for m in re.findall(r'(?:^|[.?!]\s+)(\d{1,3})[.\-]\s', text)}


def main():
    sys.stdout.reconfigure(encoding='utf-8')
    audio_root, json_root = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    model = WhisperModel('base.en', device='cpu', compute_type='int8')
    cache_path = audio_root / '_transcripts.json'
    cache = json.loads(cache_path.read_text(encoding='utf-8')) if cache_path.exists() else {}

    def transcribe(path: pathlib.Path) -> str:
        key = f'{path.parent.name}/{path.name}:{path.stat().st_size}'
        if key not in cache:
            # Tự giải mã bằng ffmpeg (bản PyAV đi kèm có thể lệch phiên bản với faster-whisper)
            raw = subprocess.run([FFMPEG, '-v', 'error', '-i', str(path), '-f', 's16le', '-ac', '1', '-ar', '16000', '-'],
                                 capture_output=True, check=True).stdout
            audio = np.frombuffer(raw, np.int16).astype(np.float32) / 32768.0
            # beam 5 + không dựa vào câu trước: chế độ nhanh hay bỏ sót cả đoạn đầu bài nói dài
            segs, _ = model.transcribe(audio, language='en', beam_size=5, condition_on_previous_text=False)
            cache[key] = ' '.join(s.text.strip() for s in segs)
            cache_path.write_text(json.dumps(cache, ensure_ascii=False), encoding='utf-8')
        return cache[key]

    report, bad = [], 0
    for folder in sorted(audio_root.glob('exam*')):
        if not (folder / 'manifest.json').exists():
            continue
        exam_id = int(folder.name[4:])
        manifest = json.loads((folder / 'manifest.json').read_text(encoding='utf-8'))
        questions = json.loads((json_root / f'exam_{exam_id}.json').read_text(encoding='utf-8'))
        by_num = {int(q['questionNumber']): q for q in questions}
        files = {}
        for num, entry in manifest.items():
            files.setdefault(entry['file'], []).append(int(num))
        for file, nums in sorted(files.items(), key=lambda kv: min(kv[1])):
            nums.sort()
            qs = [by_num[n] for n in nums if n in by_num]
            script_only = '_p' not in file
            heard = transcribe(folder / file)
            score = recall(expected_for(qs, script_only), heard)
            said = spoken_numbers(heard)
            # Part 1/2 đọc "Number N"; Part 3/4 đọc "Questions A through B" + từng "Number N"
            numbers_ok = script_only or set(nums) <= loose_numbers(heard)
            wrong_numbers = sorted(x for x in said if x not in nums) if not script_only else []
            ok = score >= THRESHOLD and numbers_ok and not wrong_numbers and manifest[str(nums[0])]['durationSec'] > 3
            bad += not ok
            report.append({'exam': exam_id, 'file': file, 'questions': nums, 'match': round(score, 3),
                           'numbersOk': numbers_ok, 'otherNumbers': wrong_numbers, 'ok': ok,
                           'heard': heard if not ok else heard[:160]})
            print(f"{'OK  ' if ok else 'FAIL'} exam {exam_id} {file:28s} q{nums[0]}-{nums[-1]} match {score:.0%}"
                  + ('' if numbers_ok else ' (thiếu số câu)') + (f' (số lạ {wrong_numbers})' if wrong_numbers else ''), flush=True)

    lessons_dir = audio_root / 'lessons'
    if (lessons_dir / 'manifest.json').exists():
        manifest = json.loads((lessons_dir / 'manifest.json').read_text(encoding='utf-8'))
        lessons = {int(l['id']): l for l in json.loads((json_root / 'lessons.json').read_text(encoding='utf-8'))}
        for lesson_id, entry in sorted(manifest.items(), key=lambda kv: int(kv[0])):
            transcript = re.sub(r'^\s*[^:\n]{1,30}:', ' ', lessons[int(lesson_id)].get('transcript') or '', flags=re.M)
            heard = transcribe(lessons_dir / entry['file'])
            score = recall(transcript, heard)
            ok = score >= THRESHOLD and entry['durationSec'] > 3
            bad += not ok
            report.append({'lesson': int(lesson_id), 'file': entry['file'], 'match': round(score, 3), 'ok': ok,
                           'heard': heard if not ok else heard[:160]})
            print(f"{'OK  ' if ok else 'FAIL'} lesson {lesson_id:>3} {entry['file']:28s} match {score:.0%}", flush=True)

    (audio_root / 'verify_report.json').write_text(json.dumps(report, ensure_ascii=False, indent=1), encoding='utf-8')
    print(f'\n{len(report) - bad}/{len(report)} file đạt', flush=True)
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()

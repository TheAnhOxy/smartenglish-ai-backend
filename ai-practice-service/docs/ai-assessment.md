# Pipeline đánh giá lai (assessment/)

Nguyên tắc: **thuật toán tính điểm, LLM giải thích**. Mọi con số có công thức truy được; đầu ra LLM đi qua
bộ kiểm chứng. Mỗi kết quả trả kèm `method` (các bước, model, công thức, lý do điểm bị giới hạn).

## Module

| File | Vai trò | LLM? |
| --- | --- | --- |
| `assessment/settings.py` | Nạp tham số `data/assessment_params.json` (đổi file: `ASSESSMENT_PARAMS_PATH`) và dữ liệu tri thức (`ASSESSMENT_DATA_DIR`) | Không |
| `assessment/text_features.py` | Số từ/câu, TTR, MTLD, hồ sơ tần suất Zipf, từ nối, Flesch | Không |
| `assessment/languagetool_client.py` | Lớp luật LanguageTool (`LANGUAGETOOL_URL`; trống = tắt) | Không |
| `assessment/gec_alignment.py` | ERRANT: căn chỉnh gốc ↔ bản sửa, mã lỗi chuẩn (fallback difflib) | Không |
| `assessment/writing_pipeline.py` | Điều phối chấm Viết: đặc trưng → luật → LLM GEC → ERRANT → hợp nhất/kiểm chứng → band | Có (GEC + chấm rubric N lần) |
| `assessment/phonetics.py` | G2P bằng CMUdict (ARPAbet, trọng âm) | Không |
| `assessment/speech_metrics.py` | Levenshtein từ/âm vị, WER, PER, lỗi điển hình người Việt | Không |
| `assessment/audio_fluency.py` | Giải mã audio (PyAV) + VAD năng lượng → tốc độ nói, ngắt nghỉ, điểm trôi chảy | Không |
| `assessment/comprehension.py` | Kỹ năng con Nghe/Đọc bằng luật + Elo/Rasch (bảng `item_difficulty`, `learner_ability`) | Không |
| `assessment/learner_model.py` | EWMA, CI 95%, hồi quy xu hướng, độ tin cậy | Không |
| `assessment/learner_errors.py` | Kho lỗi có mã chuẩn (bảng `learner_errors`), top lỗi bằng SQL | Không |
| `agents/coach_agent.py` | Coach Agent: function calling + verifier số liệu + fallback tất định | Có |

## Dữ liệu tri thức (`assessment/data/`)

- `assessment_params.json` — mọi ngưỡng/trọng số (số lần chấm, trần band, VAD, Elo K, EWMA α, ngưỡng t...).
- `errant_labels_vi.json` — nhãn tiếng Việt cho 25 loại lỗi ERRANT, nhóm hiển thị, loại lỗi "nặng".
- `ielts_writing_rubric.json` — tóm tắt band descriptors IELTS công khai (đưa vào prompt).
- `connectives.json` — từ nối theo chức năng diễn ngôn.
- `l1_vietnamese_patterns.json` — lỗi phát âm điển hình người Việt (ARPAbet), IPA, giải thích, cách sửa.
- `comprehension_subskills.json` — luật từ khoá → kỹ năng con, mặc định theo Part TOEIC.
- `coach_templates.json` — mẫu câu Coach dự phòng.

## API (giữ nguyên URL, chỉ thêm trường)

- `POST /ai-practice/writing/analyze` — thêm `errors[].error_code|category_vi|source|confidence`,
  `features`, `method`, `corrected_text`, `analysis_id`.
- `POST /ai-practice/speaking/pronunciation/evaluate` — thêm `wordAlignment`, `wer`, `per`,
  `audioAnalysis` (số đo trôi chảy), `llmFluencyScore`, `method`.
- `POST /ai-practice/feedback/session` — nhận thêm `items[]` (Nghe/Đọc: itemId, part, question, correct);
  điểm đo được thắng điểm LLM (`score_source`), lưu `subskills`, `ability`.
- `GET /ai-practice/feedback/overview` — mỗi kỹ năng thêm `ewma_score`, `ci95`, `trend`, `confidence`;
  thêm `topErrors`, `abilities`, `method`; `coach` thêm `evidence`, `method` (agent / rule_fallback).

## Tài nguyên

Đo local (Windows, Python 3.13): app ~67MB + spaCy/ERRANT ~100MB + CMUdict ~65MB ≈ 250MB RSS/worker
→ `mem_limit` ai-practice-service 384MB → 768MB. LanguageTool (heap 512MB) ~580MB RSS, image ~750MB.
EC2 hiện có 2 vCPU, 7.6GB RAM (trống ~3.6GB), đĩa trống 22GB → đủ cho hai thay đổi trên (+~1.0GB RAM).

## Kiểm thử

`python -m pytest -q` (115 test): `tests/test_writing_checker.py`, `tests/test_speech_metrics.py`,
`tests/test_learner_analytics.py` cùng các test cũ. Thực nghiệm: `paper-experiments/ai_eval/`.

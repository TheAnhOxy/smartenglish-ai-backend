-- =====================================================================
-- Migration V8: Giáo viên chọn cho phép học viên làm lại bài tập hay không
--   - allow_retake = false: học viên chỉ nộp một lần.
--   - allow_retake = true : học viên được làm lại / nộp lại khi còn hạn (kể cả bài đã chấm).
-- =====================================================================

ALTER TABLE teacher.assignments ADD COLUMN IF NOT EXISTS allow_retake BOOLEAN NOT NULL DEFAULT FALSE;

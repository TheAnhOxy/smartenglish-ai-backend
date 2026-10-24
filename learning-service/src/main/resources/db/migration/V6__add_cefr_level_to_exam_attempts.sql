-- =====================================================================
-- MIGRATION V6: Thêm cột cefr_level vào bảng learning.exam_attempts
-- Quản lý trình độ CEFR được đánh giá qua bài thi Placement Test
-- =====================================================================

ALTER TABLE learning.exam_attempts
    ADD COLUMN IF NOT EXISTS cefr_level VARCHAR(10);

CREATE INDEX IF NOT EXISTS idx_exam_attempts_user_cefr
    ON learning.exam_attempts(user_id, cefr_level);

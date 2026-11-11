-- =====================================================================
-- MIGRATION V5: Tách nội dung bài làm của học viên khỏi nhận xét của giáo viên
-- Trước đây bài làm được ghi vào feedback_text, khi giáo viên chấm sẽ bị ghi đè.
-- =====================================================================

ALTER TABLE teacher.assignment_submissions ADD COLUMN IF NOT EXISTS submission_text TEXT;
ALTER TABLE teacher.assignments ALTER COLUMN assignment_type TYPE VARCHAR(30);

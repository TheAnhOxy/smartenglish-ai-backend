-- =====================================================================
-- MIGRATION V6: Cho phép học viên đính kèm file bài làm (ảnh chụp, PDF, Word...)
-- =====================================================================

ALTER TABLE teacher.assignment_submissions ADD COLUMN IF NOT EXISTS attachment_url TEXT;
ALTER TABLE teacher.assignment_submissions ADD COLUMN IF NOT EXISTS attachment_name VARCHAR(255);

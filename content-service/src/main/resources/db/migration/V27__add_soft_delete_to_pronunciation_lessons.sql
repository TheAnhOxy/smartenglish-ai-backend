-- =====================================================================
-- Migration V27: Thêm tính năng xóa mềm (Soft delete) cho bài học phát âm
-- =====================================================================

ALTER TABLE content.pronunciation_lessons
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP WITH TIME ZONE DEFAULT NULL;

CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_deleted_at
    ON content.pronunciation_lessons(deleted_at);

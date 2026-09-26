-- =====================================================================
-- Migration V14: Thêm tính năng xóa mềm (Soft delete) cho bài học ngữ pháp
-- =====================================================================

ALTER TABLE content.grammar_lessons
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP WITH TIME ZONE DEFAULT NULL;

CREATE INDEX IF NOT EXISTS idx_grammar_lessons_deleted_at
    ON content.grammar_lessons(deleted_at);

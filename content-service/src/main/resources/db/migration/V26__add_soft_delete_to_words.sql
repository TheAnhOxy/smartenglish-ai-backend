-- =====================================================================
-- Migration V26: Thêm tính năng xóa mềm (Soft delete) cho kho từ vựng
-- =====================================================================

ALTER TABLE content.words
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP WITH TIME ZONE DEFAULT NULL;

CREATE INDEX IF NOT EXISTS idx_words_deleted_at
    ON content.words(deleted_at);

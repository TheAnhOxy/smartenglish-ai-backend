-- =====================================================================
-- Migration V10: Thùng rác lớp học
-- Xoá lớp chỉ đánh dấu deleted_at; lớp vẫn giữ học viên, bài tập để khôi phục được.
-- Xoá vĩnh viễn mới xoá hẳn bản ghi (kèm dữ liệu con).
-- =====================================================================

ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_classes_deleted_at ON teacher.classes (deleted_at) WHERE deleted_at IS NOT NULL;

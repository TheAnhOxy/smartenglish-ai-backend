-- =====================================================================
-- MIGRATION: Add course linkage to teacher.classes
-- Links classes to instructor's courses from content-service
-- =====================================================================

ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS course_id BIGINT;
ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS course_title VARCHAR(200);

CREATE INDEX IF NOT EXISTS idx_teacher_classes_course ON teacher.classes (course_id);

-- Cập nhật dữ liệu mẫu lớp học ID 1 liên kết với Khóa học ID 2 của giảng viên John Smith
UPDATE teacher.classes
SET course_id = 2,
    course_title = 'Tiếng Anh Thương Mại & Đàm Phán'
WHERE id = 1 AND course_id IS NULL;

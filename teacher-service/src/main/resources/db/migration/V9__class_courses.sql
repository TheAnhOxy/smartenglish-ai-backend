-- =====================================================================
-- Migration V9: Một lớp gắn nhiều khóa học (giáo trình)
--   - teacher.class_courses lưu danh sách khóa học theo thứ tự chọn.
--   - classes.course_id / course_title vẫn giữ khóa học đầu tiên để client cũ đọc được.
-- =====================================================================

CREATE TABLE IF NOT EXISTS teacher.class_courses (
    class_id  BIGINT  NOT NULL REFERENCES teacher.classes (id) ON DELETE CASCADE,
    position  INTEGER NOT NULL,
    course_id BIGINT  NOT NULL,
    PRIMARY KEY (class_id, position)
);

CREATE INDEX IF NOT EXISTS idx_class_courses_course ON teacher.class_courses (course_id);

INSERT INTO teacher.class_courses (class_id, position, course_id)
SELECT id, 0, course_id
FROM teacher.classes
WHERE course_id IS NOT NULL
ON CONFLICT DO NOTHING;

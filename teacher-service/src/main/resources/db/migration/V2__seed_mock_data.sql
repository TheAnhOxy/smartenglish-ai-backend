-- =====================================================================
-- SEED DATA: TEACHER SERVICE (schema: teacher)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 2 (teacher John Smith), 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng teacher.classes
INSERT INTO teacher.classes (
    id, name, description, teacher_id, join_code, max_students, cefr_target, status, start_date, end_date
) VALUES
(1, 'Lớp Tiếng Anh IELTS Intensive 7.0+', 'Lớp luyện thi IELTS cấp tốc dành cho học viên mục tiêu Band 7.0+', 2, 'IELTS70', 30, 'B2', 'ACTIVE', '2026-09-01', '2026-12-31')
ON CONFLICT (id) DO NOTHING;

SELECT setval('teacher.classes_id_seq', (SELECT MAX(id) FROM teacher.classes));

-- 2. Bảng teacher.class_members
INSERT INTO teacher.class_members (class_id, user_id, role, joined_at, status) VALUES
(1, 3, 'STUDENT', NOW() - INTERVAL '5 days', 'ACTIVE')
ON CONFLICT (class_id, user_id) DO NOTHING;

-- 3. Bảng teacher.assignments
INSERT INTO teacher.assignments (
    id, class_id, teacher_id, assignment_type, reference_id, title, instructions, due_date, passing_score, is_graded
) VALUES
(1, 1, 2, 'WRITING', 1, 'Bài tập Viết IELTS Task 2 - Technology', 'Hãy viết một đoạn văn ít nhất 250 từ về chủ đề tác động của AI trong giáo dục.', NOW() + INTERVAL '7 days', 6.50, TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('teacher.assignments_id_seq', (SELECT MAX(id) FROM teacher.assignments));

-- 4. Bảng teacher.assignment_submissions
INSERT INTO teacher.assignment_submissions (
    id, assignment_id, student_id, reference_result_id, status, score, submitted_at, is_late, feedback_text, graded_by, graded_at
) VALUES
(1, 1, 3, 1, 'GRADED', 6.50, NOW() - INTERVAL '12 hours', FALSE, 'Bài viết khá tốt, cấu trúc rõ ràng, chú ý thêm từ nối.', 2, NOW() - INTERVAL '2 hours')
ON CONFLICT (id) DO NOTHING;

SELECT setval('teacher.assignment_submissions_id_seq', (SELECT MAX(id) FROM teacher.assignment_submissions));

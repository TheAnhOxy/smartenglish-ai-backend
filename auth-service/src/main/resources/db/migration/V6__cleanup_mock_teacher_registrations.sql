-- V6__cleanup_mock_teacher_registrations.sql
-- Loại bỏ hoàn toàn các bản ghi hồ sơ giáo viên seed giả lập ban đầu để hệ thống vận hành 100% với dữ liệu thực tế

DELETE FROM auth.teacher_registrations 
WHERE email IN (
    'thuha.le@gmail.com', 
    'dangkhoa.tran@toeicmaster.vn', 
    'bichngoc.english@gmail.com'
) OR id IN (1, 2, 3);

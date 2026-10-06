-- =====================================================================
-- SEED DATA: AUDIT LOGS FOR ADMIN & TEACHER ACTIVITIES
-- Schema: auth, Table: auth.admin_audit_logs
-- =====================================================================

INSERT INTO auth.admin_audit_logs (
    id, actor_id, action, target_service, target_type, target_id, before_data, after_data, reason, ip_address, created_at
) VALUES
    (
        2,
        1,
        'Delete Course: Business English 2023',
        'content-service',
        'course',
        91,
        '{"title": "Business English Intensive 2023", "status": "archived", "total_lessons": 12}'::jsonb,
        '{"status": "deleted"}'::jsonb,
        'Dọn dẹp tài nguyên cũ không còn giảng dạy',
        '192.168.1.105',
        now() - INTERVAL '2 hours'
    ),
    (
        3,
        2,
        'Approve AI Generated Content',
        'content-service',
        'reading_passage',
        1002,
        '{"status": "draft", "ai_model": "gemini-2.5-flash"}'::jsonb,
        '{"status": "published", "reviewer": "john_smith"}'::jsonb,
        'Nội dung chuẩn ngữ pháp B2, độ dài phù hợp học viên',
        '113.161.85.20',
        now() - INTERVAL '4 hours'
    ),
    (
        4,
        1,
        'Lock Violated User Account',
        'auth-service',
        'user',
        28,
        '{"is_active": true, "violations_count": 2}'::jsonb,
        '{"is_active": false, "violations_count": 3, "lock_type": "temporary_30d"}'::jsonb,
        'Spam bình luận quảng cáo sai lệch trên diễn đàn cộng đồng',
        '118.69.182.50',
        now() - INTERVAL '6 hours'
    ),
    (
        5,
        2,
        'Create New IELTS Exam Set',
        'content-service',
        'exam',
        15,
        NULL,
        '{"title": "IELTS Academic Mock Test Vol 12", "time_limit_minutes": 120, "parts": 4}'::jsonb,
        'Biên soạn bộ đề thi thử định kỳ quý 3',
        '113.161.85.20',
        now() - INTERVAL '1 day'
    ),
    (
        6,
        1,
        'Update System Security Policy',
        'auth-service',
        'system_settings',
        1,
        '{"max_login_attempts": 5, "require_2fa": false}'::jsonb,
        '{"max_login_attempts": 3, "require_2fa": true}'::jsonb,
        'Tăng cường bảo mật trước các cuộc tấn công Brute-force',
        '192.168.1.100',
        now() - INTERVAL '1 day 5 hours'
    ),
    (
        7,
        2,
        'Publish Listening Lesson',
        'content-service',
        'listening_lesson',
        42,
        '{"status": "draft"}'::jsonb,
        '{"status": "published", "duration": "03:45", "level": "B1"}'::jsonb,
        'Hoàn thiện bài nghe hội thoại chủ đề Du lịch sân bay',
        '113.161.85.20',
        now() - INTERVAL '2 days'
    ),
    (
        8,
        1,
        'Approve Teacher Pro Registration',
        'auth-service',
        'teacher_registration',
        5,
        '{"status": "pending", "cert": "IELTS 8.0"}'::jsonb,
        '{"status": "approved", "role": "teacher", "plan": "teacher_pro"}'::jsonb,
        'Hồ sơ chứng chỉ giảng dạy hợp lệ, đã xác minh',
        '118.69.182.50',
        now() - INTERVAL '3 days'
    ),
    (
        9,
        1,
        'Failed Login Warning',
        'auth-service',
        'auth',
        NULL,
        NULL,
        '{"username": "admin", "reason": "invalid_credentials", "attempt": 3}'::jsonb,
        'Đăng nhập sai mật khẩu liên tiếp từ địa chỉ IP lạ',
        '14.161.22.88',
        now() - INTERVAL '4 days'
    ),
    (
        10,
        2,
        'Update Grammar Exercise Bank',
        'content-service',
        'grammar_lesson',
        18,
        '{"questions_count": 10}'::jsonb,
        '{"questions_count": 25, "level": "B2"}'::jsonb,
        'Bổ sung 15 câu trắc nghiệm mệnh đề quan hệ',
        '113.161.85.20',
        now() - INTERVAL '5 days'
    )
ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.admin_audit_logs_id_seq', (SELECT COALESCE(MAX(id), 1) FROM auth.admin_audit_logs));

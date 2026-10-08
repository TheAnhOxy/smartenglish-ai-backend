-- =====================================================================
-- MIGRATION: SYSTEM ROLES & PERMISSIONS
-- Schema: auth, Table: auth.system_roles
-- =====================================================================

CREATE TABLE IF NOT EXISTS auth.system_roles (
    id          VARCHAR(50) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    code        VARCHAR(50) UNIQUE NOT NULL,
    description TEXT,
    status      VARCHAR(20) DEFAULT 'active',
    is_system   BOOLEAN DEFAULT FALSE,
    permissions JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at  TIMESTAMPTZ DEFAULT now(),
    updated_at  TIMESTAMPTZ DEFAULT now()
);

-- Seed initial 3 system roles matching smartenglish-admin
INSERT INTO auth.system_roles (id, name, code, description, status, is_system, permissions, created_at, updated_at)
VALUES
(
    'teacher',
    'Giáo viên',
    'TEACHER',
    'Quyền quản lý lớp học, học viên, tạo đề thi và chấm điểm bài tập tự động bằng AI.',
    'active',
    true,
    '{
        "view_students": true,
        "edit_students": true,
        "delete_students": false,
        "create_classes": true,
        "assign_homework": true,
        "access_ai_tools": true,
        "create_lessons": true,
        "approve_public_content": false,
        "publish_exams": true,
        "view_revenue": false,
        "manage_pricing": false,
        "view_audit_logs": true,
        "manage_reports": false,
        "manage_settings": false
    }'::jsonb,
    now(),
    now()
),
(
    'student',
    'Học viên',
    'STUDENT',
    'Người học tham gia làm bài tập, thi thử, nộp bài ghi âm và luyện tập kỹ năng với AI.',
    'active',
    true,
    '{
        "view_students": false,
        "edit_students": false,
        "delete_students": false,
        "create_classes": false,
        "assign_homework": false,
        "access_ai_tools": true,
        "create_lessons": false,
        "approve_public_content": false,
        "publish_exams": false,
        "view_revenue": false,
        "manage_pricing": false,
        "view_audit_logs": false,
        "manage_reports": false,
        "manage_settings": false
    }'::jsonb,
    now(),
    now()
),
(
    'admin',
    'Quản trị viên',
    'ADMIN',
    'Toàn quyền truy cập hệ thống, quản lý người dùng, cài đặt và cấu hình tài chính.',
    'active',
    true,
    '{
        "view_students": true,
        "edit_students": true,
        "delete_students": true,
        "create_classes": true,
        "assign_homework": true,
        "access_ai_tools": true,
        "create_lessons": true,
        "approve_public_content": true,
        "publish_exams": true,
        "view_revenue": true,
        "manage_pricing": true,
        "view_audit_logs": true,
        "manage_reports": true,
        "manage_settings": true
    }'::jsonb,
    now(),
    now()
)
ON CONFLICT (id) DO NOTHING;

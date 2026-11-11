-- =====================================================================
-- MIGRATION: ADD GUEST ROLE & DATA SCOPE TO SYSTEM ROLES
-- Schema: auth, Table: auth.system_roles
-- =====================================================================

ALTER TABLE auth.system_roles 
ADD COLUMN IF NOT EXISTS data_scope VARCHAR(50) DEFAULT 'PUBLIC';

-- Update existing roles with their primary data scopes
UPDATE auth.system_roles SET data_scope = 'ALL' WHERE id = 'admin';
UPDATE auth.system_roles SET data_scope = 'SELF' WHERE id = 'teacher';
UPDATE auth.system_roles SET data_scope = 'SELF' WHERE id = 'student';

-- Seed GUEST role
INSERT INTO auth.system_roles (id, name, code, description, status, is_system, data_scope, permissions, created_at, updated_at)
VALUES
(
    'guest',
    'Khách vãng lai',
    'GUEST',
    'Người dùng chưa đăng nhập hoặc dùng thử, tra cứu từ vựng, xem khóa học công khai và thi thử mẫu.',
    'active',
    true,
    'PUBLIC',
    '{
        "vocab_read_public": true,
        "course_read_public": true,
        "exam_sample": true,
        "ai_basic_speak": true,
        "view_students": false,
        "edit_students": false,
        "delete_students": false,
        "create_classes": false,
        "assign_homework": false,
        "access_ai_tools": false,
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
)
ON CONFLICT (id) DO UPDATE 
SET data_scope = EXCLUDED.data_scope,
    description = EXCLUDED.description;


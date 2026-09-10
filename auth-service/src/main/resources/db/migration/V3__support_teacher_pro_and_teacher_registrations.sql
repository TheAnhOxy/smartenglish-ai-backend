-- =====================================================================
-- MIGRATION V3: Support Teacher Pro & Teacher Registrations
-- =====================================================================

-- 1. Nới lỏng CHECK constraint trên bảng auth.users để chấp nhận 'teacher_pro'
ALTER TABLE auth.users DROP CONSTRAINT IF EXISTS users_plan_check;
ALTER TABLE auth.users ADD CONSTRAINT users_plan_check CHECK (plan IN ('free','premium_monthly','premium_yearly','lifetime','student','teacher_pro'));

-- 2. Bảng auth.teacher_registrations quản lý hồ sơ đăng ký của giáo viên
CREATE TABLE IF NOT EXISTS auth.teacher_registrations (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT REFERENCES auth.users(id) ON DELETE SET NULL,
    full_name           VARCHAR(100) NOT NULL,
    email               VARCHAR(255) NOT NULL,
    phone               VARCHAR(20),
    identity_card       VARCHAR(20),
    education           VARCHAR(255),
    certificate_type    VARCHAR(255),
    experience_years    INT DEFAULT 0,
    specialty           VARCHAR(255),
    proof_files         JSONB,
    status              VARCHAR(20) DEFAULT 'pending' CHECK (status IN ('pending','approved','rejected')),
    note                TEXT,
    submitted_at        TIMESTAMPTZ DEFAULT now(),
    reviewed_at         TIMESTAMPTZ,
    reviewed_by         BIGINT REFERENCES auth.users(id)
);

-- 3. Seed dữ liệu mẫu cho Teacher Registrations (2 hồ sơ pending, 1 hồ sơ approved)
INSERT INTO auth.teacher_registrations (
    id, full_name, email, phone, identity_card, education, certificate_type,
    experience_years, specialty, proof_files, status, submitted_at, note
) VALUES
(
    1,
    'Lê Thị Thu Hà',
    'thuha.le@gmail.com',
    '0981234567',
    '001198005432',
    'Thạc sĩ Ngôn ngữ Anh - ĐH Quốc Gia Hà Nội',
    'IELTS Academic 8.5 & TESOL Certificate',
    6,
    'Luyện thi IELTS Writing & Speaking',
    '[{"name": "Bang_Dai_Hoc_Su_Pham_ThuHa.pdf", "size": "3.4 MB", "type": "degree"}, {"name": "Chung_Chi_IELTS_8.5_ThuHa.pdf", "size": "2.1 MB", "type": "certificate"}, {"name": "CCCD_Mat_Truoc_Mat_Sau.jpg", "size": "1.8 MB", "type": "identity"}]'::jsonb,
    'pending',
    '2026-08-20T10:15:00Z',
    ''
),
(
    2,
    'Trần Đăng Khoa',
    'dangkhoa.tran@toeicmaster.vn',
    '0912345678',
    '079201004321',
    'Cử nhân Sư phạm Tiếng Anh - ĐH Sư Phạm TP.HCM',
    'TOEIC 990/990 & CELTA',
    4,
    'Luyện thi TOEIC 4 Kỹ năng',
    '[{"name": "Bang_Cu_Nhan_DangKhoa.pdf", "size": "2.8 MB", "type": "degree"}, {"name": "Chung_Chi_TOEIC_990_DangKhoa.pdf", "size": "1.9 MB", "type": "certificate"}, {"name": "CCCD_DangKhoa.jpg", "size": "1.5 MB", "type": "identity"}]'::jsonb,
    'pending',
    '2026-08-19T16:30:00Z',
    ''
),
(
    3,
    'Nguyễn Bích Ngọc',
    'bichngoc.english@gmail.com',
    '0909876543',
    '036195007890',
    'Cử nhân Ngôn ngữ Anh - ĐH Ngoại Thương',
    'IELTS 8.0 & DELTA',
    5,
    'Tiếng Anh Giao Tiếp & Business English',
    '[{"name": "IELTS_Certificate_8.0.pdf", "size": "2.2 MB", "type": "certificate"}, {"name": "CCCD_BichNgoc.jpg", "size": "1.2 MB", "type": "identity"}]'::jsonb,
    'approved',
    '2026-08-15T09:00:00Z',
    'Đã xác minh bằng cấp gốc. Cấp quyền Teacher Pro.'
)
ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.teacher_registrations_id_seq', (SELECT COALESCE(MAX(id), 1) FROM auth.teacher_registrations));

-- 4. Seed dữ liệu người dùng mẫu khớp hoàn toàn với bảng giao diện hiển thị
INSERT INTO auth.users (
    id, email, phone, password_hash, display_name, avatar_url, role, plan,
    cefr_level, target_goal, ui_language, timezone, is_active, is_email_verified,
    username, daily_goal_xp, onboarding_completed, failed_login_attempts,
    last_login_at, created_at, updated_at
) VALUES
(
    4,
    'tuan.na@gmail.com',
    '0901000004',
    '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
    'Nguyễn Anh Tuấn',
    NULL,
    'student',
    'premium_yearly',
    'B2',
    'IELTS_6.5',
    'vi',
    'Asia/Ho_Chi_Minh',
    TRUE,
    TRUE,
    'tuan_na',
    50,
    TRUE,
    0,
    NOW() - INTERVAL '6 hours',
    '2026-08-11T08:00:00Z',
    '2026-08-11T08:00:00Z'
),
(
    5,
    'lan.tt@gmail.com',
    '0901000005',
    '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
    'Trần Thị Lan',
    NULL,
    'student',
    'free',
    'A2',
    'Giao tiếp cơ bản',
    'vi',
    'Asia/Ho_Chi_Minh',
    TRUE,
    TRUE,
    'lan_tt',
    30,
    TRUE,
    0,
    NOW() - INTERVAL '1 day',
    '2026-08-08T09:00:00Z',
    '2026-08-08T09:00:00Z'
),
(
    6,
    'nam.lh@gmail.com',
    '0901000006',
    '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
    'Lê Hoàng Nam',
    NULL,
    'student',
    'free',
    'B1',
    'TOEIC 550',
    'vi',
    'Asia/Ho_Chi_Minh',
    TRUE,
    TRUE,
    'nam_lh',
    40,
    TRUE,
    0,
    NOW() - INTERVAL '2 days',
    '2026-08-05T10:00:00Z',
    '2026-08-05T10:00:00Z'
),
(
    7,
    'linh.pm@gmail.com',
    '0901000007',
    '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
    'Phạm Mỹ Linh',
    NULL,
    'student',
    'premium_monthly',
    'B2',
    'IELTS 7.0',
    'vi',
    'Asia/Ho_Chi_Minh',
    TRUE,
    TRUE,
    'linh_pm',
    60,
    TRUE,
    0,
    NOW() - INTERVAL '3 days',
    '2026-08-02T11:00:00Z',
    '2026-08-02T11:00:00Z'
),
(
    8,
    'thang.vd@gmail.com',
    '0901000008',
    '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
    'Vũ Đức Thắng',
    NULL,
    'teacher',
    'student',
    'C1',
    'Giảng viên tiếng Anh THPT',
    'vi',
    'Asia/Ho_Chi_Minh',
    TRUE,
    TRUE,
    'thang_vd',
    80,
    TRUE,
    0,
    NOW() - INTERVAL '1 day',
    '2026-07-30T14:00:00Z',
    '2026-07-30T14:00:00Z'
)
ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.users_id_seq', (SELECT COALESCE(MAX(id), 1) FROM auth.users));

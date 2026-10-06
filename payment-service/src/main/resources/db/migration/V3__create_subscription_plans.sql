-- =====================================================================
-- Migration V3: Create subscription_plans table & seed real default plans
-- Schema: payment
-- =====================================================================

CREATE TABLE IF NOT EXISTS payment.subscription_plans (
    id                  VARCHAR(50) PRIMARY KEY,
    target_type         VARCHAR(20) NOT NULL, -- 'STUDENT', 'TEACHER', 'BUNDLE'
    name                VARCHAR(100) NOT NULL,
    badge               VARCHAR(50),
    price_monthly       DECIMAL(12,2) DEFAULT 0,
    price_yearly        DECIMAL(12,2) DEFAULT 0,
    duration_months     INT DEFAULT 0,
    max_classes         INT DEFAULT 0,
    max_students        INT DEFAULT 0,
    daily_ai_chat       INT DEFAULT 0,
    daily_ai_speaking   INT DEFAULT 0,
    weekly_ai_writing   INT DEFAULT 0,
    daily_ai_scan       INT DEFAULT 0,
    ai_quota_monthly    INT DEFAULT 0,
    is_popular          BOOLEAN DEFAULT FALSE,
    is_active           BOOLEAN DEFAULT TRUE,
    features            JSONB NOT NULL DEFAULT '[]'::jsonb,
    sort_order          INT DEFAULT 0,
    created_at          TIMESTAMPTZ DEFAULT now(),
    updated_at          TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_payment_plans_target ON payment.subscription_plans (target_type);

-- =====================================================================
-- SEED DATA: Teacher Plans (3 plans)
-- =====================================================================
INSERT INTO payment.subscription_plans (
    id, target_type, name, badge, price_monthly, price_yearly, duration_months,
    max_classes, max_students, ai_quota_monthly, is_popular, is_active, sort_order, features
) VALUES
(
    'T-PLAN-STARTER', 'TEACHER', 'Teacher Starter', 'Miễn phí trải nghiệm', 0, 0, 0,
    3, 40, 20, FALSE, TRUE, 1,
    '[
      {"key": "classes", "label": "Quản lý tối đa 3 lớp học", "enabled": true},
      {"key": "students", "label": "Tối đa 40 học viên mỗi lớp", "enabled": true},
      {"key": "ai_content", "label": "Tạo 20 bài học/bài kiểm tra AI mỗi tháng", "enabled": true},
      {"key": "gradebook", "label": "Theo dõi bảng điểm & nộp bài cơ bản", "enabled": true},
      {"key": "speaking_grading", "label": "AI hỗ trợ tự động chấm Speaking & Writing", "enabled": false},
      {"key": "export_reports", "label": "Xuất báo cáo PDF/Excel chi tiết", "enabled": false},
      {"key": "priority_support", "label": "Hỗ trợ kỹ thuật ưu tiên 24/7", "enabled": false}
    ]'::jsonb
),
(
    'T-PLAN-PRO', 'TEACHER', 'Teacher Pro', 'Bán chạy nhất', 299000, 2390000, 0,
    15, 300, 9999, TRUE, TRUE, 2,
    '[
      {"key": "classes", "label": "Quản lý tối đa 15 lớp học", "enabled": true},
      {"key": "students", "label": "Tối đa 300 học viên tham gia", "enabled": true},
      {"key": "ai_content", "label": "Sinh bài đọc & trắc nghiệm AI không giới hạn", "enabled": true},
      {"key": "gradebook", "label": "Bảng điểm & tiến độ học viên chuyên sâu", "enabled": true},
      {"key": "speaking_grading", "label": "AI tự động gợi ý nhận xét Speaking & Writing", "enabled": true},
      {"key": "export_reports", "label": "Xuất báo cáo PDF/Excel danh sách & kết quả", "enabled": true},
      {"key": "priority_support", "label": "Hỗ trợ ưu tiên qua Zalo/Email", "enabled": true}
    ]'::jsonb
),
(
    'T-PLAN-CENTER', 'TEACHER', 'School & Center', 'Doanh nghiệp / Trường học', 799000, 6990000, 0,
    9999, 9999, 9999, FALSE, TRUE, 3,
    '[
      {"key": "classes", "label": "Không giới hạn số lớp học & học viên", "enabled": true},
      {"key": "students", "label": "Phân quyền nhiều giáo viên & trợ giảng", "enabled": true},
      {"key": "ai_content", "label": "Toàn bộ tính năng AI Pro không giới hạn", "enabled": true},
      {"key": "gradebook", "label": "Tích hợp kho đề & học liệu độc quyền", "enabled": true},
      {"key": "speaking_grading", "label": "Tùy chỉnh thương hiệu & logo riêng", "enabled": true},
      {"key": "export_reports", "label": "Chăm sóc & đào tạo triển khai 1-1", "enabled": true},
      {"key": "priority_support", "label": "Hỗ trợ kỹ thuật 24/7 VIP", "enabled": true}
    ]'::jsonb
)
ON CONFLICT (id) DO NOTHING;

-- =====================================================================
-- SEED DATA: Student Plans (4 plans)
-- =====================================================================
INSERT INTO payment.subscription_plans (
    id, target_type, name, badge, price_monthly, price_yearly, duration_months,
    daily_ai_chat, daily_ai_speaking, weekly_ai_writing, daily_ai_scan, max_classes,
    is_popular, is_active, sort_order, features
) VALUES
(
    'S-PLAN-FREE', 'STUDENT', 'Học Viên Miễn Phí', 'Cơ bản', 0, 0, 0,
    15, 10, 2, 5, 3,
    FALSE, TRUE, 1,
    '[
      {"key": "toeic_exam", "label": "Làm đề thi TOEIC & Mock Test miễn phí 100%", "enabled": true},
      {"key": "flashcard_srs", "label": "Học từ vựng Flashcard SRS không giới hạn từ", "enabled": true},
      {"key": "class_membership", "label": "Tham gia tối đa 3 lớp học cùng lúc", "enabled": true},
      {"key": "ai_chat", "label": "AI Chat hội thoại theo hạn mức", "enabled": true},
      {"key": "ai_speaking", "label": "Luyện phát âm AI theo hạn mức", "enabled": true},
      {"key": "ai_writing", "label": "Chấm viết luận AI theo hạn mức", "enabled": true},
      {"key": "ai_scan", "label": "Quét ảnh giải bài AI theo hạn mức", "enabled": true},
      {"key": "exam_ai_explainer", "label": "AI phân tích bẫy đề TOEIC chuyên sâu", "enabled": false},
      {"key": "advanced_cards", "label": "Mở khóa bộ thẻ từ vựng IELTS 8.0 & Chuyên ngành", "enabled": false},
      {"key": "no_ads", "label": "Trải nghiệm không quảng cáo", "enabled": false}
    ]'::jsonb
),
(
    'S-PLAN-MONTHLY', 'STUDENT', 'Học Viên Premium Tháng', 'Linh hoạt', 199000, 0, 1,
    9999, 9999, 9999, 9999, 9999,
    FALSE, TRUE, 2,
    '[
      {"key": "toeic_exam", "label": "Kho đề thi TOEIC & Mock Test đầy đủ", "enabled": true},
      {"key": "flashcard_srs", "label": "Toàn bộ bộ từ vựng cơ bản & IELTS 8.0 chuyên sâu", "enabled": true},
      {"key": "class_membership", "label": "Tham gia lớp học không giới hạn", "enabled": true},
      {"key": "ai_chat", "label": "AI Chat hội thoại không giới hạn", "enabled": true},
      {"key": "ai_speaking", "label": "Luyện phát âm AI & phân tích ngữ điệu không giới hạn", "enabled": true},
      {"key": "ai_writing", "label": "Chấm viết luận AI & viết lại bài mẫu Band 8.0+", "enabled": true},
      {"key": "ai_scan", "label": "Quét ảnh giải bài AI không giới hạn", "enabled": true},
      {"key": "exam_ai_explainer", "label": "AI phân tích bẫy đề & giải thích câu sai chi tiết", "enabled": true},
      {"key": "no_ads", "label": "Không quảng cáo 100%", "enabled": true}
    ]'::jsonb
),
(
    'S-PLAN-YEARLY', 'STUDENT', 'Học Viên Premium Năm', 'Tiết kiệm 37%', 0, 1490000, 12,
    9999, 9999, 9999, 9999, 9999,
    TRUE, TRUE, 3,
    '[
      {"key": "toeic_exam", "label": "Toàn bộ quyền lợi gói Premium Tháng", "enabled": true},
      {"key": "flashcard_srs", "label": "Mở khóa toàn bộ bộ thẻ từ vựng chuyên ngành độc quyền", "enabled": true},
      {"key": "class_membership", "label": "Tham gia lớp học không giới hạn", "enabled": true},
      {"key": "ai_chat", "label": "Ưu tiên tốc độ phản hồi từ AI Model cao cấp nhất", "enabled": true},
      {"key": "ai_speaking", "label": "Báo cáo điểm chuẩn CEFR chi tiết sau mỗi tháng", "enabled": true},
      {"key": "ai_writing", "label": "Chấm viết luận không giới hạn + gợi ý phát triển ý", "enabled": true},
      {"key": "exam_ai_explainer", "label": "AI cố vấn giải thích bẫy đề TOEIC 1-1", "enabled": true},
      {"key": "no_ads", "label": "Không quảng cáo 100%", "enabled": true}
    ]'::jsonb
),
(
    'S-PLAN-LIFETIME', 'STUDENT', 'Học Viên Trọn Đời (Lifetime)', 'Ưu đãi đặc biệt', 0, 3990000, 999,
    9999, 9999, 9999, 9999, 9999,
    FALSE, TRUE, 4,
    '[
      {"key": "daily_lessons", "label": "Sở hữu vĩnh viễn toàn bộ tính năng và khóa học mới", "enabled": true},
      {"key": "quiz_practice", "label": "Cập nhật kho đề thi mới liên tục trọn đời", "enabled": true},
      {"key": "ai_chat", "label": "Không giới hạn băng thông và tính năng AI", "enabled": true},
      {"key": "speaking_score", "label": "Chấm điểm Speaking & Writing cao cấp trọn đời", "enabled": true},
      {"key": "writing_fix", "label": "Tư vấn lộ trình học 1-1 định kỳ", "enabled": true},
      {"key": "no_ads", "label": "Không quảng cáo 100%", "enabled": true}
    ]'::jsonb
)
ON CONFLICT (id) DO NOTHING;

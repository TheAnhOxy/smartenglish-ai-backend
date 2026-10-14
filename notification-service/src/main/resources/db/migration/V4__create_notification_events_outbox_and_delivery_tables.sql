-- MIGRATION V4: NOTIFICATION CANONICAL EVENTS, OUTBOX, DELIVERY ATTEMPTS & PREFERENCES
-- Schema: notification

CREATE SCHEMA IF NOT EXISTS notification;

-- 1. Mở rộng bảng notification.user_settings để hỗ trợ đầy đủ các kênh và thiết lập âm thanh/rung
ALTER TABLE notification.user_settings
    ADD COLUMN IF NOT EXISTS notification_enabled BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS in_app_enabled       BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS web_enabled          BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS push_enabled         BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS email_enabled        BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS sound_enabled        BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS vibration_enabled    BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS timezone             VARCHAR(50) DEFAULT 'Asia/Ho_Chi_Minh',
    ADD COLUMN IF NOT EXISTS locale               VARCHAR(10) DEFAULT 'vi-VN',
    ADD COLUMN IF NOT EXISTS social_notify        BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS marketing_notify     BOOLEAN DEFAULT FALSE;

-- 2. Bảng Canonical Notification Events (Nguồn sự thật của mọi sự kiện thông báo)
CREATE TABLE IF NOT EXISTS notification.notification_events (
    id                  BIGSERIAL PRIMARY KEY,
    event_id            VARCHAR(100) UNIQUE NOT NULL,
    producer            VARCHAR(50) NOT NULL,
    notification_type   VARCHAR(50) NOT NULL,
    recipient_id        BIGINT NOT NULL,
    template_key        VARCHAR(100),
    template_version    INT DEFAULT 1,
    title               VARCHAR(255) NOT NULL,
    body                TEXT NOT NULL,
    payload             JSONB DEFAULT '{}'::jsonb,
    target_link         VARCHAR(255),
    channels            VARCHAR(100) NOT NULL,
    priority            VARCHAR(20) DEFAULT 'NORMAL',
    is_mandatory        BOOLEAN DEFAULT FALSE,
    status              VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    scheduled_at        TIMESTAMPTZ,
    correlation_id      VARCHAR(100),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_events_recipient_created ON notification.notification_events (recipient_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_events_status_created ON notification.notification_events (status, created_at);
CREATE INDEX IF NOT EXISTS idx_events_event_id ON notification.notification_events (event_id);

-- 3. Bảng Delivery Attempts (Lưu vết phân phối độc lập theo từng kênh)
CREATE TABLE IF NOT EXISTS notification.delivery_attempts (
    id                  BIGSERIAL PRIMARY KEY,
    event_id            VARCHAR(100) NOT NULL REFERENCES notification.notification_events(event_id) ON DELETE CASCADE,
    notification_id     BIGINT,
    recipient_id        BIGINT NOT NULL,
    channel             VARCHAR(20) NOT NULL,
    provider            VARCHAR(50),
    provider_message_id VARCHAR(255),
    status              VARCHAR(30) NOT NULL DEFAULT 'QUEUED',
    attempt_count       INT NOT NULL DEFAULT 0,
    next_retry_at       TIMESTAMPTZ,
    last_error_code     VARCHAR(50),
    last_error_message  TEXT,
    sent_at             TIMESTAMPTZ,
    delivered_at        TIMESTAMPTZ,
    opened_at           TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_delivery_event_recipient_channel UNIQUE (event_id, recipient_id, channel)
);

CREATE INDEX IF NOT EXISTS idx_deliveries_recipient_channel ON notification.delivery_attempts (recipient_id, channel, status);
CREATE INDEX IF NOT EXISTS idx_deliveries_status_retry ON notification.delivery_attempts (status, next_retry_at) WHERE status IN ('QUEUED', 'PROCESSING');

-- 4. Bổ sung các mẫu thông báo (Templates) chuẩn hệ thống
INSERT INTO notification.templates (slug, title_vi, body_vi, title_en, body_en, notification_type, is_active)
VALUES 
    ('AUTH_WELCOME', 'Chào mừng bạn đến với SmartEnglish AI', 'Bắt đầu hành trình chinh phục tiếng Anh với lộ trình thông minh!', 'Welcome to SmartEnglish AI', 'Start your English learning journey with AI-powered study paths!', 'SYSTEM', true),
    ('PAYMENT_RECEIPT', 'Xác nhận thanh toán thành công', 'Bạn đã thanh toán thành công gói {planName}. Hạn mức AI đã được kích hoạt!', 'Payment Confirmation', 'Your payment for {planName} was successful. AI quota is ready!', 'SYSTEM', true),
    ('HOMEWORK_ASSIGNED', 'Bài tập mới từ giáo viên', 'Giáo viên {teacherName} vừa giao bài tập mới trong lớp {className}. Hạn chót: {dueDate}.', 'New Assignment Assigned', 'Teacher {teacherName} assigned new homework in class {className}. Due date: {dueDate}.', 'REMINDER', true),
    ('STREAK_WARNING', 'Cảnh báo nguy cơ mất chuỗi Streak!', 'Chỉ còn vài tiếng nữa để giữ chuỗi học tập {streakDays} ngày. Học ngay nhé!', 'Streak Freeze Warning!', 'Only a few hours left to keep your {streakDays}-day streak. Practice now!', 'STREAK', true),
    ('AI_EVALUATION_READY', 'Kết quả chấm điểm AI Speaking đã sẵn sàng', 'AI đã hoàn tất phân tích phát âm và ngữ điệu cho bài nói của bạn. Xem chi tiết ngay!', 'AI Speaking Evaluation Ready', 'AI has finished analyzing your pronunciation and intonation. View details now!', 'SYSTEM', true)
ON CONFLICT (slug) DO NOTHING;

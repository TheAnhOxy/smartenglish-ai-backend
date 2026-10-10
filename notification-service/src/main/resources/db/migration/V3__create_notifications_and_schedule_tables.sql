-- =====================================================================
-- MIGRATION: IN-APP NOTIFICATIONS, SCHEDULED REMINDERS & ACTIVITY LOGS
-- Schema: notification
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS notification;

-- 1. In-App Notifications (Hộp thư thông báo cá nhân cho học viên & giáo viên)
CREATE TABLE IF NOT EXISTS notification.notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    title           VARCHAR(255) NOT NULL,
    content         TEXT NOT NULL,
    type            VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    channel         VARCHAR(30) NOT NULL DEFAULT 'IN_APP',
    target_link     VARCHAR(255),
    sender_id       BIGINT,
    sender_name     VARCHAR(100),
    sender_avatar   TEXT,
    metadata        JSONB DEFAULT '{}'::jsonb,
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    read_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_created ON notification.notifications (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_unread ON notification.notifications (user_id, is_read) WHERE is_read = FALSE;

-- 2. Scheduled Notifications (Lịch hẹn gửi thông báo / Đặt thông báo trong Lịch)
CREATE TABLE IF NOT EXISTS notification.scheduled_notifications (
    id              BIGSERIAL PRIMARY KEY,
    creator_id      BIGINT NOT NULL,
    title           VARCHAR(255) NOT NULL,
    content         TEXT NOT NULL,
    target_type     VARCHAR(30) NOT NULL DEFAULT 'ALL',
    target_id       VARCHAR(100),
    target_label    VARCHAR(150),
    scheduled_at    TIMESTAMPTZ NOT NULL,
    remind_type     VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    repeat_type     VARCHAR(20) NOT NULL DEFAULT 'NONE',
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    channels        VARCHAR(50) NOT NULL DEFAULT 'IN_APP',
    sent_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_scheduled_notifications_status_time ON notification.scheduled_notifications (status, scheduled_at);

-- 3. User Activity Logs (Lịch sử hoạt động của người dùng)
CREATE TABLE IF NOT EXISTS notification.user_activity_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    activity_type   VARCHAR(50) NOT NULL,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    ip_address      VARCHAR(45),
    device_info     VARCHAR(255),
    status          VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    metadata        JSONB DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_activity_logs_user_created ON notification.user_activity_logs (user_id, created_at DESC);

CREATE SCHEMA IF NOT EXISTS notification;

CREATE TABLE IF NOT EXISTS notification.push_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    platform    VARCHAR(10) CHECK (platform IN ('IOS','ANDROID','WEB')),
    token       TEXT NOT NULL,
    is_active   BOOLEAN DEFAULT TRUE,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notification_push_tokens_user ON notification.push_tokens (user_id) WHERE is_active = TRUE;

CREATE TABLE IF NOT EXISTS notification.user_settings (
    user_id                 BIGINT PRIMARY KEY,
    study_reminder           BOOLEAN DEFAULT TRUE,
    preferred_hour           SMALLINT,
    ai_detected_hour         SMALLINT,
    streak_alert             BOOLEAN DEFAULT TRUE,
    leaderboard_notify       BOOLEAN DEFAULT TRUE,
    weekly_summary           BOOLEAN DEFAULT TRUE,
    new_content_notify       BOOLEAN DEFAULT TRUE,
    achievement_notify       BOOLEAN DEFAULT TRUE,
    quiet_hours_start        SMALLINT,
    quiet_hours_end          SMALLINT
);

CREATE TABLE IF NOT EXISTS notification.templates (
    id                  BIGSERIAL PRIMARY KEY,
    slug                VARCHAR(100) UNIQUE,
    title_vi            VARCHAR(200),
    body_vi             TEXT,
    title_en            VARCHAR(200),
    body_en             TEXT,
    notification_type   VARCHAR(20) CHECK (notification_type IN ('STREAK','LEADERBOARD','REMINDER','ACHIEVEMENT','MARKETING','SYSTEM')),
    is_active           BOOLEAN DEFAULT TRUE
);

CREATE SCHEMA IF NOT EXISTS auth;

CREATE TABLE IF NOT EXISTS auth.users (
                                          id                      BIGSERIAL PRIMARY KEY,
                                          email                   VARCHAR(255) UNIQUE NOT NULL,
    phone                   VARCHAR(20) UNIQUE,
    password_hash           TEXT,
    display_name            VARCHAR(100),
    avatar_url              TEXT,
    role                    VARCHAR(20) CHECK (role IN ('admin','teacher','student')) DEFAULT 'student',
    plan                    VARCHAR(20) CHECK (plan IN ('free','premium_monthly','premium_yearly','lifetime','student')) DEFAULT 'free',
    plan_expires_at         TIMESTAMPTZ,
    cefr_level              VARCHAR(5),
    target_goal             VARCHAR(50),
    ui_language             VARCHAR(10) DEFAULT 'vi',
    timezone                VARCHAR(50) DEFAULT 'Asia/Ho_Chi_Minh',
    tts_voice               VARCHAR(20),
    tts_speed               DECIMAL(3,2) DEFAULT 1.0,
    is_active               BOOLEAN DEFAULT TRUE,
    is_email_verified       BOOLEAN DEFAULT FALSE,
    last_login_at           TIMESTAMPTZ,
    username                VARCHAR(50) UNIQUE,
    bio                     TEXT,
    country_code            CHAR(2),
    referral_code           VARCHAR(20) UNIQUE,
    referred_by             BIGINT REFERENCES auth.users(id),
    daily_goal_xp           SMALLINT DEFAULT 50,
    onboarding_completed    BOOLEAN DEFAULT FALSE,
    deletion_requested_at   TIMESTAMPTZ,
    failed_login_attempts   SMALLINT DEFAULT 0,
    locked_until            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ DEFAULT now(),
    updated_at              TIMESTAMPTZ DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS auth.oauth_accounts (
                                                   id                  BIGSERIAL PRIMARY KEY,
                                                   user_id             BIGINT NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    provider            VARCHAR(20) CHECK (provider IN ('google','apple','facebook')),
    provider_uid        VARCHAR(255) NOT NULL,
    access_token        TEXT,
    refresh_token       TEXT,
    token_expires_at    TIMESTAMPTZ,
    profile_data        JSONB,
    created_at          TIMESTAMPTZ DEFAULT now(),
    UNIQUE (provider, provider_uid)
    );

CREATE TABLE IF NOT EXISTS auth.refresh_tokens (
                                                   id              BIGSERIAL PRIMARY KEY,
                                                   user_id         BIGINT NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    token_hash      TEXT UNIQUE NOT NULL,
    device_info     JSONB,
    ip_address      INET,
    expires_at      TIMESTAMPTZ,
    revoked_at      TIMESTAMPTZ,
    user_agent      TEXT,
    last_used_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS auth.user_devices (
                                                 id                  BIGSERIAL PRIMARY KEY,
                                                 user_id             BIGINT NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    device_fingerprint  VARCHAR(200),
    device_name         VARCHAR(100),
    platform            VARCHAR(20) CHECK (platform IN ('android','ios','web','desktop')),
    app_version         VARCHAR(20),
    is_trusted          BOOLEAN DEFAULT FALSE,
    last_active_at      TIMESTAMPTZ,
    created_at          TIMESTAMPTZ DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS auth.verification_tokens (
                                                        id              BIGSERIAL PRIMARY KEY,
                                                        user_id         BIGINT NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    purpose         VARCHAR(20) NOT NULL CHECK (purpose IN ('email_verify','password_reset','phone_otp')),
    token_hash      TEXT UNIQUE,
    otp_code        VARCHAR(10),
    channel         VARCHAR(10) CHECK (channel IN ('email','sms')),
    attempts        SMALLINT DEFAULT 0,
    expires_at      TIMESTAMPTZ NOT NULL,
    used_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ DEFAULT now()
    );

CREATE TABLE IF NOT EXISTS auth.admin_audit_logs (
                                                     id              BIGSERIAL PRIMARY KEY,
                                                     actor_id        BIGINT NOT NULL REFERENCES auth.users(id),
    action          VARCHAR(50) NOT NULL,
    target_service  VARCHAR(30),
    target_type     VARCHAR(50),
    target_id       BIGINT,
    before_data     JSONB,
    after_data      JSONB,
    reason          TEXT,
    ip_address      INET,
    created_at      TIMESTAMPTZ DEFAULT now()
    );
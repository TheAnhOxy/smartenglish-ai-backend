CREATE SCHEMA IF NOT EXISTS payment;

CREATE TABLE IF NOT EXISTS payment.orders (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    amount_original     DECIMAL(12,2),
    discount_amount     DECIMAL(12,2) DEFAULT 0,
    amount_final        DECIMAL(12,2),
    gateway             VARCHAR(20) CHECK (gateway IN ('VNPAY','MOMO','STRIPE','ZALOPAY','BANK_TRANSFER','ADMIN_GRANT')),
    gateway_txn_id       TEXT,
    status               VARCHAR(20) CHECK (status IN ('PENDING','PROCESSING','SUCCESS','FAILED','REFUNDED','CANCELLED')),
    metadata             JSONB,
    refunded_at          TIMESTAMPTZ,
    refund_reason         TEXT,
    payment_url          TEXT,
    invoice_number       VARCHAR(50) UNIQUE,
    ip_address            INET,
    device_info           JSONB,
    affiliate_code       VARCHAR(30),
    idempotency_key      VARCHAR(100) UNIQUE,
    created_at            TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_payment_orders_user ON payment.orders (user_id);
CREATE INDEX IF NOT EXISTS idx_payment_orders_status ON payment.orders (status);

CREATE TABLE IF NOT EXISTS payment.coupons (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(30) UNIQUE,
    discount_type       VARCHAR(10) CHECK (discount_type IN ('PERCENT','FIXED')),
    discount_value      DECIMAL(12,2),
    max_uses            INT,
    used_count          INT DEFAULT 0,
    plan_ids            INT[],
    min_order_vnd        DECIMAL(12,2),
    valid_from           TIMESTAMPTZ,
    valid_until          TIMESTAMPTZ,
    max_uses_per_user    INT DEFAULT 1,
    coupon_type          VARCHAR(20) CHECK (coupon_type IN ('PUBLIC','PRIVATE','REFERRAL','WELCOME_BACK','INFLUENCER')),
    first_purchase_only  BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS payment.coupon_usages (
    coupon_id   BIGINT NOT NULL REFERENCES payment.coupons(id) ON DELETE CASCADE,
    order_id    BIGINT NOT NULL REFERENCES payment.orders(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL,
    used_at     TIMESTAMPTZ DEFAULT now(),
    PRIMARY KEY (coupon_id, order_id)
);

CREATE INDEX IF NOT EXISTS idx_payment_coupon_usages_user ON payment.coupon_usages (user_id);

CREATE TABLE IF NOT EXISTS payment.subscriptions (
    id                          BIGSERIAL PRIMARY KEY,
    user_id                     BIGINT NOT NULL,
    plan_id                     INT,
    store                       VARCHAR(20) CHECK (store IN ('STRIPE','APPLE_APPSTORE','GOOGLE_PLAYSTORE')),
    store_subscription_id       TEXT,
    current_period_start        TIMESTAMPTZ,
    current_period_end          TIMESTAMPTZ,
    status                       VARCHAR(20) CHECK (status IN ('ACTIVE','PAST_DUE','CANCELLED','PAUSED')),
    cancel_at_period_end        BOOLEAN DEFAULT FALSE,
    cancelled_at                 TIMESTAMPTZ,
    cancel_reason                TEXT
);

CREATE INDEX IF NOT EXISTS idx_payment_subscriptions_user ON payment.subscriptions (user_id);

CREATE TABLE IF NOT EXISTS payment.webhook_events (
    id                  BIGSERIAL PRIMARY KEY,
    gateway              VARCHAR(20) NOT NULL,
    gateway_event_id     TEXT NOT NULL,
    order_id             BIGINT REFERENCES payment.orders(id),
    payload              JSONB,
    processed_at         TIMESTAMPTZ,
    created_at            TIMESTAMPTZ DEFAULT now(),
    UNIQUE (gateway, gateway_event_id)
);

CREATE INDEX IF NOT EXISTS idx_payment_webhook_events_order ON payment.webhook_events (order_id);

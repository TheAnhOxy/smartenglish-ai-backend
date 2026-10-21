-- MIGRATION V7: PROCESSED EVENTS TABLE FOR IDEMPOTENT KAFKA CONSUMPTION
-- Schema: notification

CREATE TABLE IF NOT EXISTS notification.processed_events (
    id                  BIGSERIAL PRIMARY KEY,
    event_id            VARCHAR(100) NOT NULL,
    event_type          VARCHAR(100) NOT NULL,
    consumer_group      VARCHAR(100) NOT NULL,
    processed_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_processed_event_id UNIQUE (event_id)
);

CREATE INDEX IF NOT EXISTS idx_processed_events_event_id ON notification.processed_events(event_id);

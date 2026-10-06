-- =====================================================================
-- MIGRATION V4: BẢNG LƯU TRỮ LƯỢT THI & KẾT QUẢ BÀI THI HỌC VIÊN (EXAM ATTEMPTS)
-- Quản lý quá trình làm bài thi TOEIC, Placement, Mini Test của học viên
-- =====================================================================

CREATE TABLE IF NOT EXISTS learning.exam_attempts (
    id                  BIGSERIAL PRIMARY KEY,
    exam_id             BIGINT NOT NULL,
    user_id             BIGINT NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    exam_snapshot       JSONB NOT NULL,
    answers             JSONB NOT NULL DEFAULT '{}'::JSONB,
    bookmarks           JSONB NOT NULL DEFAULT '[]'::JSONB,
    started_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at          TIMESTAMPTZ NOT NULL,
    submitted_at        TIMESTAMPTZ,
    time_spent_seconds  INTEGER NOT NULL DEFAULT 0,
    score_percentage    NUMERIC(5,2),
    listening_score     INTEGER DEFAULT 0,
    reading_score       INTEGER DEFAULT 0,
    total_score         INTEGER DEFAULT 0,
    correct_answers     INTEGER,
    wrong_answers       INTEGER,
    unanswered          INTEGER,
    xp_earned           INTEGER NOT NULL DEFAULT 0,
    skill_breakdown     JSONB,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_exam_attempt_status
        CHECK (status IN ('IN_PROGRESS', 'SUBMITTED', 'EXPIRED', 'ABANDONED')),
    CONSTRAINT chk_exam_attempt_time_spent CHECK (time_spent_seconds >= 0),
    CONSTRAINT chk_exam_attempt_score CHECK (score_percentage IS NULL OR (score_percentage >= 0 AND score_percentage <= 100))
);

CREATE INDEX IF NOT EXISTS idx_exam_attempts_user_started
    ON learning.exam_attempts(user_id, started_at DESC);
CREATE INDEX IF NOT EXISTS idx_exam_attempts_exam_user_status
    ON learning.exam_attempts(exam_id, user_id, status);

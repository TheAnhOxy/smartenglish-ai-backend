CREATE SCHEMA IF NOT EXISTS learning;

CREATE TABLE IF NOT EXISTS learning.decks (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    name            VARCHAR(200),
    description     TEXT,
    source          VARCHAR(20) CHECK (source IN ('MANUAL','SYSTEM_TOPIC','IMAGE_SCAN','READING','CHATBOT')),
    is_public       BOOLEAN DEFAULT FALSE,
    card_count      INT DEFAULT 0,
    shared_code     VARCHAR(20) UNIQUE,
    cloned_from     BIGINT REFERENCES learning.decks(id),
    target_exam     VARCHAR(20),
    study_mode      VARCHAR(20) DEFAULT 'srs',
    created_at      TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_learning_decks_user ON learning.decks (user_id);

CREATE TABLE IF NOT EXISTS learning.deck_cards (
    id                  BIGSERIAL PRIMARY KEY,
    deck_id             BIGINT NOT NULL REFERENCES learning.decks(id) ON DELETE CASCADE,
    word_id             BIGINT,
    custom_front        TEXT,
    custom_back         TEXT,
    user_note           TEXT,
    position            SMALLINT,
    is_suspended        BOOLEAN DEFAULT FALSE,
    tags                TEXT[],
    image_override_url  TEXT
);

CREATE INDEX IF NOT EXISTS idx_learning_deck_cards_deck ON learning.deck_cards (deck_id);
CREATE INDEX IF NOT EXISTS idx_learning_deck_cards_word ON learning.deck_cards (word_id);

CREATE TABLE IF NOT EXISTS learning.srs_states (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    deck_card_id        BIGINT NOT NULL REFERENCES learning.deck_cards(id) ON DELETE CASCADE,
    interval_days       INT DEFAULT 1,
    repetitions         INT DEFAULT 0,
    ease_factor         DECIMAL(4,2) DEFAULT 2.5,
    due_date            DATE,
    srs_stage           VARCHAR(20) CHECK (srs_stage IN ('NEW','LEARNING','REVIEW','MASTERED')),
    correct_count       INT DEFAULT 0,
    incorrect_count     INT DEFAULT 0,
    lapses              INT DEFAULT 0,
    learned_at          TIMESTAMPTZ,
    mastered_at         TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_learning_srs_states_user_due ON learning.srs_states (user_id, due_date);
CREATE INDEX IF NOT EXISTS idx_learning_srs_states_deck_card ON learning.srs_states (deck_card_id);

CREATE TABLE IF NOT EXISTS learning.review_logs (
    id                  BIGSERIAL PRIMARY KEY,
    srs_state_id        BIGINT NOT NULL REFERENCES learning.srs_states(id) ON DELETE CASCADE,
    rating              SMALLINT CHECK (rating BETWEEN 0 AND 3),
    response_time_ms    INT,
    prev_interval       INT,
    new_interval        INT,
    session_id          BIGINT,
    study_mode          VARCHAR(20),
    created_at          TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_learning_review_logs_srs_state ON learning.review_logs (srs_state_id);

CREATE TABLE IF NOT EXISTS learning.daily_plans (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL,
    plan_date               DATE,
    flashcard_target        INT,
    quiz_target              INT,
    flashcard_done          INT DEFAULT 0,
    quiz_done               INT DEFAULT 0,
    xp_earned               INT DEFAULT 0,
    plan_status             VARCHAR(20) CHECK (plan_status IN ('PENDING','PARTIAL','COMPLETED','SKIPPED')),
    ai_notes                TEXT,
    weak_skill_focus        TEXT[],
    estimated_time_min      INT
);

CREATE INDEX IF NOT EXISTS idx_learning_daily_plans_user_date ON learning.daily_plans (user_id, plan_date);

CREATE TABLE IF NOT EXISTS learning.study_sessions (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    started_at      TIMESTAMPTZ,
    ended_at        TIMESTAMPTZ,
    duration_sec    INT,
    activities      JSONB,
    xp_earned       INT DEFAULT 0,
    words_studied   INT DEFAULT 0,
    platform        VARCHAR(20) CHECK (platform IN ('ANDROID','IOS','WEB'))
);

CREATE INDEX IF NOT EXISTS idx_learning_study_sessions_user ON learning.study_sessions (user_id);

CREATE TABLE IF NOT EXISTS learning.user_stats (
    user_id                 BIGINT PRIMARY KEY,
    xp_total                BIGINT DEFAULT 0,
    xp_this_week            INT DEFAULT 0,
    level                   INT DEFAULT 1,
    coins                   INT DEFAULT 0,
    streak_current          INT DEFAULT 0,
    streak_longest          INT DEFAULT 0,
    streak_freeze_count     SMALLINT DEFAULT 0,
    league                  VARCHAR(20) CHECK (league IN ('BRONZE','SILVER','GOLD','DIAMOND')),
    hearts                  SMALLINT DEFAULT 5,
    gems                    INT DEFAULT 0,
    total_study_days        INT DEFAULT 0,
    longest_session_min     INT
);

CREATE TABLE IF NOT EXISTS learning.badge_definitions (
    id                  BIGSERIAL PRIMARY KEY,
    slug                VARCHAR(50) UNIQUE,
    name_vi             VARCHAR(100),
    description_vi      TEXT,
    category            VARCHAR(20) CHECK (category IN ('STREAK','VOCAB','QUIZ','SPEAKING','SCAN','SOCIAL','SPECIAL','PREMIUM')),
    condition_type      VARCHAR(50),
    condition_value     INT,
    rarity              VARCHAR(20) CHECK (rarity IN ('COMMON','RARE','EPIC','LEGENDARY')),
    xp_reward           INT DEFAULT 0,
    series_id           INT
);

CREATE TABLE IF NOT EXISTS learning.user_badges (
    user_id         BIGINT NOT NULL,
    badge_id        BIGINT NOT NULL REFERENCES learning.badge_definitions(id) ON DELETE CASCADE,
    earned_at       TIMESTAMPTZ DEFAULT now(),
    is_featured     BOOLEAN DEFAULT FALSE,
    PRIMARY KEY (user_id, badge_id)
);

CREATE INDEX IF NOT EXISTS idx_learning_user_badges_badge ON learning.user_badges (badge_id);

CREATE TABLE IF NOT EXISTS learning.daily_challenges (
    id              BIGSERIAL PRIMARY KEY,
    challenge_date  DATE,
    tasks           JSONB,
    total_xp        INT,
    difficulty      VARCHAR(20),
    theme           VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS learning.league_rooms (
    id              BIGSERIAL PRIMARY KEY,
    league_level    VARCHAR(20),
    week_start      DATE,
    week_end        DATE,
    promotion_zone  SMALLINT DEFAULT 3,
    relegation_zone SMALLINT DEFAULT 5
);

CREATE TABLE IF NOT EXISTS learning.league_members (
    league_room_id  BIGINT NOT NULL REFERENCES learning.league_rooms(id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL,
    xp_this_week    INT DEFAULT 0,
    rank            SMALLINT,
    promoted        BOOLEAN DEFAULT FALSE,
    relegated       BOOLEAN DEFAULT FALSE,
    PRIMARY KEY (league_room_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_learning_league_members_user ON learning.league_members (user_id);

CREATE TABLE IF NOT EXISTS learning.quizzes (
    id              BIGSERIAL PRIMARY KEY,
    quiz_type       VARCHAR(20) CHECK (quiz_type IN ('DYNAMIC','GRAMMAR_MINI','MOCK_IELTS','MOCK_TOEIC','PLACEMENT')),
    user_id         BIGINT,
    ai_generated    BOOLEAN DEFAULT TRUE,
    is_template     BOOLEAN DEFAULT FALSE,
    passing_score   DECIMAL(5,2),
    tags            TEXT[],
    max_attempts    SMALLINT,
    created_at      TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_learning_quizzes_user ON learning.quizzes (user_id);

CREATE TABLE IF NOT EXISTS learning.questions (
    id                  BIGSERIAL PRIMARY KEY,
    quiz_id             BIGINT REFERENCES learning.quizzes(id) ON DELETE CASCADE,
    question_type       VARCHAR(20) CHECK (question_type IN ('MULTIPLE_CHOICE','FILL_BLANK','MATCHING','WORD_ORDER','SPELLING','TRUE_FALSE')),
    options             JSONB,
    correct_answer      TEXT,
    explanation_vi      TEXT,
    skill_tag           VARCHAR(20),
    grammar_point       VARCHAR(100),
    distractor_quality  SMALLINT,
    times_used          INT DEFAULT 0,
    correct_rate        DECIMAL(5,2)
);

CREATE INDEX IF NOT EXISTS idx_learning_questions_quiz ON learning.questions (quiz_id);

CREATE TABLE IF NOT EXISTS learning.attempts (
    id                  BIGSERIAL PRIMARY KEY,
    quiz_id             BIGINT NOT NULL REFERENCES learning.quizzes(id) ON DELETE CASCADE,
    user_id             BIGINT NOT NULL,
    started_at          TIMESTAMPTZ,
    submitted_at        TIMESTAMPTZ,
    time_spent_sec      INT,
    score_pct           DECIMAL(5,2),
    correct_count       SMALLINT,
    wrong_count         SMALLINT,
    status              VARCHAR(20) CHECK (status IN ('IN_PROGRESS','COMPLETED','TIMED_OUT','ABANDONED')),
    skill_breakdown     JSONB,
    percentile          DECIMAL(5,2)
);

CREATE INDEX IF NOT EXISTS idx_learning_attempts_user ON learning.attempts (user_id);
CREATE INDEX IF NOT EXISTS idx_learning_attempts_quiz ON learning.attempts (quiz_id);

CREATE TABLE IF NOT EXISTS learning.attempt_answers (
    id                  BIGSERIAL PRIMARY KEY,
    attempt_id          BIGINT NOT NULL REFERENCES learning.attempts(id) ON DELETE CASCADE,
    question_id         BIGINT NOT NULL REFERENCES learning.questions(id),
    user_answer         TEXT,
    is_correct          BOOLEAN,
    response_time_ms    INT
);

CREATE INDEX IF NOT EXISTS idx_learning_attempt_answers_attempt ON learning.attempt_answers (attempt_id);

CREATE TABLE IF NOT EXISTS learning.daily_learning_stats (
    user_id                     BIGINT NOT NULL,
    stat_date                   DATE NOT NULL,
    words_learned                INT DEFAULT 0,
    words_reviewed              INT DEFAULT 0,
    words_mastered              INT DEFAULT 0,
    quizzes_done                INT DEFAULT 0,
    quiz_avg_score               DECIMAL(5,2),
    speaking_sessions           INT DEFAULT 0,
    avg_pronunciation_score     DECIMAL(5,2),
    study_minutes                INT DEFAULT 0,
    skill_scores                JSONB,
    vocab_accuracy               DECIMAL(5,2),
    active_features             TEXT[],
    PRIMARY KEY (user_id, stat_date)
);

CREATE TABLE IF NOT EXISTS learning.lesson_progress (
    user_id         BIGINT NOT NULL,
    lesson_id       BIGINT NOT NULL,
    status          VARCHAR(20) CHECK (status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED','LOCKED')),
    progress_pct    DECIMAL(5,2) DEFAULT 0,
    score           DECIMAL(5,2),
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    xp_earned       INT DEFAULT 0,
    PRIMARY KEY (user_id, lesson_id)
);

CREATE INDEX IF NOT EXISTS idx_learning_lesson_progress_user ON learning.lesson_progress (user_id);

CREATE SCHEMA IF NOT EXISTS ai_practice;

CREATE TABLE IF NOT EXISTS ai_practice.pronunciation_sessions (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL,
    session_type            VARCHAR(20) CHECK (session_type IN ('SINGLE_WORD','SENTENCE','ROLEPLAY')),
    target_text             TEXT,
    target_ipa              TEXT,
    audio_url               TEXT,
    overall_score           DECIMAL(5,2),
    accuracy_score          DECIMAL(5,2),
    stress_score            DECIMAL(5,2),
    intonation_score        DECIMAL(5,2),
    fluency_score           DECIMAL(5,2),
    phoneme_errors          JSONB,
    error_feedback          TEXT[],
    reference_audio_url     TEXT,
    waveform_data           JSONB,
    native_comparison_score DECIMAL(5,2),
    improvement_tips        TEXT[],
    created_at              TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_pron_sessions_user ON ai_practice.pronunciation_sessions (user_id);

CREATE TABLE IF NOT EXISTS ai_practice.roleplay_scenarios (
    id              BIGSERIAL PRIMARY KEY,
    ai_persona      VARCHAR(100),
    opening_line    TEXT,
    system_prompt   TEXT,
    cefr_level      VARCHAR(5),
    is_premium      BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS ai_practice.roleplay_sessions (
    id                  BIGSERIAL PRIMARY KEY,
    scenario_id         BIGINT NOT NULL REFERENCES ai_practice.roleplay_scenarios(id),
    user_id             BIGINT NOT NULL,
    turn_count          SMALLINT,
    user_turn_count     SMALLINT,
    overall_score       DECIMAL(5,2),
    grammar_errors      INT,
    vocab_suggestions   INT,
    conversation_goal   TEXT,
    vocabulary_used     BIGINT[],
    completion_rate     DECIMAL(5,2),
    difficulty_rating   SMALLINT
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_roleplay_sessions_user ON ai_practice.roleplay_sessions (user_id);
CREATE INDEX IF NOT EXISTS idx_ai_practice_roleplay_sessions_scenario ON ai_practice.roleplay_sessions (scenario_id);

CREATE TABLE IF NOT EXISTS ai_practice.scans (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    source              VARCHAR(20) CHECK (source IN ('CAMERA','GALLERY','NFC_TRIGGER')),
    scan_status         VARCHAR(20) CHECK (scan_status IN ('PENDING','PROCESSING','COMPLETED','FAILED')),
    ai_provider         VARCHAR(30),
    detected_count      SMALLINT,
    scene_description   TEXT,
    location_context    VARCHAR(100),
    created_at          TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_scans_user ON ai_practice.scans (user_id);

CREATE TABLE IF NOT EXISTS ai_practice.detected_objects (
    id                      BIGSERIAL PRIMARY KEY,
    scan_id                 BIGINT NOT NULL REFERENCES ai_practice.scans(id) ON DELETE CASCADE,
    word_id                 BIGINT,
    confidence              DECIMAL(4,3),
    bounding_box            JSONB,
    generated_examples      JSONB
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_detected_objects_scan ON ai_practice.detected_objects (scan_id);

CREATE TABLE IF NOT EXISTS ai_practice.nfc_tags (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    nfc_uid             VARCHAR(100) UNIQUE,
    word_id             BIGINT,
    label               VARCHAR(100),
    tap_count           INT DEFAULT 0,
    last_tapped_at      TIMESTAMPTZ,
    location_hint       VARCHAR(100),
    deck_id             BIGINT
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_nfc_tags_user ON ai_practice.nfc_tags (user_id);

CREATE TABLE IF NOT EXISTS ai_practice.smart_mirror_sessions (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    mirror_device_id    VARCHAR(100),
    session_type        VARCHAR(30) CHECK (session_type IN ('MORNING_REVIEW','OBJECT_RECOGNITION','VOICE_PRACTICE')),
    words_displayed     BIGINT[],
    voice_score         DECIMAL(5,2),
    started_at          TIMESTAMPTZ,
    ended_at            TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_smart_mirror_user ON ai_practice.smart_mirror_sessions (user_id);

CREATE TABLE IF NOT EXISTS ai_practice.submissions (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    original_text       TEXT,
    word_count          INT,
    submission_type     VARCHAR(20) CHECK (submission_type IN ('ESSAY','EMAIL','PARAGRAPH','IELTS_TASK1','IELTS_TASK2')),
    lexical_score       DECIMAL(3,1),
    grammar_score       DECIMAL(3,1),
    overall_score       DECIMAL(3,1),
    spelling_errors     INT DEFAULT 0,
    grammar_errors      INT DEFAULT 0,
    vocab_errors        INT DEFAULT 0,
    analysis_id         VARCHAR(100),
    rewritten_text      TEXT,
    title               VARCHAR(200),
    topic_prompt        TEXT,
    target_band         DECIMAL(2,1),
    is_draft            BOOLEAN DEFAULT FALSE,
    feedback_session_id BIGINT,
    created_at          TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ai_practice_submissions_user ON ai_practice.submissions (user_id);

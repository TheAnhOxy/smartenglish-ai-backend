CREATE SCHEMA IF NOT EXISTS content;

CREATE TABLE IF NOT EXISTS content.topics (
    id                  BIGSERIAL PRIMARY KEY,
    slug                VARCHAR(50) UNIQUE NOT NULL,
    name_vi             VARCHAR(100),
    name_en             VARCHAR(100),
    icon_emoji          VARCHAR(10),
    color_hex           VARCHAR(7),
    sort_order          SMALLINT DEFAULT 0,
    is_active           BOOLEAN DEFAULT TRUE,
    parent_id           BIGINT REFERENCES content.topics(id),
    difficulty_level    VARCHAR(5),
    image_url           TEXT,
    word_count          INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS content.words (
    id                  BIGSERIAL PRIMARY KEY,
    word                VARCHAR(200) NOT NULL,
    word_lower          VARCHAR(200) GENERATED ALWAYS AS (LOWER(word)) STORED,
    ipa_us              VARCHAR(200),
    ipa_uk              VARCHAR(200),
    audio_us_url        TEXT,
    audio_uk_url        TEXT,
    part_of_speech      VARCHAR(20) CHECK (part_of_speech IN ('NOUN','VERB','ADJECTIVE','ADVERB','PREPOSITION','CONJUNCTION','PRONOUN','INTERJECTION')),
    cefr_level          VARCHAR(5),
    frequency_rank      INT,
    image_url           TEXT,
    topic_id            BIGINT REFERENCES content.topics(id),
    is_system           BOOLEAN DEFAULT TRUE,
    is_approved         BOOLEAN DEFAULT FALSE,
    syllables           VARCHAR(100),
    phoneme_list        TEXT[],
    difficulty_score    DECIMAL(3,2),
    is_irregular_verb   BOOLEAN DEFAULT FALSE,
    verb_forms          JSONB,
    plural_form         VARCHAR(200),
    register            VARCHAR(20),
    tags                TEXT[],
    created_at          TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_content_words_topic ON content.words (topic_id);

CREATE TABLE IF NOT EXISTS content.word_meanings (
    id                  BIGSERIAL PRIMARY KEY,
    word_id             BIGINT NOT NULL REFERENCES content.words(id) ON DELETE CASCADE,
    meaning_vi          TEXT,
    meaning_en          TEXT,
    usage_note          TEXT,
    sort_order          SMALLINT DEFAULT 0,
    part_of_speech      VARCHAR(20),
    domain              VARCHAR(50),
    example_vi          TEXT
);

CREATE INDEX IF NOT EXISTS idx_content_word_meanings_word ON content.word_meanings (word_id);

CREATE TABLE IF NOT EXISTS content.word_examples (
    id                  BIGSERIAL PRIMARY KEY,
    word_id             BIGINT NOT NULL REFERENCES content.words(id) ON DELETE CASCADE,
    sentence_en         TEXT,
    sentence_vi         TEXT,
    difficulty          VARCHAR(20),
    cefr_level          VARCHAR(5),
    source              VARCHAR(20) CHECK (source IN ('SYSTEM','AI_GENERATED','USER')),
    audio_url           TEXT,
    meaning_id          BIGINT REFERENCES content.word_meanings(id),
    grammar_highlight   JSONB,
    is_featured         BOOLEAN DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_content_word_examples_word ON content.word_examples (word_id);

CREATE TABLE IF NOT EXISTS content.phrases (
    id              BIGSERIAL PRIMARY KEY,
    phrase_en       VARCHAR(500) NOT NULL,
    phrase_vi       TEXT,
    phrase_type     VARCHAR(20) CHECK (phrase_type IN ('COLLOCATION','IDIOM','PHRASAL_VERB','FIXED_EXPRESSION','PROVERB')),
    anchor_word_id  BIGINT REFERENCES content.words(id),
    cefr_level      VARCHAR(5),
    example_en      TEXT,
    example_vi      TEXT,
    is_approved     BOOLEAN DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_content_phrases_anchor ON content.phrases (anchor_word_id);

CREATE TABLE IF NOT EXISTS content.courses (
    id                  BIGSERIAL PRIMARY KEY,
    title_vi            VARCHAR(200),
    title_en            VARCHAR(200),
    description_vi      TEXT,
    course_type         VARCHAR(20) CHECK (course_type IN ('STRUCTURED','SELF_PACED','EXAM_PREP','CONVERSATION')),
    cefr_level_min      VARCHAR(5),
    cefr_level_max      VARCHAR(5),
    target_exam         VARCHAR(20),
    thumbnail_url       TEXT,
    total_lessons       INT DEFAULT 0,
    estimated_hours      DECIMAL(4,1),
    is_premium          BOOLEAN DEFAULT FALSE,
    created_by          BIGINT,
    is_published        BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS content.lessons (
    id                      BIGSERIAL PRIMARY KEY,
    course_id               BIGINT NOT NULL REFERENCES content.courses(id) ON DELETE CASCADE,
    title_vi                VARCHAR(200),
    title_en                VARCHAR(200),
    lesson_type              VARCHAR(20) CHECK (lesson_type IN ('VOCABULARY','GRAMMAR','READING','LISTENING','SPEAKING','WRITING','MIXED')),
    position                 SMALLINT,
    content_blocks           JSONB,
    vocab_word_ids           BIGINT[],
    xp_reward                INT DEFAULT 0,
    prerequisite_lesson_id   BIGINT REFERENCES content.lessons(id),
    estimated_min             SMALLINT,
    is_free_preview          BOOLEAN DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_content_lessons_course ON content.lessons (course_id);

CREATE TABLE IF NOT EXISTS content.system_daily_stats (
    stat_date                   DATE PRIMARY KEY,
    dau                         INT,
    new_registrations           INT,
    premium_conversions         INT,
    premium_churns               INT,
    api_token_usage              BIGINT,
    mau                         INT,
    avg_session_duration_sec     INT,
    retention_d1                DECIMAL(5,2),
    retention_d7                DECIMAL(5,2),
    retention_d30               DECIMAL(5,2),
    free_to_premium_rate        DECIMAL(5,4)
);

CREATE TABLE IF NOT EXISTS content.feature_usage_stats (
    stat_date           DATE NOT NULL,
    feature_name        VARCHAR(50) NOT NULL,
    unique_users        INT DEFAULT 0,
    total_sessions      INT DEFAULT 0,
    avg_duration_sec     INT,
    premium_only_users  INT DEFAULT 0,
    PRIMARY KEY (stat_date, feature_name)
);

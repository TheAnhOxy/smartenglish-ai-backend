-- ─────────────────────────────────────────────────────────────────────────────
-- V12: Tạo bảng pronunciation_lessons — Ngân hàng bài học phát âm IPA
--      cho chức năng Quản lý học liệu Phát âm (Admin) và luyện phát âm (Mobile)
-- ─────────────────────────────────────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS content.pronunciation_lessons (
    id                      BIGSERIAL PRIMARY KEY,

    -- Nội dung bài học
    title                   VARCHAR(300)    NOT NULL,
    ipa_symbol              VARCHAR(100),
    category                VARCHAR(60),        -- Vowels / Consonants / Diphthongs / Stress / Intonation / Connected Speech
    cefr_level              VARCHAR(5),         -- A1, A2, B1, B2, C1, C2
    description             TEXT,
    mouth_shape_guide       TEXT,
    ai_min_score_threshold  INTEGER         DEFAULT 85,

    -- Dữ liệu có cấu trúc lưu dạng JSONB
    -- sampleWords:     [{word, ipa, meaning}, ...]
    -- sampleSentences: [{text, ipa}, ...]
    sample_words            JSONB,
    sample_sentences        JSONB,

    -- Media
    audio_sample_url        TEXT,
    image_url               TEXT,
    audio_sample_count      INTEGER         DEFAULT 0,

    -- Trạng thái
    status                  VARCHAR(20)     NOT NULL DEFAULT 'draft'
                                            CHECK (status IN ('draft', 'published')),

    -- Tác giả
    created_by              BIGINT,
    author_name             VARCHAR(200),
    author_email            VARCHAR(200),

    -- Timestamps
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ
);

-- Index tăng tốc tìm kiếm / lọc
CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_category
    ON content.pronunciation_lessons (category);

CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_cefr_level
    ON content.pronunciation_lessons (cefr_level);

CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_status
    ON content.pronunciation_lessons (status);

CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_created_at
    ON content.pronunciation_lessons (created_at DESC);

-- Full-text search index trên title
CREATE INDEX IF NOT EXISTS idx_pronunciation_lessons_title_lower
    ON content.pronunciation_lessons (LOWER(title));

-- Comment
COMMENT ON TABLE content.pronunciation_lessons IS
    'Bảng lưu các bài học phát âm IPA do Admin tạo, dùng cho luyện phát âm trên mobile';

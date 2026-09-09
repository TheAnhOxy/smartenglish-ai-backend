-- =====================================================================
-- MIGRATION V3: CHUẨN HÓA DỮ LIỆU TOPICS, DOMAIN VÀ WORD_EXAMPLES
-- =====================================================================

-- 1. Chuẩn hóa topic 'Sức khỏe & Y tế' sang slug và name_en tiếng Anh
UPDATE content.topics
SET slug = 'health',
    name_en = 'Health & Medicine'
WHERE slug = 'suc-khoe-y-te' OR (name_en = 'Sức khỏe & Y tế' AND name_vi = 'Sức khỏe & Y tế');

-- 2. Cập nhật domain trong content.word_meanings theo topic_id của word
UPDATE content.word_meanings wm
SET domain = t.slug
FROM content.words w
JOIN content.topics t ON w.topic_id = t.id
WHERE wm.word_id = w.id AND (wm.domain IS NULL OR wm.domain = '');

-- Fallback cho những bản ghi không có topic
UPDATE content.word_meanings
SET domain = 'general'
WHERE domain IS NULL OR domain = '';

-- 3. Cập nhật content.word_examples: source -> SYSTEM, cefr_level và difficulty
UPDATE content.word_examples
SET source = 'SYSTEM'
WHERE source IS NULL OR source = 'USER';

UPDATE content.word_examples we
SET cefr_level = w.cefr_level
FROM content.words w
WHERE we.word_id = w.id AND (we.cefr_level IS NULL OR we.cefr_level = '');

UPDATE content.word_examples
SET difficulty = CASE
    WHEN UPPER(cefr_level) IN ('A1', 'A2') THEN 'EASY'
    WHEN UPPER(cefr_level) IN ('C1', 'C2') THEN 'HARD'
    ELSE 'MEDIUM'
END
WHERE difficulty IS NULL OR difficulty = '';

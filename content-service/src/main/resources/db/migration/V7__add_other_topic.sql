-- =====================================================================
-- V7: THÊM CHỦ ĐỀ "CHỦ ĐỀ KHÁC" (OTHER) CHO CÁC TỪ CHƯA PHÂN LOẠI
-- =====================================================================

INSERT INTO content.topics (
    slug, name_vi, name_en, icon_emoji, color_hex, sort_order, is_active, difficulty_level, word_count
) VALUES (
    'other', 'Chủ đề khác', 'Other', '📁', '#64748B', 99, TRUE, 'A1', 0
)
ON CONFLICT (slug) DO UPDATE SET
    name_vi = 'Chủ đề khác',
    name_en = 'Other',
    icon_emoji = '📁',
    is_active = TRUE;

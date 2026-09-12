-- =====================================================================
-- V8: RESET LÀM MỚI TỪ ĐẦU BẢNG TỪ VỰNG & ĐÁNH LẠI ID TOPICS TỪ 1 ĐẾN 17
-- =====================================================================

-- 1. Gỡ bỏ tham chiếu từ bảng phrases (nếu có)
UPDATE content.phrases SET anchor_word_id = NULL WHERE anchor_word_id IS NOT NULL;

-- 2. Xóa sạch toàn bộ từ vựng, định nghĩa, ví dụ để bắt đầu mới
TRUNCATE TABLE content.word_examples, content.word_meanings, content.words RESTART IDENTITY CASCADE;

-- 3. Xóa và đánh số lại ID topics tuần tự từ 1 đến 17 (không bị nhảy cóc)
TRUNCATE TABLE content.topics RESTART IDENTITY CASCADE;

INSERT INTO content.topics (
    id, slug, name_vi, name_en, icon_emoji, color_hex, sort_order, is_active, difficulty_level, word_count
) VALUES
(1, 'travel', 'Du lịch & Di chuyển', 'Travel & Transport', '✈️', '#4A90E2', 1, TRUE, 'A2', 0),
(2, 'technology', 'Công nghệ & AI', 'Technology & AI', '💻', '#7ED321', 2, TRUE, 'B2', 0),
(3, 'business', 'Kinh doanh & Tài chính', 'Business & Finance', '💼', '#F5A623', 3, TRUE, 'B2', 0),
(4, 'health', 'Sức khỏe & Y tế', 'Health & Medicine', '🏥', '#E11D48', 4, TRUE, 'B1', 0),
(5, 'environment', 'Môi trường & Thiên nhiên', 'Environment & Nature', '🌱', '#059669', 5, TRUE, 'B1', 0),
(6, 'food-beverage', 'Ẩm thực & Đồ uống', 'Food & Beverage', '🍽️', '#D97706', 6, TRUE, 'A2', 0),
(7, 'education', 'Giáo dục & Học tập', 'Education & Learning', '🎓', '#2563EB', 7, TRUE, 'B1', 0),
(8, 'arts-entertainment', 'Nghệ thuật & Giải trí', 'Arts & Entertainment', '🎨', '#9333EA', 8, TRUE, 'B2', 0),
(9, 'sports-fitness', 'Thể thao & Rèn luyện', 'Sports & Fitness', '⚽', '#EA580C', 9, TRUE, 'A2', 0),
(10, 'science', 'Khoa học & Đổi mới', 'Science & Innovation', '🔬', '#0284C7', 10, TRUE, 'B2', 0),
(11, 'daily-life', 'Đời sống & Giao tiếp', 'Daily Life & Routine', '🗣️', '#4F46E5', 11, TRUE, 'A1', 0),
(12, 'society', 'Xã hội & Văn hóa', 'Society & Culture', '👥', '#0D9488', 12, TRUE, 'B2', 0),
(13, 'family-relationships', 'Gia đình & Mối quan hệ', 'Family & Relationships', '👨‍👩‍👧‍👦', '#DB2777', 13, TRUE, 'A2', 0),
(14, 'shopping-fashion', 'Mua sắm & Thời trang', 'Shopping & Fashion', '🛍️', '#C026D3', 14, TRUE, 'A2', 0),
(15, 'media-communication', 'Truyền thông & Báo chí', 'Media & Communication', '📰', '#475569', 15, TRUE, 'B2', 0),
(16, 'grammar-fundamentals', 'Ngữ pháp & Căn bản', 'Grammar & Fundamentals', '📖', '#3B82F6', 16, TRUE, 'A1', 0),
(17, 'other', 'Chủ đề khác', 'Other', '📁', '#64748B', 17, TRUE, 'A1', 0);

-- 4. Reset sequences để các ID tiếp theo bắt đầu chuẩn xác
SELECT setval('content.topics_id_seq', 18, false);
SELECT setval('content.words_id_seq', 1, false);
SELECT setval('content.word_meanings_id_seq', 1, false);
SELECT setval('content.word_examples_id_seq', 1, false);

-- =====================================================================
-- V6: GOM NHÓM TOPICS (CONSOLIDATE MICRO-TOPICS INTO STANDARD TOPICS)
-- =====================================================================

-- 1. Đảm bảo 16 Chủ đề Chuẩn cốt lõi luôn tồn tại trong bảng content.topics
INSERT INTO content.topics (slug, name_vi, name_en, icon_emoji, color_hex, sort_order, is_active, difficulty_level, word_count)
VALUES
('travel', 'Du lịch & Di chuyển', 'Travel & Transport', '✈️', '#4A90E2', 1, TRUE, 'A2', 0),
('technology', 'Công nghệ & AI', 'Technology & AI', '💻', '#7ED321', 2, TRUE, 'B2', 0),
('business', 'Kinh doanh & Tài chính', 'Business & Finance', '💼', '#F5A623', 3, TRUE, 'B2', 0),
('health', 'Sức khỏe & Y tế', 'Health & Medicine', '🏥', '#E11D48', 4, TRUE, 'B1', 0),
('environment', 'Môi trường & Thiên nhiên', 'Environment & Nature', '🌱', '#059669', 5, TRUE, 'B1', 0),
('food-beverage', 'Ẩm thực & Đồ uống', 'Food & Beverage', '🍽️', '#D97706', 6, TRUE, 'A2', 0),
('education', 'Giáo dục & Học tập', 'Education & Learning', '🎓', '#2563EB', 7, TRUE, 'B1', 0),
('arts-entertainment', 'Nghệ thuật & Giải trí', 'Arts & Entertainment', '🎨', '#9333EA', 8, TRUE, 'B2', 0),
('sports-fitness', 'Thể thao & Rèn luyện', 'Sports & Fitness', '⚽', '#EA580C', 9, TRUE, 'A2', 0),
('science', 'Khoa học & Đổi mới', 'Science & Innovation', '🔬', '#0284C7', 10, TRUE, 'B2', 0),
('daily-life', 'Đời sống & Giao tiếp', 'Daily Life & Routine', '🗣️', '#4F46E5', 11, TRUE, 'A1', 0),
('society', 'Xã hội & Văn hóa', 'Society & Culture', '👥', '#0D9488', 12, TRUE, 'B2', 0),
('family-relationships', 'Gia đình & Mối quan hệ', 'Family & Relationships', '👨‍👩‍👧‍👦', '#DB2777', 13, TRUE, 'A2', 0),
('shopping-fashion', 'Mua sắm & Thời trang', 'Shopping & Fashion', '🛍️', '#C026D3', 14, TRUE, 'A2', 0),
('media-communication', 'Truyền thông & Báo chí', 'Media & Communication', '📰', '#475569', 15, TRUE, 'B2', 0),
('grammar-fundamentals', 'Ngữ pháp & Căn bản', 'Grammar & Fundamentals', '📖', '#3B82F6', 16, TRUE, 'A1', 0)
ON CONFLICT (slug) DO UPDATE SET
    name_vi = EXCLUDED.name_vi,
    name_en = EXCLUDED.name_en,
    icon_emoji = EXCLUDED.icon_emoji,
    is_active = TRUE;

-- 2. Gỡ bỏ ràng buộc parent_id của các topic con chuẩn bị xóa
UPDATE content.topics SET parent_id = NULL WHERE parent_id IS NOT NULL;

-- 3. Gom các từ vựng từ các micro-topic về Topic chuẩn tương ứng:

-- Nhóm Đời sống / Thời gian / Tần suất / Thói quen / Sinh hoạt -> daily-life
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'daily-life' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'thoi-gian-%'
       OR slug LIKE 'tan-suat-%'
       OR slug LIKE 'vi-tri-%'
       OR slug LIKE 'do-dung-%'
       OR slug LIKE 'sinh-hoat-%'
       OR slug IN ('thoi-gian-trinh-tu', 'tan-suat-lap-lai', 'thoi-gian-con-nguoi', 'thoi-gian-qua-khu',
                   'tan-suat-thoi-gian', 'vi-tri-thoi-gian', 'so-luong-thoi-gian', 'do-dung-ca-nhan')
);

-- Nhóm Ngữ pháp / Cấu trúc / Liên kết / Số lượng -> grammar-fundamentals
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'grammar-fundamentals' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'lien-ket-%'
       OR slug LIKE 'so-luong-%'
       OR slug LIKE 'ngu-phap-%'
       OR slug LIKE 'danh-gia-%'
       OR slug IN ('so-luong-tong-the', 'lien-ket-bo-sung', 'lien-ket-ngu-phap-co-ban',
                   'so-luong-ngu-phap-co-ban', 'danh-gia-chat-luong')
);

-- Nhóm Sức khỏe / Cơ thể người -> health
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'health' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'co-the-%'
       OR slug LIKE 'suc-khoe-%'
       OR slug LIKE 'y-te-%'
       OR slug IN ('co-the-nguoi')
);

-- Nhóm Thực phẩm / Trái cây -> food-beverage
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'food-beverage' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'thuc-pham-%'
       OR slug LIKE 'trai-cay-%'
       OR slug IN ('thuc-pham-trai-cay')
);

-- Nhóm Địa lý / Không gian / Khoảng cách -> travel
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'travel' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'dia-ly-%'
       OR slug LIKE 'khong-gian-%'
       OR slug IN ('dia-ly-khong-gian', 'khong-gian-khoang-cach')
);

-- Nhóm Thời tiết / Mùa -> environment
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'environment' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug LIKE 'thoi-tiet-%'
       OR slug IN ('thoi-tiet-mua')
);

-- Bất kỳ từ vựng nào còn trỏ vào topic lạ ngoài 16 topic chuẩn -> Gom hết về daily-life
UPDATE content.words
SET topic_id = (SELECT id FROM content.topics WHERE slug = 'daily-life' LIMIT 1)
WHERE topic_id IN (
    SELECT id FROM content.topics
    WHERE slug NOT IN (
        'travel', 'technology', 'business', 'health', 'environment', 'food-beverage',
        'education', 'arts-entertainment', 'sports-fitness', 'science', 'daily-life',
        'society', 'family-relationships', 'shopping-fashion', 'media-communication',
        'grammar-fundamentals'
    )
);

-- 4. Xóa toàn bộ các micro-topic rác nằm ngoài 16 topic chuẩn
DELETE FROM content.topics
WHERE slug NOT IN (
    'travel', 'technology', 'business', 'health', 'environment', 'food-beverage',
    'education', 'arts-entertainment', 'sports-fitness', 'science', 'daily-life',
    'society', 'family-relationships', 'shopping-fashion', 'media-communication',
    'grammar-fundamentals'
);

-- 5. Cập nhật lại word_count chính xác cho từng topic chuẩn
UPDATE content.topics t
SET word_count = COALESCE((
    SELECT COUNT(*)
    FROM content.words w
    WHERE w.topic_id = t.id
), 0);

-- =====================================================================
-- MIGRATION V6: BỔ SUNG CỘT IS_PREMIUM CHO BẢNG CONTENT.TOPICS
-- =====================================================================

-- 1. Thêm cột is_premium với giá trị mặc định FALSE
ALTER TABLE content.topics
ADD COLUMN IF NOT EXISTS is_premium BOOLEAN DEFAULT FALSE;

-- 2. Đánh dấu các chủ đề chuyên sâu / học thuật thành PREMIUM (PRO/VIP)
-- Ví dụ: Công nghệ & AI (B2), Kinh doanh & Tài chính (B2), Khoa học & Đổi mới (B2), Nghệ thuật & Giải trí (B2)
UPDATE content.topics
SET is_premium = TRUE
WHERE slug IN ('technology', 'business', 'science', 'arts-entertainment');

-- 3. Các chủ đề giao tiếp, căn bản giữ nguyên Miễn Phí (Free)
UPDATE content.topics
SET is_premium = FALSE
WHERE slug NOT IN ('technology', 'business', 'science', 'arts-entertainment')
   OR slug IS NULL;

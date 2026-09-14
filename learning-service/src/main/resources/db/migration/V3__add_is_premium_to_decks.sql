-- =====================================================================
-- MIGRATION V3: BỔ SUNG CỘT IS_PREMIUM CHO BẢNG LEARNING.DECKS
-- =====================================================================

-- 1. Thêm cột is_premium với giá trị mặc định FALSE
ALTER TABLE learning.decks
ADD COLUMN IF NOT EXISTS is_premium BOOLEAN DEFAULT FALSE;

-- 2. Đánh dấu các bộ thẻ chuyên sâu thành PREMIUM
UPDATE learning.decks
SET is_premium = TRUE
WHERE name ILIKE '%công nghệ%' 
   OR name ILIKE '%kinh doanh%' 
   OR name ILIKE '%khoa học%' 
   OR name ILIKE '%nghệ thuật%';

UPDATE learning.decks
SET is_premium = FALSE
WHERE is_premium IS NULL;

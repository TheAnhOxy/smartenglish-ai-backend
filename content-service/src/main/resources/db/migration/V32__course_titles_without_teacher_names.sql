-- =============================================================================
-- V32: Bỏ tên giáo viên gán cứng trong tiêu đề và ảnh bìa khóa học
-- V21 ghi "(Cô Hoàng Mai)", "(Thầy John)" vào tiêu đề và dùng ảnh chân dung theo id giả định
-- (2 = Cô Mai, 29 = Thầy John), nhưng tài khoản thật của các id này khác → tiêu đề, ảnh
-- không khớp người tạo. Người tạo hiển thị lấy từ tài khoản thật (created_by), nên tiêu đề
-- chỉ còn tên khóa học và ảnh bìa đổi sang ảnh theo chủ đề.
-- =============================================================================

UPDATE content.courses
SET title_vi   = regexp_replace(title_vi, '\s*\((Thầy|Cô)\s+[^)]*\)\s*$', '')
WHERE title_vi ~ '\((Thầy|Cô)\s+[^)]*\)\s*$';

UPDATE content.courses
SET title_en   = regexp_replace(title_en, '\s+with Teacher\s+\S+\s*$', '')
WHERE title_en ~ '\s+with Teacher\s+\S+\s*$';

-- Ảnh chân dung giáo viên của seed V21 → ảnh theo nội dung khóa (chỉ khi chưa ai đổi ảnh)
UPDATE content.courses
SET thumbnail_url = CASE id
        WHEN 5 THEN 'https://images.unsplash.com/photo-1478737270239-2f02b77fc618?w=600&auto=format&fit=crop&q=80'
        WHEN 6 THEN 'https://images.unsplash.com/photo-1521737604893-d14cc237f11d?w=600&auto=format&fit=crop&q=80'
        WHEN 7 THEN 'https://images.unsplash.com/photo-1455390582262-044cdead277a?w=600&auto=format&fit=crop&q=80'
        WHEN 8 THEN 'https://images.unsplash.com/photo-1590602847861-f357a9332bbc?w=600&auto=format&fit=crop&q=80'
    END
WHERE (id = 5 AND thumbnail_url LIKE 'https://images.unsplash.com/photo-1544717305-2782549b5136%')
   OR (id = 6 AND thumbnail_url LIKE 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2%')
   OR (id = 7 AND thumbnail_url LIKE 'https://images.unsplash.com/photo-1534528741775-53994a69daeb%')
   OR (id = 8 AND thumbnail_url LIKE 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d%');

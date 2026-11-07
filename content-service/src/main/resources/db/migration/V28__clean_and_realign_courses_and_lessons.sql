-- =====================================================================
-- MIGRATION V28: CHUẨN HÓA DỮ LIỆU KHÓA HỌC HỆ THỐNG VÀ BÀI HỌC GIÁO VIÊN
-- 1. Trả các bài học IELTS Speaking (14, 15) về đúng Khóa 5 của Cô Hoàng Mai
-- 2. Phân bổ bài học (16, 19) về đúng Khóa 6 của Cô Hoàng Mai
-- 3. Phân bổ bài học (17) về đúng Khóa 7 của Thầy John
-- 4. Phân bổ bài học (18) về đúng Khóa 8 của Thầy John
-- 5. Xóa bỏ các bài học rác không tên, không nội dung (20, 21, 23)
-- 6. Chuẩn hóa tên Unit để không bị trùng lặp số Unit trong toàn bộ hệ thống
-- 7. Cập nhật total_lessons cho tất cả các khóa học
-- =====================================================================

-- 1. Xóa bỏ các bài học rác/trống không có nội dung thực tế
DELETE FROM content.lessons WHERE id IN (20, 21, 23);

-- 2. Khóa 5: Luyện Thi IELTS Speaking Chuyên Sâu 6.5+ (Cô Hoàng Mai)
-- Trả lại Lesson 14 (Unit 1) và Lesson 15 (Unit 2)
UPDATE content.lessons
SET course_id = 5,
    position = 1,
    title_vi = 'Unit 1: Chiến Thuật Trả Lời IELTS Speaking Part 1',
    title_en = 'Unit 1: Strategies for IELTS Speaking Part 1',
    prerequisite_lesson_id = NULL
WHERE id = 14;

UPDATE content.lessons
SET course_id = 5,
    position = 2,
    title_vi = 'Unit 2: Miêu Tả Người & Sự Kiện (Part 2 Cue Card)',
    title_en = 'Unit 2: Describing People & Events (Part 2 Cue Card)',
    prerequisite_lesson_id = 14
WHERE id = 15;

-- 3. Khóa 6: Tiếng Anh Giao Tiếp Thực Chiến Cho Người Đi Làm (Cô Hoàng Mai)
-- Gán Lesson 16 (Unit 1) và Lesson 19 (Unit 2)
UPDATE content.lessons
SET course_id = 6,
    position = 1,
    title_vi = 'Unit 1: Viết Email Thương Mại Chuẩn Phong Cách Chuyên Nghiệp',
    title_en = 'Unit 1: Professional Business Email Writing',
    prerequisite_lesson_id = NULL
WHERE id = 16;

UPDATE content.lessons
SET course_id = 6,
    position = 2,
    title_vi = 'Unit 2: Luyện Phản Xạ AI & Giao Tiếp Công Sở',
    title_en = 'Unit 2: AI Reflex & Workplace Communication Practice',
    prerequisite_lesson_id = 16
WHERE id = 19;

-- 4. Khóa 7: Chinh Phục IELTS Writing Task 2 Nâng Cao (Thầy John)
-- Gán Lesson 17 (Unit 1)
UPDATE content.lessons
SET course_id = 7,
    position = 1,
    title_vi = 'Unit 1: Cấu Trúc Luận Điểm Cho Bài Nghị Luận Xã Hội (Task 2)',
    title_en = 'Unit 1: Essay Structure & Argumentation for Task 2',
    prerequisite_lesson_id = NULL
WHERE id = 17;

-- 5. Khóa 8: Phát Âm Tiếng Anh Mỹ Chuẩn Bản Xứ (Thầy John)
-- Gán Lesson 18 (Unit 1)
UPDATE content.lessons
SET course_id = 8,
    position = 1,
    title_vi = 'Unit 1: Phân Biệt Các Cặp Nguyên Âm Dễ Nhầm Lẫn /iː/ & /ɪ/',
    title_en = 'Unit 1: Distinguishing Vowel Pairs /iː/ & /ɪ/',
    prerequisite_lesson_id = NULL
WHERE id = 18;

-- 6. Chuẩn hóa Khóa 1 (Chương 1: Giao Tiếp Cơ Bản & Đời Sống)
UPDATE content.lessons
SET course_id = 1,
    position = 1,
    title_vi = 'Unit 1: Chào Hỏi & Giới Thiệu Bản Thân',
    title_en = 'Unit 1: Greetings & Self-Introduction',
    prerequisite_lesson_id = NULL
WHERE id = 1;

UPDATE content.lessons
SET course_id = 1,
    position = 2,
    title_vi = 'Unit 2: Gia Đình & Bạn Bè',
    title_en = 'Unit 2: Family & Friends',
    prerequisite_lesson_id = 1
WHERE id = 2;

UPDATE content.lessons
SET course_id = 1,
    position = 3,
    title_vi = 'Unit 3: Mua Sắm & Giá Cả',
    title_en = 'Unit 3: Shopping & Bargaining',
    prerequisite_lesson_id = 2
WHERE id = 3;

UPDATE content.lessons
SET course_id = 1,
    position = 4,
    title_vi = 'Unit 4: Đi Lại & Hỏi Đường',
    title_en = 'Unit 4: Directions & Getting Around',
    prerequisite_lesson_id = 3
WHERE id = 4;

-- 7. Chuẩn hóa Khóa 2 (Chương 2: Tiếng Anh Công Việc & Văn Phòng)
-- Sửa Lesson 22 thành Unit 9 để không trùng số Unit 5
UPDATE content.lessons
SET course_id = 2,
    position = 5,
    title_vi = 'Unit 9: Môi Trường Làm Việc Xanh & Bền Vững',
    title_en = 'Unit 9: Green Workplace & Sustainability',
    prerequisite_lesson_id = 8
WHERE id = 22;

-- 8. Chuẩn hóa Khóa 3 (Chương 3: Du Lịch & Khám Phá Thế Giới)
-- Đánh số nối tiếp từ Unit 10 -> Unit 12
UPDATE content.lessons
SET course_id = 3,
    position = 1,
    title_vi = 'Unit 10: Sân Bay & Thủ Tục Nhập Cảnh',
    title_en = 'Unit 10: Airport & Immigration Procedures',
    prerequisite_lesson_id = 22
WHERE id = 9;

UPDATE content.lessons
SET course_id = 3,
    position = 2,
    title_vi = 'Unit 11: Khách Sạn & Đặt Phòng',
    title_en = 'Unit 11: Hotel Check-in & Reservations',
    prerequisite_lesson_id = 9
WHERE id = 10;

UPDATE content.lessons
SET course_id = 3,
    position = 3,
    title_vi = 'Unit 12: Nhà Hàng & Ẩm Thực',
    title_en = 'Unit 12: Restaurant & Dining Etiquette',
    prerequisite_lesson_id = 10
WHERE id = 11;

-- 9. Chuẩn hóa Khóa 4 (Chương 4: Chinh Phục Kỳ Thi & Học Thuật)
-- Đánh số nối tiếp từ Unit 13 -> Unit 14
UPDATE content.lessons
SET course_id = 4,
    position = 1,
    title_vi = 'Unit 13: Kỹ Năng Tư Duy Phản Biện',
    title_en = 'Unit 13: Critical Thinking in English',
    prerequisite_lesson_id = 11
WHERE id = 12;

UPDATE content.lessons
SET course_id = 4,
    position = 2,
    title_vi = 'Unit 14: Thảo Luận & Tranh Luận Chuyên Sâu',
    title_en = 'Unit 14: Academic Debates & Arguments',
    prerequisite_lesson_id = 12
WHERE id = 13;

-- 10. Cập nhật total_lessons cho các Khóa học
UPDATE content.courses SET total_lessons = 4 WHERE id = 1;
UPDATE content.courses SET total_lessons = 5 WHERE id = 2;
UPDATE content.courses SET total_lessons = 3 WHERE id = 3;
UPDATE content.courses SET total_lessons = 2 WHERE id = 4;
UPDATE content.courses SET total_lessons = 2 WHERE id = 5;
UPDATE content.courses SET total_lessons = 2 WHERE id = 6;
UPDATE content.courses SET total_lessons = 1 WHERE id = 7;
UPDATE content.courses SET total_lessons = 1 WHERE id = 8;


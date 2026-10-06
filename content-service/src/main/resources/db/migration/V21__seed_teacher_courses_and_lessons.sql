-- =====================================================================
-- V21: SEED 4 KHÓA HỌC DÀNH CHO 2 TÀI KHOẢN GIÁO VIÊN
-- Teacher Mai (ID: 2 / teacher.mai@smartenglish.com)
-- Teacher John (ID: 29 / teacher.john@smartenglish.com)
-- =====================================================================

-- 1. Thêm 4 Khóa học (Courses)
INSERT INTO content.courses (
    id, title_vi, title_en, description_vi, course_type, cefr_level_min, cefr_level_max, target_exam, thumbnail_url, total_lessons, estimated_hours, is_premium, created_by, is_published
) VALUES
-- Khóa 1 (Cô Hoàng Mai - ID: 2)
(5, 'Luyện Thi IELTS Speaking Chuyên Sâu 6.5+ (Cô Hoàng Mai)', 'IELTS Speaking Intensive 6.5+ with Teacher Mai', 'Khóa học cung cấp chiến lược trả lời Part 1, 2, 3 mượt mà, bộ từ vựng Collocations ăn điểm và luyện phản xạ tự nhiên.', 'EXAM_PREP', 'B1', 'B2', 'IELTS_7', 'https://images.unsplash.com/photo-1544717305-2782549b5136?w=600&auto=format&fit=crop&q=80', 2, 8.0, TRUE, 2, TRUE),

-- Khóa 2 (Cô Hoàng Mai - ID: 2)
(6, 'Tiếng Anh Giao Tiếp Thực Chiến Cho Người Đi Làm (Cô Hoàng Mai)', 'Business English & Workplace Communication with Teacher Mai', 'Lộ trình rèn luyện kỹ năng viết Email chuyên nghiệp, thuyết trình dự án và đàm phán trong môi trường công sở quốc tế.', 'STRUCTURED', 'A2', 'B1', 'GENERAL', 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=600&auto=format&fit=crop&q=80', 2, 6.5, FALSE, 2, TRUE),

-- Khóa 3 (Thầy John - ID: 29)
(7, 'Chinh Phục IELTS Writing Task 2 Nâng Cao (Thầy John)', 'Mastering IELTS Writing Task 2 Band 7.5+ with Teacher John', 'Phương pháp triển khai luận điểm mạch lạc, tư duy phản biện học thuật và nâng cấp vốn từ vựng học thuật C1/C2.', 'EXAM_PREP', 'B2', 'C1', 'IELTS_7', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=600&auto=format&fit=crop&q=80', 2, 10.0, TRUE, 29, TRUE),

-- Khóa 4 (Thầy John - ID: 29)
(8, 'Phát Âm Tiếng Anh Mỹ Chuẩn Bản Xứ (Thầy John)', 'American Accent Training & Intonation with Teacher John', 'Nắm vững 44 âm IPA, quy tắc nối âm, nuốt âm, ngữ điệu câu và luyện nói phản xạ chuẩn giọng Mỹ.', 'STRUCTURED', 'A1', 'B2', 'GENERAL', 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=600&auto=format&fit=crop&q=80', 2, 5.0, FALSE, 29, TRUE)
ON CONFLICT (id) DO UPDATE SET
    title_vi = EXCLUDED.title_vi,
    title_en = EXCLUDED.title_en,
    description_vi = EXCLUDED.description_vi,
    course_type = EXCLUDED.course_type,
    cefr_level_min = EXCLUDED.cefr_level_min,
    cefr_level_max = EXCLUDED.cefr_level_max,
    target_exam = EXCLUDED.target_exam,
    thumbnail_url = EXCLUDED.thumbnail_url,
    total_lessons = EXCLUDED.total_lessons,
    estimated_hours = EXCLUDED.estimated_hours,
    is_premium = EXCLUDED.is_premium,
    created_by = EXCLUDED.created_by,
    is_published = EXCLUDED.is_published;

SELECT setval('content.courses_id_seq', GREATEST(8, (SELECT COALESCE(MAX(id), 1) FROM content.courses)));

-- 2. Thêm các Bài học (Lessons/Units) đầy đủ 6 block lý thuyết, từ vựng, hội thoại, trắc nghiệm cho 4 khóa học
INSERT INTO content.lessons (
    id, course_id, title_vi, title_en, lesson_type, position, content_blocks, vocab_word_ids, xp_reward, prerequisite_lesson_id, estimated_min, is_free_preview
) VALUES
-- Bài học Khóa 5 (Cô Mai) - Unit 1
(14, 5, 'Unit 1: Chiến Thuật Trả Lời IELTS Speaking Part 1', 'Unit 1: Strategies for IELTS Speaking Part 1', 'VOCABULARY', 1,
'[
  {"type": "theory", "title": "Công thức A-R-E-A trong Speaking", "content": "Nguyên tắc A-R-E-A: Answer (Trả lời trực tiếp) - Reason (Lý do) - Example (Ví dụ thực tế) - Alternative (Mở rộng góc nhìn). Áp dụng công thức này sẽ giúp câu trả lời tự nhiên và đạt độ trôi chảy tối ưu."},
  {"type": "vocabulary", "items": [
    {"word": "spontaneous", "ipa": "/spɑːnˈteɪ.ni.əs/", "meaningVi": "Tự nhiên, tự phát, không gượng gạo", "exampleEn": "Try to sound spontaneous rather than reciting a memorized answer."},
    {"word": "fluency", "ipa": "/ˈfluː.ən.si/", "meaningVi": "Sự trôi chảy, lưu loát", "exampleEn": "Speaking fluency is one of the four main marking criteria."},
    {"word": "elaborate", "ipa": "/iˈlæb.ə.reɪt/", "meaningVi": "Mở rộng, giải thích chi tiết", "exampleEn": "You should elaborate on your answers with personal anecdotes."}
  ]},
  {"type": "dialogue", "title": "Examiner and Candidate Interaction", "lines": [
    {"speaker": "Examiner", "text": "Do you enjoy cooking in your free time?", "translation": "Bạn có thích nấu ăn vào thời gian rảnh không?"},
    {"speaker": "Candidate", "text": "To be completely honest, I am passionate about experimenting with traditional Vietnamese recipes whenever I have downtime.", "translation": "Thành thật mà nói, tôi cực kỳ đam mê thử nghiệm các công thức nấu ăn truyền thống Việt Nam mỗi khi có thời gian rảnh."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "What does the letter E stand for in the A-R-E-A technique?", "options": ["A. Emotion", "B. Example", "C. Evaluation", "D. Emphasis"], "correctAnswer": "B", "explanation": "Chữ E đại diện cho Example (Đưa ra ví dụ minh họa)."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 35, NULL, 15, TRUE),

-- Bài học Khóa 5 (Cô Mai) - Unit 2
(15, 5, 'Unit 2: Miêu Tả Người & Sự Kiện (Part 2 Cue Card)', 'Unit 2: Describing People & Events (Part 2)', 'VOCABULARY', 2,
'[
  {"type": "theory", "title": "Kỹ thuật lập dàn ý trong 1 phút chuẩn bị", "content": "Tận dụng 1 phút chuẩn bị để ghi chép 4 từ khóa cốt lõi: Who (Là ai), When/Where (Ở đâu/Khi nào), What (Họ làm gì), và Why (Tại sao họ để lại ấn tượng sâu sắc)."},
  {"type": "vocabulary", "items": [
    {"word": "inspirational", "ipa": "/ˌɪn.spəˈreɪ.ʃən.əl/", "meaningVi": "Truyền cảm hứng, đầy động lực", "exampleEn": "My high school teacher was an inspirational figure in my life."},
    {"word": "charismatic", "ipa": "/ˌkær.ɪzˈmæt̬.ɪk/", "meaningVi": "Có sức hút, lôi cuốn", "exampleEn": "He possesses a charismatic personality that commands attention."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "How long do you have to prepare before speaking in IELTS Part 2?", "options": ["A. 30 seconds", "B. 1 minute", "C. 2 minutes", "D. 3 minutes"], "correctAnswer": "B", "explanation": "Thí sinh có đúng 1 phút để chuẩn bị và ghi chú trước khi nói."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 40, 14, 20, FALSE),

-- Bài học Khóa 6 (Cô Mai) - Unit 1
(16, 6, 'Unit 1: Viết Email Thương Mại Chuẩn Phong Cách Chuyên Nghiệp', 'Unit 1: Professional Business Email Writing', 'VOCABULARY', 1,
'[
  {"type": "theory", "title": "Cấu trúc Email công việc chuẩn quốc tế", "content": "1. Salutation (Chào hỏi lịch sự) -> 2. Purpose of writing (Mục đích viết thư ngắn gọn) -> 3. Action items / Details (Nội dung chi tiết) -> 4. Call to action / Next steps (Thời hạn & yêu cầu phản hồi) -> 5. Professional sign-off."},
  {"type": "vocabulary", "items": [
    {"word": "inquiry", "ipa": "/ɪnˈkwaɪ.ri/", "meaningVi": "Thắc mắc, yêu cầu cung cấp thông tin", "exampleEn": "I am writing in response to your recent inquiry regarding our services."},
    {"word": "follow-up", "ipa": "/ˈfɑː.loʊ.ʌp/", "meaningVi": "Hành động theo dõi, tiếp tục xử lý", "exampleEn": "I would like to follow up on our discussion yesterday."}
  ]},
  {"type": "dialogue", "title": "Colleague Discussion", "lines": [
    {"speaker": "Mai", "text": "Could you please review the quarterly report before sending it to the client?", "translation": "Bạn có thể vui lòng xem lại báo cáo quý trước khi gửi cho khách hàng được không?"},
    {"speaker": "David", "text": "Certainly, I will examine the figures and reply by this afternoon.", "translation": "Chắc chắn rồi, tôi sẽ đối soát các con số và phản hồi trước chiều nay."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "Which sign-off is best suited for formal external business emails?", "options": ["A. Cheers", "B. Sincerely / Best regards", "C. See ya", "D. Later"], "correctAnswer": "B", "explanation": "Sincerely hoặc Best regards là lời chào kết trang trọng và chuẩn mực nhất."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 30, NULL, 15, TRUE),

-- Bài học Khóa 7 (Thầy John) - Unit 1
(17, 7, 'Unit 1: Cấu Trúc Luận Điểm Cho Bài Nghị Luận Xã Hội (Task 2)', 'Unit 1: Essay Structure & Argumentation for Task 2', 'VOCABULARY', 1,
'[
  {"type": "theory", "title": "Bố cục bài viết 4 đoạn (4-paragraph essay)", "content": "1. Introduction (Mở bài: Paraphrase đề bài + Thesis Statement đưa ra lập trường rõ ràng).\n2. Body 1 (Thân bài 1: Luận điểm thứ nhất + dẫn chứng thực tế).\n3. Body 2 (Thân bài 2: Luận điểm phản biện hoặc góc nhìn bổ sung).\n4. Conclusion (Kết luận: Tóm tắt quan điểm không đưa thông tin mới)."},
  {"type": "vocabulary", "items": [
    {"word": "substantiate", "ipa": "/səbˈstæn.ʃi.eɪt/", "meaningVi": "Chứng minh, đưa ra dẫn chứng xác thực", "exampleEn": "Always provide statistical evidence to substantiate your claims."},
    {"word": "counter-argument", "ipa": "/ˈkaʊn.t̬ɚˌɑːrɡ.jə.mənt/", "meaningVi": "Luận điểm phản bác", "exampleEn": "Addressing a counter-argument demonstrates critical thinking."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "Where should your thesis statement be placed in an IELTS Task 2 essay?", "options": ["A. Only in the conclusion", "B. In the introduction paragraph", "C. In the title", "D. It is optional"], "correctAnswer": "B", "explanation": "Thesis statement phải luôn nằm ở đoạn mở bài (Introduction) để giám khảo thấy rõ lập trường của bạn."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 45, NULL, 20, TRUE),

-- Bài học Khóa 8 (Thầy John) - Unit 1
(18, 8, 'Unit 1: Phân Biệt Các Cặp Nguyên Âm Dễ Nhầm Lẫn /iː/ & /ɪ/', 'Unit 1: Distinguishing /iː/ vs /ɪ/ in American English', 'VOCABULARY', 1,
'[
  {"type": "theory", "title": "Khẩu hình và độ dài của nguyên âm", "content": "Âm /iː/ (Long E) là âm căng môi kéo sang hai bên như đang cười nhẹ (sheep, seat). Âm /ɪ/ (Short I) là âm lỏng cơ miệng, mở tự nhiên hơn và phát âm dứt khoát (ship, sit)."},
  {"type": "vocabulary", "items": [
    {"word": "sheep", "ipa": "/ʃiːp/", "meaningVi": "Con cừu (Nguyên âm dài /iː/)", "exampleEn": "The sheep are grazing peacefully on the hill."},
    {"word": "ship", "ipa": "/ʃɪp/", "meaningVi": "Con tàu thủy (Nguyên âm ngắn /ɪ/)", "exampleEn": "The cargo ship docked at the harbor at midnight."}
  ]},
  {"type": "dialogue", "title": "Pronunciation Practice", "lines": [
    {"speaker": "John", "text": "Listen carefully: did I say \"leave\" or \"live\"?", "translation": "Lắng nghe kỹ nhé: tôi vừa nói \"leave\" hay \"live\"?"},
    {"speaker": "Student", "text": "You said \"leave\" with a long tense vowel!", "translation": "Thầy vừa nói \"leave\" với nguyên âm dài và căng môi!"}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "Which word contains the long vowel /iː/?", "options": ["A. Bin", "B. Bean", "C. Bit", "D. Fit"], "correctAnswer": "B", "explanation": "Bean phát âm là /biːn/ với nguyên âm /iː/ dài."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 30, NULL, 15, TRUE)
ON CONFLICT (id) DO UPDATE SET
    title_vi = EXCLUDED.title_vi,
    title_en = EXCLUDED.title_en,
    lesson_type = EXCLUDED.lesson_type,
    position = EXCLUDED.position,
    content_blocks = EXCLUDED.content_blocks,
    estimated_min = EXCLUDED.estimated_min,
    is_free_preview = EXCLUDED.is_free_preview;

SELECT setval('content.lessons_id_seq', GREATEST(18, (SELECT COALESCE(MAX(id), 1) FROM content.lessons)));

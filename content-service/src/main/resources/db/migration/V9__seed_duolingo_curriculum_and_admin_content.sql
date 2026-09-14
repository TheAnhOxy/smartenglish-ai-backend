-- =====================================================================
-- MIGRATION V5: SEED CÂY CHƯƠNG TRÌNH HỌC LEO THÁP DUOLINGO & ADMIN CONTENT
-- =====================================================================

-- 1. Cập nhật hoặc thêm 4 Chương lớn (Courses)
INSERT INTO content.courses (
    id, title_vi, title_en, description_vi, course_type, cefr_level_min, cefr_level_max, target_exam, thumbnail_url, total_lessons, estimated_hours, is_premium, created_by, is_published
) VALUES
(1, 'Chương 1: Giao Tiếp Cơ Bản & Đời Sống', 'Chapter 1: Daily Communication & Life', 'Lộ trình nền tảng giúp bạn tự tin chào hỏi, giới thiệu bản thân và giao tiếp trong các tình huống thường ngày.', 'STRUCTURED', 'A1', 'A2', 'GENERAL', 'https://images.unsplash.com/photo-1517486808906-6ca8b3f04846', 4, 6.0, FALSE, 1, TRUE),
(2, 'Chương 2: Tiếng Anh Công Việc & Văn Phòng', 'Chapter 2: Workplace & Business English', 'Nâng cao kỹ năng làm việc trong môi trường quốc tế, phỏng vấn, viết email và đàm phán.', 'STRUCTURED', 'B1', 'B2', 'TOEIC_750', 'https://images.unsplash.com/photo-1497215728101-856f4ea42174', 4, 8.0, FALSE, 1, TRUE),
(3, 'Chương 3: Du Lịch & Khám Phá Thế Giới', 'Chapter 3: Travel & Global Exploration', 'Tự tin xách ba lô đi khắp thế giới với vốn từ vựng sân bay, khách sạn, nhà hàng và giải quyết sự cố.', 'STRUCTURED', 'A2', 'B2', 'GENERAL', 'https://images.unsplash.com/photo-1488646953014-85cb44e25828', 3, 5.0, FALSE, 1, TRUE),
(4, 'Chương 4: Chinh Phục Kỳ Thi & Học Thuật', 'Chapter 4: Academic & Exam Mastery', 'Luyện tư duy phản biện, tranh luận chuyên sâu và cấu trúc câu phức tạp cho mục tiêu IELTS 7.0+.', 'EXAM_PREP', 'B2', 'C1', 'IELTS_7', 'https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8', 2, 6.0, TRUE, 1, TRUE)
ON CONFLICT (id) DO UPDATE SET
    title_vi = EXCLUDED.title_vi,
    title_en = EXCLUDED.title_en,
    description_vi = EXCLUDED.description_vi,
    course_type = EXCLUDED.course_type,
    cefr_level_min = EXCLUDED.cefr_level_min,
    cefr_level_max = EXCLUDED.cefr_level_max,
    total_lessons = EXCLUDED.total_lessons,
    estimated_hours = EXCLUDED.estimated_hours,
    is_premium = EXCLUDED.is_premium,
    is_published = EXCLUDED.is_published;

SELECT setval('content.courses_id_seq', GREATEST(4, (SELECT COALESCE(MAX(id), 1) FROM content.courses)));

-- 2. Cập nhật hoặc thêm 13 Bài học (Lessons/Units) theo đúng thứ tự leo tháp
INSERT INTO content.lessons (
    id, course_id, title_vi, title_en, lesson_type, position, content_blocks, vocab_word_ids, xp_reward, prerequisite_lesson_id, estimated_min, is_free_preview
) VALUES
-- Chương 1: Unit 1 -> Unit 4
(1, 1, 'Unit 1: Chào Hỏi & Giới Thiệu Bản Thân', 'Unit 1: Greetings & Self-Introduction', 'VOCABULARY', 1, 
'[
  {"type": "theory", "title": "Đại từ nhân xưng & Động từ To Be", "content": "Để tự giới thiệu, dùng cấu trúc: I am [Name], I am from [Country], I work as a [Job]."},
  {"type": "vocabulary", "items": [
    {"word": "introduce", "ipa": "/ˌɪn.trəˈduːs/", "meaningVi": "Giới thiệu", "exampleEn": "Allow me to introduce myself, my name is Alex."},
    {"word": "pleasure", "ipa": "/ˈpleʒ.ər/", "meaningVi": "Niềm vinh hạnh, niềm vui", "exampleEn": "It is a pleasure to meet you."},
    {"word": "colleague", "ipa": "/ˈkɑː.liːɡ/", "meaningVi": "Đồng nghiệp", "exampleEn": "She is my colleague from the Marketing team."}
  ]},
  {"type": "dialogue", "title": "First Meeting", "lines": [
    {"speaker": "A", "text": "Hello! Nice to meet you. My name is Alex.", "translation": "Xin chào! Rất vui được gặp bạn. Tôi tên là Alex."},
    {"speaker": "B", "text": "Hi Alex! Pleased to meet you. I am Sarah from HR.", "translation": "Chào Alex! Rất hân hạnh. Tôi là Sarah từ phòng nhân sự."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "What is the standard response to \"Pleased to meet you\"?", "options": ["A. You too! Nice to meet you.", "B. I am fine, thank you.", "C. Goodbye!", "D. Yes, I do."], "correctAnswer": "A", "explanation": "Đáp lại lời chào gặp mặt là You too / Nice to meet you too."}
  ]}
]'::jsonb, ARRAY[1]::bigint[], 30, NULL, 10, TRUE),

(2, 1, 'Unit 2: Gia Đình & Bạn Bè', 'Unit 2: Family & Friends', 'VOCABULARY', 2,
'[
  {"type": "theory", "title": "Từ vựng về mối quan hệ thân thiết", "content": "Mô tả mối quan hệ gia đình và tình bạn trong tiếng Anh hàng ngày."},
  {"type": "vocabulary", "items": [
    {"word": "sibling", "ipa": "/ˈsɪb.lɪŋ/", "meaningVi": "Anh chị em ruột", "exampleEn": "I have two siblings, one brother and one sister."},
    {"word": "relative", "ipa": "/ˈrel.ə.tɪv/", "meaningVi": "Họ hàng, người thân", "exampleEn": "All our relatives gathered for the family reunion."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "Choose the word meaning anh chị em ruột:", "options": ["A. Sibling", "B. Parent", "C. Cousin", "D. Nephew"], "correctAnswer": "A", "explanation": "Sibling có nghĩa là anh chị em ruột."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 30, 1, 12, TRUE),

(3, 1, 'Unit 3: Mua Sắm & Giá Cả', 'Unit 3: Shopping & Bargaining', 'MIXED', 3,
'[
  {"type": "theory", "title": "Hỏi giá và thanh toán", "content": "Các mẫu câu: How much does this cost? Can I pay by card? Is there a discount?"},
  {"type": "vocabulary", "items": [
    {"word": "receipt", "ipa": "/rɪˈsiːt/", "meaningVi": "Hóa đơn, biên lai", "exampleEn": "Keep your receipt in case you want to exchange the item."},
    {"word": "discount", "ipa": "/ˈdɪs.kaʊnt/", "meaningVi": "Giảm giá", "exampleEn": "Can you offer any discount on bulk purchases?"}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "Which sentence is used to ask for price?", "options": ["A. How much is this?", "B. Where is this?", "C. Who made this?", "D. What time is it?"], "correctAnswer": "A", "explanation": "How much is this? dùng để hỏi giá tiền."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 30, 2, 12, TRUE),

(4, 1, 'Unit 4: Đi Lại & Hỏi Đường', 'Unit 4: Directions & Getting Around', 'MIXED', 4,
'[
  {"type": "theory", "title": "Chỉ đường & Giới từ nơi chốn", "content": "Turn left, Turn right, Go straight ahead, Opposite to, Next to."},
  {"type": "vocabulary", "items": [
    {"word": "intersection", "ipa": "/ˌɪn.tərˈsek.ʃən/", "meaningVi": "Ngã tư, giao lộ", "exampleEn": "Turn left at the next intersection."},
    {"word": "pedestrian", "ipa": "/pəˈdes.tri.ən/", "meaningVi": "Người đi bộ", "exampleEn": "Watch out for pedestrians on the zebra crossing."}
  ]},
  {"type": "quiz", "questions": [
    {"id": 1, "question": "\"Go straight ahead\" có nghĩa là gì?", "options": ["A. Đi thẳng về phía trước", "B. Rẽ trái ngay", "C. Rẽ phải", "D. Dừng lại"], "correctAnswer": "A", "explanation": "Go straight ahead nghĩa là đi thẳng."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 35, 3, 15, TRUE),

-- Chương 2: Unit 5 -> Unit 8 (Unit 7 & 8 là Premium)
(5, 2, 'Unit 5: Phỏng Vấn & CV', 'Unit 5: Job Interview & Resume', 'MIXED', 1,
'[
  {"type": "theory", "title": "Trả lời phỏng vấn theo phương pháp STAR", "content": "Situation - Task - Action - Result giúp trả lời câu hỏi hành vi ấn tượng."},
  {"type": "vocabulary", "items": [
    {"word": "strengths", "ipa": "/streŋkθs/", "meaningVi": "Điểm mạnh, ưu thế", "exampleEn": "One of my key strengths is problem solving."},
    {"word": "experience", "ipa": "/ɪkˈspɪr.i.əns/", "meaningVi": "Kinh nghiệm làm việc", "exampleEn": "I have 3 years of experience in software development."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 40, 4, 15, TRUE),

(6, 2, 'Unit 6: Họp & Thuyết Trình', 'Unit 6: Meetings & Presentations', 'MIXED', 2,
'[
  {"type": "theory", "title": "Bắt đầu và điều phối cuộc họp", "content": "Mẫu câu: Let''s get down to business. I would like to hand over to..."},
  {"type": "vocabulary", "items": [
    {"word": "agenda", "ipa": "/əˈdʒen.də/", "meaningVi": "Nội dung, chương trình cuộc họp", "exampleEn": "Let us review today''s meeting agenda."},
    {"word": "minutes", "ipa": "/ˈmɪn.ɪts/", "meaningVi": "Biên bản cuộc họp", "exampleEn": "Who is responsible for taking the meeting minutes?"}
  ]}
]'::jsonb, ARRAY[]::bigint[], 40, 5, 15, TRUE),

(7, 2, 'Unit 7: Soạn Thảo Email Chuyên Nghiệp', 'Unit 7: Professional Email Writing', 'WRITING', 3,
'[
  {"type": "theory", "title": "Văn phong thư từ thương mại (Formal & Semi-formal)", "content": "Cách viết Dear Mr./Ms., I am writing to inquire about..., Best regards."},
  {"type": "vocabulary", "items": [
    {"word": "inquire", "ipa": "/ɪnˈkwaɪr/", "meaningVi": "Hỏi thông tin, tìm hiểu", "exampleEn": "I am writing to inquire about your product pricing."},
    {"word": "attachment", "ipa": "/əˈtætʃ.mənt/", "meaningVi": "Tệp đính kèm", "exampleEn": "Please find the requested file in the attachment."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 45, 6, 18, FALSE),

(8, 2, 'Unit 8: Đàm Phán & Hợp Đồng', 'Unit 8: Negotiation & Contracts', 'MIXED', 4,
'[
  {"type": "theory", "title": "Kỹ thuật đàm phán Win-Win", "content": "Đưa ra đề xuất: We propose that... We are willing to compromise on..."},
  {"type": "vocabulary", "items": [
    {"word": "negotiate", "ipa": "/nəˈɡoʊ.ʃi.eɪt/", "meaningVi": "Đàm phán, thương lượng", "exampleEn": "Both parties are ready to negotiate terms."},
    {"word": "clause", "ipa": "/klɔːz/", "meaningVi": "Điều khoản trong hợp đồng", "exampleEn": "Review clause 4 regarding payment deadlines."}
  ]}
]'::jsonb, ARRAY[3]::bigint[], 50, 7, 20, FALSE),

-- Chương 3: Unit 9 -> Unit 11
(9, 3, 'Unit 9: Sân Bay & Thủ Tục Nhập Cảnh', 'Unit 9: Airport & Immigration Procedures', 'LISTENING', 1,
'[
  {"type": "theory", "title": "Thủ tục check-in và qua cửa an ninh", "content": "Boarding pass, Gate number, Baggage drop, Customs declaration."},
  {"type": "vocabulary", "items": [
    {"word": "itinerary", "ipa": "/aɪˈtɪn.ə.rer.i/", "meaningVi": "Lịch trình chuyến đi", "exampleEn": "Please show your flight itinerary to the agent."},
    {"word": "boarding", "ipa": "/ˈbɔːr.dɪŋ/", "meaningVi": "Lên máy bay", "exampleEn": "Boarding will start 30 minutes before departure."}
  ]}
]'::jsonb, ARRAY[1]::bigint[], 40, 8, 15, TRUE),

(10, 3, 'Unit 10: Khách Sạn & Đặt Phòng', 'Unit 10: Hotel Check-in & Reservations', 'VOCABULARY', 2,
'[
  {"type": "theory", "title": "Yêu cầu tiện ích khách sạn", "content": "I have a reservation under the name..., Is breakfast included?"},
  {"type": "vocabulary", "items": [
    {"word": "reservation", "ipa": "/ˌrez.ərˈveɪ.ʃən/", "meaningVi": "Đặt chỗ trước", "exampleEn": "I would like to confirm my reservation for two nights."},
    {"word": "amenities", "ipa": "/əˈmen.ə.t̬iz/", "meaningVi": "Tiện nghi khách sạn", "exampleEn": "The hotel amenities include a gym and a rooftop pool."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 40, 9, 15, TRUE),

(11, 3, 'Unit 11: Nhà Hàng & Ẩm Thực', 'Unit 11: Restaurant & Dining Etiquette', 'MIXED', 3,
'[
  {"type": "theory", "title": "Gọi món và tip văn minh", "content": "Could we have the menu please? What do you recommend? Check, please!"},
  {"type": "vocabulary", "items": [
    {"word": "appetizer", "ipa": "/ˈæp.ə.taɪ.zər/", "meaningVi": "Món khai vị", "exampleEn": "We will start with soup as an appetizer."},
    {"word": "beverage", "ipa": "/ˈbev.ɚ.ɪdʒ/", "meaningVi": "Đồ uống", "exampleEn": "Hot and cold beverages are available at the bar."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 40, 10, 15, TRUE),

-- Chương 4: Unit 12 -> Unit 13
(12, 4, 'Unit 12: Kỹ Năng Tư Duy Phản Biện', 'Unit 12: Critical Thinking in English', 'READING', 1,
'[
  {"type": "theory", "title": "Phân tích lập luận và ngụy biện logic", "content": "Identify premise, evidence, assumption and conclusion in academic texts."},
  {"type": "vocabulary", "items": [
    {"word": "evidence", "ipa": "/ˈev.ə.dəns/", "meaningVi": "Bằng chứng, dẫn chứng", "exampleEn": "There is compelling evidence supporting this hypothesis."},
    {"word": "validity", "ipa": "/vəˈlɪd.ə.t̬i/", "meaningVi": "Tính hợp lệ, giá trị", "exampleEn": "Researchers questioned the validity of the study results."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 50, 11, 20, FALSE),

(13, 4, 'Unit 13: Thảo Luận & Tranh Luận Chuyên Sâu', 'Unit 13: Academic Debates & Arguments', 'SPEAKING', 2,
'[
  {"type": "theory", "title": "Bảo vệ quan điểm và phản biện lịch sự", "content": "I see your point, however... While that may be true, one must consider..."},
  {"type": "vocabulary", "items": [
    {"word": "perspective", "ipa": "/pərˈspek.tɪv/", "meaningVi": "Góc nhìn, quan điểm", "exampleEn": "From an economic perspective, this policy is beneficial."},
    {"word": "rebuttal", "ipa": "/rɪˈbʌt̬.əl/", "meaningVi": "Sự bác bỏ, lời phản biện", "exampleEn": "She delivered a sharp rebuttal against the opponent''s claim."}
  ]}
]'::jsonb, ARRAY[]::bigint[], 50, 12, 20, FALSE)
ON CONFLICT (id) DO UPDATE SET
    course_id = EXCLUDED.course_id,
    title_vi = EXCLUDED.title_vi,
    title_en = EXCLUDED.title_en,
    lesson_type = EXCLUDED.lesson_type,
    position = EXCLUDED.position,
    content_blocks = EXCLUDED.content_blocks,
    vocab_word_ids = EXCLUDED.vocab_word_ids,
    xp_reward = EXCLUDED.xp_reward,
    prerequisite_lesson_id = EXCLUDED.prerequisite_lesson_id,
    estimated_min = EXCLUDED.estimated_min,
    is_free_preview = EXCLUDED.is_free_preview;

SELECT setval('content.lessons_id_seq', GREATEST(13, (SELECT COALESCE(MAX(id), 1) FROM content.lessons)));

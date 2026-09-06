-- =====================================================================
-- SEED DATA: CONTENT SERVICE (schema: content)
-- ID kiểu BIGINT (Long)
-- =====================================================================

-- 1. Bảng content.topics
INSERT INTO content.topics (
    id, slug, name_vi, name_en, icon_emoji, color_hex, sort_order, is_active, parent_id, difficulty_level, image_url, word_count
) VALUES
(1, 'travel', 'Du lịch & Di chuyển', 'Travel & Transport', '✈️', '#4A90E2', 1, TRUE, NULL, 'A2', 'https://images.unsplash.com/photo-1488646953014-85cb44e25828', 25),
(2, 'technology', 'Công nghệ & AI', 'Technology & AI', '💻', '#7ED321', 2, TRUE, NULL, 'B2', 'https://images.unsplash.com/photo-1518770660439-4636190af475', 30),
(3, 'business', 'Kinh doanh & Tài chính', 'Business & Finance', '💼', '#F5A623', 3, TRUE, NULL, 'B2', 'https://images.unsplash.com/photo-1460925895917-afdab827c52f', 20)
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.topics_id_seq', (SELECT MAX(id) FROM content.topics));

-- 2. Bảng content.words
INSERT INTO content.words (
    id, word, ipa_us, ipa_uk, audio_us_url, audio_uk_url, part_of_speech, cefr_level, frequency_rank, image_url, topic_id, is_system, is_approved, syllables, phoneme_list, difficulty_score, is_irregular_verb, verb_forms, plural_form, register, tags
) VALUES
(1, 'itinerary', '/aɪˈtɪn.ə.rer.i/', '/aɪˈtɪn.ər.ər.i/', 'https://audio.smartenglish.com/us/itinerary.mp3', 'https://audio.smartenglish.com/uk/itinerary.mp3', 'NOUN', 'B2', 3200, 'https://images.unsplash.com/photo-1499856871958-5b9627545d1a', 1, TRUE, TRUE, 'i-tin-er-ar-y', ARRAY['aɪ', 'tɪn', 'ər', 'ɛr', 'i'], 2.50, FALSE, NULL, 'itineraries', 'formal', ARRAY['travel', 'planning']),
(2, 'algorithm', '/ˈæl.ɡə.rɪ.ðəm/', '/ˈæl.ɡə.rɪ.ðəm/', 'https://audio.smartenglish.com/us/algorithm.mp3', 'https://audio.smartenglish.com/uk/algorithm.mp3', 'NOUN', 'C1', 1500, 'https://images.unsplash.com/photo-1555949963-ff9fe0c870eb', 2, TRUE, TRUE, 'al-go-rithm', ARRAY['æl', 'ɡə', 'rɪ', 'ðəm'], 3.80, FALSE, NULL, 'algorithms', 'formal', ARRAY['tech', 'ai']),
(3, 'negotiate', '/nəˈɡoʊ.ʃi.eɪt/', '/nəˈɡəʊ.ʃi.eɪt/', 'https://audio.smartenglish.com/us/negotiate.mp3', 'https://audio.smartenglish.com/uk/negotiate.mp3', 'VERB', 'B2', 2100, 'https://images.unsplash.com/photo-1573496359142-b8d87734a5a2', 3, TRUE, TRUE, 'ne-go-ti-ate', ARRAY['nə', 'ɡoʊ', 'ʃi', 'eɪt'], 2.90, FALSE, '{"past": "negotiated", "participle": "negotiated"}'::jsonb, NULL, 'business', ARRAY['business', 'communication'])
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.words_id_seq', (SELECT MAX(id) FROM content.words));

-- 3. Bảng content.word_meanings
INSERT INTO content.word_meanings (
    id, word_id, meaning_vi, meaning_en, usage_note, sort_order, part_of_speech, domain, example_vi
) VALUES
(1, 1, 'Lịch trình chuyến đi, kế hoạch hành trình', 'A detailed plan or route of a journey.', 'Thường dùng trong bối cảnh du lịch hoặc công tác.', 1, 'NOUN', 'travel', 'Chúng tôi đã lập một lịch trình chi tiết cho chuyến đi Đà Nẵng.'),
(2, 2, 'Thuật toán', 'A process or set of rules to be followed in calculations or problem-solving operations.', 'Dùng trong khoa học máy tính và toán học.', 1, 'NOUN', 'technology', 'Thuật toán tìm kiếm này giúp tối ưu hóa thời gian.'),
(3, 3, 'Đàm phán, thương lượng', 'Obtain or bring about by discussion.', 'Dùng phổ biến trong giao dịch thương mại.', 1, 'VERB', 'business', 'Hai công ty đang đàm phán hợp đồng mới.')
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.word_meanings_id_seq', (SELECT MAX(id) FROM content.word_meanings));

-- 4. Bảng content.word_examples
INSERT INTO content.word_examples (
    id, word_id, sentence_en, sentence_vi, difficulty, cefr_level, source, audio_url, meaning_id, grammar_highlight, is_featured
) VALUES
(1, 1, 'We must strictly follow the official travel itinerary.', 'Chúng ta phải tuân thủ nghiêm ngặt lịch trình du lịch chính thức.', 'medium', 'B2', 'SYSTEM', 'https://audio.smartenglish.com/examples/ex1.mp3', 1, '{"highlight": "follow the official travel itinerary"}'::jsonb, TRUE),
(2, 2, 'The recommendation algorithm processes millions of user requests daily.', 'Thuật toán gợi ý xử lý hàng triệu yêu cầu của người dùng mỗi ngày.', 'hard', 'C1', 'SYSTEM', 'https://audio.smartenglish.com/examples/ex2.mp3', 2, '{"highlight": "recommendation algorithm processes"}'::jsonb, TRUE),
(3, 3, 'They successfully negotiated a lower price for the raw materials.', 'Họ đã đàm phán thành công một mức giá thấp hơn cho nguyên liệu thô.', 'medium', 'B2', 'SYSTEM', 'https://audio.smartenglish.com/examples/ex3.mp3', 3, '{"highlight": "successfully negotiated a lower price"}'::jsonb, TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.word_examples_id_seq', (SELECT MAX(id) FROM content.word_examples));

-- 5. Bảng content.phrases
INSERT INTO content.phrases (
    id, phrase_en, phrase_vi, phrase_type, anchor_word_id, cefr_level, example_en, example_vi, is_approved
) VALUES
(1, 'change of itinerary', 'Sự thay đổi lịch trình', 'COLLOCATION', 1, 'B2', 'Due to bad weather, there was a sudden change of itinerary.', 'Do thời tiết xấu, đã có sự thay đổi lịch trình đột ngột.', TRUE),
(2, 'negotiate terms', 'Thương lượng các điều khoản', 'COLLOCATION', 3, 'B2', 'They met to negotiate terms of agreement.', 'Họ đã gặp nhau để thương lượng các điều khoản thỏa thuận.', TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.phrases_id_seq', (SELECT MAX(id) FROM content.phrases));

-- 6. Bảng content.courses
INSERT INTO content.courses (
    id, title_vi, title_en, description_vi, course_type, cefr_level_min, cefr_level_max, target_exam, thumbnail_url, total_lessons, estimated_hours, is_premium, created_by, is_published
) VALUES
(1, 'Tiếng Anh Du Lịch Siêu Cấp', 'Ultimate Travel English', 'Khóa học giúp bạn tự tin làm chủ mọi tình huống khi đi du lịch nước ngoài.', 'STRUCTURED', 'A2', 'B2', 'GENERAL', 'https://images.unsplash.com/photo-1488646953014-85cb44e25828', 12, 15.0, FALSE, 1, TRUE),
(2, 'Tiếng Anh Thương Mại & Đàm Phán', 'Business & Negotiation Masterclass', 'Trang bị kỹ năng giao tiếp kinh doanh chuyên nghiệp và đàm phán quốc tế.', 'EXAM_PREP', 'B1', 'C1', 'TOEIC_800', 'https://images.unsplash.com/photo-1460925895917-afdab827c52f', 20, 30.0, TRUE, 2, TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.courses_id_seq', (SELECT MAX(id) FROM content.courses));

-- 7. Bảng content.lessons
INSERT INTO content.lessons (
    id, course_id, title_vi, title_en, lesson_type, position, content_blocks, vocab_word_ids, xp_reward, prerequisite_lesson_id, estimated_min, is_free_preview
) VALUES
(1, 1, 'Đặt phòng khách sạn & Lập lịch trình', 'Hotel Booking & Planning Itinerary', 'VOCABULARY', 1, '[{"type": "text", "content": "Bài học này hướng dẫn các mẫu câu chuẩn khi đặt phòng và sắp xếp itinerary."}]'::jsonb, ARRAY[1]::bigint[], 50, NULL, 20, TRUE),
(2, 2, 'Kỹ năng đàm phán hợp đồng', 'Contract Negotiation Skills', 'MIXED', 1, '[{"type": "video", "url": "https://video.smartenglish.com/lesson2.mp4"}]'::jsonb, ARRAY[3]::bigint[], 100, NULL, 35, FALSE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('content.lessons_id_seq', (SELECT MAX(id) FROM content.lessons));

-- 8. Bảng content.system_daily_stats
INSERT INTO content.system_daily_stats (
    stat_date, dau, new_registrations, premium_conversions, premium_churns, api_token_usage, mau, avg_session_duration_sec, retention_d1, retention_d7, retention_d30, free_to_premium_rate
) VALUES
('2026-09-05', 1250, 45, 12, 1, 350000, 15800, 1420, 68.50, 42.10, 25.30, 0.0267),
('2026-09-06', 1380, 52, 15, 0, 410000, 16200, 1510, 70.20, 44.50, 26.10, 0.0285)
ON CONFLICT (stat_date) DO NOTHING;

-- 9. Bảng content.feature_usage_stats
INSERT INTO content.feature_usage_stats (
    stat_date, feature_name, unique_users, total_sessions, avg_duration_sec, premium_only_users
) VALUES
('2026-09-06', 'flashcard_srs', 850, 2100, 480, 320),
('2026-09-06', 'ai_speaking', 420, 780, 620, 290)
ON CONFLICT (stat_date, feature_name) DO NOTHING;

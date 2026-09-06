-- =====================================================================
-- SEED DATA: AI PRACTICE SERVICE (schema: ai_practice)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng ai_practice.pronunciation_sessions
INSERT INTO ai_practice.pronunciation_sessions (
    id, user_id, session_type, target_text, target_ipa, audio_url, overall_score, accuracy_score, stress_score, intonation_score, fluency_score, phoneme_errors, error_feedback, reference_audio_url, waveform_data, native_comparison_score, improvement_tips, created_at
) VALUES
(1, 3, 'SENTENCE', 'We must strictly follow the official travel itinerary.', '/wiː mʌst ˈstrɪkt.li ˈfɑː.loʊ ðə əˈfɪʃ.əl ˈtræv.əl aɪˈtɪn.ə.rer.i/', 'https://audio.smartenglish.com/user_audio_1.mp3', 88.50, 90.00, 85.00, 88.00, 91.00, '[{"phoneme": "aɪˈtɪn.ə.rer.i", "user_ipa": "i-tin-e-ra-ri", "error_type": "stress"}]'::jsonb, ARRAY['Bạn phát âm đúng 90% câu, chú ý trọng âm từ itinerary.'], 'https://audio.smartenglish.com/ref_1.mp3', '{"waveform": [0.1, 0.5, 0.9, 0.3]}'::jsonb, 89.00, ARRAY['Nhấn mạnh vào âm tiết thứ 2 của itinerary.'], NOW() - INTERVAL '1 day')
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.pronunciation_sessions_id_seq', (SELECT MAX(id) FROM ai_practice.pronunciation_sessions));

-- 2. Bảng ai_practice.roleplay_scenarios
INSERT INTO ai_practice.roleplay_scenarios (
    id, ai_persona, opening_line, system_prompt, cefr_level, is_premium
) VALUES
(1, 'Lễ tân khách sạn (Mr. David)', 'Good afternoon, welcome to Grand Hotel! How can I assist you today?', 'You are a polite hotel receptionist. Help the user check-in.', 'B1', FALSE),
(2, 'Nhà tuyển dụng (Ms. Sarah)', 'Hello, thank you for coming to this interview. Could you introduce yourself?', 'You are a professional HR interviewer.', 'B2', TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.roleplay_scenarios_id_seq', (SELECT MAX(id) FROM ai_practice.roleplay_scenarios));

-- 3. Bảng ai_practice.roleplay_sessions
INSERT INTO ai_practice.roleplay_sessions (
    id, scenario_id, user_id, turn_count, user_turn_count, overall_score, grammar_errors, vocab_suggestions, conversation_goal, vocabulary_used, completion_rate, difficulty_rating
) VALUES
(1, 1, 3, 10, 5, 92.00, 1, 2, 'Hoàn tất thủ tục nhận phòng khách sạn', ARRAY[1]::bigint[], 100.00, 3)
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.roleplay_sessions_id_seq', (SELECT MAX(id) FROM ai_practice.roleplay_sessions));

-- 4. Bảng ai_practice.scans
INSERT INTO ai_practice.scans (
    id, user_id, source, scan_status, ai_provider, detected_count, scene_description, location_context, created_at
) VALUES
(1, 3, 'CAMERA', 'COMPLETED', 'openai_vision', 3, 'Bàn làm việc với máy tính laptop, sổ tay và tách cà phê.', 'Office Desk', NOW() - INTERVAL '3 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.scans_id_seq', (SELECT MAX(id) FROM ai_practice.scans));

-- 5. Bảng ai_practice.detected_objects
INSERT INTO ai_practice.detected_objects (
    id, scan_id, word_id, confidence, bounding_box, generated_examples
) VALUES
(1, 1, 2, 0.985, '{"x": 100, "y": 150, "w": 400, "h": 300}'::jsonb, '[{"en": "A laptop running a complex algorithm."}]'::jsonb)
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.detected_objects_id_seq', (SELECT MAX(id) FROM ai_practice.detected_objects));

-- 6. Bảng ai_practice.nfc_tags
INSERT INTO ai_practice.nfc_tags (
    id, user_id, nfc_uid, word_id, label, tap_count, last_tapped_at, location_hint, deck_id
) VALUES
(1, 3, 'NFC_TAG_LAPTOP_001', 2, 'Thẻ dán Laptop công ty', 12, NOW() - INTERVAL '2 hours', 'Bàn làm việc', 1)
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.nfc_tags_id_seq', (SELECT MAX(id) FROM ai_practice.nfc_tags));

-- 7. Bảng ai_practice.smart_mirror_sessions
INSERT INTO ai_practice.smart_mirror_sessions (
    id, user_id, mirror_device_id, session_type, words_displayed, voice_score, started_at, ended_at
) VALUES
(1, 3, 'MIRROR_PI_001', 'MORNING_REVIEW', ARRAY[1, 2]::bigint[], 86.00, NOW() - INTERVAL '6 hours', NOW() - INTERVAL '5 hours 50 minutes')
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.smart_mirror_sessions_id_seq', (SELECT MAX(id) FROM ai_practice.smart_mirror_sessions));

-- 8. Bảng ai_practice.submissions
INSERT INTO ai_practice.submissions (
    id, user_id, original_text, word_count, submission_type, lexical_score, grammar_score, overall_score, spelling_errors, grammar_errors, vocab_errors, analysis_id, rewritten_text, title, topic_prompt, target_band, is_draft, feedback_session_id, created_at
) VALUES
(1, 3, 'In my opinion, technology play an important role in modern education.', 12, 'PARAGRAPH', 7.0, 6.5, 6.5, 0, 1, 0, '66d98124981249812498124a', 'In my view, technology plays a pivotal role in modern education.', 'Vai trò của Công nghệ', 'Discuss the importance of technology in education', 7.0, FALSE, NULL, NOW() - INTERVAL '12 hours')
ON CONFLICT (id) DO NOTHING;

SELECT setval('ai_practice.submissions_id_seq', (SELECT MAX(id) FROM ai_practice.submissions));

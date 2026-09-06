-- =====================================================================
-- SEED DATA: LEARNING SERVICE (schema: learning)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 1 (admin), 2 (teacher), 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng learning.user_stats
INSERT INTO learning.user_stats (
    user_id, xp_total, xp_this_week, level, coins, streak_current, streak_longest, streak_freeze_count, league, hearts, gems, total_study_days, longest_session_min
) VALUES
(1, 15000, 1200, 15, 2500, 45, 60, 2, 'DIAMOND', 5, 450, 120, 60),
(2, 8500, 650, 9, 1200, 14, 30, 1, 'GOLD', 5, 200, 65, 45),
(3, 3450, 420, 5, 680, 7, 12, 1, 'SILVER', 5, 120, 25, 35)
ON CONFLICT (user_id) DO NOTHING;

-- 2. Bảng learning.badge_definitions
INSERT INTO learning.badge_definitions (
    id, slug, name_vi, description_vi, category, condition_type, condition_value, rarity, xp_reward, series_id
) VALUES
(1, 'streak_7', 'Thói Quen Vàng (7 Ngày)', 'Học liên tục 7 ngày không ngắt quãng.', 'STREAK', 'STREAK_DAYS', 7, 'COMMON', 100, 1),
(2, 'vocab_100', 'Bậc Thầy Từ Vựng (100 từ)', 'Học thuộc 100 từ vựng.', 'VOCAB', 'WORDS_MASTERED', 100, 'RARE', 250, 2),
(3, 'quiz_perfect', 'Điểm 10 Tuyệt Đối', 'Đạt điểm tối đa trong 5 bài Quiz.', 'QUIZ', 'PERFECT_QUIZZES', 5, 'EPIC', 500, 3)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.badge_definitions_id_seq', (SELECT MAX(id) FROM learning.badge_definitions));

-- 3. Bảng learning.user_badges
INSERT INTO learning.user_badges (user_id, badge_id, earned_at, is_featured) VALUES
(3, 1, NOW() - INTERVAL '2 days', TRUE),
(3, 2, NOW() - INTERVAL '5 days', FALSE)
ON CONFLICT (user_id, badge_id) DO NOTHING;

-- 4. Bảng learning.decks
INSERT INTO learning.decks (
    id, user_id, name, description, source, is_public, card_count, shared_code, cloned_from, target_exam, study_mode, created_at
) VALUES
(1, 3, 'Từ vựng Chuyên ngành Công nghệ', 'Sổ tay các từ vựng AI & phần mềm hay gặp', 'MANUAL', TRUE, 15, 'DECK_TECH01', NULL, 'TOEIC_800', 'srs', NOW() - INTERVAL '10 days'),
(2, 3, 'Từ vựng Du lịch & Khách sạn', 'Lưu lại từ vựng quét được từ bài học du lịch', 'SYSTEM_TOPIC', FALSE, 10, 'DECK_TRAV02', NULL, 'GENERAL', 'srs', NOW() - INTERVAL '5 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.decks_id_seq', (SELECT MAX(id) FROM learning.decks));

-- 5. Bảng learning.deck_cards
INSERT INTO learning.deck_cards (
    id, deck_id, word_id, custom_front, custom_back, user_note, position, is_suspended, tags, image_override_url
) VALUES
(1, 1, 2, NULL, NULL, 'Cần nhớ cách phát âm trọng âm thứ nhất', 1, FALSE, ARRAY['tech', 'ai'], NULL),
(2, 2, 1, NULL, NULL, 'Dùng khi đi sân bay hoặc đặt phòng', 1, FALSE, ARRAY['travel'], NULL)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.deck_cards_id_seq', (SELECT MAX(id) FROM learning.deck_cards));

-- 6. Bảng learning.srs_states
INSERT INTO learning.srs_states (
    id, user_id, deck_card_id, interval_days, repetitions, ease_factor, due_date, srs_stage, correct_count, incorrect_count, lapses, learned_at, mastered_at
) VALUES
(1, 3, 1, 3, 2, 2.50, CURRENT_DATE + INTERVAL '1 day', 'LEARNING', 3, 0, 0, NOW() - INTERVAL '3 days', NULL),
(2, 3, 2, 7, 4, 2.60, CURRENT_DATE + INTERVAL '5 days', 'REVIEW', 5, 1, 0, NOW() - INTERVAL '8 days', NULL)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.srs_states_id_seq', (SELECT MAX(id) FROM learning.srs_states));

-- 7. Bảng learning.review_logs
INSERT INTO learning.review_logs (
    id, srs_state_id, rating, response_time_ms, prev_interval, new_interval, session_id, study_mode, created_at
) VALUES
(1, 1, 3, 1800, 1, 3, 101, 'srs', NOW() - INTERVAL '1 day'),
(2, 2, 2, 2500, 3, 7, 102, 'srs', NOW() - INTERVAL '2 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.review_logs_id_seq', (SELECT MAX(id) FROM learning.review_logs));

-- 8. Bảng learning.daily_plans
INSERT INTO learning.daily_plans (
    id, user_id, plan_date, flashcard_target, quiz_target, flashcard_done, quiz_done, xp_earned, plan_status, ai_notes, weak_skill_focus, estimated_time_min
) VALUES
(1, 3, CURRENT_DATE, 20, 2, 15, 1, 60, 'PARTIAL', 'Hôm nay bạn cần hoàn thành nốt 5 thẻ SRS từ vựng travel.', ARRAY['Vocabulary', 'Listening'], 25)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.daily_plans_id_seq', (SELECT MAX(id) FROM learning.daily_plans));

-- 9. Bảng learning.quizzes
INSERT INTO learning.quizzes (
    id, quiz_type, user_id, ai_generated, is_template, passing_score, tags, max_attempts, created_at
) VALUES
(1, 'DYNAMIC', 3, TRUE, FALSE, 70.00, ARRAY['travel', 'vocab'], 3, NOW() - INTERVAL '2 days'),
(2, 'MOCK_TOEIC', NULL, FALSE, TRUE, 75.00, ARRAY['toeic', 'reading'], 5, NOW() - INTERVAL '30 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.quizzes_id_seq', (SELECT MAX(id) FROM learning.quizzes));

-- 10. Bảng learning.questions
INSERT INTO learning.questions (
    id, quiz_id, question_type, options, correct_answer, explanation_vi, skill_tag, grammar_point, distractor_quality, times_used, correct_rate
) VALUES
(1, 1, 'MULTIPLE_CHOICE', '[{"key": "A", "text": "itinerary"}, {"key": "B", "text": "algorithm"}, {"key": "C", "text": "negotiate"}]'::jsonb, 'A', 'Itinerary có nghĩa là lịch trình chuyến đi.', 'vocabulary', 'Noun Usage', 4, 150, 85.50),
(2, 2, 'FILL_BLANK', '[{"key": "A", "text": "is"}, {"key": "B", "text": "are"}, {"key": "C", "text": "be"}]'::jsonb, 'A', 'Động từ to be số ít đi với chủ ngữ số ít.', 'grammar', 'Subject-Verb Agreement', 5, 320, 78.20)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.questions_id_seq', (SELECT MAX(id) FROM learning.questions));

-- 11. Bảng learning.attempts
INSERT INTO learning.attempts (
    id, quiz_id, user_id, started_at, submitted_at, time_spent_sec, score_pct, correct_count, wrong_count, status, skill_breakdown, percentile
) VALUES
(1, 1, 3, NOW() - INTERVAL '1 hour', NOW() - INTERVAL '50 minutes', 600, 100.00, 1, 0, 'COMPLETED', '{"vocabulary": 100.0}'::jsonb, 95.00)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.attempts_id_seq', (SELECT MAX(id) FROM learning.attempts));

-- 12. Bảng learning.attempt_answers
INSERT INTO learning.attempt_answers (
    id, attempt_id, question_id, user_answer, is_correct, response_time_ms
) VALUES
(1, 1, 1, 'A', TRUE, 4500)
ON CONFLICT (id) DO NOTHING;

SELECT setval('learning.attempt_answers_id_seq', (SELECT MAX(id) FROM learning.attempt_answers));

-- 13. Bảng learning.daily_learning_stats
INSERT INTO learning.daily_learning_stats (
    user_id, stat_date, words_learned, words_reviewed, words_mastered, quizzes_done, quiz_avg_score, speaking_sessions, avg_pronunciation_score, study_minutes, skill_scores, vocab_accuracy, active_features
) VALUES
(3, CURRENT_DATE, 5, 15, 2, 1, 100.00, 2, 88.50, 35, '{"vocab": 90, "speaking": 88}'::jsonb, 92.50, ARRAY['flashcard', 'quiz', 'speaking'])
ON CONFLICT (user_id, stat_date) DO NOTHING;

-- 14. Bảng learning.lesson_progress
INSERT INTO learning.lesson_progress (
    user_id, lesson_id, status, progress_pct, score, started_at, completed_at, xp_earned
) VALUES
(3, 1, 'COMPLETED', 100.00, 95.00, NOW() - INTERVAL '1 day', NOW() - INTERVAL '23 hours', 50)
ON CONFLICT (user_id, lesson_id) DO NOTHING;

-- =====================================================================
-- SEED DATA: NOTIFICATION SERVICE (schema: notification)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng notification.push_tokens
INSERT INTO notification.push_tokens (
    id, user_id, platform, token, is_active, revoked_at, created_at
) VALUES
(1, 3, 'ANDROID', 'fcm_token_mock_android_1234567890abcdef', TRUE, NULL, NOW() - INTERVAL '10 days'),
(2, 3, 'WEB', 'web_push_token_mock_abcdef1234567890', TRUE, NULL, NOW() - INTERVAL '5 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('notification.push_tokens_id_seq', (SELECT MAX(id) FROM notification.push_tokens));

-- 2. Bảng notification.user_settings
INSERT INTO notification.user_settings (
    user_id, study_reminder, preferred_hour, ai_detected_hour, streak_alert, leaderboard_notify, weekly_summary, new_content_notify, achievement_notify, quiet_hours_start, quiet_hours_end
) VALUES
(3, TRUE, 20, 21, TRUE, TRUE, TRUE, TRUE, TRUE, 23, 6)
ON CONFLICT (user_id) DO NOTHING;

-- 3. Bảng notification.templates
INSERT INTO notification.templates (
    id, slug, title_vi, body_vi, title_en, body_en, notification_type, is_active
) VALUES
(1, 'daily_reminder', 'Đã đến giờ học tiếng Anh!', 'Dành 15 phút ôn tập hôm nay để duy trì streak nhé 🔥', 'Time to practice English!', 'Spend 15 mins reviewing today to keep your streak! 🔥', 'REMINDER', TRUE),
(2, 'streak_warning', 'Cảnh báo mất Streak!', 'Bạn sắp đánh mất chuỗi học tập 7 ngày. Học ngay kẻo trễ!', 'Streak Warning!', 'You are about to lose your 7-day streak. Learn now!', 'STREAK', TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('notification.templates_id_seq', (SELECT MAX(id) FROM notification.templates));

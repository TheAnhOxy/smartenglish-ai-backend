-- =====================================================================
-- MIGRATION V6: CLEAN EMOJIS FROM TEMPLATES, NOTIFICATIONS & LOGS
-- =====================================================================

UPDATE notification.templates
SET title_vi = 'Biên lai thanh toán thành công gói {{planName}}',
    title_en = 'Payment receipt for {{planName}}'
WHERE slug = 'payment_receipt';

UPDATE notification.templates
SET title_vi = 'Chúc mừng! Hồ sơ Giảng viên của bạn đã được phê duyệt',
    title_en = 'Congratulations! Your Teacher profile has been approved'
WHERE slug = 'teacher_approved';

UPDATE notification.templates
SET title_vi = 'Chào mừng bạn đến với SmartEnglish!',
    title_en = 'Welcome to SmartEnglish!'
WHERE slug = 'auth_welcome';

UPDATE notification.templates
SET title_vi = 'Cảnh báo nguy cơ mất chuỗi Streak {{streakDays}} ngày!',
    title_en = 'Streak Warning: {{streakDays}} Days at risk!'
WHERE slug = 'streak_warning';

UPDATE notification.templates
SET title_vi = 'Chúc mừng bạn đã thăng cấp Level {{level}}!',
    title_en = 'Level Up: Congratulations on reaching Level {{level}}!'
WHERE slug = 'level_up';

UPDATE notification.templates
SET title_vi = 'Mục tiêu học tập hôm nay đã hoàn thành!',
    title_en = 'Daily Goal Achieved!'
WHERE slug = 'daily_goal_achieved';

UPDATE notification.templates
SET title_vi = 'Gemini AI đã hoàn thành chấm điểm bài luyện nói/viết',
    title_en = 'AI Evaluation Ready'
WHERE slug = 'ai_evaluation_ready';

UPDATE notification.templates
SET title_vi = 'Luyện nói tiếng Anh 1-1 cùng AI hôm nay nào!',
    title_en = 'Practice speaking English with AI today!'
WHERE slug = 'ai_practice_reminder';

UPDATE notification.templates
SET title_vi = '{{requesterName}} đã gửi lời mời kết bạn',
    title_en = 'Friend request from {{requesterName}}'
WHERE slug = 'friend_request';

UPDATE notification.templates
SET title_vi = '{{friendName}} đã chấp nhận lời mời kết bạn',
    title_en = '{{friendName}} accepted your friend request'
WHERE slug = 'friend_accepted';

UPDATE notification.templates
SET title_vi = 'Tin nhắn mới từ {{senderName}}',
    title_en = 'New message from {{senderName}}'
WHERE slug = 'chat_message';

-- Clean existing notifications and activity logs with credit card and other emojis
UPDATE notification.notifications
SET title = REPLACE(title, ' 💳', '')
WHERE title LIKE '%💳%';

UPDATE notification.notifications
SET title = REPLACE(title, '💳', '')
WHERE title LIKE '%💳%';

UPDATE notification.user_activity_logs
SET title = REPLACE(title, ' 💳', '')
WHERE title LIKE '%💳%';

UPDATE notification.user_activity_logs
SET title = REPLACE(title, '💳', '')
WHERE title LIKE '%💳%';

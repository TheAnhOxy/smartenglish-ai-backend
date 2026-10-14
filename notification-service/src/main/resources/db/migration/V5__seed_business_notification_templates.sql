-- =====================================================================
-- MIGRATION V5: SEED BUSINESS NOTIFICATION TEMPLATES
-- Supports Auth, Payment, Teacher, Learning, AI, Social domains
-- =====================================================================

ALTER TABLE notification.templates DROP CONSTRAINT IF EXISTS templates_notification_type_check;

INSERT INTO notification.templates (
    slug, title_vi, body_vi, title_en, body_en, notification_type, is_active
) VALUES
-- 1. AUTH
(
    'auth_welcome',
    'Chào mừng bạn đến với SmartEnglish! 🎉',
    'Chào mừng {{fullName}}! Tài khoản của bạn đã sẵn sàng. Hãy bắt đầu hành trình nâng cao trình độ tiếng Anh ngay hôm nay!',
    'Welcome to SmartEnglish! 🎉',
    'Welcome {{fullName}}! Your account is ready. Start your English learning journey today!',
    'AUTH',
    TRUE
),
(
    'auth_otp',
    'Mã xác thực SmartEnglish của bạn: {{otpCode}}',
    'Mã xác thực OTP của bạn là {{otpCode}}. Mã có hiệu lực trong 5 phút. Vui lòng không chia sẻ mã này với bất kỳ ai.',
    'Your SmartEnglish verification code: {{otpCode}}',
    'Your verification OTP code is {{otpCode}}. Valid for 5 minutes. Please do not share this code.',
    'AUTH',
    TRUE
),
(
    'teacher_approved',
    'Chúc mừng! Hồ sơ Giảng viên của bạn đã được phê duyệt ✅',
    'Ban Quản Trị SmartEnglish đã phê duyệt hồ sơ của bạn. Bạn đã được kích hoạt gói Giáo viên Pro và có thể tạo lớp học ngay!',
    'Congratulations! Your Teacher profile has been approved ✅',
    'SmartEnglish Admin has approved your application. Your Teacher Pro plan is now active.',
    'AUTH',
    TRUE
),
(
    'teacher_rejected',
    'Thông báo kết quả xét duyệt hồ sơ Giảng viên',
    'Rất tiếc hồ sơ của bạn chưa đủ điều kiện phê duyệt. Lý do: {{reason}}. Vui lòng kiểm tra và gửi lại bổ sung.',
    'Teacher Application Update',
    'Unfortunately your application was not approved. Reason: {{reason}}.',
    'AUTH',
    TRUE
),

-- 2. PAYMENT
(
    'payment_receipt',
    'Biên lai thanh toán thành công gói {{planName}} 💳',
    'Bạn đã thanh toán thành công {{amount}} VNĐ cho gói {{planName}}. Mã hóa đơn: {{invoiceNo}}. Cảm ơn bạn đã đồng hành!',
    'Payment receipt for {{planName}} 💳',
    'You successfully paid {{amount}} VND for {{planName}}. Invoice No: {{invoiceNo}}.',
    'PAYMENT',
    TRUE
),
(
    'payment_renewal_cancelled',
    'Đã tắt tự động gia hạn gói {{planName}}',
    'Gói {{planName}} của bạn đã tắt gia hạn tự động. Bạn vẫn tiếp tục sử dụng trọn vẹn quyền lợi đến hết ngày {{expiryDate}}.',
    'Auto-renewal cancelled for {{planName}}',
    'Auto-renewal has been disabled. You can continue using your plan until {{expiryDate}}.',
    'PAYMENT',
    TRUE
),

-- 3. TEACHER
(
    'homework_assigned',
    'Bài tập mới: {{assignmentTitle}} (Lớp {{className}})',
    'Giáo viên {{teacherName}} vừa giao bài tập {{assignmentTitle}} cho lớp {{className}}. Hạn nộp: {{dueDate}}.',
    'New Assignment: {{assignmentTitle}} ({{className}})',
    'Teacher {{teacherName}} assigned {{assignmentTitle}} to class {{className}}. Due: {{dueDate}}.',
    'TEACHER',
    TRUE
),
(
    'teacher_feedback',
    'Giáo viên đã nhận xét bài nộp của bạn: {{assignmentTitle}}',
    'Giáo viên {{teacherName}} đã chấm điểm bài tập {{assignmentTitle}}: {{score}}/100. Hãy mở xem chi tiết nhận xét nhé!',
    'Teacher feedback on {{assignmentTitle}}',
    'Teacher {{teacherName}} reviewed your submission: {{score}}/100.',
    'TEACHER',
    TRUE
),

-- 4. LEARNING
(
    'streak_warning',
    'Cảnh báo nguy cơ mất chuỗi Streak {{streakDays}} ngày! 🔥',
    'Chỉ còn vài giờ trước khi chuỗi học tập {{streakDays}} ngày của bạn bị reset! Hãy vào luyện tập 1 bài ngay!',
    'Streak Warning: {{streakDays}} Days at risk! 🔥',
    'Only a few hours left before your {{streakDays}}-day streak resets! Complete a lesson now!',
    'STREAK',
    TRUE
),
(
    'level_up',
    'Chúc mừng bạn đã thăng cấp Level {{level}}! 🏆',
    'Thành tích xuất sắc! Bạn vừa đạt {{xpTotal}} XP và mở khóa Level {{level}}. Tiếp tục giữ vững phong độ nhé!',
    'Level Up: Congratulations on reaching Level {{level}}! 🏆',
    'Awesome work! You reached {{xpTotal}} XP and unlocked Level {{level}}!',
    'ACHIEVEMENT',
    TRUE
),
(
    'daily_goal_achieved',
    'Mục tiêu học tập hôm nay đã hoàn thành! 🎯',
    'Tuyệt vời! Bạn đã tích lũy đủ {{dailyGoalXp}} XP mục tiêu ngày hôm nay. Hãy tự hào về nỗ lực của mình!',
    'Daily Goal Achieved! 🎯',
    'Great job! You achieved your daily goal of {{dailyGoalXp}} XP today.',
    'ACHIEVEMENT',
    TRUE
),

-- 5. AI
(
    'ai_evaluation_ready',
    'Gemini AI đã hoàn thành chấm điểm bài luyện nói/viết 🤖',
    'Bài thực hành chủ đề {{topic}} của bạn đã có kết quả. Điểm tổng quan: {{score}}/100. Bấm vào để xem phân tích chi tiết!',
    'AI Evaluation Ready 🤖',
    'Your practice on {{topic}} has been evaluated. Score: {{score}}/100. Tap to review.',
    'AI',
    TRUE
),
(
    'ai_practice_reminder',
    'Luyện nói tiếng Anh 1-1 cùng AI hôm nay nào! 🎙️',
    'AI Mentor đã chuẩn bị một tình huống giao tiếp thú vị dành riêng cho bạn. Hãy dành 5 phút luyện phản xạ ngay!',
    'Practice speaking English with AI today! 🎙️',
    'Your AI Mentor has prepared a new speaking topic. Take 5 minutes to practice now!',
    'AI',
    TRUE
),

-- 6. SOCIAL
(
    'friend_request',
    '{{requesterName}} đã gửi lời mời kết bạn 🤝',
    '{{requesterName}} muốn kết nối và cùng học tiếng Anh với bạn trên SmartEnglish.',
    'Friend request from {{requesterName}} 🤝',
    '{{requesterName}} sent you a friend request on SmartEnglish.',
    'SOCIAL',
    TRUE
),
(
    'friend_accepted',
    '{{friendName}} đã chấp nhận lời mời kết bạn 💬',
    'Hai bạn đã là bạn bè trên SmartEnglish! Hãy nhắn tin và cùng nhau luyện tập tiếng Anh mỗi ngày nhé.',
    '{{friendName}} accepted your friend request 💬',
    'You and {{friendName}} are now friends on SmartEnglish! Start chatting and learning together.',
    'SOCIAL',
    TRUE
),
(
    'chat_message',
    'Tin nhắn mới từ {{senderName}} 💬',
    '{{senderName}}: {{messagePreview}}',
    'New message from {{senderName}} 💬',
    '{{senderName}}: {{messagePreview}}',
    'SOCIAL',
    TRUE
)
ON CONFLICT (slug) DO UPDATE SET
    title_vi = EXCLUDED.title_vi,
    body_vi = EXCLUDED.body_vi,
    title_en = EXCLUDED.title_en,
    body_en = EXCLUDED.body_en,
    notification_type = EXCLUDED.notification_type,
    is_active = TRUE;

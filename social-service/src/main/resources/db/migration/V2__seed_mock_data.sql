-- =====================================================================
-- SEED DATA: SOCIAL SERVICE (schema: social)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 1 (admin), 2 (teacher John), 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng social.friendships
INSERT INTO social.friendships (user_id, friend_id, status, requested_by, created_at, responded_at) VALUES
(2, 3, 'ACCEPTED', 3, NOW() - INTERVAL '10 days', NOW() - INTERVAL '9 days')
ON CONFLICT (user_id, friend_id) DO NOTHING;

-- 2. Bảng social.user_follows
INSERT INTO social.user_follows (follower_id, followee_id, created_at) VALUES
(3, 2, NOW() - INTERVAL '10 days')
ON CONFLICT (follower_id, followee_id) DO NOTHING;

-- 3. Bảng social.community_posts
INSERT INTO social.community_posts (
    id, user_id, content, image_url, post_type, reference_id, visibility, like_count, comment_count, is_pinned, is_hidden, created_at
) VALUES
(1, 3, 'Hôm nay mình vừa đạt streak 7 ngày trên SmartEnglish AI! Cố gắng luyện thi IELTS 7.0 nào 🔥', 'https://images.unsplash.com/photo-1434030216411-0b793f4b4173', 'ACHIEVEMENT', 1, 'PUBLIC_POST', 12, 2, FALSE, FALSE, NOW() - INTERVAL '2 days'),
(2, 2, 'Chào mừng các bạn học viên đến với khóa học IELTS Intensive! Hãy chuẩn bị tinh thần học tập thật tốt.', NULL, 'GENERAL', NULL, 'PUBLIC_POST', 25, 5, TRUE, FALSE, NOW() - INTERVAL '5 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('social.community_posts_id_seq', (SELECT MAX(id) FROM social.community_posts));

-- 4. Bảng social.post_comments
INSERT INTO social.post_comments (
    id, post_id, user_id, content, parent_comment_id, is_hidden, created_at
) VALUES
(1, 1, 2, 'Chúc mừng Thế Anh nhé! Tiếp tục phát huy.', NULL, FALSE, NOW() - INTERVAL '1 day'),
(2, 1, 3, 'Dạ em cảm ơn thầy John ạ!', 1, FALSE, NOW() - INTERVAL '18 hours')
ON CONFLICT (id) DO NOTHING;

SELECT setval('social.post_comments_id_seq', (SELECT MAX(id) FROM social.post_comments));

-- 5. Bảng social.post_likes
INSERT INTO social.post_likes (post_id, user_id, created_at) VALUES
(1, 2, NOW() - INTERVAL '1 day'),
(2, 3, NOW() - INTERVAL '4 days')
ON CONFLICT (post_id, user_id) DO NOTHING;

-- 6. Bảng social.post_reports
INSERT INTO social.post_reports (
    id, post_id, comment_id, reporter_id, reason, note, status, reviewed_by, reviewed_at, created_at
) VALUES
(1, 1, NULL, 1, 'OTHER', 'Kiểm tra nội dung hình ảnh đính kèm', 'DISMISSED', 1, NOW() - INTERVAL '1 day', NOW() - INTERVAL '2 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('social.post_reports_id_seq', (SELECT MAX(id) FROM social.post_reports));

-- 7. Bảng social.chat_conversations
INSERT INTO social.chat_conversations (
    id, conversation_type, name, avatar_url, created_by, support_status, assigned_staff_id, last_message_id, last_message_preview, last_message_at, is_archived, created_at
) VALUES
(1, 'DIRECT', NULL, NULL, 3, NULL, NULL, NULL, 'Cảm ơn thầy ạ!', NOW() - INTERVAL '2 hours', FALSE, NOW() - INTERVAL '5 days'),
(2, 'GROUP', 'Nhóm Học Tập IELTS 7.0+', 'https://images.unsplash.com/photo-1522202176988-66273c2fd55f', 2, NULL, NULL, NULL, 'Chào cả nhóm!', NOW() - INTERVAL '1 day', FALSE, NOW() - INTERVAL '10 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('social.chat_conversations_id_seq', (SELECT MAX(id) FROM social.chat_conversations));

-- 8. Bảng social.chat_participants
INSERT INTO social.chat_participants (
    conversation_id, user_id, participant_role, joined_at, left_at, last_read_message_id, last_read_at, is_muted
) VALUES
(1, 3, 'MEMBER', NOW() - INTERVAL '5 days', NULL, NULL, NOW() - INTERVAL '2 hours', FALSE),
(1, 2, 'MEMBER', NOW() - INTERVAL '5 days', NULL, NULL, NOW() - INTERVAL '2 hours', FALSE),
(2, 2, 'OWNER', NOW() - INTERVAL '10 days', NULL, NULL, NOW() - INTERVAL '1 day', FALSE),
(2, 3, 'MEMBER', NOW() - INTERVAL '10 days', NULL, NULL, NOW() - INTERVAL '1 day', FALSE)
ON CONFLICT (conversation_id, user_id) DO NOTHING;

-- 9. Bảng social.chat_messages
INSERT INTO social.chat_messages (
    id, conversation_id, sender_id, message_type, content, attachment_url, reply_to_message_id, is_edited, edited_at, is_deleted, deleted_at, created_at
) VALUES
(1, 1, 2, 'TEXT', 'Thầy đã chấm xong bài viết của em rồi nhé.', NULL, NULL, FALSE, NULL, FALSE, NULL, NOW() - INTERVAL '3 hours'),
(2, 1, 3, 'TEXT', 'Cảm ơn thầy ạ!', NULL, 1, FALSE, NULL, FALSE, NULL, NOW() - INTERVAL '2 hours')
ON CONFLICT (id) DO NOTHING;

SELECT setval('social.chat_messages_id_seq', (SELECT MAX(id) FROM social.chat_messages));

-- Update last_message_id for chat_conversations
UPDATE social.chat_conversations SET last_message_id = 2 WHERE id = 1;

-- 10. Bảng social.chat_message_reads
INSERT INTO social.chat_message_reads (message_id, user_id, read_at) VALUES
(1, 3, NOW() - INTERVAL '2 hours 30 minutes'),
(2, 2, NOW() - INTERVAL '1 hour 50 minutes')
ON CONFLICT (message_id, user_id) DO NOTHING;

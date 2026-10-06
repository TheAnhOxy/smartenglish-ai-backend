-- =====================================================================
-- V3: Enhance social.post_reports for Trust & Safety / Moderation
-- =====================================================================

-- 1. Thêm các cột mở rộng cho bảng social.post_reports
ALTER TABLE social.post_reports
    DROP CONSTRAINT IF EXISTS post_reports_reason_check,
    DROP CONSTRAINT IF EXISTS post_reports_status_check;

-- Drop check constraint post_id or comment_id if exists
DO $$
DECLARE
    chk_name TEXT;
BEGIN
    FOR chk_name IN (
        SELECT conname
        FROM pg_constraint
        WHERE conrelid = 'social.post_reports'::regclass AND contype = 'c'
    ) LOOP
        EXECUTE 'ALTER TABLE social.post_reports DROP CONSTRAINT IF EXISTS ' || quote_ident(chk_name);
    END LOOP;
END $$;

ALTER TABLE social.post_reports
    ADD COLUMN IF NOT EXISTS content_type VARCHAR(30) DEFAULT 'POST',
    ADD COLUMN IF NOT EXISTS reported_user_id BIGINT,
    ADD COLUMN IF NOT EXISTS reported_user_name VARCHAR(150),
    ADD COLUMN IF NOT EXISTS reported_user_handle VARCHAR(100),
    ADD COLUMN IF NOT EXISTS reported_user_avatar TEXT,
    ADD COLUMN IF NOT EXISTS reporter_name VARCHAR(150),
    ADD COLUMN IF NOT EXISTS reporter_avatar TEXT,
    ADD COLUMN IF NOT EXISTS content_preview TEXT,
    ADD COLUMN IF NOT EXISTS severity VARCHAR(20) DEFAULT 'NORMAL',
    ADD COLUMN IF NOT EXISTS action_taken VARCHAR(50),
    ADD COLUMN IF NOT EXISTS resolution_note TEXT;

CREATE INDEX IF NOT EXISTS idx_social_reports_status ON social.post_reports (status);
CREATE INDEX IF NOT EXISTS idx_social_reports_severity ON social.post_reports (severity);
CREATE INDEX IF NOT EXISTS idx_social_reports_reported_user ON social.post_reports (reported_user_id);

-- 2. Seed dữ liệu mẫu đa dạng cho Trang Báo Cáo Vi Phạm (khớp giao diện UI)
INSERT INTO social.post_reports (
    id, post_id, comment_id, content_type, reported_user_id, reported_user_name, reported_user_handle, reported_user_avatar,
    reporter_id, reporter_name, reporter_avatar, reason, note, content_preview, severity, status, action_taken, created_at
) VALUES
(
    101, NULL, 1, 'COMMENT', 4, 'Trần Văn A', 'tran_a',
    'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde',
    3, 'Thế Anh (Học viên)', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Ngôn từ kích động', 'Bình luận chứa từ ngữ thóa mạ xúc phạm người khác và kích động thù địch.',
    'Các bạn học tiếng Anh làm gì cho tốn tiền vô ích, toàn lũ lừa đảo...',
    'CRITICAL', 'PENDING', NULL, NOW() - INTERVAL '10 minutes'
),
(
    102, 1, NULL, 'POST', 5, 'Lê Thị N', 'le_n',
    'https://images.unsplash.com/photo-1494790108377-be9c29b29330',
    2, 'Thầy John Smith', 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d',
    'Spam / Quảng cáo', 'Đăng bài quảng cáo dịch vụ thi hộ TOEIC và bán tài liệu không rõ nguồn gốc.',
    'Nhận bao đỗ TOEIC 800+ cam kết đầu ra, inbox zalo 09xx...',
    'WARNING', 'PENDING', NULL, NOW() - INTERVAL '2 hours'
),
(
    103, NULL, NULL, 'USER_PROFILE', 6, 'Phạm Minh', 'p_minh',
    'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61',
    1, 'Admin SmartEnglish Pro', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Ảnh đại diện không phù hợp', 'Ảnh đại diện phản cảm mang tính bạo lực không phù hợp môi trường giáo dục.',
    '[Ảnh đại diện chứa hình ảnh phản cảm]',
    'NORMAL', 'PENDING', NULL, NOW() - INTERVAL '1 day'
),
(
    104, NULL, 2, 'COMMENT', 7, 'Hoàng Quốc Bảo', 'bao_hq',
    'https://images.unsplash.com/photo-1527980965255-d3b416303d12',
    3, 'Thế Anh (Học viên)', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Spam nội dung', 'Spam copy-paste cùng một bình luận vô nghĩa trên 10 bài viết liên tiếp.',
    'Kiếm 500k/ngày tại nhà chỉ cần gõ captcha, link tại bio...',
    'NORMAL', 'PENDING', NULL, NOW() - INTERVAL '3 days'
),
(
    105, 2, NULL, 'POST', 8, 'Vũ Hoàng Nam', 'nam_vh',
    'https://images.unsplash.com/photo-1500648767791-00dcc994a43e',
    2, 'Thầy John Smith', 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d',
    'Thông tin sai lệch', 'Đăng bài chia sẻ mẹo làm bài thi TOEIC hoàn toàn sai kiến thức ngữ pháp cơ bản.',
    'Cứ thấy câu nào có danh từ là chọn đuôi -ly không cần dịch nghĩa...',
    'WARNING', 'PENDING', NULL, NOW() - INTERVAL '4 days'
),
(
    106, NULL, NULL, 'MESSAGE', 9, 'Nguyễn Thị Hoa', 'hoa_nt',
    'https://images.unsplash.com/photo-1544005313-94ddf0286df2',
    3, 'Thế Anh (Học viên)', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Quấy rối cá nhân', 'Gửi tin nhắn riêng liên tục quấy rối và đe dọa học viên trong nhóm chat học tập.',
    '[Tin nhắn quấy rối riêng tư]',
    'CRITICAL', 'PENDING', NULL, NOW() - INTERVAL '5 days'
),
(
    107, 1, 1, 'COMMENT', 10, 'Đỗ Mạnh Hùng', 'hung_dm',
    'https://images.unsplash.com/photo-1519085360753-af0119f7cbe7',
    1, 'Admin SmartEnglish Pro', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Spam / Quảng cáo', 'Bình luận link cờ bạc tài xỉu.',
    'Link tải game tặng 50k trải nghiệm...',
    'CRITICAL', 'RESOLVED', 'HIDE_CONTENT', NOW() - INTERVAL '6 days'
),
(
    108, 2, NULL, 'POST', 11, 'Trần Thị Mai', 'mai_tt',
    'https://images.unsplash.com/photo-1517841905240-472988babdf9',
    3, 'Thế Anh (Học viên)', 'https://images.unsplash.com/photo-1534528741775-53994a69daeb',
    'Tranh cãi không liên quan', 'Thảo luận lạc đề bài học.',
    'Hôm nay trời mưa buồn quá...',
    'NORMAL', 'DISMISSED', 'DISMISS', NOW() - INTERVAL '7 days'
)
ON CONFLICT (id) DO UPDATE SET
    content_type = EXCLUDED.content_type,
    reported_user_id = EXCLUDED.reported_user_id,
    reported_user_name = EXCLUDED.reported_user_name,
    reported_user_handle = EXCLUDED.reported_user_handle,
    reported_user_avatar = EXCLUDED.reported_user_avatar,
    reporter_name = EXCLUDED.reporter_name,
    reporter_avatar = EXCLUDED.reporter_avatar,
    content_preview = EXCLUDED.content_preview,
    severity = EXCLUDED.severity,
    status = EXCLUDED.status,
    action_taken = EXCLUDED.action_taken;

SELECT setval('social.post_reports_id_seq', (SELECT COALESCE(MAX(id), 1) FROM social.post_reports));

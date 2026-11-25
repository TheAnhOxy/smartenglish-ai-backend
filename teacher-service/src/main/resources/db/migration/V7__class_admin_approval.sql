-- =====================================================================
-- Migration V7: Lớp học của giáo viên phải được quản trị viên duyệt
--   - Lớp mới tạo ở trạng thái PENDING_APPROVAL (học viên chưa vào được), bị từ chối: REJECTED.
--   - Sửa / xoá lớp đã duyệt: lưu thành một thay đổi chờ duyệt (pending_action, pending_change),
--     giáo viên sửa tiếp khi còn chờ thì bản mới ghi đè bản cũ.
-- =====================================================================

ALTER TABLE teacher.classes DROP CONSTRAINT IF EXISTS classes_status_check;
ALTER TABLE teacher.classes
    ADD CONSTRAINT classes_status_check
    CHECK (status IN ('ACTIVE', 'ARCHIVED', 'SCHEDULED', 'PENDING_APPROVAL', 'REJECTED'));

ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS pending_action VARCHAR(20);
ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS pending_change TEXT;
ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS review_note TEXT;
ALTER TABLE teacher.classes ADD COLUMN IF NOT EXISTS pending_since TIMESTAMP WITH TIME ZONE;

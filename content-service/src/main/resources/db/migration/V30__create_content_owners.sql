-- =====================================================================
-- Migration V30: Chủ sở hữu học liệu do giáo viên tạo
-- Ghi lại khi yêu cầu tạo của giáo viên được duyệt (hoặc khi giáo viên lưu nội dung AI).
-- Giáo viên chỉ được sửa / xoá / xuất bản học liệu có trong bảng này với owner_id của mình.
-- =====================================================================

CREATE TABLE IF NOT EXISTS content.content_owners (
    resource_type  VARCHAR(40)  NOT NULL,
    resource_id    VARCHAR(60)  NOT NULL,
    owner_id       BIGINT       NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    PRIMARY KEY (resource_type, resource_id)
);

CREATE INDEX IF NOT EXISTS idx_content_owners_owner ON content.content_owners(owner_id, resource_type);

ALTER TABLE content.content_change_requests ADD COLUMN IF NOT EXISTS result_resource_id VARCHAR(60);

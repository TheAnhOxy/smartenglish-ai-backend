-- =====================================================================
-- Migration V29: Hàng chờ duyệt thay đổi học liệu của giáo viên
-- Mọi thao tác thêm / sửa / xoá / xuất bản học liệu của giáo viên được lưu lại ở đây
-- và chỉ được áp dụng khi quản trị viên duyệt.
-- =====================================================================

CREATE TABLE IF NOT EXISTS content.content_change_requests (
    id                  BIGSERIAL PRIMARY KEY,
    resource_type       VARCHAR(40)  NOT NULL,
    resource_id         VARCHAR(60),
    action              VARCHAR(20)  NOT NULL,
    http_method         VARCHAR(10)  NOT NULL,
    request_path        VARCHAR(300) NOT NULL,
    query_string        VARCHAR(1000),
    content_type        VARCHAR(200),
    payload_base64      TEXT,
    title               VARCHAR(300),
    requested_by        BIGINT       NOT NULL,
    requested_by_email  VARCHAR(200),
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    revision            INT          NOT NULL DEFAULT 1,
    review_note         TEXT,
    reviewed_by         BIGINT,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    reviewed_at         TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS idx_ccr_status ON content.content_change_requests(status, created_at);
CREATE INDEX IF NOT EXISTS idx_ccr_requester ON content.content_change_requests(requested_by, status);
CREATE INDEX IF NOT EXISTS idx_ccr_resource ON content.content_change_requests(resource_type, resource_id, status);

package com.englishsmart.social.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminReportResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private Map<String, Object> reportedUser;
    private Map<String, Object> reporter;
    private String contentType;     // "Bình luận", "Bài viết", "Hồ sơ", "Tin nhắn"
    private String rawContentType;  // POST, COMMENT, USER_PROFILE, MESSAGE
    private String targetId;
    private String reason;          // "Ngôn từ kích động", "Spam / Quảng cáo", etc.
    private String note;
    private String contentPreview;  // Trích dẫn nội dung
    private String severity;        // CRITICAL, WARNING, NORMAL
    private String severityLabel;   // "Nghiêm trọng", "Trung bình", "Thấp"
    private String severityTone;    // "danger", "warning", "neutral"
    private String status;          // "pending", "resolved", "dismissed"
    private String statusLabel;     // "Đang chờ xử lý", "Đã xử lý", "Đã bỏ qua"
    private String actionTaken;     // "HIDE_CONTENT", "WARN_USER", "BAN_USER", "DISMISS"
    private String actionTakenLabel;
    private String timeAgo;         // "10 phút trước", "2 giờ trước", etc.
    private Instant createdAt;
    private Instant reviewedAt;
}

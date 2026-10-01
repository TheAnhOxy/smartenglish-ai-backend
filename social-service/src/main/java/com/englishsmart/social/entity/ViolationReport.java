package com.englishsmart.social.entity;

import com.englishsmart.social.enums.ReportContentType;
import com.englishsmart.social.enums.ReportSeverity;
import com.englishsmart.social.enums.ReportStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "violation_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ViolationReport {

    @Id
    private String id;

    // Đối tượng bị báo cáo (Accused)
    @Indexed
    private Long reportedUserId;
    private String reportedUserName;
    private String reportedUserHandle;
    private String reportedUserAvatar;

    // Người thực hiện báo cáo (Reporter)
    @Indexed
    private Long reporterId;
    private String reporterName;
    private String reporterAvatar;

    // Thông tin nội dung vi phạm
    private String targetId; // ID của post, comment, message hoặc profile
    private ReportContentType contentType; // POST, COMMENT, USER_PROFILE, MESSAGE
    private String contentPreview; // Trích dẫn nội dung vi phạm

    // Lý do & Mức độ
    private String reason; // Ngôn từ kích động, Spam / Quảng cáo, Ảnh đại diện không phù hợp, v.v.
    private String note;   // Mô tả chi tiết
    @Builder.Default
    private ReportSeverity severity = ReportSeverity.NORMAL; // CRITICAL, WARNING, NORMAL

    // Trạng thái & Xử lý
    @Builder.Default
    @Indexed
    private ReportStatus status = ReportStatus.PENDING; // PENDING, RESOLVED, DISMISSED
    private String actionTaken; // HIDE_CONTENT, WARN_USER, BAN_USER, DISMISS
    private String resolutionNote;
    private Long reviewedBy;
    private Instant reviewedAt;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

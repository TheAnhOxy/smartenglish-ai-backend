package com.englishsmart.content.review;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/** Một thay đổi học liệu của giáo viên đang chờ (hoặc đã được) quản trị viên duyệt. */
@Entity
@Table(name = "content_change_requests", schema = "content")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentChangeRequest {

    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";
    /** Bị thay bằng yêu cầu mới hơn (ví dụ: đang chờ sửa thì giáo viên xoá luôn). */
    public static final String SUPERSEDED = "SUPERSEDED";
    public static final String CANCELLED = "CANCELLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resource_type", nullable = false, length = 40)
    private String resourceType;

    @Column(name = "resource_id", length = 60)
    private String resourceId;

    /** CREATE, UPDATE, DELETE, PUBLISH, RESTORE, IMPORT */
    @Column(nullable = false, length = 20)
    private String action;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;

    @Column(name = "request_path", nullable = false, length = 300)
    private String requestPath;

    @Column(name = "query_string", length = 1000)
    private String queryString;

    @Column(name = "content_type", length = 200)
    private String contentType;

    /** Nội dung gốc của request (base64) để áp dụng lại y hệt khi được duyệt. */
    @Column(name = "payload_base64", columnDefinition = "TEXT")
    private String payloadBase64;

    @Column(length = 300)
    private String title;

    @Column(name = "requested_by", nullable = false)
    private Long requestedBy;

    @Column(name = "requested_by_email", length = 200)
    private String requestedByEmail;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = PENDING;

    /** Số lần giáo viên sửa lại yêu cầu khi nó vẫn đang chờ duyệt. */
    @Column(nullable = false)
    @Builder.Default
    private Integer revision = 1;

    @Column(name = "review_note", columnDefinition = "TEXT")
    private String reviewNote;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    /** Id học liệu được tạo ra khi yêu cầu tạo được duyệt. */
    @Column(name = "result_resource_id", length = 60)
    private String resultResourceId;
}

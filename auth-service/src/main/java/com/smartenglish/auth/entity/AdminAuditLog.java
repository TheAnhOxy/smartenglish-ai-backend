package com.smartenglish.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "admin_audit_logs", schema = "auth")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class AdminAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id", nullable = false)
    private User actor; // Quản trị viên/Giáo viên thực hiện hành động

    @Column(nullable = false, length = 50)
    private String action; // Tên hành vi thực hiện

    @Column(length = 30)
    private String targetService; // Tên service chứa dữ liệu bị tác động

    @Column(length = 50)
    private String targetType; // Loại thực thể bị can thiệp

    private Long targetId; // SỬA TẠI ĐÂY: từ UUID đổi thành Long

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> beforeData; // Dữ liệu trước khi chỉnh sửa

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> afterData; // Dữ liệu sau khi chỉnh sửa

    @Column(columnDefinition = "TEXT")
    private String reason; // Lý do hoặc ghi chú giải trình

    @JdbcTypeCode(SqlTypes.INET)
    @Column(columnDefinition = "inet")
    private String ipAddress; // Địa chỉ IP thực hiện thao tác

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm thực hiện thao tác
}
package com.smartenglish.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "system_roles", schema = "auth")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemRole {

    @Id
    @Column(length = 50)
    private String id; // 'admin', 'teacher', 'student', hoặc 'role_...'

    @Column(nullable = false, length = 100)
    private String name; // Tên hiển thị (Quản trị viên, Giáo viên, ...)

    @Column(nullable = false, unique = true, length = 50)
    private String code; // ADMIN, TEACHER, STUDENT, ...

    @Column(columnDefinition = "TEXT")
    private String description; // Mô tả vai trò

    @Column(length = 20)
    @Builder.Default
    private String status = "active"; // 'active', 'inactive'

    @Column(nullable = false)
    @Builder.Default
    private Boolean isSystem = false; // true nếu là vai trò mặc định của hệ thống

    @Column(name = "data_scope", length = 50)
    @Builder.Default
    private String dataScope = "PUBLIC"; // ALL, SELF, CLASS, PUBLIC

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    @Builder.Default
    private Map<String, Boolean> permissions = new HashMap<>(); // Ma trận quyền

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    private OffsetDateTime updatedAt;
}

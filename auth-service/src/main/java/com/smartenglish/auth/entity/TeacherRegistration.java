package com.smartenglish.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "teacher_registrations", schema = "auth")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(name = "identity_card", length = 20)
    private String identityCard;

    @Column(length = 255)
    private String education;

    @Column(name = "certificate_type", length = 255)
    private String certificateType;

    @Column(name = "experience_years")
    private Integer experienceYears;

    @Column(length = 255)
    private String specialty;

    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(name = "proof_files", columnDefinition = "jsonb")
    private String proofFiles;

    @Column(length = 20)
    @Builder.Default
    private String status = "pending"; // 'pending', 'approved', 'rejected'

    @Column(columnDefinition = "TEXT")
    private String note;

    @CreationTimestamp
    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    @Column(name = "reviewed_by")
    private Long reviewedBy;
}

package com.englishsmart.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Entity
@Table(name = "notification_events", schema = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(nullable = false, length = 50)
    private String producer; // AUTH, PAYMENT, TEACHER, LEARNING, AI, SOCIAL, SYSTEM

    @Column(name = "notification_type", nullable = false, length = 50)
    private String notificationType;

    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(name = "template_key", length = 100)
    private String templateKey;

    @Column(name = "template_version")
    @Builder.Default
    private Integer templateVersion = 1;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    private String payload;

    @Column(name = "target_link", length = 255)
    private String targetLink;

    @Column(nullable = false, length = 100)
    private String channels; // Ví dụ: "IN_APP,PUSH,EMAIL"

    @Column(length = 20)
    @Builder.Default
    private String priority = "NORMAL";

    @Column(name = "is_mandatory")
    @Builder.Default
    private Boolean isMandatory = false;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "QUEUED"; // QUEUED, PROCESSING, COMPLETED, FAILED, PARTIAL_FAILED

    @Column(name = "scheduled_at")
    private OffsetDateTime scheduledAt;

    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

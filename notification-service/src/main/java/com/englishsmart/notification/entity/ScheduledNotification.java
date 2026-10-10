package com.englishsmart.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "scheduled_notifications", schema = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduledNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "creator_id", nullable = false)
    private Long creatorId; // ID giáo viên hoặc quản trị viên tạo lịch

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "target_type", nullable = false, length = 30)
    @Builder.Default
    private String targetType = "ALL"; // ALL, CLASS, STUDENT, PERSONAL

    @Column(name = "target_id", length = 100)
    private String targetId; // ID lớp học hoặc ID học viên cụ thể

    @Column(name = "target_label", length = 150)
    private String targetLabel; // Tên nhãn hiển thị: 'Lớp IELTS 6.5', 'Tất cả học viên'

    @Column(name = "scheduled_at", nullable = false)
    private OffsetDateTime scheduledAt; // Ngày giờ kích hoạt gửi thông báo

    @Column(name = "remind_type", nullable = false, length = 30)
    @Builder.Default
    private String remindType = "GENERAL"; // CLASS, EXAM, LESSON, GENERAL

    @Column(name = "repeat_type", nullable = false, length = 20)
    @Builder.Default
    private String repeatType = "NONE"; // NONE, DAILY, WEEKLY

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING"; // PENDING, SENT, CANCELLED

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String channels = "IN_APP"; // IN_APP, EMAIL, PUSH, ALL

    @Column(name = "sent_at")
    private OffsetDateTime sentAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

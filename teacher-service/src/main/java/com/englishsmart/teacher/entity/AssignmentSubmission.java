package com.englishsmart.teacher.entity;

import com.englishsmart.teacher.enums.SubmissionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "assignment_submissions", schema = "teacher", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"assignment_id", "student_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignmentSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bài nộp

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignment_id", nullable = false)
    private Assignment assignment; // Bài tập được nộp

    @Column(nullable = false)
    private Long studentId; // Học viên nộp bài

    private Long referenceResultId; // ID kết quả thực tế bên service nghiệp vụ

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubmissionStatus status; // Trạng thái nộp: not_submitted, submitted, graded, late

    @Column(precision = 5, scale = 2)
    private BigDecimal score; // Điểm số bài làm

    private OffsetDateTime submittedAt; // Thời điểm nộp bài

    private Boolean isLate; // Cờ đánh dấu nộp trễ hạn

    @Column(name = "submission_text", columnDefinition = "TEXT")
    private String submissionText; // Nội dung bài làm học viên gửi lên

    @Column(name = "attachment_url", columnDefinition = "TEXT")
    private String attachmentUrl; // File bài làm học viên đính kèm

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(columnDefinition = "TEXT")
    private String feedbackText; // Nhận xét thủ công từ giáo viên

    private Long gradedBy; // Giáo viên/Trợ giảng chấm bài

    private OffsetDateTime gradedAt; // Thời điểm hoàn thành chấm điểm
}

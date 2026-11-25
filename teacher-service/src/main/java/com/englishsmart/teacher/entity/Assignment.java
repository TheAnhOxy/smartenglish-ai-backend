package com.englishsmart.teacher.entity;

import com.englishsmart.teacher.enums.AssignmentType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "assignments", schema = "teacher")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bài tập giao

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private ClassEntity clazz; // Lớp học nhận bài tập

    @Column(nullable = false)
    private Long teacherId; // Giáo viên trực tiếp giao bài

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AssignmentType assignmentType; // Thể loại bài tập

    private Long referenceId; // ID tham chiếu bài tập bên service tương ứng

    @Column(name = "reference_title", length = 255)
    private String referenceTitle; // Tên bài học / học liệu hệ thống đính kèm

    @Column(name = "attachment_url", columnDefinition = "TEXT")
    private String attachmentUrl; // Đường dẫn file học liệu giáo viên tải lên

    @Column(name = "attachment_name", length = 255)
    private String attachmentName; // Tên file học liệu giáo viên tải lên

    @Column(length = 200)
    private String title; // Tiêu đề bài tập

    @Column(columnDefinition = "TEXT")
    private String instructions; // Hướng dẫn chi tiết cách làm

    private OffsetDateTime dueDate; // Hạn chót nộp bài

    @Column(precision = 5, scale = 2)
    private BigDecimal passingScore; // Điểm số yêu cầu tối thiểu

    private Boolean isGraded; // Cờ đánh dấu có tính điểm vào học bạ

    @Column(name = "allow_retake", nullable = false)
    private Boolean allowRetake; // Giáo viên cho phép học viên làm lại / nộp lại

    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<AssignmentSubmission> submissions;
}

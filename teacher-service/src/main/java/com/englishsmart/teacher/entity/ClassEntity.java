package com.englishsmart.teacher.entity;

import com.englishsmart.teacher.enums.ClassStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "classes", schema = "teacher")
// Lớp trong thùng rác bị ẩn khỏi mọi truy vấn JPA; thùng rác / khôi phục dùng truy vấn SQL riêng
@org.hibernate.annotations.SQLRestriction("deleted_at IS NULL")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính lớp học

    @Column(length = 200)
    private String name; // Tên lớp học

    @Column(columnDefinition = "TEXT")
    private String description; // Mô tả mục tiêu lớp

    @Column(nullable = false)
    private Long teacherId; // Giáo viên chủ nhiệm quản lý lớp

    private Long courseId; // ID khóa học giáo trình liên kết

    @Column(length = 200)
    private String courseTitle; // Tên khóa học giáo trình liên kết

    /** Toàn bộ khóa học gắn với lớp theo thứ tự chọn; phần tử đầu trùng courseId. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "class_courses", schema = "teacher", joinColumns = @JoinColumn(name = "class_id"))
    @OrderColumn(name = "position")
    @Column(name = "course_id", nullable = false)
    @Builder.Default
    private List<Long> linkedCourseIds = new ArrayList<>();

    @Column(length = 10, unique = true)
    private String joinCode; // Mã tham gia lớp học

    private Short maxStudents; // Sĩ số học viên tối đa

    @Column(length = 5)
    private String cefrTarget; // Chuẩn đầu ra CEFR của lớp

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ClassStatus status; // Trạng thái lớp: active, archived...

    private LocalDate startDate; // Ngày bắt đầu lớp

    private LocalDate endDate; // Ngày bế giảng kết thúc

    /** Thay đổi đang chờ duyệt trên lớp đã hoạt động: UPDATE hoặc DELETE. */
    @Column(name = "pending_action", length = 20)
    private String pendingAction;

    /** Nội dung sửa đang chờ duyệt (JSON của ClassUpdateRequest). */
    @Column(name = "pending_change", columnDefinition = "TEXT")
    private String pendingChange;

    /** Lý do quản trị viên từ chối gần nhất. */
    @Column(name = "review_note", columnDefinition = "TEXT")
    private String reviewNote;

    @Column(name = "pending_since")
    private java.time.OffsetDateTime pendingSince;

    /** Thời điểm chuyển vào thùng rác; null = lớp đang dùng. */
    @Column(name = "deleted_at")
    private java.time.OffsetDateTime deletedAt;

    @OneToMany(mappedBy = "clazz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ClassMember> members;

    @OneToMany(mappedBy = "clazz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Assignment> assignments;
}

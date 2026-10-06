package com.englishsmart.teacher.entity;

import com.englishsmart.teacher.enums.ClassStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "classes", schema = "teacher")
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

    @OneToMany(mappedBy = "clazz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ClassMember> members;

    @OneToMany(mappedBy = "clazz", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Assignment> assignments;
}

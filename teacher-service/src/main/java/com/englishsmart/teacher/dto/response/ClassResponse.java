package com.englishsmart.teacher.dto.response;

import com.englishsmart.teacher.enums.ClassStatus;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassResponse {
    private Long id;
    private String name;
    private String description;
    private Long teacherId;
    private String teacherName;
    private Long courseId;
    private String courseTitle;
    private java.util.List<Long> courseIds;
    private String joinCode;
    private Short maxStudents;
    private String cefrTarget;
    private ClassStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private long studentCount;
    private long assignmentCount;
    /** UPDATE / DELETE khi lớp có thay đổi đang chờ quản trị viên duyệt. */
    private String pendingAction;
    /** Nội dung sửa đang chờ duyệt (để quản trị viên so sánh). */
    private java.util.Map<String, Object> requestedChanges;
    private String reviewNote;
    private java.time.OffsetDateTime pendingSince;
    private java.time.OffsetDateTime deletedAt;
    /** true: thao tác vừa gửi chưa được áp dụng, đang chờ quản trị viên duyệt. */
    private boolean pendingReview;
}

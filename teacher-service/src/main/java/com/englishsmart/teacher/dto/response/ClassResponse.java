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
    private String joinCode;
    private Short maxStudents;
    private String cefrTarget;
    private ClassStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private long studentCount;
    private long assignmentCount;
}

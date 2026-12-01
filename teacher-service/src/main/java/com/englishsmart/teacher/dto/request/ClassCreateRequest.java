package com.englishsmart.teacher.dto.request;

import com.englishsmart.teacher.enums.ClassStatus;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassCreateRequest {

    @NotBlank(message = "Tên lớp học không được để trống")
    @Size(max = 200, message = "Tên lớp học không được vượt quá 200 ký tự")
    private String name;

    private String description;

    // Optional in request; populated from JWT subject by ClassController
    private Long teacherId;

    private Long courseId; // ID khóa học liên kết (giáo trình)

    private String courseTitle; // Tên khóa học liên kết (nếu có)

    private java.util.List<Long> courseIds; // Toàn bộ khóa học gắn với lớp (phần tử đầu là khóa chính)

    @Size(max = 10, message = "Mã tham gia không được vượt quá 10 ký tự")
    private String joinCode;

    @Min(value = 1, message = "Sĩ số tối thiểu là 1 học viên")
    @Max(value = 500, message = "Sĩ số tối đa là 500 học viên")
    private Short maxStudents;

    @Pattern(regexp = "^(A1|A2|B1|B2|C1|C2)$", message = "Chuẩn CEFR phải là A1, A2, B1, B2, C1 hoặc C2")
    private String cefrTarget;

    private ClassStatus status;

    private LocalDate startDate;

    private LocalDate endDate;
}

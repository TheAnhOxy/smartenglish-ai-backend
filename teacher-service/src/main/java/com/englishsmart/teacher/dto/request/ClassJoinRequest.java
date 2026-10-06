package com.englishsmart.teacher.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassJoinRequest {

    @NotBlank(message = "Mã lớp học không được để trống")
    private String joinCode;

    @NotNull(message = "ID học viên không được để trống")
    private Long studentId;

    private String studentName;

    private String studentEmail;

    private String studentAvatar;

    private Boolean isPremium;
}

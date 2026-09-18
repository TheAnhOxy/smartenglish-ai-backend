package com.englishsmart.teacher.dto.request;

import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassMemberAddRequest {

    @NotNull(message = "ID thành viên không được để trống")
    private Long userId;

    private ClassMemberRole role;

    private ClassMemberStatus status;
}

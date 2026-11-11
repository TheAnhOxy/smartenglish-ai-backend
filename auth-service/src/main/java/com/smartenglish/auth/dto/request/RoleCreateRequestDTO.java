package com.smartenglish.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleCreateRequestDTO {

    @NotBlank(message = "Tên vai trò không được để trống")
    private String name;

    private String code;

    private String description;

    private String cloneFromRole; // 'teacher', 'student', 'admin', hoặc id của role khác

    private String dataScope;

    private Map<String, Boolean> permissions;
}

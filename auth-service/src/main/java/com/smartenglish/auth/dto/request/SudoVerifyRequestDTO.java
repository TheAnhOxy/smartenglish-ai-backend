package com.smartenglish.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SudoVerifyRequestDTO {

    @NotBlank(message = "Mật khẩu xác thực không được để trống")
    private String password;
}

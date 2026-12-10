package com.smartenglish.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Bước 2 đăng nhập Web Portal: mã phiên xác thực (nhận ở bước 1) + mã OTP gửi qua email. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminOtpVerifyRequestDTO {
    @NotBlank(message = "Thiếu mã phiên xác thực. Vui lòng đăng nhập lại.")
    private String challengeId;

    @NotBlank(message = "Mã OTP không được để trống")
    @Pattern(regexp = "^[0-9]{6}$", message = "Mã OTP phải gồm đúng 6 chữ số")
    private String otpCode;
}

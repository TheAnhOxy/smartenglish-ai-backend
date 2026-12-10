package com.smartenglish.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Gửi lại OTP đăng nhập Web Portal; chỉ dùng được mã phiên đã qua bước kiểm tra mật khẩu. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminOtpResendRequestDTO {
    @NotBlank(message = "Thiếu mã phiên xác thực. Vui lòng đăng nhập lại.")
    private String challengeId;
}

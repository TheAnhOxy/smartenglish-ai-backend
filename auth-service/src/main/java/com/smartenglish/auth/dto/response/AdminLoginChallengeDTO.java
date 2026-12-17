package com.smartenglish.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Kết quả bước 1 đăng nhập Web Portal: mật khẩu đúng, OTP đã gửi qua email.
 * Chưa có token; token chỉ được cấp sau khi OTP đúng.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginChallengeDTO {
    private Boolean requireOtp;
    private String challengeId;
    private String maskedEmail;
    private Long expiresInSec;
    private Long resendAfterSec;
}

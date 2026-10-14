package com.englishsmart.notification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterPushTokenRequest {

    @NotBlank(message = "Expo Push Token không được để trống")
    @Pattern(
            regexp = "^(ExponentPushToken\\[.+\\]|ExpoPushToken\\[.+\\]|[a-zA-Z0-9_\\-]{10,255})$",
            message = "Định dạng push token không hợp lệ (Phải là ExponentPushToken[...] hoặc token hợp lệ)"
    )
    private String token;

    @Pattern(
            regexp = "^(?i)(ANDROID|IOS|WEB)$",
            message = "Device type không hợp lệ (Chỉ chấp nhận: ANDROID, IOS, WEB)"
    )
    private String deviceType;

    @Size(max = 100, message = "Tên thiết bị không được vượt quá 100 ký tự")
    private String deviceName;
}

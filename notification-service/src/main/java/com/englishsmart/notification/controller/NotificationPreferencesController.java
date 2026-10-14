package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.UpdateUserSettingsRequest;
import com.englishsmart.notification.dto.response.ApiResponse;
import com.englishsmart.notification.dto.response.UserSettingsResponse;
import com.englishsmart.notification.security.AuthenticatedUser;
import com.englishsmart.notification.security.JwtIdentityService;
import com.englishsmart.notification.service.NotificationCoreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/notifications/preferences", "/notifications/preferences", "/api/notification/preferences"})
@RequiredArgsConstructor
@Tag(name = "Notification Preferences APIs", description = "Quản lý cài đặt thông báo, kênh nhận, âm thanh, rung và giờ yên tĩnh")
public class NotificationPreferencesController {

    private final NotificationCoreService coreService;
    private final JwtIdentityService jwtIdentityService;

    @GetMapping
    @Operation(summary = "Lấy cài đặt thông báo của người dùng hiện tại")
    public ResponseEntity<ApiResponse> getMyPreferences(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization
    ) {
        AuthenticatedUser user = jwtIdentityService.requireUser(authorization);
        UserSettingsResponse res = coreService.getUserSettings(user.id());

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy cài đặt thông báo thành công")
                .data(res)
                .build());
    }

    @PutMapping
    @Operation(summary = "Cập nhật cài đặt thông báo của người dùng hiện tại")
    public ResponseEntity<ApiResponse> updateMyPreferences(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody UpdateUserSettingsRequest request
    ) {
        AuthenticatedUser user = jwtIdentityService.requireUser(authorization);
        UserSettingsResponse res = coreService.updateUserSettings(user.id(), request);

        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật cài đặt thông báo thành công")
                .data(res)
                .build());
    }
}

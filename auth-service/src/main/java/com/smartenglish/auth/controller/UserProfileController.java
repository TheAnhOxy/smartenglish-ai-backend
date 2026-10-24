package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.ChangePasswordRequestDTO;
import com.smartenglish.auth.dto.request.LearningSettingsDTO;
import com.smartenglish.auth.dto.request.UpdateProfileRequestDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/me")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "User Profile & Settings", description = "APIs quản lý thông tin cá nhân và thiết lập học tập của người dùng")
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final JwtProvider jwtProvider;

    @Operation(summary = "Xem thông tin cá nhân của bản thân")
    @GetMapping
    public ResponseEntity<ApiResponse> getMyProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = jwtProvider.extractUserId(authorization);
        UserProfileResponseDTO profile = userProfileService.getUserProfile(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin cá nhân thành công")
                .data(profile)
                .build());
    }

    @Operation(summary = "Cập nhật thông tin cá nhân (Tên hiển thị, avatar, SĐT, tiểu sử...)")
    @PutMapping
    public ResponseEntity<ApiResponse> updateMyProfile(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody UpdateProfileRequestDTO request
    ) {
        Long userId = jwtProvider.extractUserId(authorization);
        UserProfileResponseDTO updated = userProfileService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thông tin cá nhân thành công")
                .data(updated)
                .build());
    }

    @Operation(summary = "Đổi mật khẩu tài khoản")
    @RequestMapping(value = {"/password", "/change-password"}, method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<ApiResponse> changePassword(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ChangePasswordRequestDTO request
    ) {
        Long userId = jwtProvider.extractUserId(authorization);
        userProfileService.changePassword(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đổi mật khẩu thành công")
                .build());
    }

    @Operation(summary = "Xem thiết lập học tập cá nhân (Trình độ CEFR, mục tiêu XP, giọng đọc TTS...)")
    @GetMapping("/learning-settings")
    public ResponseEntity<ApiResponse> getLearningSettings(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        Long userId = jwtProvider.extractUserId(authorization);
        LearningSettingsDTO settings = userProfileService.getLearningSettings(userId);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thiết lập học tập thành công")
                .data(settings)
                .build());
    }

    @Operation(summary = "Cập nhật thiết lập học tập cá nhân")
    @PutMapping("/learning-settings")
    public ResponseEntity<ApiResponse> updateLearningSettings(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody LearningSettingsDTO request
    ) {
        Long userId = jwtProvider.extractUserId(authorization);
        LearningSettingsDTO updated = userProfileService.updateLearningSettings(userId, request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cập nhật thiết lập học tập thành công")
                .data(updated)
                .build());
    }
}

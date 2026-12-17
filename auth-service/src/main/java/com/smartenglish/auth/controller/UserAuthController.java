package com.smartenglish.auth.controller;

import com.smartenglish.auth.dto.request.AdminOtpResendRequestDTO;
import com.smartenglish.auth.dto.request.AdminOtpVerifyRequestDTO;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AdminLoginChallengeDTO;
import com.smartenglish.auth.dto.response.ApiResponse;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;
import com.smartenglish.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "User Authentication", description = "APIs đăng ký, đăng nhập, làm mới token và đăng xuất tài khoản học viên")
public class UserAuthController {

    private final AuthService authService;

    @Operation(summary = "Đăng ký tài khoản học viên mới (Gửi mã OTP xác thực email)")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse> register(@Valid @RequestBody RegisterRequestDTO request) {
        var response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Đăng ký tài khoản thành công. Mã OTP xác thực 6 số đã được gửi tới email của bạn.")
                .data(response)
                .build());
    }

    @Operation(summary = "Xác thực mã OTP email để kích hoạt tài khoản và đăng nhập")
    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse> verifyOtp(@Valid @RequestBody com.smartenglish.auth.dto.request.VerifyOtpRequestDTO request) {
        AuthTokenResponseDTO response = authService.verifyOtp(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xác thực tài khoản thành công! Chào mừng bạn đến với SmartEnglish.")
                .data(response)
                .build());
    }

    @Operation(summary = "Gửi lại mã OTP xác thực email")
    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse> resendOtp(@Valid @RequestBody com.smartenglish.auth.dto.request.ResendOtpRequestDTO request) {
        authService.resendOtp(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Mã OTP mới đã được gửi lại vào email của bạn.")
                .build());
    }

    @Operation(summary = "Đăng nhập bằng tài khoản Google (Dành cho Học viên Mobile)")
    @PostMapping("/google")
    public ResponseEntity<ApiResponse> googleLogin(@Valid @RequestBody com.smartenglish.auth.dto.request.GoogleLoginRequestDTO request) {
        AuthTokenResponseDTO response = authService.googleLogin(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đăng nhập bằng tài khoản Google thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng ký tài khoản Giáo viên & gửi hồ sơ minh chứng xin duyệt")
    @PostMapping("/register-teacher")
    public ResponseEntity<ApiResponse> registerTeacher(@Valid @RequestBody com.smartenglish.auth.dto.request.TeacherRegistrationRequestDTO request) {
        com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO response = authService.registerTeacher(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.builder()
                .status(HttpStatus.CREATED.value())
                .message("Nộp hồ sơ đăng ký tài khoản Giáo viên thành công. Vui lòng chờ Ban Quản Trị phê duyệt.")
                .data(response)
                .build());
    }

    @Operation(summary = "Tra cứu tiến độ phê duyệt hồ sơ đăng ký giáo viên theo email")
    @GetMapping("/teacher-registration/status")
    public ResponseEntity<ApiResponse> getTeacherRegistrationStatus(@RequestParam String email) {
        com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO response = authService.getTeacherRegistrationStatus(email);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Tra cứu thông tin hồ sơ thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng nhập hệ thống bằng Email/Username & Mật khẩu (Dành cho Mobile / Học viên)")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@Valid @RequestBody LoginRequestDTO request) {
        AuthTokenResponseDTO response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đăng nhập thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng nhập trang Quản trị, bước 1: kiểm tra mật khẩu và gửi OTP qua email (chưa cấp token)")
    @PostMapping("/admin/login")
    public ResponseEntity<ApiResponse> adminLogin(@Valid @RequestBody LoginRequestDTO request) {
        AdminLoginChallengeDTO response = authService.adminLogin(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Mã xác thực đã được gửi tới email của bạn")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng nhập trang Quản trị, bước 2: kiểm tra OTP và cấp token")
    @PostMapping("/admin/login/verify-otp")
    public ResponseEntity<ApiResponse> verifyAdminLoginOtp(@Valid @RequestBody AdminOtpVerifyRequestDTO request) {
        AuthTokenResponseDTO response = authService.verifyAdminLoginOtp(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đăng nhập trang quản trị thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng nhập trang Quản trị: gửi lại OTP cho phiên xác thực đang chờ")
    @PostMapping("/admin/login/resend-otp")
    public ResponseEntity<ApiResponse> resendAdminLoginOtp(@Valid @RequestBody AdminOtpResendRequestDTO request) {
        AdminLoginChallengeDTO response = authService.resendAdminLoginOtp(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Mã xác thực mới đã được gửi tới email của bạn")
                .data(response)
                .build());
    }

    @Operation(summary = "Lấy thông tin tài khoản hiện tại từ Access Token (Bearer Token)")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse> getCurrentUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        var profile = authService.getCurrentUser(authHeader);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Lấy thông tin tài khoản thành công")
                .data(profile)
                .build());
    }


    @Operation(summary = "Làm mới Access Token khi hết hạn bằng Refresh Token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse> refreshToken(@Valid @RequestBody RefreshTokenRequestDTO request) {
        AuthTokenResponseDTO response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Cấp mới token thành công")
                .data(response)
                .build());
    }

    @Operation(summary = "Đăng xuất tài khoản (Vô hiệu hóa Refresh Token)")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse> logout(@RequestBody(required = false) RefreshTokenRequestDTO request) {
        if (request != null && request.getRefreshToken() != null) {
            authService.logout(request.getRefreshToken());
        }
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Đăng xuất thành công")
                .build());
    }

    @Operation(summary = "Xác thực phiên bảo mật Sudo Mode (15 phút) cho các thao tác quản trị nhạy cảm")
    @PostMapping("/verify-sudo")
    public ResponseEntity<ApiResponse> verifySudo(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @Valid @RequestBody com.smartenglish.auth.dto.request.SudoVerifyRequestDTO request
    ) {
        var response = authService.verifySudoPassword(authHeader, request.getPassword());
        return ResponseEntity.ok(ApiResponse.builder()
                .status(HttpStatus.OK.value())
                .message("Xác thực phiên bảo mật Sudo Mode thành công")
                .data(response)
                .build());
    }
}

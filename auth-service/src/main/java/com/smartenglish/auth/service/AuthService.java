package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.AdminOtpResendRequestDTO;
import com.smartenglish.auth.dto.request.AdminOtpVerifyRequestDTO;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AdminLoginChallengeDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;

import com.smartenglish.auth.dto.request.GoogleLoginRequestDTO;
import com.smartenglish.auth.dto.request.ResendOtpRequestDTO;
import com.smartenglish.auth.dto.request.VerifyOtpRequestDTO;
import com.smartenglish.auth.dto.response.RegisterResponseDTO;
import com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO;
import com.smartenglish.auth.dto.response.UserProfileResponseDTO;

public interface AuthService {

    RegisterResponseDTO register(RegisterRequestDTO request);

    AuthTokenResponseDTO verifyOtp(VerifyOtpRequestDTO request);

    void resendOtp(ResendOtpRequestDTO request);

    AuthTokenResponseDTO googleLogin(GoogleLoginRequestDTO request);

    AuthTokenResponseDTO login(LoginRequestDTO request);

    AdminLoginChallengeDTO adminLogin(LoginRequestDTO request);

    AuthTokenResponseDTO verifyAdminLoginOtp(AdminOtpVerifyRequestDTO request);

    AdminLoginChallengeDTO resendAdminLoginOtp(AdminOtpResendRequestDTO request);

    AuthTokenResponseDTO refreshToken(RefreshTokenRequestDTO request);

    UserProfileResponseDTO getCurrentUser(String authHeader);

    void logout(String refreshToken);

    TeacherRegistrationResponseDTO registerTeacher(com.smartenglish.auth.dto.request.TeacherRegistrationRequestDTO request);

    TeacherRegistrationResponseDTO getTeacherRegistrationStatus(String email);

    com.smartenglish.auth.dto.response.SudoVerifyResponseDTO verifySudoPassword(String authHeader, String password);
}


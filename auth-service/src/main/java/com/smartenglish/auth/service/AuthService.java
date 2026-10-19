package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;

import com.smartenglish.auth.dto.response.UserProfileResponseDTO;

public interface AuthService {

    AuthTokenResponseDTO register(RegisterRequestDTO request);

    AuthTokenResponseDTO login(LoginRequestDTO request);

    AuthTokenResponseDTO adminLogin(LoginRequestDTO request);

    AuthTokenResponseDTO refreshToken(RefreshTokenRequestDTO request);

    UserProfileResponseDTO getCurrentUser(String authHeader);

    void logout(String refreshToken);

    com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO registerTeacher(com.smartenglish.auth.dto.request.TeacherRegistrationRequestDTO request);

    com.smartenglish.auth.dto.response.TeacherRegistrationResponseDTO getTeacherRegistrationStatus(String email);

    com.smartenglish.auth.dto.response.SudoVerifyResponseDTO verifySudoPassword(String authHeader, String password);
}


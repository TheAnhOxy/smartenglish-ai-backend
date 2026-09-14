package com.smartenglish.auth.service;

import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;

public interface AuthService {

    AuthTokenResponseDTO register(RegisterRequestDTO request);

    AuthTokenResponseDTO login(LoginRequestDTO request);

    AuthTokenResponseDTO refreshToken(RefreshTokenRequestDTO request);

    void logout(String refreshToken);
}

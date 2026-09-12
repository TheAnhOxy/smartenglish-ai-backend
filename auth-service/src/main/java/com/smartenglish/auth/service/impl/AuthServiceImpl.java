package com.smartenglish.auth.service.impl;

import com.smartenglish.auth.converter.UserAuthConverter;
import com.smartenglish.auth.dto.request.LoginRequestDTO;
import com.smartenglish.auth.dto.request.RefreshTokenRequestDTO;
import com.smartenglish.auth.dto.request.RegisterRequestDTO;
import com.smartenglish.auth.dto.response.AuthTokenResponseDTO;
import com.smartenglish.auth.entity.RefreshToken;
import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.exception.InvalidDataException;
import com.smartenglish.auth.exception.ResourceNotFoundException;
import com.smartenglish.auth.repository.RefreshTokenRepository;
import com.smartenglish.auth.repository.UserRepository;
import com.smartenglish.auth.security.JwtProvider;
import com.smartenglish.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserAuthConverter userAuthConverter;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Override
    @Transactional
    public AuthTokenResponseDTO register(RegisterRequestDTO request) {
        log.info("Xử lý đăng ký tài khoản cho email: {}", request.getEmail());
        if (userRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new InvalidDataException("Email đã được sử dụng trong hệ thống");
        }
        if (request.getUsername() != null && !request.getUsername().isBlank() && userRepository.existsByUsername(request.getUsername().trim())) {
            throw new InvalidDataException("Tên người dùng (username) đã được sử dụng");
        }
        if (request.getPhone() != null && !request.getPhone().isBlank() && userRepository.existsByPhone(request.getPhone().trim())) {
            throw new InvalidDataException("Số điện thoại đã được sử dụng trong hệ thống");
        }

        User user = userAuthConverter.toEntity(request);
        user = userRepository.save(user);

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO login(LoginRequestDTO request) {
        log.info("Xử lý đăng nhập cho email/username: {}", request.getEmailOrUsername());
        String input = request.getEmailOrUsername().trim();
        User user = userRepository.findByEmail(input.toLowerCase())
                .orElseGet(() -> userRepository.findByUsername(input)
                        .orElseThrow(() -> new ResourceNotFoundException("Tài khoản hoặc mật khẩu không chính xác")));

        if (!user.getIsActive()) {
            throw new InvalidDataException("Tài khoản đã bị khóa hoặc chưa kích hoạt");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            short failedAttempts = (short) ((user.getFailedLoginAttempts() != null ? user.getFailedLoginAttempts() : 0) + 1);
            user.setFailedLoginAttempts(failedAttempts);
            userRepository.save(user);
            throw new InvalidDataException("Tài khoản hoặc mật khẩu không chính xác");
        }

        user.setFailedLoginAttempts((short) 0);
        user.setLastLoginAt(OffsetDateTime.now());
        userRepository.save(user);

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public AuthTokenResponseDTO refreshToken(RefreshTokenRequestDTO request) {
        log.info("Xử lý cấp mới access token từ refresh token");
        RefreshToken token = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(request.getRefreshToken())
                .orElseThrow(() -> new InvalidDataException("Refresh token không hợp lệ hoặc đã bị thu hồi"));

        if (token.getExpiresAt() != null && token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            token.setRevokedAt(OffsetDateTime.now());
            refreshTokenRepository.save(token);
            throw new InvalidDataException("Refresh token đã hết hạn");
        }

        User user = token.getUser();
        token.setLastUsedAt(OffsetDateTime.now());
        refreshTokenRepository.save(token);

        return buildAuthTokenResponse(user);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(refreshToken).ifPresent(token -> {
                token.setRevokedAt(OffsetDateTime.now());
                refreshTokenRepository.save(token);
            });
        }
    }

    private AuthTokenResponseDTO buildAuthTokenResponse(User user) {
        String accessToken = jwtProvider.generateAccessToken(user);
        String refreshTokenStr = jwtProvider.generateRefreshToken(user);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(refreshTokenStr)
                .expiresAt(OffsetDateTime.now().plusDays(30))
                .createdAt(OffsetDateTime.now())
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthTokenResponseDTO.builder()
                .tokenType("Bearer")
                .accessToken(accessToken)
                .refreshToken(refreshTokenStr)
                .expiresInSec(86400L)
                .user(userAuthConverter.toProfileResponse(user))
                .build();
    }
}

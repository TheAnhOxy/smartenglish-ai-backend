package com.englishsmart.apigateway.security;

import com.englishsmart.apigateway.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtTokenValidator {

    private final JwtProperties jwtProperties;

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public TokenValidationResult validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return TokenValidationResult.failure("MISSING_TOKEN", "Yêu cầu cung cấp token xác thực");
        }

        String rawToken = token.trim();
        if (rawToken.startsWith("Bearer ") || rawToken.startsWith("bearer ")) {
            rawToken = rawToken.substring(7).trim();
        }

        if (rawToken.isEmpty()) {
            return TokenValidationResult.failure("MISSING_TOKEN", "Bearer token không được để trống");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(rawToken)
                    .getPayload();

            String userId = claims.getSubject();
            if (userId == null || userId.isBlank()) {
                Object uidClaim = claims.get("userId");
                if (uidClaim != null) {
                    userId = uidClaim.toString();
                }
            }

            if (userId == null || userId.isBlank()) {
                return TokenValidationResult.failure("INVALID_CLAIMS", "Token thiếu thông tin danh tính người dùng (subject)");
            }

            String role = "STUDENT";
            Object roleClaim = claims.get("role");
            if (roleClaim != null && !roleClaim.toString().isBlank()) {
                role = roleClaim.toString().trim().toUpperCase();
            }

            String email = claims.get("email", String.class);
            String displayName = claims.get("displayName", String.class);
            String plan = claims.get("plan", String.class);
            Object sidClaim = claims.get("sid");

            JwtClaims jwtClaims = JwtClaims.builder()
                    .userId(userId)
                    .role(role)
                    .email(email)
                    .displayName(displayName)
                    .plan(plan != null ? plan : "FREE")
                    .sessionId(sidClaim != null ? sidClaim.toString() : null)
                    .build();

            return TokenValidationResult.success(jwtClaims);

        } catch (ExpiredJwtException e) {
            log.debug("JWT token expired: {}", e.getMessage());
            return TokenValidationResult.failure("EXPIRED_TOKEN", "Token đã hết hạn, vui lòng đăng nhập lại");
        } catch (SecurityException e) {
            log.warn("JWT signature validation failed: {}", e.getMessage());
            return TokenValidationResult.failure("INVALID_SIGNATURE", "Chữ ký token không hợp lệ hoặc đã bị thay đổi");
        } catch (MalformedJwtException e) {
            log.warn("Malformed JWT token: {}", e.getMessage());
            return TokenValidationResult.failure("MALFORMED_TOKEN", "Định dạng token không hợp lệ");
        } catch (UnsupportedJwtException e) {
            log.warn("Unsupported JWT token: {}", e.getMessage());
            return TokenValidationResult.failure("UNSUPPORTED_TOKEN", "Token không được hệ thống hỗ trợ");
        } catch (IllegalArgumentException e) {
            log.warn("Illegal argument during JWT parsing: {}", e.getMessage());
            return TokenValidationResult.failure("INVALID_TOKEN", "Token không hợp lệ");
        } catch (JwtException e) {
            log.warn("JWT parsing error: {}", e.getMessage());
            return TokenValidationResult.failure("INVALID_TOKEN", "Xác thực token thất bại");
        } catch (Exception e) {
            log.error("Unexpected error validating JWT token: {}", e.getMessage());
            return TokenValidationResult.failure("TOKEN_ERROR", "Lỗi xử lý xác thực token");
        }
    }
}

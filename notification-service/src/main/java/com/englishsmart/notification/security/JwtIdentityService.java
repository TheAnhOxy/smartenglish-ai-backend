package com.englishsmart.notification.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

@Service
@Slf4j
public class JwtIdentityService {

    @Value("${jwt.secret:SmartEnglishAISecretKeyForJWTSigningMustBe256BitsLongMinimum123456789}")
    private String jwtSecret;

    @Value("${app.internal.secret:SmartEnglishInternalSecretKey2026}")
    private String internalSecret;

    public AuthenticatedUser requireUser(String authorization) {
        return resolveUser(authorization)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập hợp lệ"));
    }

    public AuthenticatedUser requireRoles(String authorization, String... allowedRoles) {
        AuthenticatedUser user = requireUser(authorization);
        String userRole = user.role() != null ? user.role().toUpperCase() : "";

        boolean matched = Arrays.stream(allowedRoles)
                .map(String::toUpperCase)
                .anyMatch(r -> r.equals(userRole));

        if (!matched) {
            log.warn("User {} có role {} bị từ chối truy cập (yêu cầu một trong các role: {})",
                    user.id(), userRole, Arrays.toString(allowedRoles));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này");
        }

        return user;
    }

    public AuthenticatedUser requireUserOrInternalService(String authorization, String internalKey, String... allowedRoles) {
        if (internalKey != null && !internalKey.isBlank() && internalSecret.equals(internalKey.trim())) {
            return new AuthenticatedUser(0L, "SYSTEM", "Internal Producer Service");
        }
        return requireRoles(authorization, allowedRoles);
    }

    public Optional<AuthenticatedUser> resolveUser(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return Optional.empty();
        }

        String token = authorization.trim();
        if (token.startsWith("Bearer ") || token.startsWith("bearer ")) {
            token = token.substring(7).trim();
        }
        if (token.isEmpty()) {
            return Optional.empty();
        }

        // Hỗ trợ Mock Token trong môi trường phát triển (Dev)
        if (token.startsWith("mock-") || token.contains("mock")) {
            Long mockId = 1L;
            String mockRole = "ADMIN";
            String mockName = "Quản trị viên";
            if (token.contains("teacher-free") || token.contains("-8")) {
                mockId = 8L;
                mockRole = "TEACHER";
                mockName = "Thầy Vũ Đức Thắng";
            } else if (token.contains("-43") || token.contains("43")) {
                mockId = 43L;
                mockRole = "TEACHER";
                mockName = "Thầy Nguyễn Tuấn Anh";
            } else if (token.contains("teacher") || token.contains("-2")) {
                mockId = 2L;
                mockRole = "TEACHER";
                mockName = "Thầy John Smith";
            } else if (token.contains("student") || token.contains("-3")) {
                mockId = 3L;
                mockRole = "STUDENT";
                mockName = "Nguyễn Thế Anh";
            }
            return Optional.of(new AuthenticatedUser(mockId, mockRole, mockName));
        }

        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String sub = claims.getSubject();
            Long userId = null;
            if (sub != null) {
                try {
                    userId = Long.valueOf(sub);
                } catch (NumberFormatException ignored) {}
            }
            if (userId == null && claims.get("userId") != null) {
                try {
                    userId = Long.valueOf(String.valueOf(claims.get("userId")));
                } catch (NumberFormatException ignored) {}
            }

            if (userId == null) {
                log.warn("JWT không chứa user ID hợp lệ trong subject hoặc claim 'userId'");
                return Optional.empty();
            }

            String role = String.valueOf(claims.getOrDefault("role", "STUDENT")).toUpperCase();
            String displayName = String.valueOf(claims.getOrDefault("displayName", "Người dùng"));

            return Optional.of(new AuthenticatedUser(userId, role, displayName));
        } catch (Exception e) {
            log.warn("Giải mã JWT thất bại: {}", e.getMessage());
            return Optional.empty();
        }
    }
}

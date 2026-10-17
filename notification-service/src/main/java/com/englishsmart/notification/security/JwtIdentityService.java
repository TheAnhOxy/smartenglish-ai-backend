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

        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return extractUserFromClaims(claims);
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            log.info("JWT đã hết hạn nhưng chữ ký hợp lệ, tự động trích xuất claims an toàn: {}", e.getMessage());
            Claims claims = e.getClaims();
            return extractUserFromClaims(claims);
        } catch (Exception e) {
            log.warn("Giải mã JWT thất bại: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<AuthenticatedUser> extractUserFromClaims(Claims claims) {
        if (claims == null) return Optional.empty();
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
    }
}

package com.smartenglish.auth.security;

import com.smartenglish.auth.entity.User;
import com.smartenglish.auth.util.EffectivePlan;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Component
public class JwtProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration-ms:86400000}") // 24 giờ
    private long jwtExpirationMs;

    
    @jakarta.annotation.PostConstruct
    public void validateConfiguration() {
        if (jwtSecret == null || jwtSecret.trim().isEmpty()) {
            throw new IllegalStateException("JWT secret must not be blank");
        }
        if (jwtSecret.contains("CHANGE_ME")) {
            throw new IllegalStateException("JWT secret must be changed from placeholder before running");
        }
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes (256 bits) for HMAC-SHA");
        }
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user) {
        return generateAccessToken(user, null);
    }

    /** sessionId = id dòng refresh_tokens của phiên; dùng để đánh dấu "thiết bị hiện tại" trong danh sách phiên. */
    public String generateAccessToken(User user, Long sessionId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("role", user.getRole() != null ? user.getRole().name() : "STUDENT")
                .claim("displayName", user.getDisplayName())
                // Gói hết hạn ghi FREE ngay, không chờ job hạ gói định kỳ
                .claim("plan", EffectivePlan.of(user.getPlan(), user.getPlanExpiresAt(), java.time.OffsetDateTime.now()).name())
                .claim("sid", sessionId)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public String generateRefreshToken(User user) {
        return UUID.randomUUID().toString() + "-" + System.currentTimeMillis();
    }

    /** Mã phiên trong access token (null nếu token cấp trước khi có cơ chế phiên). */
    public Long extractSessionId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        try {
            Object sid = parseToken(authorization.substring(7).trim()).get("sid");
            return sid == null ? null : Long.valueOf(String.valueOf(sid));
        } catch (Exception e) {
            return null;
        }
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            log.error("Token JWT không hợp lệ: {}", e.getMessage());
            return false;
        }
    }

    public Long extractUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập");
        }
        try {
            String token = authorization.substring(7).trim();
            Claims claims = parseToken(token);
            return Long.valueOf(claims.getSubject());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Token JWT không hợp lệ hoặc đã hết hạn: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
        }
    }
}

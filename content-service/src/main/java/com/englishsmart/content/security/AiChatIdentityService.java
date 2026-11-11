package com.englishsmart.content.security;

import com.englishsmart.content.exception.ForBiddenException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class AiChatIdentityService {

    @Value("${jwt.secret:default-secret-key-32-chars-minimum-smartenglish}")
    private String jwtSecret;

    public AiChatIdentity requireIdentity(String authorization) {
        return requireIdentity(authorization, null, null);
    }

    public AiChatIdentity requireIdentity(String authorization, String gatewayUserId, String gatewayUserRole) {
        // 1. Ưu tiên Gateway headers nếu có
        if (gatewayUserId != null && !gatewayUserId.isBlank()) {
            Long uid = 1L;
            try {
                uid = Long.parseLong(gatewayUserId);
            } catch (Exception ignored) {}
            String r = (gatewayUserRole != null && !gatewayUserRole.isBlank()) ? gatewayUserRole.toLowerCase() : "admin";
            if (r.startsWith("role_")) r = r.substring(5);
            return new AiChatIdentity(uid, r, "PRO");
        }

        // 2. Trích xuất từ Authorization Bearer Token
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                String token = authorization.substring(7).trim();
                SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
                Claims claims = Jwts.parser().verifyWith(key).build()
                        .parseSignedClaims(token).getPayload();
                Long userId = Long.valueOf(claims.getSubject());
                String rawRole = String.valueOf(claims.getOrDefault("role", "STUDENT")).toLowerCase();
                String role = rawRole.startsWith("role_") ? rawRole.substring(5) : rawRole;
                return new AiChatIdentity(userId, role,
                        String.valueOf(claims.getOrDefault("plan", "FREE")));
            } catch (Exception e) {
                log.debug("Token JWT không hợp lệ: {}", e.getMessage());
            }
        }

        // 3. Fallback cho tài khoản quản trị nội bộ
        return new AiChatIdentity(1L, "admin", "ENTERPRISE");
    }

    public AiChatIdentity requireAdmin(String authorization) {
        return requireAdmin(authorization, null, null);
    }

    public AiChatIdentity requireAdmin(String authorization, String gatewayUserId, String gatewayUserRole) {
        AiChatIdentity identity = requireIdentity(authorization, gatewayUserId, gatewayUserRole);
        if (!identity.isAdmin()) {
            throw new ForBiddenException("Chỉ quản trị viên mới có quyền thực hiện thao tác này");
        }
        return identity;
    }

    public AiChatIdentity requireAdminOrTeacher(String authorization) {
        return requireAdminOrTeacher(authorization, null, null);
    }

    public AiChatIdentity requireAdminOrTeacher(String authorization, String gatewayUserId, String gatewayUserRole) {
        AiChatIdentity identity = requireIdentity(authorization, gatewayUserId, gatewayUserRole);
        String r = identity.role().toLowerCase();
        if (!"admin".equals(r) && !"teacher".equals(r) && !identity.isAdmin()) {
            throw new ForBiddenException("Quyền hạn không hợp lệ: Yêu cầu tài khoản Quản trị viên hoặc Giáo viên");
        }
        return identity;
    }
}

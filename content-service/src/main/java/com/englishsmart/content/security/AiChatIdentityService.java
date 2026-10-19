package com.englishsmart.content.security;

import com.englishsmart.content.exception.ForBiddenException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class AiChatIdentityService {
    @Value("${jwt.secret}")
    private String jwtSecret;

    public AiChatIdentity requireIdentity(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ForBiddenException("Vui lòng đăng nhập để sử dụng Teacher Cáo");
        }
        try {
            String token = authorization.substring(7).trim();
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            Long userId = Long.valueOf(claims.getSubject());
            String rawRole = String.valueOf(claims.getOrDefault("role", "STUDENT")).toLowerCase();
            String role = rawRole.startsWith("role_") ? rawRole.substring(5) : rawRole;
            if (!"admin".equals(role) && !"teacher".equals(role)) {
                throw new ForBiddenException("Quyền hạn không hợp lệ: Yêu cầu tài khoản Quản trị viên hoặc Giáo viên");
            }
            return new AiChatIdentity(userId, role,
                    String.valueOf(claims.getOrDefault("plan", "FREE")));
        } catch (ForBiddenException e) {
            throw e;
        } catch (Exception e) {
            throw new ForBiddenException("Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
        }
    }

    public AiChatIdentity requireAdmin(String authorization) {
        AiChatIdentity identity = requireIdentity(authorization);
        if (!identity.isAdmin()) {
            throw new ForBiddenException("Chỉ quản trị viên mới có quyền thực hiện thao tác này");
        }
        return identity;
    }

    public AiChatIdentity requireAdminOrTeacher(String authorization) {
        return requireIdentity(authorization);
    }
}

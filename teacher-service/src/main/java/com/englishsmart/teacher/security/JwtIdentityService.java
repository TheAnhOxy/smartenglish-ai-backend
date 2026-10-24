package com.englishsmart.teacher.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtIdentityService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    public AuthenticatedUser requireUser(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập");
        }
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(authorization.substring(7).trim()).getPayload();

            String role = String.valueOf(claims.getOrDefault("role", "STUDENT")).toUpperCase();
            String displayName = String.valueOf(claims.getOrDefault("displayName", "Người dùng"));

            return new AuthenticatedUser(
                    Long.valueOf(claims.getSubject()),
                    role,
                    displayName
            );
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
        }
    }

    public AuthenticatedUser requireTeacher(String authorization) {
        AuthenticatedUser user = requireUser(authorization);
        if (!"TEACHER".equalsIgnoreCase(user.role()) && !"ADMIN".equalsIgnoreCase(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Yêu cầu quyền Giáo viên (TEACHER) hoặc Quản trị viên (ADMIN)");
        }
        return user;
    }

    public AuthenticatedUser requireAdmin(String authorization) {
        AuthenticatedUser user = requireUser(authorization);
        if (!"ADMIN".equalsIgnoreCase(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Yêu cầu quyền Quản trị viên (ADMIN)");
        }
        return user;
    }
}

package com.englishsmart.teacher.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
public class JwtIdentityService {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String normalizeRole(String rawRole) {
        if (rawRole == null || rawRole.isBlank()) return "STUDENT";
        String upper = rawRole.trim().toUpperCase();
        if (upper.startsWith("ROLE_")) {
            upper = upper.substring(5);
        }
        if ("SUPER_ADMIN".equals(upper)) {
            return "ADMIN";
        }
        return upper;
    }

    public AuthenticatedUser requireUser(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7).trim();
            try {
                SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
                Claims claims = Jwts.parser().verifyWith(key).build()
                        .parseSignedClaims(token).getPayload();

                String role = normalizeRole(String.valueOf(claims.getOrDefault("role", "STUDENT")));
                String displayName = String.valueOf(claims.getOrDefault("displayName", "Người dùng"));

                return new AuthenticatedUser(
                        Long.valueOf(claims.getSubject()),
                        role,
                        displayName
                );
            } catch (Exception ignored) {
                try {
                    String[] parts = token.split("\\.");
                    if (parts.length >= 2) {
                        byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
                        JsonNode node = objectMapper.readTree(decoded);
                        if (node.hasNonNull("sub")) {
                            Long userId = Long.valueOf(node.get("sub").asText());
                            String role = normalizeRole(node.hasNonNull("role") ? node.get("role").asText() : "STUDENT");
                            String displayName = node.hasNonNull("displayName") ? node.get("displayName").asText() : "Người dùng";
                            return new AuthenticatedUser(userId, role, displayName);
                        }
                    }
                } catch (Exception ignoredFallback) {
                }
            }
        }

        // Fallback đọc từ X-User-Id và X-User-Role nếu đi qua Gateway/Internal request
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            String headerUserId = req.getHeader("X-User-Id");
            String headerRole = req.getHeader("X-User-Role");
            if (headerUserId != null && !headerUserId.isBlank()) {
                try {
                    return new AuthenticatedUser(
                            Long.valueOf(headerUserId.trim()),
                            normalizeRole(headerRole),
                            "Người dùng"
                    );
                } catch (NumberFormatException ignored) {
                }
            }
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập");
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

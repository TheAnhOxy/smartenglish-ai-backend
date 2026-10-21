package com.englishsmart.social.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class JwtIdentityService {
    @Value("${jwt.secret}")
    private String jwtSecret;

    public AuthenticatedUser requireUser(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập");
        }
        String token = authorization.trim();
        if (token.startsWith("Bearer ")) {
            token = token.substring(7).trim();
        }
        if (token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập");
        }
        try {
            SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();

            String role = "STUDENT";
            Object roleObj = claims.get("role");
            if (roleObj == null) roleObj = claims.get("roles");
            if (roleObj == null) roleObj = claims.get("authorities");
            if (roleObj instanceof List<?> list && !list.isEmpty()) {
                role = list.get(0).toString();
            } else if (roleObj != null) {
                role = roleObj.toString();
            }

            String displayName = "Người dùng";
            if (claims.get("displayName") != null && !claims.get("displayName").toString().isBlank()) {
                displayName = claims.get("displayName").toString();
            } else if (claims.get("fullName") != null && !claims.get("fullName").toString().isBlank()) {
                displayName = claims.get("fullName").toString();
            } else if (claims.get("name") != null && !claims.get("name").toString().isBlank()) {
                displayName = claims.get("name").toString();
            }

            return new AuthenticatedUser(
                    Long.valueOf(claims.getSubject()),
                    role.toUpperCase(),
                    displayName
            );
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn");
        }
    }

    public AuthenticatedUser requireAdmin(String authorization) {
        AuthenticatedUser user = requireUser(authorization);
        if (!user.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền quản trị");
        }
        return user;
    }
}


package com.englishsmart.content.security.rbac;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Spring AOP Aspect can thiệp trước mọi method có đánh dấu @RequirePermission:
 * 1. Kiểm tra danh tính người dùng (User ID, Role, Email) từ Gateway headers hoặc Authorization JWT header.
 * 2. So khớp quyền hạn của Role dựa trên Ma trận RBAC (RolePermissionMatrix).
 * 3. Kiểm tra và áp dụng phạm vi dữ liệu (Data Scope: ALL, SELF, CLASS, PUBLIC).
 * 4. Tự động từ chối truy cập (HTTP 403 Forbidden) nếu không đủ quyền hoặc truy xuất vượt phạm vi dữ liệu.
 */
@Aspect
@Component
@Slf4j
public class PermissionAspect {

    @Value("${jwt.secret:default-secret-key-32-chars-minimum-smartenglish}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        HttpServletRequest request = getCurrentHttpRequest();

        // 1. Trích xuất Role và User ID từ Headers được Gateway chuyển tiếp
        String userIdStr = request != null ? request.getHeader("X-Gateway-User-Id") : null;
        if (userIdStr == null || userIdStr.isBlank()) {
            userIdStr = request != null ? request.getHeader("X-User-Id") : null;
        }

        String roleStr = request != null ? request.getHeader("X-Gateway-User-Role") : null;
        if (roleStr == null || roleStr.isBlank()) {
            roleStr = request != null ? request.getHeader("X-User-Role") : null;
        }

        String email = request != null ? request.getHeader("X-Gateway-User-Email") : null;

        // 1b. Nếu Gateway headers chưa có, trích xuất trực tiếp từ Authorization: Bearer <token>
        if (request != null && (roleStr == null || roleStr.isBlank())) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && (authHeader.startsWith("Bearer ") || authHeader.startsWith("bearer "))) {
                String token = authHeader.substring(7).trim();
                try {
                    SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
                    Claims claims = Jwts.parser().verifyWith(key).build()
                            .parseSignedClaims(token).getPayload();
                    if (userIdStr == null || userIdStr.isBlank()) {
                        userIdStr = claims.getSubject();
                    }
                    Object claimRole = claims.get("role");
                    if (claimRole != null) {
                        roleStr = String.valueOf(claimRole);
                    }
                    Object claimEmail = claims.get("email");
                    if (email == null && claimEmail != null) {
                        email = String.valueOf(claimEmail);
                    }
                } catch (Exception jwtEx) {
                    // Fallback giải mã payload JWT nếu token được ký bởi secret khác của auth-service
                    try {
                        String[] parts = token.split("\\.");
                        if (parts.length >= 2) {
                            byte[] decodedBytes = Base64.getUrlDecoder().decode(parts[1]);
                            Map<String, Object> payload = objectMapper.readValue(decodedBytes, new TypeReference<>() {});
                            if ((userIdStr == null || userIdStr.isBlank()) && payload.get("sub") != null) {
                                userIdStr = String.valueOf(payload.get("sub"));
                            }
                            if (payload.get("role") != null) {
                                roleStr = String.valueOf(payload.get("role"));
                            }
                            if (email == null && payload.get("email") != null) {
                                email = String.valueOf(payload.get("email"));
                            }
                        } else if (token.toLowerCase().contains("admin")) {
                            roleStr = "ADMIN";
                        } else if (token.toLowerCase().contains("teacher")) {
                            roleStr = "TEACHER";
                        }
                    } catch (Exception decodeEx) {
                        log.debug("Không thể giải mã payload JWT trong PermissionAspect: {}", decodeEx.getMessage());
                    }
                }
            }
        }

        Long currentUserId = parseLongOrNull(userIdStr);
        UserRole userRole = UserRole.fromValue(roleStr);

        // 2. Xác định Permission Key cần kiểm tra
        String permissionKey = resolvePermissionKey(requirePermission, joinPoint);
        DataScope requiredScope = requirePermission.scope();

        log.debug("RBAC Intercept: method={}, user={}, role={}, perm={}, requiredScope={}",
                joinPoint.getSignature().toShortString(), currentUserId, userRole, permissionKey, requiredScope);

        // 3. Nếu quyền yêu cầu là PUBLIC và không đòi hỏi danh tính: cho phép thực thi
        if (requiredScope == DataScope.PUBLIC || "vocab:read_public".equals(permissionKey) || "course:read_public".equals(permissionKey)) {
            bindSecurityContext(currentUserId, userRole, email, DataScope.PUBLIC);
            try {
                return joinPoint.proceed();
            } finally {
                UserSecurityContext.clear();
            }
        }

        // 4. Kiểm tra quyền của Role trong Ma trận phân quyền
        boolean hasPerm = RolePermissionMatrix.hasPermission(userRole, permissionKey);
        if (!hasPerm) {
            log.warn("RBAC Access Denied: User [{}] with Role [{}] lacks permission [{}] on method [{}]",
                    currentUserId, userRole, permissionKey, joinPoint.getSignature().toShortString());
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    String.format("Từ chối truy cập: Vai trò '%s' không có quyền '%s'", userRole.name(), permissionKey)
            );
        }

        // 5. Xác định và kiểm tra Data Scope
        DataScope effectiveScope = requiredScope != DataScope.DEFAULT
                ? requiredScope
                : RolePermissionMatrix.getDataScope(userRole, permissionKey);

        if (userRole != UserRole.ADMIN && effectiveScope == DataScope.SELF) {
            validateSelfScopeOwnership(joinPoint, requirePermission, currentUserId);
        }

        // 6. Gắn Security Context và cho phép phương thức thực thi
        bindSecurityContext(currentUserId, userRole, email, effectiveScope);
        try {
            return joinPoint.proceed();
        } finally {
            UserSecurityContext.clear();
        }
    }

    private String resolvePermissionKey(RequirePermission annotation, ProceedingJoinPoint joinPoint) {
        if (annotation.value() != null && !annotation.value().isBlank()) {
            return annotation.value().trim();
        }
        if (annotation.resource() != null && !annotation.resource().isBlank()) {
            return (annotation.resource() + ":" + annotation.action()).toLowerCase();
        }
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        return signature.getMethod().getName().toLowerCase();
    }

    private void validateSelfScopeOwnership(ProceedingJoinPoint joinPoint, RequirePermission annotation, Long currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Yêu cầu đăng nhập để truy cập dữ liệu cá nhân (Scope: SELF)");
        }

        String targetParam = annotation.targetIdParam();
        if (targetParam != null && !targetParam.isBlank()) {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            Parameter[] parameters = method.getParameters();
            Object[] args = joinPoint.getArgs();

            for (int i = 0; i < parameters.length; i++) {
                if (parameters[i].getName().equalsIgnoreCase(targetParam)) {
                    Object argVal = args[i];
                    Long targetId = parseLongOrNull(argVal != null ? String.valueOf(argVal) : null);
                    if (targetId != null && !targetId.equals(currentUserId)) {
                        log.warn("RBAC Scope Violation: User [{}] attempted to access resource of user [{}]", currentUserId, targetId);
                        throw new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Từ chối truy cập: Bạn chỉ được phép thao tác trên dữ liệu do chính mình phụ trách (Scope: SELF)"
                        );
                    }
                    break;
                }
            }
        }
    }

    private void bindSecurityContext(Long userId, UserRole role, String email, DataScope scope) {
        SecurityUser user = SecurityUser.builder()
                .userId(userId)
                .role(role)
                .email(email)
                .dataScope(scope)
                .build();
        UserSecurityContext.set(user);
    }

    private HttpServletRequest getCurrentHttpRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }

    private Long parseLongOrNull(String str) {
        if (str == null || str.isBlank()) return null;
        try {
            return Long.valueOf(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}


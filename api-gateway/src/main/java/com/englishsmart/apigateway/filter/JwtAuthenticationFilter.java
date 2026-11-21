package com.englishsmart.apigateway.filter;

import com.englishsmart.apigateway.security.GatewayErrorResponse;
import com.englishsmart.apigateway.security.JwtClaims;
import com.englishsmart.apigateway.security.JwtTokenValidator;
import com.englishsmart.apigateway.security.RouteSecurityClassifier;
import com.englishsmart.apigateway.security.SessionRevocationChecker;
import com.englishsmart.apigateway.security.TokenValidationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

@Component
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtTokenValidator tokenValidator;
    private final RouteSecurityClassifier classifier;
    private final GatewayErrorResponse errorResponse;
    private final SessionRevocationChecker sessionRevocationChecker;

    // Headers that MUST NEVER be trusted from external clients
    private static final Set<String> UNTRUSTED_CLIENT_HEADERS = Set.of(
            "x-user-id",
            "x-user-role",
            "x-user-roles",
            "x-user-email",
            "x-user-plan",
            "x-authenticated-user",
            "x-authenticated-userid",
            "x-authenticated-role",
            "x-internal-service",
            "x-forwarded-user",
            "x-gateway-user-id",
            "x-gateway-user-role",
            "x-gateway-user-email",
            "x-gateway-user-plan"
    );

    @Override
    public int getOrder() {
        // High precedence to authenticate before routing to downstream microservices
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // 1. Always permit CORS Preflight (OPTIONS) requests
        if (classifier.isCorsPreflight(request)) {
            return chain.filter(exchange);
        }

        // 2. Reject external calls to internal service-to-service endpoints
        if (classifier.isInternalEndpoint(request)) {
            log.warn("Blocked external attempt to access internal endpoint: {}", path);
            return errorResponse.writeErrorResponse(
                    exchange,
                    HttpStatus.FORBIDDEN,
                    "FORBIDDEN_INTERNAL_ACCESS",
                    "Không được phép truy cập trực tiếp vào API nội bộ qua Gateway"
            );
        }

        // 3. Sanitize untrusted client identity headers
        ServerHttpRequest.Builder requestBuilder = request.mutate();
        stripUntrustedHeaders(requestBuilder, request.getHeaders());

        // 4. Webhook bypass (SePay VietQR uses independent webhook signature verification downstream)
        if (classifier.isWebhook(request)) {
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        // 5. Extract token from Authorization header or fallback query param
        String token = resolveToken(request);

        // 6. WebSocket route handling
        if (classifier.isWebSocket(request)) {
            if (token != null && !token.isBlank()) {
                TokenValidationResult wsResult = tokenValidator.validateToken(token);
                if (!wsResult.isValid()) {
                    log.warn("WebSocket handshake rejected for path {}: {}", path, wsResult.getErrorMessage());
                    return errorResponse.writeErrorResponse(
                            exchange,
                            HttpStatus.UNAUTHORIZED,
                            wsResult.getErrorCode(),
                            wsResult.getErrorMessage()
                    );
                }
                attachGatewayClaims(requestBuilder, wsResult.getClaims());
            }
            // Allow handshake through; downstream STOMP message channel interceptor enforces CONNECT frame authentication
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        // 7. Public route handling
        if (classifier.isPublicEndpoint(request)) {
            if (token != null && !token.isBlank()) {
                TokenValidationResult pubResult = tokenValidator.validateToken(token);
                if (pubResult.isValid()) {
                    attachGatewayClaims(requestBuilder, pubResult.getClaims());
                } else {
                    log.debug("Ignoring invalid/expired token on public route {}: {}", path, pubResult.getErrorMessage());
                }
            }
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        // 8. Protected routes: Token is strictly mandatory
        if (token == null || token.isBlank()) {
            log.warn("Unauthorized access attempt to protected route without token: {}", path);
            return errorResponse.writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "MISSING_TOKEN",
                    "Yêu cầu đăng nhập để truy cập tài nguyên này"
            );
        }

        TokenValidationResult validationResult = tokenValidator.validateToken(token);
        if (!validationResult.isValid()) {
            log.warn("Unauthorized access attempt to {}: {}", path, validationResult.getErrorMessage());
            return errorResponse.writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    validationResult.getErrorCode(),
                    validationResult.getErrorMessage()
            );
        }

        JwtClaims claims = validationResult.getClaims();

        // 9. Route-level RBAC: Admin & Teacher Web Portal endpoints
        if (classifier.isAdminEndpoint(request)) {
            String role = claims.getRole() != null ? claims.getRole().toUpperCase() : "";
            if (role.startsWith("ROLE_")) {
                role = role.substring(5);
            }
            boolean isRoleMutation = path.toLowerCase().contains("/roles")
                    && !"GET".equalsIgnoreCase(request.getMethod() != null ? request.getMethod().name() : "GET");
            boolean allowed = isRoleMutation
                    ? ("ADMIN".equals(role) || "SUPER_ADMIN".equals(role))
                    : ("ADMIN".equals(role) || "SUPER_ADMIN".equals(role) || "TEACHER".equals(role));
            if (!allowed) {
                log.warn("Access denied to admin endpoint {} for user {} with role {}", path, claims.getUserId(), claims.getRole());
                return errorResponse.writeErrorResponse(
                        exchange,
                        HttpStatus.FORBIDDEN,
                        "FORBIDDEN_ADMIN_ONLY",
                        "Tài khoản không có quyền truy cập chức năng quản trị này"
                );
            }
        }

        // 10. Route-level RBAC: Teacher endpoints
        if (classifier.isTeacherEndpoint(request)) {
            boolean isTeacherOrAdmin = "TEACHER".equalsIgnoreCase(claims.getRole()) || "ADMIN".equalsIgnoreCase(claims.getRole());
            if (!isTeacherOrAdmin) {
                log.warn("Access denied to teacher endpoint {} for user {} with role {}", path, claims.getUserId(), claims.getRole());
                return errorResponse.writeErrorResponse(
                        exchange,
                        HttpStatus.FORBIDDEN,
                        "FORBIDDEN_TEACHER_ONLY",
                        "Tài khoản không có quyền truy cập chức năng dành cho giáo viên"
                );
            }
        }

        // 11. Phiên đã bị thu hồi (đăng xuất từ xa / tài khoản quản trị đăng nhập ở thiết bị khác)
        return sessionRevocationChecker.isRevoked(claims.getSessionId()).flatMap(revoked -> {
            if (revoked) {
                log.warn("Rejected revoked session {} of user {} on {}", claims.getSessionId(), claims.getUserId(), path);
                return errorResponse.writeErrorResponse(
                        exchange,
                        HttpStatus.UNAUTHORIZED,
                        "SESSION_REVOKED",
                        "Phiên đăng nhập đã kết thúc do tài khoản vừa đăng nhập trên thiết bị khác hoặc đã bị đăng xuất từ xa"
                );
            }
            // 12. Attach verified claims as trusted Gateway headers
            attachGatewayClaims(requestBuilder, claims);
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        });
    }

    private void stripUntrustedHeaders(ServerHttpRequest.Builder builder, HttpHeaders existingHeaders) {
        builder.headers(httpHeaders -> {
            for (String untrustedHeader : UNTRUSTED_CLIENT_HEADERS) {
                httpHeaders.remove(untrustedHeader);
            }
        });
    }

    private String resolveToken(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && !authHeader.isBlank()) {
            String trimmed = authHeader.trim();
            if (trimmed.startsWith("Bearer ") || trimmed.startsWith("bearer ")) {
                return trimmed.substring(7).trim();
            }
            return trimmed;
        }

        // Fallback: check query parameter "token" or "access_token"
        List<String> tokenParams = request.getQueryParams().get("token");
        if (tokenParams != null && !tokenParams.isEmpty() && !tokenParams.get(0).isBlank()) {
            return tokenParams.get(0).trim();
        }

        List<String> accessTokenParams = request.getQueryParams().get("access_token");
        if (accessTokenParams != null && !accessTokenParams.isEmpty() && !accessTokenParams.get(0).isBlank()) {
            return accessTokenParams.get(0).trim();
        }

        return null;
    }

    private void attachGatewayClaims(ServerHttpRequest.Builder builder, JwtClaims claims) {
        if (claims == null) return;
        if (claims.getUserId() != null) {
            builder.header("X-Gateway-User-Id", claims.getUserId());
        }
        if (claims.getRole() != null) {
            builder.header("X-Gateway-User-Role", claims.getRole());
        }
        if (claims.getEmail() != null) {
            builder.header("X-Gateway-User-Email", claims.getEmail());
        }
        if (claims.getPlan() != null) {
            // Gói hiệu lực (auth-service ghi FREE khi gói đã hết hạn) để service kiểm tra nội dung Premium
            builder.header("X-Gateway-User-Plan", claims.getPlan());
        }
    }
}

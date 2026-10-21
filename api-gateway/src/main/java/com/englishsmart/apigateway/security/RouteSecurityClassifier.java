package com.englishsmart.apigateway.security;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.Arrays;
import java.util.List;

@Component
public class RouteSecurityClassifier {

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final boolean isDevProfile;

    public RouteSecurityClassifier(Environment environment) {
        String[] activeProfiles = environment.getActiveProfiles();
        this.isDevProfile = Arrays.asList(activeProfiles).contains("dev") 
                || (activeProfiles.length == 0 && Arrays.asList(environment.getDefaultProfiles()).contains("dev"));
    }

    // Webhook paths (SePay VietQR)
    private static final List<String> WEBHOOK_PATHS = List.of(
            "/api/v1/payment/webhook/sepay",
            "/api/v1/payment/webhooks/sepay",
            "/payment/webhook/sepay"
    );

    // Public Auth paths (method: POST, unless otherwise specified)
    private static final List<String> PUBLIC_AUTH_POST_PATTERNS = List.of(
            "/**/auth/login",
            "/**/auth/register",
            "/**/auth/refresh",
            "/**/auth/forgot-password",
            "/**/auth/reset-password"
    );

    private static final List<String> PUBLIC_AUTH_GET_PATTERNS = List.of(
            "/**/auth/verify-email",
            "/**/auth/oauth2/**"
    );

    // Public content patterns (only GET requests, and MUST NOT contain admin)
    private static final List<String> PUBLIC_CONTENT_GET_PATTERNS = List.of(
            "/api/v1/content/**",
            "/content/**",
            "/api/content/**"
    );

    // Public payment polling patterns (GET)
    private static final List<String> PUBLIC_PAYMENT_GET_PATTERNS = List.of(
            "/**/payment/orders/*/status",
            "/**/payment/sepay/qr-static"
    );

    // Actuator patterns
    private static final List<String> ACTUATOR_PATTERNS = List.of(
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/info",
            "/actuator"
    );

    // Swagger / OpenAPI documentation patterns
    private static final List<String> SWAGGER_PATTERNS = List.of(
            "/v3/api-docs/**",
            "/v3/api-docs",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/webjars/**"
    );

    public boolean isCorsPreflight(ServerHttpRequest request) {
        return request.getMethod() == HttpMethod.OPTIONS;
    }

    public boolean isInternalEndpoint(ServerHttpRequest request) {
        String path = request.getPath().value().toLowerCase();
        return path.contains("/internal/") || path.startsWith("/internal") || path.endsWith("/internal");
    }

    public boolean isWebhook(ServerHttpRequest request) {
        String path = request.getPath().value();
        return WEBHOOK_PATHS.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    public boolean isWebSocket(ServerHttpRequest request) {
        String path = request.getPath().value();
        return path.startsWith("/ws-chat") || path.startsWith("/ws-chat-raw");
    }

    public boolean isSwaggerDoc(ServerHttpRequest request) {
        String path = request.getPath().value();
        return SWAGGER_PATTERNS.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    public boolean isSwaggerAllowedInCurrentEnvironment() {
        return isDevProfile;
    }

    public boolean isPublicEndpoint(ServerHttpRequest request) {
        String path = request.getPath().value();
        HttpMethod method = request.getMethod();

        // 1. Swagger documentation in dev
        if (isSwaggerDoc(request)) {
            return isSwaggerAllowedInCurrentEnvironment();
        }

        // 2. Actuator health check
        if (method == HttpMethod.GET && ACTUATOR_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, path))) {
            return true;
        }

        // 3. Auth POST endpoints
        if (method == HttpMethod.POST && PUBLIC_AUTH_POST_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, path))) {
            return true;
        }

        // 4. Auth GET endpoints (verify-email, oauth2)
        if (method == HttpMethod.GET && PUBLIC_AUTH_GET_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, path))) {
            return true;
        }

        // 5. Payment public polling
        if (method == HttpMethod.GET && PUBLIC_PAYMENT_GET_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, path))) {
            return true;
        }

        // 6. Public Content GET endpoints (EXCLUDING any admin routes)
        if (method == HttpMethod.GET && !isAdminEndpoint(request)) {
            if (PUBLIC_CONTENT_GET_PATTERNS.stream().anyMatch(p -> pathMatcher.match(p, path))) {
                return true;
            }
        }

        return false;
    }

    public boolean isAdminEndpoint(ServerHttpRequest request) {
        String path = request.getPath().value().toLowerCase();
        return path.startsWith("/admin")
                || path.startsWith("/api/admin")
                || path.startsWith("/api/v1/admin")
                || path.contains("/admin/");
    }

    public boolean isTeacherEndpoint(ServerHttpRequest request) {
        String path = request.getPath().value().toLowerCase();
        return path.startsWith("/teacher")
                || path.startsWith("/api/teacher")
                || path.startsWith("/api/v1/teacher")
                || path.contains("/teacher/");
    }
}

package com.englishsmart.apigateway.security;

import com.englishsmart.apigateway.config.JwtProperties;
import com.englishsmart.apigateway.filter.JwtAuthenticationFilter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String TEST_SECRET = "smartenglish_test_secret_key_exceeding_32_bytes_hmac_sha_123456";

    private JwtAuthenticationFilter filter;
    private SessionRevocationChecker revocationChecker;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setSecret(TEST_SECRET);

        JwtTokenValidator validator = new JwtTokenValidator(jwtProperties);
        StandardEnvironment env = new StandardEnvironment();
        env.setActiveProfiles("dev");
        RouteSecurityClassifier classifier = new RouteSecurityClassifier(env);
        GatewayErrorResponse errorResponse = new GatewayErrorResponse();

        revocationChecker = mock(SessionRevocationChecker.class);
        when(revocationChecker.isRevoked(any())).thenReturn(Mono.just(false));

        filter = new JwtAuthenticationFilter(validator, classifier, errorResponse, revocationChecker);
    }

    private String generateToken(String userId, String role, long validDurationMs) {
        return generateToken(userId, role, validDurationMs, null);
    }

    private String generateToken(String userId, String role, long validDurationMs, Long sessionId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + validDurationMs);
        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(userId)
                .claim("role", role)
                .claim("email", userId + "@smartenglish.edu.vn")
                .claim("displayName", "Test User " + userId)
                .claim("plan", "PREMIUM")
                .claim("sid", sessionId)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("1. Public routes without token should be allowed to proceed")
    void testPublicRoutesWithoutToken() {
        // Public Auth login
        MockServerHttpRequest loginReq = MockServerHttpRequest.post("/api/v1/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(loginReq);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        }).block();

        assertTrue(filterChainExecuted.get(), "Public login must pass through filter chain");
        assertNull(exchange.getResponse().getStatusCode(), "Response status must not be error for public route");

        // Public content GET
        MockServerHttpRequest contentReq = MockServerHttpRequest.get("/api/v1/content/courses").build();
        MockServerWebExchange contentExchange = MockServerWebExchange.from(contentReq);
        AtomicBoolean contentExecuted = new AtomicBoolean(false);

        filter.filter(contentExchange, ex -> {
            contentExecuted.set(true);
            return Mono.empty();
        }).block();

        assertTrue(contentExecuted.get(), "Public content GET must pass through filter chain");
    }

    @Test
    @DisplayName("1b. Admin login OTP steps are public (no token exists before the OTP is verified)")
    void testAdminLoginOtpRoutesArePublic() {
        for (String path : new String[]{
                "/api/v1/auth/admin/login",
                "/api/v1/auth/admin/login/verify-otp",
                "/api/v1/auth/admin/login/resend-otp"}) {
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post(path).build());
            AtomicBoolean executed = new AtomicBoolean(false);

            filter.filter(exchange, ex -> {
                executed.set(true);
                return Mono.empty();
            }).block();

            assertTrue(executed.get(), path + " must pass through filter chain without a token");
            assertNull(exchange.getResponse().getStatusCode(), path + " must not be rejected");
        }
    }

    @Test
    @DisplayName("2. Protected routes without token must return 401 Unauthorized")
    void testProtectedRoutesWithoutToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/learning/progress").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(filterChainExecuted.get(), "Filter chain must not proceed when token is missing");
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("3. Invalid or expired token must return 401 Unauthorized")
    void testInvalidOrExpiredToken() {
        // Expired token
        String expiredToken = generateToken("101", "STUDENT", -5000); // expired 5s ago
        MockServerHttpRequest expiredReq = MockServerHttpRequest.get("/api/v1/learning/progress")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build();
        MockServerWebExchange expiredExchange = MockServerWebExchange.from(expiredReq);
        AtomicBoolean expiredExecuted = new AtomicBoolean(false);

        filter.filter(expiredExchange, ex -> {
            expiredExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(expiredExecuted.get());
        assertEquals(HttpStatus.UNAUTHORIZED, expiredExchange.getResponse().getStatusCode());

        // Tampered token
        MockServerHttpRequest tamperedReq = MockServerHttpRequest.get("/api/v1/learning/progress")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.signature.token")
                .build();
        MockServerWebExchange tamperedExchange = MockServerWebExchange.from(tamperedReq);
        AtomicBoolean tamperedExecuted = new AtomicBoolean(false);

        filter.filter(tamperedExchange, ex -> {
            tamperedExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(tamperedExecuted.get());
        assertEquals(HttpStatus.UNAUTHORIZED, tamperedExchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("4. Student calling Admin routes must return 403 Forbidden")
    void testStudentCallingAdminRoute() {
        String studentToken = generateToken("201", "STUDENT", 60000);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/admin/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(filterChainExecuted.get(), "Student must not be allowed to access admin routes");
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("5. Teacher calling valid teacher route should proceed; Student should be 403")
    void testTeacherRouteAuthorization() {
        // Valid Teacher
        String teacherToken = generateToken("301", "TEACHER", 60000);
        MockServerHttpRequest teacherReq = MockServerHttpRequest.get("/api/v1/teacher/classes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + teacherToken)
                .build();
        MockServerWebExchange teacherExchange = MockServerWebExchange.from(teacherReq);
        AtomicBoolean teacherExecuted = new AtomicBoolean(false);

        filter.filter(teacherExchange, ex -> {
            teacherExecuted.set(true);
            return Mono.empty();
        }).block();

        assertTrue(teacherExecuted.get(), "Teacher must be allowed to access teacher routes");

        // Student accessing Teacher route -> 403
        String studentToken = generateToken("202", "STUDENT", 60000);
        MockServerHttpRequest studentReq = MockServerHttpRequest.get("/api/v1/teacher/classes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                .build();
        MockServerWebExchange studentExchange = MockServerWebExchange.from(studentReq);
        AtomicBoolean studentExecuted = new AtomicBoolean(false);

        filter.filter(studentExchange, ex -> {
            studentExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(studentExecuted.get(), "Student must be rejected from teacher routes");
        assertEquals(HttpStatus.FORBIDDEN, studentExchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("6. Admin calling admin route should proceed with verified headers")
    void testAdminCallingAdminRoute() {
        String adminToken = generateToken("901", "ADMIN", 60000);
        MockServerHttpRequest request = MockServerHttpRequest.get("/admin/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        AtomicReference<ServerWebExchange> passedExchange = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            passedExchange.set(ex);
            return Mono.empty();
        }).block();

        assertTrue(filterChainExecuted.get(), "Admin must be allowed to access admin route");
        assertNotNull(passedExchange.get());
        assertEquals("901", passedExchange.get().getRequest().getHeaders().getFirst("X-Gateway-User-Id"));
        assertEquals("ADMIN", passedExchange.get().getRequest().getHeaders().getFirst("X-Gateway-User-Role"));
    }

    @Test
    @DisplayName("7. Client sending forged X-User-* headers must have them stripped")
    void testAntiSpoofingHeaderSanitization() {
        String studentToken = generateToken("555", "STUDENT", 60000);
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/learning/courses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                .header("X-User-Id", "999999") // Client spoof attempt
                .header("X-User-Role", "ADMIN") // Client spoof attempt
                .header("X-Internal-Service", "fake-secret") // Client spoof attempt
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicReference<ServerWebExchange> passedExchange = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            passedExchange.set(ex);
            return Mono.empty();
        }).block();

        assertNotNull(passedExchange.get(), "Request should pass to downstream");
        HttpHeaders downstreamHeaders = passedExchange.get().getRequest().getHeaders();

        // Client spoofed headers MUST be completely stripped
        assertNull(downstreamHeaders.getFirst("X-User-Id"), "Spoofed X-User-Id must be stripped");
        assertNull(downstreamHeaders.getFirst("X-User-Role"), "Spoofed X-User-Role must be stripped");
        assertNull(downstreamHeaders.getFirst("X-Internal-Service"), "Spoofed X-Internal-Service must be stripped");

        // Verified Gateway headers MUST reflect the actual validated JWT claims
        assertEquals("555", downstreamHeaders.getFirst("X-Gateway-User-Id"));
        assertEquals("STUDENT", downstreamHeaders.getFirst("X-Gateway-User-Role"));
    }

    @Test
    @DisplayName("8. SePay webhook must not require user JWT")
    void testSePayWebhookBypass() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/payment/webhook/sepay")
                .header(HttpHeaders.AUTHORIZATION, "Apikey test_sepay_token_1234")
                .header("X-User-Id", "spoofed_id")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);
        AtomicReference<ServerWebExchange> passedExchange = new AtomicReference<>();

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            passedExchange.set(ex);
            return Mono.empty();
        }).block();

        assertTrue(filterChainExecuted.get(), "SePay webhook must pass without user JWT");
        assertNull(exchange.getResponse().getStatusCode());
        assertNull(passedExchange.get().getRequest().getHeaders().getFirst("X-User-Id"), "Spoofed header must be stripped");
    }

    @Test
    @DisplayName("9. WebSocket handshake: valid token proceeds, invalid token gets 401")
    void testWebSocketHandshake() {
        // Invalid token in query param
        MockServerHttpRequest invalidWsReq = MockServerHttpRequest.get("/ws-chat?token=invalid_token").build();
        MockServerWebExchange invalidWsExchange = MockServerWebExchange.from(invalidWsReq);
        AtomicBoolean invalidExecuted = new AtomicBoolean(false);

        filter.filter(invalidWsExchange, ex -> {
            invalidExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(invalidExecuted.get(), "Invalid WebSocket token must be rejected");
        assertEquals(HttpStatus.UNAUTHORIZED, invalidWsExchange.getResponse().getStatusCode());

        // Valid token in query param
        String validWsToken = generateToken("701", "STUDENT", 60000);
        MockServerHttpRequest validWsReq = MockServerHttpRequest.get("/ws-chat?token=" + validWsToken).build();
        MockServerWebExchange validWsExchange = MockServerWebExchange.from(validWsReq);
        AtomicBoolean validExecuted = new AtomicBoolean(false);
        AtomicReference<ServerWebExchange> passedWsExchange = new AtomicReference<>();

        filter.filter(validWsExchange, ex -> {
            validExecuted.set(true);
            passedWsExchange.set(ex);
            return Mono.empty();
        }).block();

        assertTrue(validExecuted.get(), "Valid WebSocket token must proceed");
        assertEquals("701", passedWsExchange.get().getRequest().getHeaders().getFirst("X-Gateway-User-Id"));

        // Initial SockJS /ws-chat/info without token -> proceeds for SockJS negotiation
        MockServerHttpRequest infoReq = MockServerHttpRequest.get("/ws-chat/info").build();
        MockServerWebExchange infoExchange = MockServerWebExchange.from(infoReq);
        AtomicBoolean infoExecuted = new AtomicBoolean(false);

        filter.filter(infoExchange, ex -> {
            infoExecuted.set(true);
            return Mono.empty();
        }).block();

        assertTrue(infoExecuted.get(), "SockJS info negotiation should pass to downstream");
    }

    @Test
    @DisplayName("10. External callers attempting to access internal endpoints must be rejected with 403")
    void testInternalEndpointProtection() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/internal/notifications/intent").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        filter.filter(exchange, ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(filterChainExecuted.get(), "Internal endpoint must be blocked at Gateway");
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("11. Token of a revoked session (logged in elsewhere) must return 401 SESSION_REVOKED")
    void testRevokedSessionRejected() {
        when(revocationChecker.isRevoked("41")).thenReturn(Mono.just(true));

        String oldAdminToken = generateToken("901", "ADMIN", 60000, 41L);
        MockServerWebExchange revokedExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + oldAdminToken).build());
        AtomicBoolean revokedExecuted = new AtomicBoolean(false);
        filter.filter(revokedExchange, ex -> {
            revokedExecuted.set(true);
            return Mono.empty();
        }).block();

        assertFalse(revokedExecuted.get(), "Revoked session must not reach downstream");
        assertEquals(HttpStatus.UNAUTHORIZED, revokedExchange.getResponse().getStatusCode());
        assertTrue(revokedExchange.getResponse().getBodyAsString().block().contains("SESSION_REVOKED"));

        String newAdminToken = generateToken("901", "ADMIN", 60000, 42L);
        MockServerWebExchange activeExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + newAdminToken).build());
        AtomicBoolean activeExecuted = new AtomicBoolean(false);
        filter.filter(activeExchange, ex -> {
            activeExecuted.set(true);
            return Mono.empty();
        }).block();

        assertTrue(activeExecuted.get(), "Current session must still pass");
    }
}

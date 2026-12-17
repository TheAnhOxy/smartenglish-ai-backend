package com.englishsmart.notification.controller;

import com.englishsmart.notification.dto.request.CreateNotificationRequest;
import com.englishsmart.notification.dto.response.NotificationResponse;
import com.englishsmart.notification.security.AuthenticatedUser;
import com.englishsmart.notification.security.JwtIdentityService;
import com.englishsmart.notification.service.EmailService;
import com.englishsmart.notification.service.NotificationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationSecurityTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private EmailService emailService;

    @Mock
    private com.englishsmart.notification.service.NotificationCoreService coreService;

    @Mock
    private com.englishsmart.notification.dispatcher.sse.SseEmitterRegistry sseRegistry;

    @Mock
    private com.englishsmart.notification.service.PushTokenService pushTokenService;

    private JwtIdentityService jwtIdentityService;

    private NotificationController notificationController;

    private final String testSecret = "TestSecretKeyForSmartEnglishJWTSigning1234567890TestLongSecretKeyMustBe256Bits";

    @BeforeEach
    void setUp() {
        jwtIdentityService = new JwtIdentityService();
        ReflectionTestUtils.setField(jwtIdentityService, "jwtSecret", testSecret);
        notificationController = new NotificationController(
                notificationService, emailService, coreService, jwtIdentityService, sseRegistry, pushTokenService
        );
    }

    private String createTestToken(Long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(testSecret.getBytes(StandardCharsets.UTF_8));
        return "Bearer " + Jwts.builder()
                .subject(String.valueOf(userId))
                .claims(Map.of("role", role, "displayName", "User " + userId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Truy cập thông báo không có token phải bị 401 Unauthorized")
    void testGetNotificationsWithoutToken_ThrowsUnauthorized() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                notificationController.getNotifications(null, 100L, false, 0, 20)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    @DisplayName("Học viên cố tình đọc thông báo của người khác phải bị 403 Forbidden")
    void testGetNotificationsOtherUser_ThrowsForbidden() {
        String tokenUser1 = createTestToken(1L, "STUDENT");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                notificationController.getNotifications(tokenUser1, 2L, false, 0, 20)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    @DisplayName("Học viên đọc thông báo của chính mình thành công")
    void testGetNotificationsOwnUser_Success() {
        String tokenUser1 = createTestToken(1L, "STUDENT");
        Page<NotificationResponse> mockPage = new PageImpl<>(List.of());

        when(notificationService.getNotifications(eq(1L), eq(false), any(Pageable.class)))
                .thenReturn(mockPage);

        var response = notificationController.getNotifications(tokenUser1, 1L, false, 0, 20);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(notificationService).getNotifications(eq(1L), eq(false), any(Pageable.class));
    }

    @Test
    @DisplayName("Admin được phép xem thông báo của bất kỳ học viên nào")
    void testAdminCanViewAnyUserNotification_Success() {
        String adminToken = createTestToken(999L, "ADMIN");
        Page<NotificationResponse> mockPage = new PageImpl<>(List.of());

        when(notificationService.getNotifications(eq(2L), eq(false), any(Pageable.class)))
                .thenReturn(mockPage);

        var response = notificationController.getNotifications(adminToken, 2L, false, 0, 20);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(notificationService).getNotifications(eq(2L), eq(false), any(Pageable.class));
    }

    @Test
    @DisplayName("Học viên không có quyền phát tán thông báo hệ thống (chỉ ADMIN/TEACHER)")
    void testStudentCannotCreateNotification_ThrowsForbidden() {
        String studentToken = createTestToken(1L, "STUDENT");
        CreateNotificationRequest req = CreateNotificationRequest.builder()
                .userId(2L)
                .title("Test")
                .content("Test Content")
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                notificationController.createNotification(studentToken, req)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    @DisplayName("SSE Stream: Từ chối mở stream nếu không có JWT hợp lệ (401 UNAUTHORIZED)")
    void testStreamNotifications_RequiresValidJwt() {
        assertThrows(ResponseStatusException.class, () ->
                notificationController.streamNotifications(null, null)
        );
    }

    @Test
    @DisplayName("SSE Stream: Đăng ký thành công SseEmitter khi có Bearer header hoặc token query param")
    void testStreamNotifications_WithValidToken_RegistersSseEmitter() {
        String token = createTestToken(10L, "TEACHER");
        org.springframework.web.servlet.mvc.method.annotation.SseEmitter mockEmitter =
                new org.springframework.web.servlet.mvc.method.annotation.SseEmitter();

        when(sseRegistry.register(10L)).thenReturn(mockEmitter);

        var emitter = notificationController.streamNotifications(token, null);
        assertNotNull(emitter);
        verify(sseRegistry).register(10L);
    }

    @Test
    @DisplayName("Push Token: Từ chối đăng ký nếu không có JWT (401 UNAUTHORIZED)")
    void testRegisterPushToken_RequiresValidJwt() {
        var req = com.englishsmart.notification.dto.request.RegisterPushTokenRequest.builder()
                .token("ExponentPushToken[abc123xyz]")
                .build();

        assertThrows(ResponseStatusException.class, () ->
                notificationController.registerPushToken(null, req)
        );
    }

    @Test
    @DisplayName("Push Token: Lưu push token gắn với ID của người dùng xác thực từ JWT qua PushTokenService")
    void testRegisterPushToken_SavesPushTokenWithUserId() {
        String token = createTestToken(77L, "STUDENT");
        var req = com.englishsmart.notification.dto.request.RegisterPushTokenRequest.builder()
                .token("ExponentPushToken[realToken777]")
                .deviceType("ANDROID")
                .deviceName("Samsung Galaxy S24")
                .build();

        var mockPushToken = com.englishsmart.notification.entity.PushToken.builder()
                .id(1L)
                .userId(77L)
                .token("ExponentPushToken[realToken777]")
                .platform(com.englishsmart.notification.enums.NotificationPlatform.ANDROID)
                .isActive(true)
                .build();

        when(pushTokenService.registerToken(eq(77L), any())).thenReturn(mockPushToken);

        var response = notificationController.registerPushToken(token, req);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        verify(pushTokenService).registerToken(eq(77L), eq(req));
    }

    @Test
    @DisplayName("Gửi Canonical Intent qua header X-Internal-Service thành công không cần JWT")
    void testSendCanonicalIntent_WithInternalServiceKey_Success() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "SmartEnglishInternalSecretKey2026");

        var intent = com.englishsmart.notification.dto.request.CanonicalNotificationIntent.builder()
                .eventId("evt-test-internal-1")
                .recipientId(99L)
                .producer("SYSTEM")
                .notificationType("AUTH_WELCOME")
                .title("Chào mừng")
                .body("Chào mừng bạn gia nhập SmartEnglish!")
                .priority(com.englishsmart.notification.enums.NotificationPriority.HIGH)
                .build();

        when(coreService.processIntent(any())).thenReturn(List.of());

        var response = notificationController.sendCanonicalIntent(null, "SmartEnglishInternalSecretKey2026", intent);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        verify(coreService).processIntent(any());
    }

    @Test
    @DisplayName("Gửi Canonical Intent với X-Internal-Service sai và không có JWT bị từ chối 401")
    void testSendCanonicalIntent_WithInvalidInternalServiceKey_Unauthorized() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "SmartEnglishInternalSecretKey2026");

        var intent = com.englishsmart.notification.dto.request.CanonicalNotificationIntent.builder()
                .eventId("evt-test-internal-2")
                .recipientId(99L)
                .producer("SYSTEM")
                .notificationType("AUTH_WELCOME")
                .title("Chào mừng")
                .body("Chào mừng bạn gia nhập SmartEnglish!")
                .priority(com.englishsmart.notification.enums.NotificationPriority.HIGH)
                .build();

        assertThrows(ResponseStatusException.class, () ->
                notificationController.sendCanonicalIntent(null, "wrong-key", intent)
        );
    }

    private com.englishsmart.notification.dto.request.SendEmailRequest emailRequest(String templateType) {
        return com.englishsmart.notification.dto.request.SendEmailRequest.builder()
                .to("someone@example.com")
                .subject("Test")
                .htmlContent("<p>test</p>")
                .templateType(templateType)
                .build();
    }

    @Test
    @DisplayName("Email mẫu mã xác thực: không có token bị từ chối")
    void sendOtpTemplateEmail_withoutToken_rejected() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "internal-test-key");
        for (String type : new String[]{"AUTH_OTP", "auth_otp", "PASSWORD_RESET"}) {
            assertThrows(ResponseStatusException.class,
                    () -> notificationController.sendEmail(null, null, emailRequest(type)));
        }
        verify(emailService, never()).sendEmail(any());
    }

    @Test
    @DisplayName("Email mẫu mã xác thực: học viên, giáo viên, quản trị viên đều không tự gửi được")
    void sendOtpTemplateEmail_withUserToken_forbidden() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "internal-test-key");
        for (String role : new String[]{"STUDENT", "TEACHER", "ADMIN"}) {
            String token = createTestToken(7L, role);
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> notificationController.sendEmail(token, null, emailRequest("AUTH_OTP")));
            assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode(), role + " must be forbidden");
        }
        verify(emailService, never()).sendEmail(any());
    }

    @Test
    @DisplayName("Email mẫu mã xác thực: service nội bộ có khóa đúng thì gửi được, sai khóa bị từ chối")
    void sendOtpTemplateEmail_internalService() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "internal-test-key");
        assertThrows(ResponseStatusException.class,
                () -> notificationController.sendEmail(null, "wrong-key", emailRequest("AUTH_OTP")));
        verify(emailService, never()).sendEmail(any());

        var response = notificationController.sendEmail(null, "internal-test-key", emailRequest("AUTH_OTP"));
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(emailService, times(1)).sendEmail(any());
    }

    @Test
    @DisplayName("Email thường (GENERAL): giáo viên, quản trị viên vẫn gửi được; học viên bị chặn")
    void sendGeneralEmail_rolesUnchanged() {
        ReflectionTestUtils.setField(jwtIdentityService, "internalSecret", "internal-test-key");
        assertEquals(HttpStatus.OK, notificationController
                .sendEmail(createTestToken(2L, "TEACHER"), null, emailRequest("GENERAL")).getStatusCode());
        assertEquals(HttpStatus.OK, notificationController
                .sendEmail(createTestToken(1L, "ADMIN"), null, emailRequest(null)).getStatusCode());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> notificationController
                .sendEmail(createTestToken(9L, "STUDENT"), null, emailRequest("GENERAL")));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(emailService, times(2)).sendEmail(any());
    }
}

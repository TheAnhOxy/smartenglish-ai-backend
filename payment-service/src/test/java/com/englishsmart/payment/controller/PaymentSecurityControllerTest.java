package com.englishsmart.payment.controller;

import com.englishsmart.payment.dto.request.SubscribeRequestDTO;
import com.englishsmart.payment.dto.request.UserRefundRequestDTO;
import com.englishsmart.payment.dto.response.AdminOrderDTO;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;
import com.englishsmart.payment.exception.GlobalExceptionHandling;
import com.englishsmart.payment.security.JwtIdentityService;
import com.englishsmart.payment.service.SubscriptionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PaymentSecurityControllerTest {

    private static final String TEST_SECRET = "testsecretkeywithmorethan32bytesforhs256securitytesting!";
    private static final String INTERNAL_SECRET = "test_internal_secret_key_123456";

    private MockMvc mockMvc;

    @Mock
    private SubscriptionService subscriptionService;

    private ObjectMapper objectMapper = new ObjectMapper();
    private JwtIdentityService identityService;
    private SubscriptionPlanController controller;

    private String userAToken;
    private String userBToken;
    private String teacherToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        identityService = new JwtIdentityService();
        ReflectionTestUtils.setField(identityService, "jwtSecret", TEST_SECRET);

        controller = new SubscriptionPlanController(subscriptionService, objectMapper, identityService);
        ReflectionTestUtils.setField(controller, "internalSecret", INTERNAL_SECRET);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandling())
                .build();

        SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));

        userAToken = "Bearer " + Jwts.builder()
                .subject("101")
                .claim("role", "STUDENT")
                .claim("displayName", "User A")
                .signWith(key)
                .compact();

        userBToken = "Bearer " + Jwts.builder()
                .subject("202")
                .claim("role", "STUDENT")
                .claim("displayName", "User B")
                .signWith(key)
                .compact();

        teacherToken = "Bearer " + Jwts.builder()
                .subject("303")
                .claim("role", "TEACHER")
                .claim("displayName", "Teacher Test")
                .signWith(key)
                .compact();

        adminToken = "Bearer " + Jwts.builder()
                .subject("1")
                .claim("role", "ADMIN")
                .claim("displayName", "Admin User")
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Bảo mật 1: User A không được xem đơn hàng của User B (403 Forbidden)")
    void testGetOrderById_UserACannotViewUserBOrder() throws Exception {
        AdminOrderDTO userBOrder = AdminOrderDTO.builder()
                .id(555L)
                .userId(202L) // Owned by User B
                .orderCode("SEAI555555")
                .amount(BigDecimal.valueOf(20000))
                .status("PENDING")
                .build();

        when(subscriptionService.getOrderById(555L)).thenReturn(userBOrder);

        mockMvc.perform(get("/payment/orders/555")
                        .header("Authorization", userAToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Bảo mật 2: Chủ sở hữu đơn hàng (User B) xem được đơn hàng của chính mình (200 OK)")
    void testGetOrderById_UserBViewsOwnOrder() throws Exception {
        AdminOrderDTO userBOrder = AdminOrderDTO.builder()
                .id(555L)
                .userId(202L)
                .orderCode("SEAI555555")
                .amount(BigDecimal.valueOf(20000))
                .status("PENDING")
                .build();

        when(subscriptionService.getOrderById(555L)).thenReturn(userBOrder);

        mockMvc.perform(get("/payment/orders/555")
                        .header("Authorization", userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderCode").value("SEAI555555"));
    }

    @Test
    @DisplayName("Bảo mật 3: User A không được yêu cầu hoàn tiền cho đơn hàng của User B (403 Forbidden)")
    void testRequestRefund_UserACannotRefundUserBOrder() throws Exception {
        AdminOrderDTO userBOrder = AdminOrderDTO.builder()
                .id(555L)
                .userId(202L)
                .orderCode("SEAI555555")
                .status("SUCCESS")
                .build();

        when(subscriptionService.getOrderById(555L)).thenReturn(userBOrder);

        UserRefundRequestDTO dto = new UserRefundRequestDTO();
        dto.setReason("Lý do hoàn tiền hợp lệ");
        dto.setBankName("MBBank");
        dto.setAccountNumber("123456789");
        dto.setAccountHolderName("USER A");

        mockMvc.perform(post("/payment/orders/555/request-refund")
                        .header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Bảo mật 4: User A không thể tắt gia hạn của User B (JWT subject quyết định identity)")
    void testCancelRenewal_UsesActorFromJwt_IgnoresAnyParam() throws Exception {
        SubscriptionStatusResponseDTO responseDto = SubscriptionStatusResponseDTO.builder()
                .userId(101L)
                .planId(2)
                .status("active")
                .cancelAtPeriodEnd(true)
                .build();

        when(subscriptionService.cancelRenewal(101L)).thenReturn(responseDto);

        // Client cố ý gửi userId=202 (User B) trong query param
        mockMvc.perform(post("/payment/subscriptions/cancel-renewal?userId=202")
                        .header("Authorization", userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(101));

        // Xác nhận subscriptionService chỉ nhận 101L (từ JWT), hoàn toàn bỏ qua 202L
        verify(subscriptionService, times(1)).cancelRenewal(101L);
        verify(subscriptionService, never()).cancelRenewal(202L);
    }

    @Test
    @DisplayName("Bảo mật 5: User orders endpoint lấy danh tính từ JWT, không cho phép User A xem User B")
    void testGetUserOrders_UsesActorFromJwt() throws Exception {
        when(subscriptionService.getUserOrders(101L)).thenReturn(List.of(
                AdminOrderDTO.builder().id(11L).userId(101L).orderCode("SEAI111").build()
        ));

        // Client cố tình gắn query userId=202
        mockMvc.perform(get("/payment/user/orders?userId=202")
                        .header("Authorization", userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].userId").value(101));

        verify(subscriptionService, times(1)).getUserOrders(101L);
        verify(subscriptionService, never()).getUserOrders(202L);
    }

    @Test
    @DisplayName("Bảo mật 6: Không cho học viên gọi API Admin (403 Forbidden)")
    void testAdminEndpoints_ForbiddenForStudent() throws Exception {
        mockMvc.perform(get("/payment/admin/plans")
                        .header("Authorization", userAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/payment/admin/stats")
                        .header("Authorization", userAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/payment/admin/users/101/grant-plan")
                        .header("Authorization", userAToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Bảo mật 7: Admin có quyền truy cập endpoint quản trị và cấp gói")
    void testAdminEndpoints_AllowedForAdmin() throws Exception {
        when(subscriptionService.adminGrantPlan(eq(101L), anyInt(), anyInt(), any(), eq(1L), any()))
                .thenReturn(SubscriptionStatusResponseDTO.builder()
                        .userId(101L)
                        .planId(2)
                        .status("active")
                        .isPremium(true)
                        .build());

        mockMvc.perform(post("/payment/admin/users/101/grant-plan")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\": 2, \"durationDays\": 30, \"reason\": \"Tặng giáo viên VIP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPremium").value(true));
    }

    @Test
    @DisplayName("Bảo mật 8: Giáo viên tự xem Quota qua JWT của mình")
    void testGetTeacherQuota_WithTeacherJwt_ReturnsOwnQuota() throws Exception {
        SubscriptionStatusResponseDTO quotaDto = SubscriptionStatusResponseDTO.builder()
                .userId(303L)
                .planId(2)
                .maxClasses(15)
                .maxStudents(100)
                .aiQuotaMonthly(50)
                .build();

        when(subscriptionService.getTeacherQuota(303L)).thenReturn(quotaDto);

        mockMvc.perform(get("/payment/teacher/quota")
                        .header("Authorization", teacherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maxClasses").value(15));

        verify(subscriptionService).getTeacherQuota(303L);
    }

    @Test
    @DisplayName("Bảo mật 9: teacher-service gọi Quota nội bộ qua X-Internal-Service")
    void testGetTeacherQuota_WithInternalSecret_ReturnsTargetQuota() throws Exception {
        SubscriptionStatusResponseDTO quotaDto = SubscriptionStatusResponseDTO.builder()
                .userId(888L)
                .planId(3)
                .maxClasses(50)
                .build();

        when(subscriptionService.getTeacherQuota(888L)).thenReturn(quotaDto);

        mockMvc.perform(get("/payment/teacher/quota?teacherId=888")
                        .header("X-Internal-Service", INTERNAL_SECRET))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maxClasses").value(50));

        verify(subscriptionService).getTeacherQuota(888L);
    }

    @Test
    @DisplayName("Bảo mật 10: Từ chối đăng ký / hạ về gói Starter (planId <= 1) qua API đăng ký gói (400 Bad Request)")
    void testSubscribePlan_PlanIdOne_ReturnsBadRequest() throws Exception {
        SubscribeRequestDTO request = new SubscribeRequestDTO();
        request.setPlanId(1);
        request.setPaymentMethod("SEPAY");

        mockMvc.perform(post("/payment/subscriptions/subscribe")
                        .header("Authorization", userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(subscriptionService, never()).subscribePlan(anyLong(), any(), any());
    }
}

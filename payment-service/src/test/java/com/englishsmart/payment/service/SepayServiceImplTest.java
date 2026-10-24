package com.englishsmart.payment.service;

import com.englishsmart.payment.config.SepayProperties;
import com.englishsmart.payment.dto.request.SepayWebhookPayload;
import com.englishsmart.payment.dto.response.SepayTransactionDTO;
import com.englishsmart.payment.entity.Order;
import com.englishsmart.payment.entity.SepayTransaction;
import com.englishsmart.payment.enums.OrderStatus;
import com.englishsmart.payment.repository.OrderRepository;
import com.englishsmart.payment.repository.SepayTransactionRepository;
import com.englishsmart.payment.repository.WebhookEventRepository;
import com.englishsmart.payment.service.impl.SepayServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SepayServiceImplTest {

    @Mock
    private SepayProperties sepayProperties;

    @Mock
    private SepayQrService sepayQrService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private SepayTransactionRepository sepayTransactionRepository;

    @Mock
    private WebhookEventRepository webhookEventRepository;

    @Mock
    private SubscriptionService subscriptionService;

    @Mock
    private InvoiceService invoiceService;

    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private SepayServiceImpl sepayService;

    private static final String TEST_TOKEN = "TEST_SEPAY_API_TOKEN_123456";

    @BeforeEach
    void setUp() {
        lenient().when(sepayProperties.getWebhookToken()).thenReturn(TEST_TOKEN);
    }

    @Test
    @DisplayName("Bảo mật 1: Xác thực Webhook SePay thành công khi Token hợp lệ")
    void testVerifyWebhookAuthorization_ValidToken_ReturnsTrue() {
        boolean validApikey = sepayService.verifyWebhookAuthorization("Apikey " + TEST_TOKEN);
        boolean validBearer = sepayService.verifyWebhookAuthorization("Bearer " + TEST_TOKEN);
        boolean validRaw = sepayService.verifyWebhookAuthorization(TEST_TOKEN);

        assertTrue(validApikey);
        assertTrue(validBearer);
        assertTrue(validRaw);
    }

    @Test
    @DisplayName("Bảo mật 1: Từ chối Webhook SePay khi Token sai hoặc rỗng")
    void testVerifyWebhookAuthorization_InvalidOrMissingToken_ReturnsFalse() {
        assertFalse(sepayService.verifyWebhookAuthorization("Apikey WRONG_TOKEN"));
        assertFalse(sepayService.verifyWebhookAuthorization(null));
        assertFalse(sepayService.verifyWebhookAuthorization(""));
        assertFalse(sepayService.verifyWebhookAuthorization("   "));
    }

    @Test
    @DisplayName("Bảo mật 2: Chống Replay Attack / Double Spending nhờ Idempotency Key")
    void testProcessSepayWebhook_DuplicateEvent_ReturnsTrueWithoutReprocessing() {
        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(9999L)
                .gateway("MBBank")
                .accountNumber("0987654321")
                .transferAmount(new BigDecimal("20000"))
                .content("SEAI849502 chuyen tien")
                .build();

        // Giả lập giao dịch eventId 9999 đã được xử lý trong DB
        when(webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", "9999")).thenReturn(true);

        boolean result = sepayService.processSepayWebhook(payload);

        assertTrue(result);
        // Đảm bảo không gạch nợ lại, không lưu lại vào bảng giao dịch
        verify(orderRepository, never()).findByOrderCodeForUpdate(anyString());
        verify(subscriptionService, never()).activateSubscriptionForOrder(any());
        verify(invoiceService, never()).issueInvoiceForOrder(any());
    }

    @Test
    @DisplayName("Bảo mật 3: Chống gian lận chuyển thiếu tiền (Underpaid Fraud)")
    void testProcessSepayWebhook_UnderpaidFraud_MarksPartiallyPaidAndDoesNotCompleteOrder() {
        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(1001L)
                .gateway("MBBank")
                .accountNumber("0987654321")
                .transferAmount(new BigDecimal("10000")) // Gói 20.000 nhưng chỉ chuyển 10.000
                .content("SEAI849502 thanh toan")
                .build();

        Order order = Order.builder()
                .id(101L)
                .orderCode("SEAI849502")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.PENDING)
                .build();

        when(webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", "1001")).thenReturn(false);
        when(orderRepository.findByOrderCodeForUpdate("SEAI849502")).thenReturn(Optional.of(order));

        boolean result = sepayService.processSepayWebhook(payload);

        assertTrue(result);
        // Đơn hàng KHÔNG được gạch nợ thành công
        assertNotEquals(OrderStatus.SUCCESS, order.getStatus());
        // Không kích hoạt VIP
        verify(subscriptionService, never()).activateSubscriptionForOrder(any());
        // Không xuất hóa đơn
        verify(invoiceService, never()).issueInvoiceForOrder(any());
        // Lưu sổ phụ với trạng thái PARTIALLY_PAID
        verify(sepayTransactionRepository).save(argThat(tx -> "PARTIALLY_PAID".equals(tx.getMatchStatus())));
    }

    @Test
    @DisplayName("Nghiệp vụ cốt lõi: Nhận tiền đủ gạch nợ tự động, kích hoạt gói VIP và lập Hóa đơn điện tử")
    void testProcessSepayWebhook_ValidPayment_CompletesOrderActivatesVipAndIssuesInvoice() {
        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(1002L)
                .gateway("MBBank")
                .accountNumber("0987654321")
                .transferAmount(new BigDecimal("20000"))
                .content("SEAI849502 ung ho")
                .transactionDate("2026-10-14 10:30:00")
                .build();

        Order order = Order.builder()
                .id(102L)
                .orderCode("SEAI849502")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.PENDING)
                .build();

        when(webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", "1002")).thenReturn(false);
        when(orderRepository.findByOrderCodeForUpdate("SEAI849502")).thenReturn(Optional.of(order));

        boolean result = sepayService.processSepayWebhook(payload);

        assertTrue(result);
        // Đơn hàng được cập nhật sang SUCCESS
        assertEquals(OrderStatus.SUCCESS, order.getStatus());
        assertEquals("SEPAY-1002", order.getGatewayTxnId());
        // Kích hoạt VIP
        verify(subscriptionService).activateSubscriptionForOrder(order);
        // Lập Hóa đơn điện tử NĐ 123
        verify(invoiceService).issueInvoiceForOrder(order);
        // Lưu sổ phụ với trạng thái MATCHED
        verify(sepayTransactionRepository).save(argThat(tx -> "MATCHED".equals(tx.getMatchStatus())));
    }

    @Test
    @DisplayName("Đối soát: Khớp lệnh thủ công khi học viên gõ nhầm mã đơn hàng")
    void testManualMatchTransaction_ValidOrder_MatchesOrderAndActivatesVip() {
        SepayTransaction tx = SepayTransaction.builder()
                .id(501L)
                .sepayId(8888L)
                .bankName("MBBank")
                .bankAccount("0987654321")
                .amountIn(new BigDecimal("20000"))
                .transactionContent("Nguyen Van A chuyen tien hoc phi") // Không có mã đơn
                .matchStatus("UNMATCHED")
                .build();

        Order order = Order.builder()
                .id(103L)
                .orderCode("SEAI999999")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.PENDING)
                .build();

        when(sepayTransactionRepository.findById(501L)).thenReturn(Optional.of(tx));
        when(orderRepository.findByOrderCode("SEAI999999")).thenReturn(Optional.of(order));
        when(sepayTransactionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SepayTransactionDTO dto = sepayService.manualMatchTransaction(501L, "SEAI999999");

        assertNotNull(dto);
        assertEquals(OrderStatus.SUCCESS, order.getStatus());
        assertEquals("MANUAL_MATCHED", tx.getMatchStatus());
        verify(subscriptionService).activateSubscriptionForOrder(order);
        verify(invoiceService).issueInvoiceForOrder(order);
    }

    @Test
    @DisplayName("Tra cứu trạng thái đơn hàng theo orderCode cho Mobile/Web Polling")
    void testGetOrderStatus_ValidOrder_ReturnsCorrectStatus() {
        Order order = Order.builder()
                .id(104L)
                .orderCode("SEAI123456")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.SUCCESS)
                .createdAt(OffsetDateTime.now())
                .build();

        when(orderRepository.findByOrderCode("SEAI123456")).thenReturn(Optional.of(order));

        Map<String, Object> statusMap = sepayService.getOrderStatus("SEAI123456");

        assertEquals("SEAI123456", statusMap.get("orderCode"));
        assertEquals("SUCCESS", statusMap.get("status"));
        assertTrue((Boolean) statusMap.get("isSuccess"));
    }

    @Test
    @DisplayName("Bảo mật 4: Chống Replay Attack khi đơn hàng không còn ở trạng thái PENDING")
    void testProcessSepayWebhook_NonPendingOrder_DoesNotReactivate() {
        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(2001L)
                .gateway("MBBank")
                .accountNumber("0987654321")
                .transferAmount(new BigDecimal("20000"))
                .content("SEAI849502 thanh toan")
                .build();

        // Đơn hàng đã ở trạng thái CANCELLED
        Order order = Order.builder()
                .id(105L)
                .orderCode("SEAI849502")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.CANCELLED)
                .build();

        when(webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", "2001")).thenReturn(false);
        when(orderRepository.findByOrderCodeForUpdate("SEAI849502")).thenReturn(Optional.of(order));

        boolean result = sepayService.processSepayWebhook(payload);

        assertTrue(result);
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(subscriptionService, never()).activateSubscriptionForOrder(any());
        verify(sepayTransactionRepository).save(argThat(tx -> "ALREADY_PROCESSED".equals(tx.getMatchStatus())));
    }

    @Test
    @DisplayName("Bảo mật 5: Mask thông tin số tài khoản ngân hàng nhạy cảm trong WebhookEvent")
    void testProcessSepayWebhook_MasksSensitiveAccountNumberInEvent() {
        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(3001L)
                .gateway("MBBank")
                .accountNumber("0987654321")
                .subAccount("1234567890")
                .transferAmount(new BigDecimal("20000"))
                .content("SEAI849502 ung ho")
                .build();

        Order order = Order.builder()
                .id(106L)
                .orderCode("SEAI849502")
                .amountFinal(new BigDecimal("20000"))
                .status(OrderStatus.PENDING)
                .build();

        when(webhookEventRepository.existsByGatewayAndGatewayEventId("SEPAY", "3001")).thenReturn(false);
        when(orderRepository.findByOrderCodeForUpdate("SEAI849502")).thenReturn(Optional.of(order));

        sepayService.processSepayWebhook(payload);

        verify(webhookEventRepository).save(argThat(evt -> {
            Map<String, Object> map = evt.getPayload();
            if (map == null) return false;
            String acc = String.valueOf(map.get("accountNumber"));
            String sub = String.valueOf(map.get("subAccount"));
            return acc.contains("*") && !acc.equals("0987654321")
                    && sub.contains("*") && !sub.equals("1234567890");
        }));
    }
}

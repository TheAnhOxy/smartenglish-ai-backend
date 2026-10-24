package com.englishsmart.payment.service;

import com.englishsmart.payment.client.NotificationProducerClient;
import com.englishsmart.payment.dto.response.SubscriptionStatusResponseDTO;
import com.englishsmart.payment.entity.Order;
import com.englishsmart.payment.entity.Subscription;
import com.englishsmart.payment.enums.OrderStatus;
import com.englishsmart.payment.enums.PaymentGateway;
import com.englishsmart.payment.enums.SubscriptionStatus;
import com.englishsmart.payment.repository.CouponRepository;
import com.englishsmart.payment.repository.OrderRepository;
import com.englishsmart.payment.repository.SubscriptionPlanRepository;
import com.englishsmart.payment.repository.SubscriptionRepository;
import com.englishsmart.payment.service.impl.SubscriptionServiceImpl;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private SubscriptionPlanRepository subscriptionPlanRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private NotificationProducerClient notificationProducerClient;

    @Mock
    private SepayQrService sepayQrService;

    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    @Test
    @DisplayName("Bảo mật & Nghiệp vụ: Gói thuê bao quá hạn tự động mất quyền Premium và chuyển trạng thái")
    void testReconcileExpiredSubscription_LosesPremiumWhenExpired() {
        OffsetDateTime past = OffsetDateTime.now().minusDays(5);
        Subscription expiredSub = Subscription.builder()
                .id(10L)
                .userId(888L)
                .planId(2) // Pro plan
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(false)
                .currentPeriodStart(past.minusDays(30))
                .currentPeriodEnd(past) // Past due!
                .build();

        when(subscriptionRepository.findByUserId(888L)).thenReturn(Optional.of(expiredSub));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(subscriptionPlanRepository.findByIsActiveTrueOrderBySortOrderAsc()).thenReturn(Collections.emptyList());

        SubscriptionStatusResponseDTO status = subscriptionService.getSubscriptionStatus(888L);

        // Trạng thái trong DB bị chuyển sang PAST_DUE
        assertEquals(SubscriptionStatus.PAST_DUE, expiredSub.getStatus());
        // Quyền hạn trả về mất Premium
        assertFalse(status.getIsPremium());
        // PlanId trả về bị hạ về Free/Starter (planId: 1)
        assertEquals(1, status.getPlanId());
        verify(subscriptionRepository).save(expiredSub);
    }

    @Test
    @DisplayName("Độ bền bỉ: Lỗi gửi thông báo thanh toán KHÔNG làm rollback kích hoạt gói VIP")
    void testActivateSubscriptionForOrder_NotificationFailureDoesNotRollback() {
        Order order = Order.builder()
                .id(999L)
                .userId(777L)
                .amountFinal(new BigDecimal("20000"))
                .orderCode("SEAI999")
                .gateway(PaymentGateway.SEPAY)
                .customerEmail("user777@smartenglish.vn")
                .status(OrderStatus.SUCCESS)
                .metadata(new HashMap<>(Map.of("planId", 2, "billingCycle", "MONTHLY")))
                .build();

        Subscription initialSub = Subscription.builder()
                .userId(777L)
                .planId(1)
                .status(SubscriptionStatus.ACTIVE)
                .build();

        when(subscriptionRepository.findByUserId(777L)).thenReturn(Optional.of(initialSub));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderRepository.findByUserIdOrderByCreatedAtDesc(777L)).thenReturn(Collections.emptyList());

        // Giả lập Notification Service bị lỗi mạng / sập kết nối HTTP
        doThrow(new RuntimeException("Notification-service connection timeout"))
                .when(notificationProducerClient).sendPaymentReceipt(any(), any(), any(), any(), any(), any(), any(), any());

        // Kích hoạt không được ném Exception ra ngoài làm rollback giao dịch DB
        assertDoesNotThrow(() -> subscriptionService.activateSubscriptionForOrder(order));

        // Subscription vẫn được nâng lên PlanId 2 thành công và lưu vào database
        assertEquals(2, initialSub.getPlanId());
        assertEquals(SubscriptionStatus.ACTIVE, initialSub.getStatus());
        assertNotNull(initialSub.getCurrentPeriodEnd());
        assertTrue(initialSub.getCurrentPeriodEnd().isAfter(OffsetDateTime.now()));
        verify(subscriptionRepository).save(initialSub);
    }
}

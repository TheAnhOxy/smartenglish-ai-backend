package com.englishsmart.payment.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationProducerClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.services.notification.url:${APP_SERVICES_NOTIFICATION_URL:http://smartenglish-notification-service:8086}}")
    private String notificationServiceUrl;

    @Value("${app.internal.secret}")
    private String internalSecret;

    public void sendPaymentReceipt(Long userId, String userEmail, String customerName, String planName, BigDecimal amount, String invoiceNo, String billingCycle, String gateway) {
        String formattedAmount = amount != null ? NumberFormat.getInstance(new Locale("vi", "VN")).format(amount) : "0";
        Map<String, Object> payload = new HashMap<>();
        payload.put("planName", planName != null ? planName : "Gói Premium");
        payload.put("amount", formattedAmount);
        payload.put("invoiceNo", invoiceNo != null ? invoiceNo : ("INV-" + System.currentTimeMillis()));
        payload.put("orderId", invoiceNo != null ? invoiceNo : ("INV-" + System.currentTimeMillis()));
        payload.put("billingCycle", billingCycle != null ? billingCycle : "MONTHLY");
        payload.put("userEmail", userEmail != null ? userEmail : "");
        payload.put("email", userEmail != null ? userEmail : "");
        payload.put("recipientEmail", userEmail != null ? userEmail : "");
        payload.put("customerName", customerName != null ? customerName : "Quý khách hàng");
        payload.put("gateway", gateway != null ? gateway : "VietQR Napas 24/7 (SePay)");

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-pay-" + invoiceNo);
        intent.put("producer", "PAYMENT");
        intent.put("notificationType", "PAYMENT_RECEIPT");
        intent.put("recipientId", userId);
        intent.put("templateKey", "payment_receipt");
        intent.put("title", "Biên lai thanh toán thành công gói " + planName);
        intent.put("body", "Bạn đã thanh toán thành công " + formattedAmount + " VNĐ cho gói " + planName + ". Mã hóa đơn: " + invoiceNo);
        intent.put("payload", payload);
        intent.put("recipientEmail", userEmail != null ? userEmail : "");
        intent.put("targetLink", "/app/giao-dich");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    public void sendPaymentReceipt(Long userId, String planName, BigDecimal amount, String invoiceNo, String billingCycle) {
        sendPaymentReceipt(userId, null, null, planName, amount, invoiceNo, billingCycle, "VietQR Napas 24/7 (SePay)");
    }

    public void sendRenewalCancelled(Long userId, String planName, OffsetDateTime expiryDate) {
        String expiryStr = expiryDate != null ? expiryDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "cuối kỳ";
        Map<String, Object> payload = new HashMap<>();
        payload.put("planName", planName != null ? planName : "Premium");
        payload.put("expiryDate", expiryStr);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-pay-cancel-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "PAYMENT");
        intent.put("notificationType", "PAYMENT_RENEWAL_CANCELLED");
        intent.put("recipientId", userId);
        intent.put("templateKey", "payment_renewal_cancelled");
        intent.put("title", "Đã tắt tự động gia hạn gói " + planName);
        intent.put("body", "Gói " + planName + " của bạn đã tắt gia hạn tự động. Bạn vẫn sử dụng đến hết ngày " + expiryStr);
        intent.put("payload", payload);
        intent.put("targetLink", "/settings");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH"));
        intent.put("priority", "NORMAL");
        intent.put("isMandatory", false);

        dispatchAsync(intent);
    }

    public void sendSubscriptionCancelledRefundPending(Long userId, String userEmail, String customerName,
                                                       String planName, BigDecimal refundAmount) {
        String plan = planName != null ? planName : "Premium";
        String amountText = refundAmount != null && refundAmount.signum() > 0
                ? NumberFormat.getInstance(new Locale("vi", "VN")).format(refundAmount) + " VNĐ"
                : null;
        String message = "Gói " + plan + " của bạn đã được hủy theo yêu cầu."
                + (amountText != null
                    ? " Toàn bộ " + amountText + " sẽ được hoàn về tài khoản của bạn trong thời gian sớm nhất sau khi bộ phận kế toán xác nhận."
                    : "");

        Map<String, Object> payload = new HashMap<>();
        payload.put("planName", plan);
        payload.put("message", message);
        payload.put("customerName", customerName != null ? customerName : "Quý khách hàng");
        payload.put("email", userEmail != null ? userEmail : "");
        payload.put("recipientEmail", userEmail != null ? userEmail : "");
        if (amountText != null) payload.put("amount", amountText);

        Map<String, Object> intent = new HashMap<>();
        intent.put("eventId", "evt-pay-cancel-refund-" + userId + "-" + System.currentTimeMillis());
        intent.put("producer", "PAYMENT");
        intent.put("notificationType", "PAYMENT_CANCELLED_REFUND_PENDING");
        intent.put("recipientId", userId);
        intent.put("templateKey", "payment_cancelled_refund_pending");
        intent.put("title", "Đã hủy gói " + plan);
        intent.put("body", message);
        intent.put("payload", payload);
        intent.put("recipientEmail", userEmail != null ? userEmail : "");
        intent.put("targetLink", "/app/giao-dich");
        intent.put("channels", List.of("IN_APP", "WEB", "PUSH", "EMAIL"));
        intent.put("priority", "HIGH");
        intent.put("isMandatory", true);

        dispatchAsync(intent);
    }

    private void dispatchAsync(Map<String, Object> intent) {
        try {
            String json = objectMapper.writeValueAsString(intent);
            String url = notificationServiceUrl + "/api/v1/notifications/intent";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Service", internalSecret)
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(res -> {
                        if (res.statusCode() >= 200 && res.statusCode() < 300) {
                            log.info("Payment -> NotificationService dispatch thành công: eventId={}, status={}",
                                    intent.get("eventId"), res.statusCode());
                        } else {
                            log.warn("Payment -> NotificationService dispatch thất bại: eventId={}, code={}, body={}",
                                    intent.get("eventId"), res.statusCode(), res.body());
                        }
                    })
                    .exceptionally(ex -> {
                        log.warn("Payment -> NotificationService kết nối không thành công (async fallback): {}", ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            log.warn("Lỗi chuẩn bị notification intent trong payment-service: {}", e.getMessage());
        }
    }
}

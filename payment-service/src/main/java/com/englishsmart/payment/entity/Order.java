package com.englishsmart.payment.entity;

import com.englishsmart.payment.enums.OrderStatus;
import com.englishsmart.payment.enums.PaymentGateway;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "orders", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính đơn hàng

    @Column(nullable = false)
    private Long userId; // Học viên mua gói

    @Column(precision = 12, scale = 2)
    private BigDecimal amountOriginal; // Giá gốc trước chiết khấu

    @Column(precision = 12, scale = 2)
    private BigDecimal discountAmount; // Số tiền được giảm trừ

    @Column(precision = 12, scale = 2)
    private BigDecimal amountFinal; // Số tiền thực trả cuối cùng

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentGateway gateway; // Cổng thanh toán sử dụng

    @Column(columnDefinition = "TEXT")
    private String gatewayTxnId; // Mã giao dịch trả về từ cổng thanh toán

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private OrderStatus status; // Trạng thái đơn hàng

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata; // Dữ liệu phản hồi bổ sung từ cổng thanh toán

    private OffsetDateTime refundedAt; // Thời điểm hoàn tiền

    @Column(columnDefinition = "TEXT")
    private String refundReason; // Lý do hoàn trả tiền

    @Column(columnDefinition = "TEXT")
    private String paymentUrl; // Đường dẫn thanh toán đơn hàng

    @Column(length = 50, unique = true)
    private String invoiceNumber; // Mã số hóa đơn tài chính

    @JdbcTypeCode(SqlTypes.INET)
    @Column(columnDefinition = "inet")
    private String ipAddress; // Địa chỉ IP người đặt hàng

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> deviceInfo; // Thông tin thiết bị mua hàng

    @Column(length = 30)
    private String affiliateCode; // Mã tiếp thị liên kết

    @Column(length = 100, unique = true)
    private String idempotencyKey; // Khóa chống trùng lặp giao dịch thanh toán

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm khởi tạo đơn hàng

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CouponUsage> couponUsages;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<WebhookEvent> webhookEvents;
}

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

    @Column(name = "order_code", length = 50, unique = true)
    private String orderCode; // Mã đơn hàng ngắn gọn làm cú pháp chuyển khoản VietQR (VD: KH2610051747)

    @Column(name = "qr_url", columnDefinition = "TEXT")
    private String qrUrl; // Đường dẫn ảnh VietQR động của SePay

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt; // Thời hạn thanh toán (mặc định 48 giờ)

    @Column(name = "customer_name", length = 150)
    private String customerName; // Họ tên học viên / người mua

    @Column(name = "customer_email", length = 150)
    private String customerEmail; // Email kích hoạt / nhận HĐĐT

    @Column(name = "customer_phone", length = 30)
    private String customerPhone; // Số điện thoại

    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String customerAddress; // Địa chỉ học viên

    @Column(name = "customer_tax_code", length = 30)
    private String customerTaxCode; // Mã số thuế (B2B)

    @Column(name = "course_name", length = 255)
    private String courseName; // Tên khóa học / gói đào tạo đăng ký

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

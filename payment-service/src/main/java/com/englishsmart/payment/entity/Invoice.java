package com.englishsmart.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "invoices", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 50)
    private String invoiceNumber; // Ví dụ: #5, INV-202610-00005

    @Column(name = "invoice_serial", nullable = false, length = 20)
    @Builder.Default
    private String invoiceSerial = "C26TIS"; // Ký hiệu theo NĐ 123

    @Column(name = "template_code", nullable = false, length = 20)
    @Builder.Default
    private String templateCode = "2"; // Mẫu số 2: Hóa đơn bán hàng

    @Column(name = "cqt_auth_code", length = 50)
    private String cqtAuthCode; // Mã xác thực Cơ quan Thuế (34 ký tự)

    @Column(name = "cqt_status", length = 30)
    @Builder.Default
    private String cqtStatus = "ISSUED"; // ISSUED, PENDING_CQT, FAILED

    @Column(length = 20)
    @Builder.Default
    private String status = "PAID"; // Trạng thái thanh toán

    @Column(name = "tax_rate_type", length = 20)
    @Builder.Default
    private String taxRateType = "KCT"; // KCT: Không chịu thuế GTGT cho Giáo dục

    @Column(name = "tax_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "amount_before_tax", precision = 12, scale = 2, nullable = false)
    private BigDecimal amountBeforeTax;

    @Column(name = "amount_final", precision = 12, scale = 2, nullable = false)
    private BigDecimal amountFinal;

    @Column(name = "amount_in_words", columnDefinition = "TEXT")
    private String amountInWords; // Số tiền bằng chữ

    @Column(name = "seller_name")
    @Builder.Default
    private String sellerName = "HỘ KINH DOANH TIẾNG ANH SMARTENGLISH AI";

    @Column(name = "seller_tax_code", length = 30)
    @Builder.Default
    private String sellerTaxCode = "066300009569";

    @Column(name = "seller_address", columnDefinition = "TEXT")
    @Builder.Default
    private String sellerAddress = "56/1 Đường số 5, Phường Linh Trung, Thành phố Thủ Đức, TP. Hồ Chí Minh";

    @Column(name = "customer_name", nullable = false, length = 150)
    private String customerName;

    @Column(name = "customer_email", length = 150)
    private String customerEmail;

    @Column(name = "customer_phone", length = 30)
    private String customerPhone;

    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String customerAddress;

    @Column(name = "customer_tax_code", length = 30)
    private String customerTaxCode;

    @Column(name = "payment_method", length = 50)
    @Builder.Default
    private String paymentMethod = "CK (VietQR Napas247)";

    @Column(name = "pdf_url", columnDefinition = "TEXT")
    private String pdfUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "issued_at")
    @Builder.Default
    private OffsetDateTime issuedAt = OffsetDateTime.now();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

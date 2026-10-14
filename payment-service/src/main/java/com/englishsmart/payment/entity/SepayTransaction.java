package com.englishsmart.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "sepay_transactions", schema = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SepayTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sepay_id", unique = true)
    private Long sepayId; // ID giao dịch do SePay sinh ra

    @Column(name = "bank_account", length = 50)
    private String bankAccount; // Số tài khoản ngân hàng nhận tiền

    @Column(name = "bank_name", length = 50)
    private String bankName; // MB, VCB, CTG, TCB, ACB...

    @Column(name = "amount_in", precision = 12, scale = 2, nullable = false)
    private BigDecimal amountIn; // Số tiền ghi có (chuyển vào)

    @Column(name = "transaction_content", nullable = false, columnDefinition = "TEXT")
    private String transactionContent; // Nội dung chuyển khoản gốc từ ngân hàng

    @Column(name = "extracted_order_code", length = 50)
    private String extractedOrderCode; // Mã đơn bóc tách được (VD: SE10892, KH2610...)

    @Column(name = "reference_code", length = 100)
    private String referenceCode; // FT / Ref code ngân hàng

    @Column(name = "match_status", length = 30)
    @Builder.Default
    private String matchStatus = "MATCHED"; // MATCHED, UNMATCHED, MANUAL_MATCHED, PARTIALLY_PAID

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order; // Đơn hàng đối soát liên kết

    @Column(name = "transaction_time", nullable = false)
    private OffsetDateTime transactionTime; // Thời điểm tiền về ngân hàng

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}

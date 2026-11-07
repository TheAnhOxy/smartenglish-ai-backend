package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminOrderDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String orderCode;
    private Long userId;
    private String studentName;
    private String customerName;
    private String customerRole;
    private String studentEmail;
    private String customerEmail;
    private String studentAvatar;
    private String plan;
    private String planName;
    private BigDecimal amount;
    private String gateway;
    private String gatewayTxnId;
    private String status;
    private String paymentMethod;
    private OffsetDateTime createdAt;
    private OffsetDateTime refundedAt;
    private String refundReason;
    private Integer courseProgress;
    private Integer purchaseAgeDays;
    private String supportTicket;
    private String courseName;
    private String qrUrl;
    private OffsetDateTime expiresAt;
    private String webhookLog;
    private BigDecimal refundAmount;
    private Integer refundPercent;
    private String refundBankName;
    private String refundAccountNumber;
    private String refundAccountHolderName;
    private String refundStatus;
    private String customerTaxCode;
    private String customerAddress;
    private String companyName;
    private String cancelReason;
    private BigDecimal amountOriginal;
    private BigDecimal discountAmount;
    private String voucherCode;
}

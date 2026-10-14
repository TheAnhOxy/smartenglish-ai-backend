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
public class SepayTransactionDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long sepayId;
    private String bankAccount;
    private String bankName;
    private BigDecimal amountIn;
    private String transactionContent;
    private String extractedOrderCode;
    private String referenceCode;
    private String matchStatus;
    private OffsetDateTime transactionTime;
    private Long orderId;
    private String orderCode;
}

package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponValidationResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean valid;
    private String code;
    private String discountType; // PERCENT, FIXED
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private BigDecimal originalPrice;
    private BigDecimal finalPrice;
    private String message;
}


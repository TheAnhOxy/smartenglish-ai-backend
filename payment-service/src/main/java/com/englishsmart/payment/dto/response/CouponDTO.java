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
public class CouponDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String code;
    private String description;
    private String discountType; // PERCENT, FIXED
    private BigDecimal discountValue;
    private Integer maxUses;
    private Integer usedCount;
    private OffsetDateTime validUntil;
    private String target; // "all", "teacher", "student"
    private String status; // "active", "expired", "disabled"
}

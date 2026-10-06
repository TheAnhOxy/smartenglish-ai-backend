package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPremiumStatsDTO {
    private BigDecimal monthlyRevenue;
    private Double revenueDelta;
    private Long activeSubscribers;
    private Long studentSubscribers;
    private Long teacherSubscribers;
    private Long activeCoupons;
    private Long couponRedemptions;
    private Double retentionRate;
}

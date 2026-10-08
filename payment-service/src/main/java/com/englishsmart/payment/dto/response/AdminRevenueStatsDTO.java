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
public class AdminRevenueStatsDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private BigDecimal totalRevenue;
    private BigDecimal monthlyRevenue;
    private Long totalTransactions;
    private BigDecimal averageOrderValue;
    private Double conversionRate;
    private Long activeSubscribers;
    private Double revenueDelta;

    // Reconciliation metrics
    private BigDecimal todayRevenue;
    private Double todayRevenueGrowth;
    private Long successfulTransactions;
    private Double successRate;
    private Long pendingRefundRequests;
}

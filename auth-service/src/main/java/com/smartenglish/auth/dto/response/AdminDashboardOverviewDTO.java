package com.smartenglish.auth.dto.response;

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
public class AdminDashboardOverviewDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private MetricItem dau;
    private MetricItem mau;
    private RevenueMetricItem monthlyRevenue;
    private MetricItem premiumConversionRate;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MetricItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private Number value;
        private Double changePercent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevenueMetricItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private BigDecimal value;
        private String currency;
        private Double changePercent;
    }
}

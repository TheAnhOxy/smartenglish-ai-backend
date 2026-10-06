package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlanDTO {

    private String id;
    private String target; // "student", "teacher", "bundle"
    private String name;
    private String badge;
    private BigDecimal priceMonthly;
    private BigDecimal priceYearly;
    private Integer durationMonths;

    // Quotas & Resource limits
    private Integer maxClasses;
    private Integer maxStudents;
    private Integer dailyAiChat;
    private Integer dailyAiSpeaking;
    private Integer weeklyAiWriting;
    private Integer dailyAiScan;
    private Integer aiQuotaMonthly;

    private Boolean isPopular;
    private Boolean isActive;
    private Integer sortOrder;

    // Feature toggles & items: [{ key, label, enabled }]
    private List<Map<String, Object>> features;

    // Compatibility fields for mobile / public clients
    public String getNameVi() {
        return name;
    }

    public BigDecimal getPriceVnd() {
        if (priceMonthly != null && priceMonthly.compareTo(BigDecimal.ZERO) > 0) {
            return priceMonthly;
        }
        return priceYearly != null ? priceYearly : BigDecimal.ZERO;
    }
}

package com.englishsmart.payment.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SubscriptionPlanDTO implements Serializable {
    private static final long serialVersionUID = 1L;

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

    private String nameVi;
    private BigDecimal priceVnd;

    // Compatibility fields for mobile / public clients
    public String getNameVi() {
        return nameVi != null ? nameVi : name;
    }

    public void setNameVi(String nameVi) {
        this.nameVi = nameVi;
    }

    public BigDecimal getPriceVnd() {
        if (priceVnd != null) return priceVnd;
        if (priceMonthly != null && priceMonthly.compareTo(BigDecimal.ZERO) > 0) {
            return priceMonthly;
        }
        return priceYearly != null ? priceYearly : BigDecimal.ZERO;
    }

    public void setPriceVnd(BigDecimal priceVnd) {
        this.priceVnd = priceVnd;
    }
}

package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlanDTO {

    private Integer planId;
    private String nameEn;
    private String nameVi;
    private String descriptionVi;
    private BigDecimal priceVnd;
    private String billingCycle; // MONTHLY, YEARLY, LIFETIME
    private Boolean isPopular;
    private List<String> features;
}

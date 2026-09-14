package com.englishsmart.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionStatusResponseDTO {

    private Long subscriptionId;
    private Long userId;
    private Integer planId;
    private String planName;
    private String status; // ACTIVE, PAST_DUE, CANCELLED, EXPIRED
    private OffsetDateTime currentPeriodStart;
    private OffsetDateTime currentPeriodEnd;
    private Boolean isPremium;
    private List<String> activeFeatures;
}

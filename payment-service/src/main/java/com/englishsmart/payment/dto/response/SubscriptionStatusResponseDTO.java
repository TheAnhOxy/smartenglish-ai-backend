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

    // Plan identity
    private Integer planId;
    private String planCode;   // e.g. "T-PLAN-STARTER", "T-PLAN-PRO", "S-PLAN-FREE"
    private String planName;
    private String planTarget; // "teacher" | "student"

    // Subscription timing
    private String status;     // ACTIVE, PAST_DUE, CANCELLED, EXPIRED
    private OffsetDateTime currentPeriodStart;
    private OffsetDateTime currentPeriodEnd;
    private Boolean isPremium;
    private Boolean cancelAtPeriodEnd;
    private Boolean autoRenew;
    private String billingCycle; // "MONTHLY" | "YEARLY"

    // ─── Teacher quota limits (from SubscriptionPlan) ────────────────────────
    /** Max number of classes teacher can create simultaneously */
    private Integer maxClasses;

    /** Max students per class */
    private Integer maxStudents;

    /** Monthly AI content generation quota (lesson gen, quiz gen, etc.) */
    private Integer aiQuotaMonthly;

    // ─── Student quota limits ────────────────────────────────────────────────
    private Integer dailyAiChat;
    private Integer dailyAiSpeaking;
    private Integer weeklyAiWriting;
    private Integer dailyAiScan;

    // Legacy feature list (keep for backward compat)
    private List<String> activeFeatures;

    // Latest order and transaction invoice info generated from subscription
    private AdminOrderDTO latestOrder;
}

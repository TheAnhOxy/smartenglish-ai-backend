package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscribeRequestDTO {

    private Integer planId;

    private String planCode; // e.g. "S-PLAN-YEARLY", "S-PLAN-MONTHLY", "T-PLAN-PRO"

    private String paymentMethod; // VNPAY, MOMO, STRIPE, STORE_KIT

    private String billingCycle; // MONTHLY | YEARLY

    private String customerName;

    private String customerEmail;

    private String customerPhone;
}

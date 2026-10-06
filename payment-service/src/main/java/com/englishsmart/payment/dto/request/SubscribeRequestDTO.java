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

    @NotNull(message = "ID gói dịch vụ không được để trống")
    private Integer planId;

    private String paymentMethod; // VNPAY, MOMO, STRIPE, STORE_KIT

    private String billingCycle; // MONTHLY | YEARLY
}

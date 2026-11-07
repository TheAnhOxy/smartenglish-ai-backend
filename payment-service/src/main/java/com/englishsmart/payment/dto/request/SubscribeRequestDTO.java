package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscribeRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Min(value = 1, message = "planId phải lớn hơn hoặc bằng 1")
    private Integer planId;

    @Size(max = 50, message = "planCode không được vượt quá 50 ký tự")
    private String planCode;

    @Size(max = 30, message = "paymentMethod không được vượt quá 30 ký tự")
    private String paymentMethod;

    @Pattern(regexp = "(?i)^(MONTHLY|YEARLY|LIFETIME)$|^$", message = "billingCycle phải là MONTHLY, YEARLY hoặc LIFETIME")
    private String billingCycle;

    @Size(max = 100, message = "customerName không được vượt quá 100 ký tự")
    private String customerName;

    @Email(message = "customerEmail không đúng định dạng email")
    @Size(max = 120, message = "customerEmail không được vượt quá 120 ký tự")
    private String customerEmail;

    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$|^$", message = "Số điện thoại không đúng định dạng (VD: 0912345678 hoặc +84912345678)")
    private String customerPhone;

    @Size(max = 50, message = "voucherCode không được vượt quá 50 ký tự")
    private String voucherCode;
}

package com.englishsmart.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManualMatchRequestDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Mã đơn hàng không được để trống")
    @Pattern(regexp = "^[A-Za-z0-9\\-_]{3,40}$", message = "Mã đơn hàng không hợp lệ (3-40 ký tự chữ, số, gạch ngang)")
    private String orderCode;
}

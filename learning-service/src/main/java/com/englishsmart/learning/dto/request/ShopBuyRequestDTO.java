package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShopBuyRequestDTO {

    @NotBlank(message = "Mã vật phẩm không được để trống")
    private String itemId;

    @Builder.Default
    private Integer quantity = 1;
}

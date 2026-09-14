package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShopItemResponseDTO {

    private String itemId;
    private String nameVi;
    private String descriptionVi;
    private String iconUrl;
    private Integer priceGems;
    private Integer priceCoins;
    private String itemType; // STREAK_FREEZE, HEART_REFILL, XP_BOOST
}

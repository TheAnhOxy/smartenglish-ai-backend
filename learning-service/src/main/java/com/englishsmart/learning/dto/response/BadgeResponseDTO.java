package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BadgeResponseDTO {

    private Long id;
    private String slug;
    private String nameVi;
    private String descriptionVi;
    private String category;
    private String rarity;
    private Integer xpReward;
    private Boolean isEarned;
    private OffsetDateTime earnedAt;
}

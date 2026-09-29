package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayQuotaResponseDTO {
    private Long userId;
    private Integer dailyLimit;
    private Integer usedDailyChats;
    private Integer remainingDailyChats;
    private Boolean isPremium;
}

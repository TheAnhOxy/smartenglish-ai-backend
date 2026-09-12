package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyQuestResponseDTO {

    private Long id;
    private LocalDate challengeDate;
    private String theme;
    private String difficulty;
    private Integer totalXpReward;
    private List<Map<String, Object>> tasks;
    private Boolean isClaimed;
}

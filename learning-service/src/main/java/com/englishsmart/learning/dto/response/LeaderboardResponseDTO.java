package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardResponseDTO {

    private String leagueName;
    private Integer weekNumber;
    private Integer userRank;
    private Integer userWeeklyXp;
    private List<Map<String, Object>> rankList;
}

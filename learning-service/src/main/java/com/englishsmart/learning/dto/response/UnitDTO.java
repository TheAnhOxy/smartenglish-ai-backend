package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnitDTO {
    private String id;
    private Integer unitNumber;
    private String titleVi;
    private String titleEn;
    private String descriptionVi;
    private Boolean isPremium;
    private String status; // 'completed' | 'current' | 'unlocked' | 'locked'
    private String iconType; // 'star' | 'grad' | 'book' | 'speech' | 'crown'
    private Integer totalLessons;
    private Integer completedLessons;
    private Integer xpReward;
    private List<String> lessonIds;
}

package com.smartenglish.auth.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningSettingsDTO {

    private String cefrLevel;
    private String targetGoal;
    private Short dailyGoalXp;
    private String uiLanguage;
    private String timezone;
    private String ttsVoice;
    private BigDecimal ttsSpeed;
}

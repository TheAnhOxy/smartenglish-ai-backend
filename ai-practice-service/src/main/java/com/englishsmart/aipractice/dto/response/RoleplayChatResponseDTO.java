package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayChatResponseDTO {

    private Long sessionId;
    private Long scenarioId;
    private String aiPersona;
    private String aiResponseText;
    private Short turnCount;
    private BigDecimal overallScore;
    private Integer grammarErrors;
    private Integer vocabSuggestions;
    private List<String> feedbackPoints;
    private BigDecimal completionRate;

    // Daily speaking quota fields (max 20 chats/day for free learners across all scenarios)
    private Integer dailyLimit;
    private Integer usedDailyChats;
    private Integer remainingDailyChats;
}

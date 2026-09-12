package com.englishsmart.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionResponseDTO {

    private Long id;
    private String questionType;
    private List<Map<String, Object>> options;
    private String correctAnswer;
    private String explanationVi;
    private String skillTag;
    private String grammarPoint;
    private Short distractorQuality;
    private Integer timesUsed;
    private BigDecimal correctRate;
}

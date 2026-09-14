package com.englishsmart.learning.dto.response;

import com.englishsmart.learning.enums.QuestionType;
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
public class AdminQuestionResponseDTO {
    private Long id;
    private Long quizId;
    private QuestionType questionType;
    private List<Map<String, Object>> options;
    private String correctAnswer;
    private String explanationVi;
    private String skillTag;
    private String grammarPoint;
    private Short distractorQuality;
    private Integer timesUsed;
    private BigDecimal correctRate;
}

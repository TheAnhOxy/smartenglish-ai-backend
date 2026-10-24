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
public class StudentAssessmentResponseDTO {

    private Integer overallMasteryScore;
    private String levelClassification;
    private String summaryInsight;
    private Integer completedLessonsCount;
    private Integer vocabularyReviewedCount;
    private Integer totalMistakesRecorded;
    private List<WeakVocabularyItemDTO> weakVocabulary;
    private List<WeaknessDetailDTO> weaknesses;
    private List<String> strengths;
    private List<RemedialQuizDTO> remedialQuizzes;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeakVocabularyItemDTO {
        private String word;
        private String meaning;
        private Integer lapsesCount;
        private String example;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WeaknessDetailDTO {
        private String id;
        private String category;       // "Grammar", "Collocation", "Preposition", "Tense", etc.
        private String ruleName;       // E.g. "Thì Quá khứ đơn & Hiện tại hoàn thành"
        private String description;    // Explanation of recurring error
        private Integer mistakeCount;  // How many times failed
        private String sampleMistake;  // E.g. "I have saw him yesterday"
        private String correctiveRule; // E.g. "Dùng quá khứ đơn (saw) với mốc thời gian xác định (yesterday)"
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RemedialQuizDTO {
        private String id;
        private String question;
        private List<String> options;
        private String correctAnswer;
        private String explanation;
        private String targetTopic;
    }
}

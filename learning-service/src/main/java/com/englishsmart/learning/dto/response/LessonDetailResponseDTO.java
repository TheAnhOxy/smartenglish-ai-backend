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
public class LessonDetailResponseDTO {
    private String id;
    private String unitId;
    private String chapterId;
    private String titleVi;
    private String titleEn;
    private String chapterTitleVi;
    private String cefrLevel;
    private Integer xpReward;
    private Integer estimatedMin;
    private Boolean isCompleted;
    private String summaryVi;

    // Detailed pedagogical content
    private List<Map<String, Object>> grammarNotes;
    private List<Map<String, Object>> vocabularyList;
    private List<Map<String, Object>> dialogues;
    private List<Map<String, Object>> practiceQuestions;
    private List<Map<String, Object>> videos;
}

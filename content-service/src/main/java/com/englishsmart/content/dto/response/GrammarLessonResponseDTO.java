package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrammarLessonResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String topic;
    private String cefrLevel;
    private String description;
    private String formula;
    private List<String> keyRules;
    private List<Map<String, String>> examples;
    private List<Map<String, Object>> sampleExercises;
    private Integer exerciseCount;
    private String status;
    private Long createdBy;
    private String authorName;
    private String authorEmail;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
}

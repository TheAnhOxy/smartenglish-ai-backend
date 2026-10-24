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
public class PronunciationLessonResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String title;
    private String ipaSymbol;
    private String category;
    private String cefrLevel;
    private String description;
    private String mouthShapeGuide;
    private Integer aiMinScoreThreshold;
    private List<Map<String, Object>> sampleWords;
    private List<Map<String, Object>> sampleSentences;
    private String audioSampleUrl;
    private String imageUrl;
    private String status;
    private Integer audioSampleCount;
    private Long createdBy;
    private String authorName;
    private String authorEmail;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
}


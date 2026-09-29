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
public class ReadingPassageResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String titleVi;
    private String titleEn;
    private String topic;
    private String cefrLevel;
    private String passageText;
    private String description;
    private Integer wordCount;
    private Short estimatedMin;
    private Integer xpReward;
    private List<Map<String, Object>> keyVocabulary;
    private List<Map<String, Object>> questions;
    private Integer questionCount;
    private String status;
    private Long createdBy;
    private String authorName;
    private String authorEmail;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
}

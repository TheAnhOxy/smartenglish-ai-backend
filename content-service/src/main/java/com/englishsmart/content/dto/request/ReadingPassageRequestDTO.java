package com.englishsmart.content.dto.request;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReadingPassageRequestDTO {
    private String titleVi;
    private String titleEn;
    private String cefrLevel;
    private Long topicId;
    private String passageText;
    private List<Map<String, Object>> keyVocabulary;
    private List<Map<String, Object>> questions;
    private Short estimatedMin;
    private Integer xpReward;
}

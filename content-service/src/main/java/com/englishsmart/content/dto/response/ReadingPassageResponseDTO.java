package com.englishsmart.content.dto.response;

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
public class ReadingPassageResponseDTO {

    private Long id;
    private String titleEn;
    private String titleVi;
    private String cefrLevel;
    private String topicName;
    private String passageText;
    private List<Map<String, Object>> keyVocabulary;
    private List<Map<String, Object>> questions;
    private Short estimatedMin;
    private Integer xpReward;
}

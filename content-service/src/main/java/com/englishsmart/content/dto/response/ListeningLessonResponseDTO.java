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
public class ListeningLessonResponseDTO {

    private Long id;
    private String titleEn;
    private String titleVi;
    private String cefrLevel;
    private String audioUrl;
    private Integer durationSec;
    private Double defaultPlaybackSpeed;
    private List<Map<String, Object>> syncedTranscripts;
    private List<Map<String, Object>> questions;
    private Short estimatedMin;
    private Integer xpReward;
}

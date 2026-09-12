package com.englishsmart.content.dto.request;

import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListeningLessonRequestDTO {
    private String titleVi;
    private String titleEn;
    private String cefrLevel;
    private Long topicId;
    private String audioUrl;
    private Integer durationSec;
    private Double defaultPlaybackSpeed;
    private List<Map<String, Object>> syncedTranscripts;
    private List<Map<String, Object>> questions;
    private Short estimatedMin;
    private Integer xpReward;
}

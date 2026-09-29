package com.englishsmart.content.dto.response;

import com.englishsmart.content.entity.ListeningLesson;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListeningLessonResponseDTO {

    private Long id;
    private String title;
    private String titleVi;
    private String titleEn;
    private String description;
    private String cefrLevel;
    private String topic;
    private String category;
    private String accent;
    private Integer durationSec;
    private String duration;
    private Double defaultPlaybackSpeed;
    private Short estimatedMin;
    private Integer xpReward;
    private String audioUrl;
    private String imageUrl;
    private String transcript;
    private List<Map<String, Object>> syncedTranscripts;
    private Map<String, Object> voiceConfig;
    private List<Map<String, Object>> questions;
    private List<Integer> waveform;
    private String status;
    private String authorName;
    private String authorEmail;
    private Boolean isDeleted;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static ListeningLessonResponseDTO fromEntity(ListeningLesson entity) {
        if (entity == null) return null;

        List<Integer> wave = List.of(8, 16, 12, 22, 15, 9, 20, 14, 25, 11, 18, 13, 7, 19, 10);
        int estMin = entity.getDurationSec() != null ? Math.max(1, entity.getDurationSec() / 60) : 5;

        return ListeningLessonResponseDTO.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .titleVi(entity.getTitle())
                .titleEn(entity.getTitle())
                .description(entity.getDescription())
                .cefrLevel(entity.getCefrLevel() != null ? entity.getCefrLevel() : "B1")
                .topic(entity.getTopic() != null ? entity.getTopic() : "Kinh doanh")
                .category(entity.getCategory() != null ? entity.getCategory() : "CONVERSATION")
                .accent(entity.getAccent() != null ? entity.getAccent() : "US Accent")
                .durationSec(entity.getDurationSec() != null ? entity.getDurationSec() : 60)
                .duration(entity.getDuration() != null ? entity.getDuration() : "01:00")
                .defaultPlaybackSpeed(1.0)
                .estimatedMin((short) estMin)
                .xpReward(40)
                .audioUrl(entity.getAudioUrl())
                .imageUrl(entity.getImageUrl())
                .transcript(entity.getTranscript())
                .syncedTranscripts(entity.getSyncedTranscripts() != null ? entity.getSyncedTranscripts() : new ArrayList<>())
                .voiceConfig(entity.getVoiceConfig())
                .questions(entity.getQuestions() != null ? entity.getQuestions() : new ArrayList<>())
                .waveform(wave)
                .status(entity.getStatus() != null ? entity.getStatus() : "published")
                .authorName(entity.getAuthorName() != null ? entity.getAuthorName() : "Hệ thống SmartEnglish")
                .authorEmail(entity.getAuthorEmail() != null ? entity.getAuthorEmail() : "system@smartenglish.vn")
                .isDeleted(entity.getIsDeleted() != null ? entity.getIsDeleted() : false)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

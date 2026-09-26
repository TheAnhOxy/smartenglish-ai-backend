package com.englishsmart.content.dto.response;

import com.englishsmart.content.entity.AiContent;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiContentResponseDTO {

    private String id;
    private String type;
    private String title;
    private String content;
    private String definition;
    private String level;
    private List<Map<String, Object>> questions;
    private String geminiPrompt;
    private String status;
    private String rejectionReason;
    private Integer confidenceScore;
    private String createdBy;
    private String approvedBy;
    private OffsetDateTime approvedAt;
    private String deletedBy;
    private OffsetDateTime deletedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public static AiContentResponseDTO fromEntity(AiContent entity) {
        if (entity == null) return null;
        return AiContentResponseDTO.builder()
                .id(entity.getId())
                .type(entity.getType())
                .title(entity.getTitle())
                .content(entity.getContent())
                .definition(entity.getDefinition() != null ? entity.getDefinition() : entity.getContent())
                .level(entity.getLevel())
                .questions(entity.getQuestions())
                .geminiPrompt(entity.getGeminiPrompt())
                .status(entity.getStatus())
                .rejectionReason(entity.getRejectionReason())
                .confidenceScore(entity.getConfidenceScore())
                .createdBy(entity.getCreatedBy())
                .approvedBy(entity.getApprovedBy())
                .approvedAt(entity.getApprovedAt())
                .deletedBy(entity.getDeletedBy())
                .deletedAt(entity.getDeletedAt())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

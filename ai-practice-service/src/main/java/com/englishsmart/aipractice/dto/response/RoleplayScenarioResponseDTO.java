package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayScenarioResponseDTO {

    private Long id;
    private String titleEn;
    private String titleVi;
    private String descriptionEn;
    private String descriptionVi;
    private String category;
    private String cefrLevel;
    private String aiPersona;
    private String partnerName;
    private String partnerRole;
    private String partnerAvatarUrl;
    private String openingLine;
    private List<String> suggestedKeywords;
    private String userGuideText;
    private String systemPrompt;
    private String defaultVoice;
    private String defaultSpeed;
    private Boolean allowAutoEnd;
    private String imageUrl;
    private Boolean isPremium;
    private Boolean isPublished;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

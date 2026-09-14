package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicExploreResponseDTO {

    private Long id;
    private String slug;
    private String nameVi;
    private String nameEn;
    private String iconEmoji;
    private String colorHex;
    private String difficultyLevel;
    private String imageUrl;
    private Integer wordCount;
    private Boolean isPremium;
}

package com.englishsmart.learning.dto.response;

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
public class DeckResponseDTO {

    private Long id;
    private Long userId;
    private String name;
    private String description;
    private String source;
    private Boolean isPublic;
    private Boolean isPremium;
    private Integer cardCount;
    private String sharedCode;
    private String targetExam;
    private String studyMode;
    private OffsetDateTime createdAt;
    private List<DeckCardResponseDTO> cards;
}

package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordDetailResponseDTO {

    private Long id;
    private String word;
    private String ipaUs;
    private String ipaUk;
    private String audioUsUrl;
    private String audioUkUrl;
    private String partOfSpeech;
    private String cefrLevel;
    private Integer frequencyRank;
    private String imageUrl;
    private Long topicId;
    private String topicName;
    private String syllables;
    private BigDecimal difficultyScore;
    private Boolean isIrregularVerb;
    private String pluralForm;
    private String register;
    private List<String> tags;
    private List<WordMeaningDTO> meanings;
    private List<WordExampleDTO> examples;
    private List<PhraseDTO> phrases;
}

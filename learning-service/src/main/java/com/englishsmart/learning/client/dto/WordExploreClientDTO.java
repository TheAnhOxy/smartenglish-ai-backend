package com.englishsmart.learning.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class WordExploreClientDTO {
    private Long id;
    private String word;
    private String ipaUs;
    private String ipaUk;
    private String audioUsUrl;
    private String audioUkUrl;
    private String partOfSpeech;
    private String cefrLevel;
    private String imageUrl;
    private Long topicId;
    private String topicName;
    private List<WordMeaningClientDTO> meanings;
    private List<WordExampleClientDTO> examples;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WordMeaningClientDTO {
        private String meaningVi;
        private String meaningEn;
        private String usageNote;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WordExampleClientDTO {
        private String sentenceEn;
        private String sentenceVi;
    }
}

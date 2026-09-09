package com.englishsmart.content.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordRequestDTO {
    private String word;
    private String pronunciation;
    private String partOfSpeech;
    private String cefrLevel;
    private String vietnameseMeaning;
    private String englishMeaning;
    private String topic;
    private String exampleEn;
    private String exampleVi;
    private String audioUrl;
    private String synonyms;
    private String antonyms;
    private List<Object> exercises;
}

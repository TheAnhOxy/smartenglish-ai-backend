package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordExtractDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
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
    private Boolean isDuplicate;
    private String status;
    private String statusMessage;
    private List<Object> exercises;
}

package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordResponseDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private String word;
    private String pronunciation;
    private String partOfSpeech;
    private String vietnameseMeaning;
    private String englishMeaning;
    private String cefrLevel;
    private String topic;
    private String audioUrl;
    private String exampleEn;
    private String exampleVi;
    private OffsetDateTime createdAt;
    private List<Object> exercises;
}

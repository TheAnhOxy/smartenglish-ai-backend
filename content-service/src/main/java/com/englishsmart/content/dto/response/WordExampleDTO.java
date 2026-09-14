package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordExampleDTO {

    private Long id;
    private String sentenceEn;
    private String sentenceVi;
    private String difficulty;
    private String cefrLevel;
    private String audioUrl;
    private Boolean isFeatured;
}

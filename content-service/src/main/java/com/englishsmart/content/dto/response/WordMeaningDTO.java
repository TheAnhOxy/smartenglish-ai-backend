package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WordMeaningDTO {

    private Long id;
    private String meaningVi;
    private String meaningEn;
    private String usageNote;
    private String partOfSpeech;
    private String domain;
    private String exampleVi;
    private Short sortOrder;
}

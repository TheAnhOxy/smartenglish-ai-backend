package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhraseDTO {

    private Long id;
    private String phraseEn;
    private String phraseVi;
    private String phraseType;
    private String cefrLevel;
    private String exampleEn;
    private String exampleVi;
}

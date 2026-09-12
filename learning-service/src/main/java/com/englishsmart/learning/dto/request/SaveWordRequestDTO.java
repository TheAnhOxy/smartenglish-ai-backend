package com.englishsmart.learning.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveWordRequestDTO {
    private Long wordId;
    private String word;
    private String meaningVi;
    private String ipa;
    private String exampleEn;
    private String exampleVi;
    private String userNote;
    private Long targetDeckId;
}

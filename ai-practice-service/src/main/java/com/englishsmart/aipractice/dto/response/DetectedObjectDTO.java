package com.englishsmart.aipractice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectedObjectDTO {

    private Long id;
    private Long wordId;
    private String wordEn;
    private String wordVi;
    private String ipaUs;
    private String audioUsUrl;
    private BigDecimal confidence;
    private Map<String, Object> boundingBox;
    private Map<String, Object> generatedExamples;
}

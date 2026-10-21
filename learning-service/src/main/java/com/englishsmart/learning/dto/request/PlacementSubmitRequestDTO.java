package com.englishsmart.learning.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlacementSubmitRequestDTO {

    private Long attemptId;
    private Long examId;
    private Map<String, String> answers;
    private Integer timeSpentSeconds;

    // Client-sent score or CEFR are ignored by backend zero-trust policy
    private Double score;
    private String cefrLevel;
}

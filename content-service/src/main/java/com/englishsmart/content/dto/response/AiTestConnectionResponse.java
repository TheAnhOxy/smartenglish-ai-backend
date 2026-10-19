package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiTestConnectionResponse {
    private Boolean success;
    private Long latencyMs;
    private String provider;
    private String model;
    private String message;
}

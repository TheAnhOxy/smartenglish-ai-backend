package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiKeyConfigDTO {
    private String id;
    private String provider; // "gemini", "groq", "openrouter", "openai"
    private String label;
    private String keyMasked; // e.g. "gsk_abc••••••••xyz"
    private String model;
    private Boolean isActive;
    private Boolean isFallback;
    private String status; // "ACTIVE", "STANDBY", "ERROR"
    private Integer dailyUsage;
    private Integer quotaLimit;
    private Long lastLatencyMs;
    private String lastCall;
}

package com.englishsmart.content.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSystemConfigRequest {
    private String activeProvider; // "gemini", "groq", "openrouter", "openai"
    private String primaryModel;
    private String fallbackModel;
    private Double temperature;
    private Integer maxOutputTokens;
    private Boolean autoFallbackEnabled;
    private List<AiKeyConfigRequest> keys;
}

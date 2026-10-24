package com.englishsmart.content.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiSystemConfigDTO {
    private String activeProvider; // "gemini", "groq", "openrouter", "openai"
    private String primaryModel;
    private String fallbackModel;
    private Double temperature;
    private Integer maxOutputTokens;
    private Boolean autoFallbackEnabled;
    private List<AiKeyConfigDTO> keys;
}

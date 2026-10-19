package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiKeyConfigRequest {
    private String id;

    @NotBlank(message = "Nhà cung cấp AI không được để trống")
    private String provider; // "gemini", "groq", "openrouter", "openai"

    @NotBlank(message = "Tên gợi nhớ cho khóa không được để trống")
    private String label;

    private String apiKey; // Full API key from admin UI

    private String model; // Optional preferred model for this key

    private Boolean isActive;

    private Boolean isFallback;

    private Integer quotaLimit;
}

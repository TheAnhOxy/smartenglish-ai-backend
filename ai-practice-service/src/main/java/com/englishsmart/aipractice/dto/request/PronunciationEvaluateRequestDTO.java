package com.englishsmart.aipractice.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PronunciationEvaluateRequestDTO {

    @NotBlank(message = "Nội dung câu mẫu không được để trống")
    private String targetText;

    private String targetIpa;
    private String audioBase64;
    private String audioUrl;
    private String sessionType; // SINGLE_WORD, SENTENCE, ROLEPLAY
}

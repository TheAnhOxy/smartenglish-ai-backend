package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiContentRequestDTO {

    private String id;

    @NotBlank(message = "Loại học liệu không được để trống")
    private String type;

    @NotBlank(message = "Tiêu đề không được để trống")
    private String title;

    private String content;

    private String definition;

    @Builder.Default
    private String level = "B2";

    private List<Map<String, Object>> questions;

    private String geminiPrompt;

    private Integer confidenceScore;

    private String createdBy;
}

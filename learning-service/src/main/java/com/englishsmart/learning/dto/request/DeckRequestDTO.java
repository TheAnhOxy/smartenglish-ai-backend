package com.englishsmart.learning.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeckRequestDTO {

    @NotBlank(message = "Tên bộ thẻ không được để trống")
    private String name;

    private String description;
    private String source;
    private Boolean isPublic;
    private String targetExam;
    private String studyMode;
}

package com.englishsmart.content.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiLessonPromptRequest {
    private String prompt;
    private String lessonType;
    private String currentTitle;
}

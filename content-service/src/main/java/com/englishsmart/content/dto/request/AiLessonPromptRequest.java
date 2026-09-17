package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiLessonPromptRequest {

    @NotBlank(message = "Câu lệnh nhắc (prompt) AI không được để trống")
    @Size(max = 2000, message = "Câu lệnh nhắc không được vượt quá 2000 ký tự")
    private String prompt;

    @NotBlank(message = "Thể loại bài học cần tạo không được để trống")
    private String lessonType;

    private String currentTitle;
}

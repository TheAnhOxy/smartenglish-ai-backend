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
public class AiGenerateScenarioRequestDTO {

    @NotBlank(message = "Prompt hoặc chủ đề kịch bản không được để trống")
    private String topicPrompt; // VD: Chào hỏi đồng nghiệp mới ngày đầu tiên đi làm

    private String cefrLevel; // A1, A2, B1, B2, C1, C2

    private String category; // Công việc, Đời sống, Du lịch, Luyện thi...
}

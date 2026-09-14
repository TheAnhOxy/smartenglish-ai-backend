package com.englishsmart.aipractice.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiChatRequestDTO {

    @NotBlank(message = "Tin nhắn không được để trống")
    private String message;

    /** CEFR level of the learner, e.g. "B1" */
    private String cefrLevel;

    /** Free-form topic / focus area */
    private String topic;

    /** Prior conversation history [{role: "user"|"model", content: "..."}] */
    private List<Map<String, Object>> history;
}

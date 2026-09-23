package com.englishsmart.aipractice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleplayChatRequestDTO {

    @NotNull(message = "ID kịch bản không được để trống")
    private Long scenarioId;

    private Long sessionId;

    @NotBlank(message = "Nội dung phản hồi không được để trống")
    private String userText;

    private String userAudioBase64;

    private Boolean isPremium;
}

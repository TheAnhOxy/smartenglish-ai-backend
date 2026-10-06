package com.englishsmart.content.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiChatMessageRequest {
    @NotBlank(message = "Nội dung tin nhắn không được để trống")
    @Size(max = 12000, message = "Tin nhắn không được vượt quá 12.000 ký tự")
    private String content;
}

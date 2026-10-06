package com.englishsmart.content.dto.response;

import lombok.*;
import java.time.OffsetDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AiChatMessageDTO {
    private Long id;
    private String role;
    private String content;
    private String status;
    private OffsetDateTime createdAt;
}

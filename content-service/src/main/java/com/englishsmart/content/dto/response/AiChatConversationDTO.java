package com.englishsmart.content.dto.response;

import lombok.*;
import java.time.OffsetDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AiChatConversationDTO {
    private Long id;
    private String title;
    private String summary;
    private OffsetDateTime lastMessageAt;
    private OffsetDateTime createdAt;
}

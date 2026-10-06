package com.englishsmart.content.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AiChatReplyDTO {
    private AiChatConversationDTO conversation;
    private AiChatMessageDTO userMessage;
    private AiChatMessageDTO assistantMessage;
    private AiChatQuotaDTO quota;
}

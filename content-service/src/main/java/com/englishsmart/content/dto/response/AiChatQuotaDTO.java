package com.englishsmart.content.dto.response;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AiChatQuotaDTO {
    private int used;
    private int limit;
    private int remaining;
    private String resetAt;
}

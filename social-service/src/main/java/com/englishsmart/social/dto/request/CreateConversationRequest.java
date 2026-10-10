package com.englishsmart.social.dto.request;

import com.englishsmart.social.entity.ChatConversation;
import lombok.Data;
import jakarta.validation.constraints.Size;

import java.util.List;

@Data
public class CreateConversationRequest {
    @Size(max = 32)
    private String type; // "DIRECT" or "GROUP"
    @Size(min = 1, max = 120)
    private String name;
    @Size(max = 2048)
    private String avatar;
    private Long createdBy;
    @Size(min = 1, max = 100)
    private List<ChatConversation.ConversationMember> members;
}

package com.englishsmart.social.dto.request;

import com.englishsmart.social.entity.ChatConversation;
import lombok.Data;

import java.util.List;

@Data
public class CreateConversationRequest {
    private String type; // "DIRECT" or "GROUP"
    private String name;
    private String avatar;
    private Long createdBy;
    private List<ChatConversation.ConversationMember> members;
}

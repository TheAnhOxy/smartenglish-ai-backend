package com.englishsmart.social.entity;

import com.englishsmart.social.enums.ConversationType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "chat_conversations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatConversation {
    @Id
    private String id;

    @Builder.Default
    private ConversationType type = ConversationType.DIRECT;

    private String name;
    private String avatar;
    private Long createdBy;

    @Indexed
    @Builder.Default
    private List<Long> memberIds = new ArrayList<>();

    @Builder.Default
    private List<ConversationMember> members = new ArrayList<>();

    private String lastMessage;
    private Long lastMessageSenderId;
    private String lastMessageSenderName;
    private Instant lastMessageAt;

    @Builder.Default
    private Boolean isArchived = false;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    @org.springframework.data.annotation.Transient
    @Builder.Default
    private Long unreadCount = 0L;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConversationMember {
        private Long userId;
        private String name;
        private String avatar;
        private String role; // OWNER, ADMIN, MEMBER
        @Builder.Default
        private Instant joinedAt = Instant.now();
    }
}

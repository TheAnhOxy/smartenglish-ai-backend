package com.englishsmart.social.entity;

import com.englishsmart.social.enums.MessageType;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Document(collection = "chat_messages")
@CompoundIndexes({
    @CompoundIndex(name = "conv_created_idx", def = "{'conversationId': 1, 'createdAt': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {
    @Id
    private String id;

    @Indexed
    private String conversationId;

    @Indexed
    private Long senderId;
    private String senderName;
    private String senderAvatar;

    @Builder.Default
    private MessageType type = MessageType.TEXT;

    private String content;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentSize;

    private SharedPostInfo sharedPost;

    private ReplyToInfo replyTo;

    @Builder.Default
    private Boolean isRecalled = false;

    @Builder.Default
    private Boolean isPinned = false;

    @Builder.Default
    private List<MessageReaction> reactions = new ArrayList<>();

    @Builder.Default
    private Set<Long> seenByUserIds = new HashSet<>();

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SharedPostInfo {
        private String postId;
        private Long authorId;
        private String authorName;
        private String authorAvatar;
        private String content;
        private String imageUrl;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReplyToInfo {
        private String messageId;
        private String senderName;
        private String content;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageReaction {
        private Long userId;
        private String reactionType; // LIKE, LOVE, HAHA, WOW, SAD, ANGRY
    }
}

package com.englishsmart.content.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "ai_chat_messages", schema = "content")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private AiChatConversation conversation;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 100)
    private String modelName;

    private Integer inputTokens;
    private Integer outputTokens;
    private Long latencyMs;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (status == null) status = "COMPLETED";
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}

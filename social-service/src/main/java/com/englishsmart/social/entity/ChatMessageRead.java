package com.englishsmart.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "chat_message_reads", schema = "social")
@IdClass(ChatMessageReadId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageRead {
    @Id
    @Column(name = "message_id")
    private Long messageId; // ID tin nhắn

    @Id
    @Column(name = "user_id")
    private Long userId; // ID người đã đọc

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", insertable = false, updatable = false)
    private ChatMessage message;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime readAt; // Thời điểm người dùng đọc tin
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class ChatMessageReadId implements Serializable {
    private Long messageId;
    private Long userId;
}

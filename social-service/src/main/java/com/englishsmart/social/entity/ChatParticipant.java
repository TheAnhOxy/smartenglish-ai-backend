package com.englishsmart.social.entity;

import com.englishsmart.social.enums.ParticipantRole;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "chat_participants", schema = "social")
@IdClass(ChatParticipantId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatParticipant {
    @Id
    @Column(name = "conversation_id")
    private Long conversationId; // ID cuộc hội thoại

    @Id
    @Column(name = "user_id")
    private Long userId; // ID thành viên tham gia

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", insertable = false, updatable = false)
    private ChatConversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ParticipantRole participantRole; // Vai trò: owner, admin, member, staff

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime joinedAt; // Thời điểm vào phòng chat

    private OffsetDateTime leftAt; // Thời điểm rời nhóm chat

    private Long lastReadMessageId; // ID tin nhắn cuối cùng đã đọc

    private OffsetDateTime lastReadAt; // Thời điểm xem tin nhắn gần nhất

    private Boolean isMuted; // Cờ tắt chuông thông báo
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class ChatParticipantId implements Serializable {
    private Long conversationId;
    private Long userId;
}

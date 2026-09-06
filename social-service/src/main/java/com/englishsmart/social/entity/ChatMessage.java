package com.englishsmart.social.entity;

import com.englishsmart.social.enums.MessageType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "chat_messages", schema = "social")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính tin nhắn

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private ChatConversation conversation; // Hội thoại chứa tin nhắn

    private Long senderId; // Người gửi (null nếu là tin nhắn hệ thống)

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private MessageType messageType; // Loại tin nhắn: text, image, audio, file, system

    @Column(columnDefinition = "TEXT")
    private String content; // Nội dung văn bản

    @Column(columnDefinition = "TEXT")
    private String attachmentUrl; // Đường dẫn tệp/ảnh đính kèm

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_to_message_id")
    private ChatMessage replyToMessage; // Tin nhắn được trả lời

    @OneToMany(mappedBy = "replyToMessage", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ChatMessage> replies;

    @OneToMany(mappedBy = "message", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ChatMessageRead> reads;

    private Boolean isEdited; // Cờ đánh dấu tin nhắn đã chỉnh sửa

    private OffsetDateTime editedAt; // Thời điểm chỉnh sửa gần nhất

    private Boolean isDeleted; // Cờ xóa mềm (thu hồi tin nhắn)

    private OffsetDateTime deletedAt; // Thời điểm thu hồi tin nhắn

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm gửi tin nhắn
}

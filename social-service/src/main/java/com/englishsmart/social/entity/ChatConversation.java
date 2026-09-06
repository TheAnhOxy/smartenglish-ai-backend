package com.englishsmart.social.entity;

import com.englishsmart.social.enums.ConversationType;
import com.englishsmart.social.enums.SupportStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "chat_conversations", schema = "social")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatConversation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính cuộc hội thoại

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ConversationType conversationType; // Loại chat: direct, group, support

    @Column(length = 200)
    private String name; // Tên phòng chat nhóm

    @Column(columnDefinition = "TEXT")
    private String avatarUrl; // Ảnh đại diện phòng chat nhóm

    @Column(nullable = false)
    private Long createdBy; // Người tạo cuộc hội thoại

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SupportStatus supportStatus; // Trạng thái xử lý yêu cầu hỗ trợ

    private Long assignedStaffId; // Nhân viên/Giáo viên được phân công hỗ trợ

    private Long lastMessageId; // ID tin nhắn mới nhất

    @Column(length = 200)
    private String lastMessagePreview; // Trích đoạn ngắn tin nhắn cuối cùng

    private OffsetDateTime lastMessageAt; // Thời điểm gửi tin nhắn cuối

    private Boolean isArchived; // Cờ lưu trữ cuộc hội thoại

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm tạo cuộc trò chuyện

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ChatParticipant> participants;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ChatMessage> messages;
}

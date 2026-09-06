package com.englishsmart.social.entity;

import com.englishsmart.social.enums.FriendshipStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "friendships", schema = "social")
@IdClass(FriendshipId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Friendship {
    @Id
    @Column(name = "user_id")
    private Long userId; // Người dùng 1

    @Id
    @Column(name = "friend_id")
    private Long friendId; // Người dùng 2

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FriendshipStatus status; // Trạng thái mối quan hệ bạn bè

    private Long requestedBy; // Người gửi lời mời kết bạn

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm gửi lời mời

    private OffsetDateTime respondedAt; // Thời điểm phản hồi lời mời
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class FriendshipId implements Serializable {
    private Long userId;
    private Long friendId;
}

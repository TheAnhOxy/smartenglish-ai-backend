package com.englishsmart.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "user_follows", schema = "social")
@IdClass(UserFollowId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserFollow {
    @Id
    @Column(name = "follower_id")
    private Long followerId; // Người theo dõi

    @Id
    @Column(name = "followee_id")
    private Long followeeId; // Người được theo dõi

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm bắt đầu theo dõi
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class UserFollowId implements Serializable {
    private Long followerId;
    private Long followeeId;
}

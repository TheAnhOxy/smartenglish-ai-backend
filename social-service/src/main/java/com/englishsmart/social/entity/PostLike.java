package com.englishsmart.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "post_likes", schema = "social")
@IdClass(PostLikeId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostLike {
    @Id
    @Column(name = "post_id")
    private Long postId; // ID bài đăng

    @Id
    @Column(name = "user_id")
    private Long userId; // ID người thích

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", insertable = false, updatable = false)
    private CommunityPost post;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm thích bài viết
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class PostLikeId implements Serializable {
    private Long postId;
    private Long userId;
}

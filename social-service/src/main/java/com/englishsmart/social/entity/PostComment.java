package com.englishsmart.social.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "post_comments", schema = "social")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bình luận

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private CommunityPost post; // Bài đăng được bình luận

    @Column(nullable = false)
    private Long userId; // Người bình luận

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content; // Nội dung bình luận

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private PostComment parentComment; // Bình luận cha (hỗ trợ phân cấp reply)

    private Boolean isHidden; // Cờ ẩn bình luận

    @OneToMany(mappedBy = "parentComment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PostComment> replies;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm gửi bình luận
}

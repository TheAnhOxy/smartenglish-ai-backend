package com.englishsmart.social.entity;

import com.englishsmart.social.enums.PostType;
import com.englishsmart.social.enums.PostVisibility;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.List;

@Entity
@Table(name = "community_posts", schema = "social")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommunityPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính bài đăng

    @Column(nullable = false)
    private Long userId; // Tác giả bài viết

    @Column(columnDefinition = "TEXT")
    private String content; // Nội dung bài đăng

    @Column(columnDefinition = "TEXT")
    private String imageUrl; // Ảnh đính kèm bài viết

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PostType postType; // Loại bài đăng

    private Long referenceId; // ID tham chiếu đến huy hiệu hoặc bộ thẻ chia sẻ

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PostVisibility visibility; // Chế độ hiển thị bài đăng

    private Integer likeCount; // Tổng số lượt thích

    private Integer commentCount; // Tổng số lượt bình luận

    private Boolean isPinned; // Cờ ghim bài viết lên đầu trang

    private Boolean isHidden; // Cờ ẩn bài viết do vi phạm quy chuẩn

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt; // Thời điểm đăng bài

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PostComment> comments;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PostLike> likes;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PostReport> reports;
}

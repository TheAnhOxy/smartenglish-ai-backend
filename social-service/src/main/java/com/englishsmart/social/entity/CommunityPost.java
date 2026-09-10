package com.englishsmart.social.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Document(collection = "community_posts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CommunityPost {
    @Id
    private String id;

    @Indexed
    private Long authorId;
    private String authorName;
    private String authorEmail;
    private String authorRole;
    private String authorTitle;
    private String authorAvatar;

    private String content;
    private String mediaType;
    private String mediaUrl;
    private String mediaCaption;

    private AttachmentInfo attachment;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private Set<Long> likedUserIds = new HashSet<>();

    @Builder.Default
    private Integer likesCount = 0;

    @Builder.Default
    private Integer commentsCount = 0;

    @Builder.Default
    private List<PostComment> comments = new ArrayList<>();

    @Builder.Default
    private Boolean isPinned = false;

    @Builder.Default
    private Boolean isHidden = false;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant updatedAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AttachmentInfo {
        private String name;
        private String size;
        private String url;
    }
}

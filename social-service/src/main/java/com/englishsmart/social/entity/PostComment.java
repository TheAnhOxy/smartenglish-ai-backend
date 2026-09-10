package com.englishsmart.social.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "post_comments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostComment {
    @Id
    private String id;

    @Indexed
    private String postId;

    private Long authorId;
    private String authorName;
    private String authorAvatar;
    private String authorRole;

    private String content;
    private String parentCommentId;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

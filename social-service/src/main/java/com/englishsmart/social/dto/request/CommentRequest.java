package com.englishsmart.social.dto.request;

import lombok.Data;

@Data
public class CommentRequest {
    private Long authorId;
    private String authorName;
    private String authorAvatar;
    private String authorRole;
    private String content;
    private String parentCommentId;
}

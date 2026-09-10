package com.englishsmart.social.dto.request;

import com.englishsmart.social.entity.CommunityPost;
import lombok.Data;

import java.util.List;

@Data
public class CreatePostRequest {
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
    private CommunityPost.AttachmentInfo attachment;
    private List<String> tags;
}

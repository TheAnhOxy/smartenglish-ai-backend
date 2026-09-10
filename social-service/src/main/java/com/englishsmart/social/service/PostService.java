package com.englishsmart.social.service;

import com.englishsmart.social.dto.request.CommentRequest;
import com.englishsmart.social.dto.request.CreatePostRequest;
import com.englishsmart.social.entity.CommunityPost;
import com.englishsmart.social.entity.PostComment;

import java.util.List;

public interface PostService {
    List<CommunityPost> getAllPosts(String tag, String search);
    List<CommunityPost> getAllPosts(String tag, String search, int page, int size);
    CommunityPost getPostById(String id);
    CommunityPost createPost(CreatePostRequest req);
    void deletePost(String id, Long currentUserId, boolean isAdmin);
    CommunityPost toggleLike(String postId, Long userId);
    PostComment addComment(String postId, CommentRequest req);
    void deleteComment(String postId, String commentId, Long currentUserId, boolean isAdmin);
}

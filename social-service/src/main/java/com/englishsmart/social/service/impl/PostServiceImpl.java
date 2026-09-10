package com.englishsmart.social.service.impl;

import com.englishsmart.social.dto.request.CommentRequest;
import com.englishsmart.social.dto.request.CreatePostRequest;
import com.englishsmart.social.entity.CommunityPost;
import com.englishsmart.social.entity.PostComment;
import com.englishsmart.social.repository.CommunityPostRepository;
import com.englishsmart.social.repository.PostCommentRepository;
import com.englishsmart.social.service.PostService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostServiceImpl implements PostService {
    private final CommunityPostRepository postRepository;
    private final PostCommentRepository commentRepository;

    @Override
    public List<CommunityPost> getAllPosts(String tag, String search, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, size));
        if (tag != null && !tag.isBlank()) {
            return postRepository.findByTagsContainingAndIsHiddenFalseOrderByCreatedAtDesc(tag, pageable);
        }
        if (search != null && !search.isBlank()) {
            return postRepository.searchPosts(search.trim(), pageable);
        }
        return postRepository.findByIsHiddenFalseOrderByCreatedAtDesc(pageable);
    }

    @Override
    public List<CommunityPost> getAllPosts(String tag, String search) {
        return getAllPosts(tag, search, 0, 50);
    }

    @Override
    public CommunityPost getPostById(String id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài viết ID: " + id));
    }

    @Override
    public CommunityPost createPost(CreatePostRequest req) {
        CommunityPost post = CommunityPost.builder()
                .authorId(req.getAuthorId())
                .authorName(req.getAuthorName())
                .authorEmail(req.getAuthorEmail())
                .authorRole(req.getAuthorRole() != null ? req.getAuthorRole() : "Học viên")
                .authorTitle(req.getAuthorTitle() != null ? req.getAuthorTitle() : "Thành viên SmartEnglish")
                .authorAvatar(req.getAuthorAvatar())
                .content(req.getContent())
                .mediaType(req.getMediaType())
                .mediaUrl(req.getMediaUrl())
                .mediaCaption(req.getMediaCaption())
                .attachment(req.getAttachment())
                .tags(req.getTags() != null ? req.getTags() : new ArrayList<>())
                .likedUserIds(new HashSet<>())
                .likesCount(0)
                .commentsCount(0)
                .comments(new ArrayList<>())
                .isPinned(false)
                .isHidden(false)
                .createdAt(Instant.now())
                .build();

        return postRepository.save(post);
    }

    @Override
    public void deletePost(String id, Long currentUserId, boolean isAdmin) {
        CommunityPost post = getPostById(id);
        if (!isAdmin && (post.getAuthorId() == null || !post.getAuthorId().equals(currentUserId))) {
            throw new RuntimeException("Bạn không có quyền xoá bài viết này");
        }
        commentRepository.deleteByPostId(id);
        postRepository.deleteById(id);
    }

    @Override
    public CommunityPost toggleLike(String postId, Long userId) {
        CommunityPost post = getPostById(postId);
        if (post.getLikedUserIds() == null) {
            post.setLikedUserIds(new HashSet<>());
        }

        if (post.getLikedUserIds().contains(userId)) {
            post.getLikedUserIds().remove(userId);
        } else {
            post.getLikedUserIds().add(userId);
        }

        post.setLikesCount(post.getLikedUserIds().size());
        return postRepository.save(post);
    }

    @Override
    public PostComment addComment(String postId, CommentRequest req) {
        CommunityPost post = getPostById(postId);

        PostComment comment = PostComment.builder()
                .id(UUID.randomUUID().toString())
                .postId(postId)
                .authorId(req.getAuthorId())
                .authorName(req.getAuthorName())
                .authorAvatar(req.getAuthorAvatar())
                .authorRole(req.getAuthorRole())
                .content(req.getContent())
                .parentCommentId(req.getParentCommentId())
                .createdAt(Instant.now())
                .build();

        PostComment savedComment = commentRepository.save(comment);

        if (post.getComments() == null) {
            post.setComments(new ArrayList<>());
        }
        post.getComments().add(savedComment);
        post.setCommentsCount(post.getComments().size());
        postRepository.save(post);

        return savedComment;
    }

    @Override
    public void deleteComment(String postId, String commentId, Long currentUserId, boolean isAdmin) {
        CommunityPost post = getPostById(postId);
        PostComment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bình luận"));

        if (!isAdmin && (comment.getAuthorId() == null || !comment.getAuthorId().equals(currentUserId))) {
            throw new RuntimeException("Bạn không có quyền xoá bình luận này");
        }

        commentRepository.deleteById(commentId);

        if (post.getComments() != null) {
            post.getComments().removeIf(c -> c.getId().equals(commentId));
            post.setCommentsCount(post.getComments().size());
            postRepository.save(post);
        }
    }
}

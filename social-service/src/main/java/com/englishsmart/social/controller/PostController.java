package com.englishsmart.social.controller;

import com.englishsmart.social.dto.request.CommentRequest;
import com.englishsmart.social.dto.request.CreatePostRequest;
import com.englishsmart.social.entity.CommunityPost;
import com.englishsmart.social.entity.PostComment;
import com.englishsmart.social.security.AuthenticatedUser;
import com.englishsmart.social.security.JwtIdentityService;
import com.englishsmart.social.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/social/posts")
@CrossOrigin(origins = "*", allowedHeaders = "*")
@RequiredArgsConstructor
@Tag(name = "Community Posts", description = "API quản lý bài viết và bình luận cộng đồng")
public class PostController {

    private final PostService postService;
    private final JwtIdentityService identityService;

    @GetMapping
    @Operation(summary = "Lấy danh sách bài viết trên bảng tin")
    public ResponseEntity<Map<String, Object>> getPosts(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        List<CommunityPost> posts = postService.getAllPosts(tag, search, page, size);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", posts);
        res.put("page", page);
        res.put("size", size);
        res.put("hasMore", posts.size() >= size);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lấy chi tiết một bài viết")
    public ResponseEntity<Map<String, Object>> getPostById(@PathVariable String id) {
        CommunityPost post = postService.getPostById(id);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", post);
        return ResponseEntity.ok(res);
    }

    @PostMapping
    @Operation(summary = "Đăng bài viết mới lên bảng tin")
    public ResponseEntity<Map<String, Object>> createPost(
            @RequestHeader("Authorization") String authorization,
            @RequestBody CreatePostRequest req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        req.setAuthorId(actor.id());
        req.setAuthorName(actor.displayName());
        req.setAuthorRole(actor.role());
        CommunityPost post = postService.createPost(req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", post);
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xoá bài viết")
    public ResponseEntity<Map<String, Object>> deletePost(
            @PathVariable String id,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        postService.deletePost(id, actor.id(), actor.isAdmin());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Đã xoá bài viết thành công");
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{id}/like")
    @Operation(summary = "Thả tim hoặc bỏ tim bài viết")
    public ResponseEntity<Map<String, Object>> toggleLike(
            @PathVariable String id,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        CommunityPost post = postService.toggleLike(id, actor.id());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", post);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{id}/comments")
    @Operation(summary = "Thêm bình luận cho bài viết")
    public ResponseEntity<Map<String, Object>> addComment(
            @PathVariable String id,
            @RequestHeader("Authorization") String authorization,
            @RequestBody CommentRequest req
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        req.setAuthorId(actor.id());
        req.setAuthorName(actor.displayName());
        req.setAuthorRole(actor.role());
        PostComment comment = postService.addComment(id, req);
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("data", comment);
        return ResponseEntity.ok(res);
    }

    @DeleteMapping("/{postId}/comments/{commentId}")
    @Operation(summary = "Xoá bình luận bài viết")
    public ResponseEntity<Map<String, Object>> deleteComment(
            @PathVariable String postId,
            @PathVariable String commentId,
            @RequestHeader("Authorization") String authorization
    ) {
        AuthenticatedUser actor = identityService.requireUser(authorization);
        postService.deleteComment(postId, commentId, actor.id(), actor.isAdmin());
        Map<String, Object> res = new HashMap<>();
        res.put("status", "SUCCESS");
        res.put("message", "Đã xoá bình luận");
        return ResponseEntity.ok(res);
    }
}


package com.example.gateway.controller;

import com.example.gateway.dto.CommentRequest;
import com.example.gateway.dto.LikeRequest;
import com.example.gateway.dto.PostRequest;
import com.example.gateway.entity.Comment;
import com.example.gateway.entity.Post;
import com.example.gateway.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;

    @PostMapping
    public ResponseEntity<Post> createPost(@Valid @RequestBody PostRequest request) {
        return ResponseEntity.ok(postService.createPost(request));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<Comment> addComment(
            @PathVariable Long postId,
            @Valid @RequestBody CommentRequest request) {
        return ResponseEntity.ok(postService.addComment(postId, request));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<Void> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikeRequest request) {
        postService.likePost(postId, request.getUserId());
        return ResponseEntity.noContent().build();
    }
}

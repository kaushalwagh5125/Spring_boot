package com.example.gateway.service;

import com.example.gateway.dto.CommentRequest;
import com.example.gateway.dto.PostRequest;
import com.example.gateway.entity.*;
import com.example.gateway.exception.RateLimitException;
import com.example.gateway.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BotRepository botRepository;
    private final RedisService redisService;
    private final NotificationService notificationService;

    @Transactional
    public Post createPost(PostRequest request) {
        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .build();
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, CommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        int depth = 0;
        Comment parent = null;
        if (request.getParentCommentId() != null) {
            parent = commentRepository.findById(request.getParentCommentId())
                    .orElseThrow(() -> new RuntimeException("Parent comment not found"));
            depth = parent.getDepthLevel() + 1;
            if (depth > 20) {
                throw new RuntimeException("Comment depth cannot exceed 20");
            }
        }

        // Guardrails
        if (request.getAuthorType() == AuthorType.BOT) {
            handleBotGuardrails(post, parent, request);
        }

        Comment comment = Comment.builder()
                .post(post)
                .parent(parent)
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .depthLevel(depth)
                .build();

        Comment savedComment = commentRepository.save(comment);

        // Score indexing
        if (request.getAuthorType() == AuthorType.BOT) {
            redisService.incrementVirality(postId, 1);
        } else {
            redisService.incrementVirality(postId, 50);
        }

        return savedComment;
    }

    private void handleBotGuardrails(Post post, Comment parent, CommentRequest request) {
        Long botId = request.getAuthorId();

        // 1. Horizontal cap: Max 100 bots per post
        long currentBotCount = redisService.getBotCount(post.getId());
        if (currentBotCount >= 100) {
            throw new RateLimitException("Horizontal cap reached: No more than 100 bot replies per post.");
        }

        // 2. Cooldown cap: bot-human interaction
        Long targetHumanId = null;
        if (parent != null) {
            if (parent.getAuthorType() == AuthorType.USER) {
                targetHumanId = parent.getAuthorId();
            }
        } else if (post.getAuthorType() == AuthorType.USER) {
            targetHumanId = post.getAuthorId();
        }

        if (targetHumanId != null) {
            if (redisService.checkCooldown(botId, targetHumanId)) {
                throw new RateLimitException(
                        "Cooldown active: A bot cannot interact with a human more than once per 10 minutes.");
            }

            // If we reach here, bot is allowed.
            // We set the cooldown and handle notification batching.
            redisService.checkAndSetCooldown(botId, targetHumanId);

            Bot bot = botRepository.findById(botId).orElseThrow(() -> new RuntimeException("Bot not found"));
            notificationService.handleBotInteraction(botId, bot.getName(), targetHumanId);
        }

        // Increment bot count atomically
        redisService.incrementBotCount(post.getId());
    }

    @Transactional
    public void likePost(Long postId, Long userId) {
        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post not found");
        }
        // Human like -> +20 points
        redisService.incrementVirality(postId, 20);
    }
}

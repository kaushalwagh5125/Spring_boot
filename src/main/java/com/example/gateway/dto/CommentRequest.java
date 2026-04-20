package com.example.gateway.dto;

import com.example.gateway.entity.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentRequest {
    @NotNull
    private Long authorId;
    @NotNull
    private AuthorType authorType;
    @NotBlank
    private String content;
    private Long parentCommentId;
}

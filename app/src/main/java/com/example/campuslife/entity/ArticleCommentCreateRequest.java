package com.example.campuslife.entity;

public class ArticleCommentCreateRequest {
    private String content;
    private Long parentCommentId;

    public ArticleCommentCreateRequest(String content, Long parentCommentId) {
        this.content = content;
        this.parentCommentId = parentCommentId;
    }

    public String getContent() {
        return content;
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }
}

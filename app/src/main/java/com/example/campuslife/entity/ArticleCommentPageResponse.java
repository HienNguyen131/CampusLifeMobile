package com.example.campuslife.entity;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ArticleCommentPageResponse {
    @SerializedName("content")
    private List<ArticleCommentResponse> content;

    @SerializedName("totalPages")
    private int totalPages;

    @SerializedName("totalElements")
    private long totalElements;

    @SerializedName("number")
    private int number;

    @SerializedName("last")
    private boolean last;

    public List<ArticleCommentResponse> getContent() {
        return content;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getNumber() {
        return number;
    }

    public boolean isLast() {
        return last;
    }
}

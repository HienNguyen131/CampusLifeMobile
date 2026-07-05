package com.example.campuslife.entity;

import java.util.List;

public class ArticleWishlistPageResponse {
    private List<ArticleWishListItemResponse> content;
    private int totalPages;
    private long totalElements;
    private int number;
    private int size;

    public List<ArticleWishListItemResponse> getContent() {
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

    public int getSize() {
        return size;
    }
}

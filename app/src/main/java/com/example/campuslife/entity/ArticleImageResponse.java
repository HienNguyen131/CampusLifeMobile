package com.example.campuslife.entity;

import java.time.LocalDateTime;

public class ArticleImageResponse {
    private Long id;
    private String imageUrl;
    private String caption;
    private Integer displayOrder;
    private Boolean cover;
    private String createdAt;

    public Long getId() {
        return id;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getCaption() {
        return caption;
    }

    public Integer getDisplayOrder() {
        return displayOrder == null ? 0 : displayOrder;
    }

    public Boolean isCover() {
        return cover != null && cover;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}

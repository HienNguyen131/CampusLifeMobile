package com.example.campuslife.entity;


import java.util.List;

public class Article {
    private Long id;
    private String title;
    private String slug;
    private String thumbnailUrl;
    private String seoDescription;
    private String registrationStatus;
    private String registrationLink;
    private String publishedAt;
    private int viewCount;
    private int wishlistCount;
    private String categoryName;
    private List<ArticleImageResponse> images;
    private boolean pinned;
    private boolean published;
    private boolean featured;
    private String content;


    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public String getSeoDescription() { return seoDescription; }
    public String getRegistrationStatus() { return registrationStatus; }
    public String getRegistrationLink() { return registrationLink; }
    public String getPublishedAt() { return publishedAt; }
    public int getViewCount() { return viewCount; }
    public int getWishlistCount() { return wishlistCount; }
    public String getCategoryName() { return categoryName; }
    public List<ArticleImageResponse> getImages() { return images; }
    public boolean isPinned() { return pinned; }
    public boolean isPublished() { return published; }
    public boolean isFeatured() { return featured; }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public void setSeoDescription(String seoDescription) {
        this.seoDescription = seoDescription;
    }

    public void setRegistrationStatus(String registrationStatus) {
        this.registrationStatus = registrationStatus;
    }

    public void setRegistrationLink(String registrationLink) {
        this.registrationLink = registrationLink;
    }

    public void setPublishedAt(String publishedAt) {
        this.publishedAt = publishedAt;
    }

    public void setViewCount(int viewCount) {
        this.viewCount = viewCount;
    }

    public void setWishlistCount(int wishlistCount) {
        this.wishlistCount = wishlistCount;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public void setImages(List<ArticleImageResponse> images) {
        this.images = images;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }
}
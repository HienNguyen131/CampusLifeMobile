package com.example.campuslife.entity;


import java.util.List;

public class ArticleDetailResponse {
    private Long id;
    private String title;
    private String slug;
    private String thumbnailUrl;
    private String content;
    private String seoTitle;
    private String seoDescription;
    private boolean published;
    private String publishedAt;
    private String registrationStatus;
    private String registrationLink;
    private Long viewCount;
    private Long wishlistCount;
    private boolean featured;
    private boolean pinned;
    private int priority;
    private String createdAt;
    private String updatedAt;

    private ArticleActivityInfo activityInfo;
    private ArticleCategoryInfo category;
    private List<String> tags;
    private List<ArticleImageResponse> images;
    private List<ArticleImageResponse> coverImages;
    private boolean wishlisted;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public String getContent() { return content; }
    public String getSeoTitle() { return seoTitle; }
    public String getSeoDescription() { return seoDescription; }
    public boolean isPublished() { return published; }
    public String getPublishedAt() { return publishedAt; }
    public String getRegistrationStatus() { return registrationStatus; }
    public String getRegistrationLink() { return registrationLink; }
    public Long getViewCount() { return viewCount; }
    public Long getWishlistCount() { return wishlistCount; }
    public boolean isFeatured() { return featured; }
    public boolean isPinned() { return pinned; }
    public int getPriority() { return priority; }
    public String getCreatedAt() { return createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public ArticleActivityInfo getActivityInfo() { return activityInfo; }
    public ArticleCategoryInfo getCategory() { return category; }
    public List<String> getTags() { return tags; }
    public List<ArticleImageResponse> getImages() { return images; }
    public List<ArticleImageResponse> getCoverImages() { return coverImages; }
    public boolean isWishlisted() { return wishlisted; }

    public static class ArticleActivityInfo {
        private Long id;
        private String name;
        private String location;
        private String startDate;
        private String endDate;
        private String registrationStartDate;
        private String registrationDeadline;
        public String scoreType;

        public String getScoreType() {
            return scoreType;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getLocation() { return location; }
        public String getStartDate() { return startDate; }
        public String getEndDate() { return endDate; }
        public String getRegistrationStartDate() { return registrationStartDate; }
        public String getRegistrationDeadline() { return registrationDeadline; }
    }

    public static class ArticleCategoryInfo {
        private Long id;
        private String name;
        private String slug;

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getSlug() { return slug; }
    }
}
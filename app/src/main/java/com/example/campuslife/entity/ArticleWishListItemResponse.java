package com.example.campuslife.entity;

public class ArticleWishListItemResponse {
    private Long id;
    private Long articleId;
    private String title;
    private String slug;
    private String thumbnailUrl;
    private String seoDescription;
    private boolean published;
    private String publishedAt;
    private String registrationStatus;
    private String wishlistedAt;

    public Long getId() { return id; }
    public Long getArticleId() { return articleId; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public String getSeoDescription() { return seoDescription; }
    public boolean isPublished() { return published; }
    public String getPublishedAt() { return publishedAt; }
    public String getRegistrationStatus() { return registrationStatus; }
    public String getWishlistedAt() { return wishlistedAt; }
    public Article toArticle() {
        Article article = new Article();

        article.setId(articleId);
        article.setTitle(title);
        article.setSlug(slug);
        article.setThumbnailUrl(thumbnailUrl);
        article.setSeoDescription(seoDescription);
        article.setPublishedAt(publishedAt);
        article.setRegistrationStatus(registrationStatus);

        return article;
    }
}

package com.example.campuslife.entity;

import com.google.gson.annotations.SerializedName;

public class ArticleCommentResponse {
    @SerializedName("id")
    private Long id;

    @SerializedName(value = "content", alternate = {"comment", "text", "body"})
    private String content;

    @SerializedName(value = "createdAt", alternate = {"createdDate", "commentedAt"})
    private String createdAt;

    @SerializedName(value = "updatedAt", alternate = {"updatedDate"})
    private String updatedAt;

    @SerializedName(value = "username", alternate = {"createdBy", "authorName", "studentName", "fullName", "displayName"})
    private String username;

    @SerializedName(value = "avatarUrl", alternate = {"profilePicture", "profileImage", "imageUrl"})
    private String avatarUrl;

    @SerializedName("author")
    private AuthorInfo author;

    @SerializedName("student")
    private AuthorInfo student;

    @SerializedName("user")
    private AuthorInfo user;

    public Long getId() {
        return id;
    }

    public String getRawContent() {
        return content;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public String getContentText() {
        return content == null ? "" : content.trim();
    }

    public String getDisplayName() {
        if (hasText(username)) {
            return username.trim();
        }
        if (author != null && hasText(author.getDisplayName())) {
            return author.getDisplayName().trim();
        }
        if (student != null && hasText(student.getDisplayName())) {
            return student.getDisplayName().trim();
        }
        if (user != null && hasText(user.getDisplayName())) {
            return user.getDisplayName().trim();
        }
        return "Anonymous";
    }

    public String getAvatarUrl() {
        if (hasText(avatarUrl)) {
            return avatarUrl.trim();
        }
        if (author != null && hasText(author.getAvatarUrl())) {
            return author.getAvatarUrl().trim();
        }
        if (student != null && hasText(student.getAvatarUrl())) {
            return student.getAvatarUrl().trim();
        }
        if (user != null && hasText(user.getAvatarUrl())) {
            return user.getAvatarUrl().trim();
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static class AuthorInfo {
        @SerializedName(value = "fullName", alternate = {"displayName", "username", "name", "studentName"})
        private String displayName;

        @SerializedName(value = "avatarUrl", alternate = {"profilePicture", "profileImage", "imageUrl"})
        private String avatarUrl;

        public String getDisplayName() {
            return displayName;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }
    }
}

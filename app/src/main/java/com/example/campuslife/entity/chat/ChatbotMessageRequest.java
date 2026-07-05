package com.example.campuslife.entity.chat;

public class ChatbotMessageRequest {
    private Long conversationId;
    private Long contextActivityId;
    private String contextArticleSlug;
    private String pageContext ;
    private String message;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public Long getContextActivityId() {
        return contextActivityId;
    }

    public void setContextActivityId(Long contextActivityId) {
        this.contextActivityId = contextActivityId;
    }

    public String getContextArticleSlug() {
        return contextArticleSlug;
    }

    public void setContextArticleSlug(String contextArticleSlug) {
        this.contextArticleSlug = contextArticleSlug;
    }

    public String getPageContext() {
        return pageContext;
    }

    public void setPageContext(String pageContext) {
        this.pageContext = pageContext;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

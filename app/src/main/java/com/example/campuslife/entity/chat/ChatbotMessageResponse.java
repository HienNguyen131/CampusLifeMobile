package com.example.campuslife.entity.chat;

import java.util.ArrayList;
import java.util.List;

public class ChatbotMessageResponse {
    private Long conversationId;
    private String answer;
    private ChatbotResolvedActivityResponse resolvedActivity;
    private boolean needsClarification = false;
    private List<ChatbotActivityOptionResponse> activityOptions = new ArrayList<>();

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public ChatbotResolvedActivityResponse getResolvedActivity() {
        return resolvedActivity;
    }

    public void setResolvedActivity(ChatbotResolvedActivityResponse resolvedActivity) {
        this.resolvedActivity = resolvedActivity;
    }

    public boolean isNeedsClarification() {
        return needsClarification;
    }

    public void setNeedsClarification(boolean needsClarification) {
        this.needsClarification = needsClarification;
    }

    public List<ChatbotActivityOptionResponse> getActivityOptions() {
        return activityOptions;
    }

    public void setActivityOptions(List<ChatbotActivityOptionResponse> activityOptions) {
        this.activityOptions = activityOptions;
    }
}

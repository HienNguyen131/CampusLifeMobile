package com.example.campuslife.entity.chat;

import java.util.List;

public class ChatMessage {
    public static final int USER = 1;
    public static final int BOT = 2;

    private String message;
    private int type;
    private List<ChatbotActivityOptionResponse> activityOptions;
    public ChatMessage(String message, int type) {
        this.message = message;
        this.type = type;
    }
    public ChatMessage(String message, int type,
                       List<ChatbotActivityOptionResponse> activityOptions) {
        this.message = message;
        this.type = type;
        this.activityOptions = activityOptions;
    }

    public String getMessage() {
        return message;
    }

    public int getType() {
        return type;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setType(int type) {
        this.type = type;
    }

    public List<ChatbotActivityOptionResponse> getActivityOptions() {
        return activityOptions;
    }

    public void setActivityOptions(List<ChatbotActivityOptionResponse> activityOptions) {
        this.activityOptions = activityOptions;
    }
}
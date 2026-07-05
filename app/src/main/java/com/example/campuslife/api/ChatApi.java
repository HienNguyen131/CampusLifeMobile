package com.example.campuslife.api;

import com.example.campuslife.entity.chat.ChatbotMessageRequest;
import com.example.campuslife.entity.chat.ChatbotMessageResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface ChatApi {
    @POST("/api/chatbot")
    Call<ChatbotMessageResponse> sendRequestToChatbot( @Body ChatbotMessageRequest request);
}

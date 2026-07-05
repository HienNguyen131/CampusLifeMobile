package com.example.campuslife.api;

import com.example.campuslife.entity.RecommendResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface RecommendApi {
    @GET("/api/recommendation/students/{studentId}/recommendations")
    Call<List<RecommendResponse>> getRecommendations(
            @Path("studentId") Long studentId
    );
}

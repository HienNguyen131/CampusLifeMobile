package com.example.campuslife.api;

import com.example.campuslife.entity.Article;
import com.example.campuslife.entity.ArticleCommentCreateRequest;
import com.example.campuslife.entity.ArticleCommentPageResponse;
import com.example.campuslife.entity.ArticleCommentResponse;
import com.example.campuslife.entity.ArticleDetailResponse;
import com.example.campuslife.entity.ArticleResponse;
import com.example.campuslife.entity.ArticleWishlistPageResponse;

import java.util.List;

import retrofit2.http.Body;
import retrofit2.Call;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ArticleApi {
    @GET("api/articles")
    Call<ArticleResponse> getArticles(
            @Query("status") String status,
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/articles/{slug}")
    Call<ArticleDetailResponse> getArticleBySlug(
            @Path("slug") String slug
    );
    @GET("api/articles/{slug}/related")
    Call<List<Article>> getRelatedArticles(
            @Path("slug") String slug,
            @Query("limit") int limit
    );
    @GET("api/articles/{slug}/comments")
    Call<ArticleCommentPageResponse> getArticleComments(
            @Path("slug") String slug,
            @Query("page") int page,
            @Query("size") int size
    );
    @POST("api/articles/{slug}/comments")
    Call<ArticleCommentResponse> createArticleComment(
            @Path("slug") String slug,
            @Body ArticleCommentCreateRequest request
    );
    @GET("api/articles/wishlist")
    Call<ArticleWishlistPageResponse> getWishlistArticles(
            @Query("page") int page,
            @Query("size") int size
    );
    @POST("api/articles/{slug}/wishlist")
    Call<ApiResponse<Object>> addToWishlist(
            @Path("slug") String slug
    );
    @DELETE("api/articles/{slug}/wishlist")
    Call<ApiResponse<Object>> removeFromWishlist(
            @Path("slug") String slug
    );
}

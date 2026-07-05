package com.example.campuslife.activity;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.campuslife.R;
import com.example.campuslife.adapter.ArticleAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.entity.Article;
import com.example.campuslife.entity.ArticleWishListItemResponse;
import com.example.campuslife.entity.ArticleWishlistPageResponse;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static androidx.core.content.ContentProviderCompat.requireContext;

public class PostSavedActivity extends AppCompatActivity {
    private ImageView btnBack;
    private RecyclerView rvPost;
    private ArticleAdapter Adapter;
    private List<Article> articleList;
    private Set<String> wishlistedSlugs = new HashSet<>();

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_posts_save);

        btnBack = findViewById(R.id.btnBack);
        rvPost = findViewById(R.id.rvPostSaved);

        articleList = new ArrayList<>();
        Adapter = new ArticleAdapter(this, articleList);

        rvPost.setLayoutManager(new LinearLayoutManager(this));
        rvPost.setAdapter(Adapter);
        rvPost.setNestedScrollingEnabled(false);

        btnBack.setOnClickListener(v -> finish());

        loadWishlistArticles();
        loadWishlistState();
    }
    private void loadWishlistState() {
        ApiClient.article(this)
                .getWishlistArticles(0, 200)
                .enqueue(new Callback<ArticleWishlistPageResponse>() {
                    @Override
                    public void onResponse(Call<ArticleWishlistPageResponse> call,
                                           Response<ArticleWishlistPageResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            wishlistedSlugs.clear();

                            List<ArticleWishListItemResponse> items = response.body().getContent();
                            if (items != null) {
                                for (ArticleWishListItemResponse item : items) {
                                    wishlistedSlugs.add(item.getSlug());
                                }
                            }

                            Adapter.setWishlistedSlugs(wishlistedSlugs);
                        }
                    }

                    @Override
                    public void onFailure(Call<ArticleWishlistPageResponse> call, Throwable t) {
                    }
                });
    }

    private void loadWishlistArticles() {
        ApiClient.article(this)
                .getWishlistArticles(0, 10)
                .enqueue(new Callback<ArticleWishlistPageResponse>() {
                    @Override
                    public void onResponse(Call<ArticleWishlistPageResponse> call,
                                           Response<ArticleWishlistPageResponse> response) {

                        if (response.isSuccessful() && response.body() != null) {
                            articleList.clear();

                            List<ArticleWishListItemResponse> items = response.body().getContent();

                            if (items != null) {
                                for (ArticleWishListItemResponse item : items) {
                                    articleList.add(item.toArticle());
                                }
                            }

                            Adapter.notifyDataSetChanged();

                            Log.d("WISHLIST", "Item count = " + articleList.size());
                        }
                    }

                    @Override
                    public void onFailure(Call<ArticleWishlistPageResponse> call,
                                          Throwable t) {
                        Log.e("WISHLIST", "Load failed", t);
                    }
                });
    }
}

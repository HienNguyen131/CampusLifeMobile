package com.example.campuslife.fragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.example.campuslife.R;
import com.example.campuslife.activity.PostSavedActivity;
import com.example.campuslife.adapter.ArticleAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Article;
import com.example.campuslife.entity.ArticleResponse;
import com.example.campuslife.entity.ArticleWishListItemResponse;
import com.example.campuslife.entity.ArticleWishlistPageResponse;
import com.example.campuslife.entity.preparation.PreparationTaskDto;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class PostsFragment extends Fragment  {

    private RecyclerView rvPosts;
    private ArticleAdapter adapter;
    private List<Article> articleList = new ArrayList<>();
    private ProgressBar progress;
    private TextView tvEmpty;
    private ImageView btnSave;
    private Set<String> wishlistedSlugs = new HashSet<>();

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @NonNull ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_feed, container, false);
        btnSave = view.findViewById(R.id.btnSave);
        progress = view.findViewById(R.id.progress);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        rvPosts = view.findViewById(R.id.rvPosts);

        rvPosts.setLayoutManager(new LinearLayoutManager(getContext()));
        btnSave.setOnClickListener(v -> {
            if (getContext() != null) {
                startActivity(new Intent(getContext(), PostSavedActivity.class));
            }
        });
        adapter = new ArticleAdapter(getContext(), articleList);
        rvPosts.setAdapter(adapter);

        load();
        loadWishlistState();

        return view;
    }
    private void loadWishlistState() {
        ApiClient.article(requireContext())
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

                            adapter.setWishlistedSlugs(wishlistedSlugs);
                        }
                    }

                    @Override
                    public void onFailure(Call<ArticleWishlistPageResponse> call, Throwable t) {
                    }
                });
    }


    private void load() {

        Context context = getContext();

        if (context == null) return;

        ApiClient.article(context)
                .getArticles("published", 0, 12)
                .enqueue(new Callback<ArticleResponse>() {

                    @Override
                    public void onResponse(Call<ArticleResponse> call,
                                           Response<ArticleResponse> response) {

                        if (!isAdded()) return;

                        if (response.isSuccessful() && response.body() != null) {

                            articleList.clear();

                            if (response.body().getContent() != null) {
                                articleList.addAll(response.body().getContent());
                                Collections.sort(articleList, newestFirstComparator());
                            }

                            adapter.notifyDataSetChanged();
                        }
                    }

                    @Override
                    public void onFailure(Call<ArticleResponse> call,
                                          Throwable t) {

                        if (!isAdded()) return;

                        Toast.makeText(
                                context,
                                R.string.feed_load_failed,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private Comparator<Article> newestFirstComparator() {
        return (left, right) -> {
            LocalDateTime rightDate = parsePublishedAt(right != null ? right.getPublishedAt() : null);
            LocalDateTime leftDate = parsePublishedAt(left != null ? left.getPublishedAt() : null);

            if (leftDate == null && rightDate == null) {
                return 0;
            }
            if (leftDate == null) {
                return 1;
            }
            if (rightDate == null) {
                return -1;
            }
            return rightDate.compareTo(leftDate);
        };
    }

    private LocalDateTime parsePublishedAt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String normalized = value.trim().replace(" ", "T");
        try {
            return LocalDateTime.parse(normalized);
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(normalized).toLocalDateTime();
        } catch (Exception ignored) {
        }

        try {
            return ZonedDateTime.parse(normalized).toLocalDateTime();
        } catch (Exception ignored) {
        }

        return null;
    }
    private void showLoading(boolean show) {
        if (progress != null)
            progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toast(String msg) {
        if (!isAdded())
            return;
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

}

package com.example.campuslife.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.R;
import com.example.campuslife.activity.PostDetailActivity;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Article;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ArticleAdapter extends RecyclerView.Adapter<ArticleAdapter.ArticleViewHolder> {

    private final Context context;
    private final List<Article> articleList;
    private Set<String> wishlistedSlugs = new HashSet<>();

    public ArticleAdapter(Context context, List<Article> articleList) {
        this.context = context;
        this.articleList = articleList;
    }

    public void setWishlistedSlugs(Set<String> wishlistedSlugs) {
        this.wishlistedSlugs = wishlistedSlugs;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ArticleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_posts, parent, false);
        return new ArticleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ArticleViewHolder holder, int position) {
        Article article = articleList.get(position);

        String[] titleParts = buildTitleParts(article);
        holder.tvTitle.setText(titleParts[0]);

        if (!titleParts[1].isEmpty()) {
            holder.tvSubtitle.setVisibility(View.VISIBLE);
            holder.tvSubtitle.setText(titleParts[1]);
        } else {
            holder.tvSubtitle.setVisibility(View.GONE);
            holder.tvSubtitle.setText("");
        }

        holder.tvViews.setText(formatCount(article.getViewCount()));
        holder.tvLikes.setText(formatCount(article.getWishlistCount()));

        try {
            holder.tvDate.setText(formatDisplayDate(article.getPublishedAt()));
        } catch (Exception e) {
            holder.tvDate.setText("");
        }

        String imageUrl = article.getThumbnailUrl();
        if (imageUrl != null && imageUrl.contains("localhost")) {
            imageUrl = imageUrl.replace("localhost", "10.0.2.2");
        }

        Glide.with(context)
                .load(imageUrl)
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(holder.imgEventPhoto);

        boolean isSaved = wishlistedSlugs.contains(article.getSlug());
        holder.btnSave.setImageResource(isSaved ? R.drawable.ic_heart_fill : R.drawable.ic_heart);

        holder.btnSave.setOnClickListener(v -> {
            boolean currentlySaved = wishlistedSlugs.contains(article.getSlug());
            if (currentlySaved) {
                removeFromWishlist(article.getSlug(), holder);
            } else {
                addToWishlist(article.getSlug(), holder, article);
            }
        });

        holder.btnShare.setOnClickListener(v -> shareArticle(article));

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), PostDetailActivity.class);
            intent.putExtra("slug", article.getSlug());
            v.getContext().startActivity(intent);
        });
    }

    private void shareArticle(Article article) {
        String url = "campuslife://articles/" + article.getSlug();
        String description = article.getSeoDescription() != null
                ? article.getSeoDescription()
                : context.getString(R.string.feed_share_fallback);

        String shareContent = context.getString(R.string.feed_share_prefix) + ": " + article.getTitle() + "\n\n"
                + description + "\n\n"
                + context.getString(R.string.feed_share_read_more) + "\n"
                + url;

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, article.getTitle());
        intent.putExtra(Intent.EXTRA_TEXT, shareContent);

        context.startActivity(Intent.createChooser(intent, context.getString(R.string.feed_share_chooser)));
    }

    private void removeFromWishlist(String slug, ArticleViewHolder holder) {
        ApiClient.article(context)
                .removeFromWishlist(slug)
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                        if (response.code() == 401) {
                            Toast.makeText(context, R.string.feed_login_required, Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (response.body() != null && response.body().isStatus()) {
                            wishlistedSlugs.remove(slug);
                            holder.btnSave.setImageResource(R.drawable.ic_heart);
                            Toast.makeText(context, R.string.feed_unsaved_success, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        Toast.makeText(context, t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void addToWishlist(String slug, ArticleViewHolder holder, Article article) {
        ApiClient.article(context)
                .addToWishlist(slug)
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                        if (response.code() == 401) {
                            Toast.makeText(context, R.string.feed_login_required, Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if (response.body() != null && response.body().isStatus()) {
                            wishlistedSlugs.add(article.getSlug());
                            holder.btnSave.setImageResource(R.drawable.ic_heart_fill);
                            Toast.makeText(context, R.string.feed_saved_success, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        Toast.makeText(context, t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public int getItemCount() {
        return articleList.size();
    }

    private String[] buildTitleParts(Article article) {
        String rawTitle = article.getTitle() != null ? article.getTitle().trim() : "";
        String fallbackSubtitle = article.getSeoDescription() != null
                ? article.getSeoDescription().trim()
                : "";

        if (rawTitle.startsWith("[") && rawTitle.contains("]")) {
            int endBracket = rawTitle.indexOf(']');
            String primaryTitle = rawTitle.substring(1, endBracket).trim();
            String subtitle = rawTitle.substring(endBracket + 1)
                    .replaceFirst("^[\\s\\-–—:|]+", "")
                    .trim();

            if (subtitle.isEmpty()) {
                subtitle = fallbackSubtitle;
            }

            return new String[] { primaryTitle.isEmpty() ? rawTitle : primaryTitle, subtitle };
        }

        return new String[] { rawTitle, fallbackSubtitle };
    }

    private String formatDisplayDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return "";
        }

        String normalized = rawDate.contains("T") ? rawDate.substring(0, 10) : rawDate.trim();
        String[] parts = normalized.split("-");

        if (parts.length == 3) {
            return parts[2] + "/" + parts[1] + "/" + parts[0];
        }

        return normalized;
    }

    private String formatCount(int count) {
        if (count >= 1000) {
            float shortValue = count / 1000f;
            if (Math.abs(shortValue - Math.round(shortValue)) < 0.05f) {
                return String.format(Locale.getDefault(), "%dK", Math.round(shortValue));
            }
            return String.format(Locale.getDefault(), "%.1fK", shortValue);
        }
        return String.valueOf(count);
    }

    public static class ArticleViewHolder extends RecyclerView.ViewHolder {
        ImageView imgEventPhoto;
        ImageView imgSave;
        ImageButton btnSave;
        ImageButton btnShare;
        TextView tvTitle;
        TextView tvSubtitle;
        TextView tvViews;
        TextView tvLikes;
        TextView tvDate;

        public ArticleViewHolder(@NonNull View itemView) {
            super(itemView);
            imgEventPhoto = itemView.findViewById(R.id.imgEventPhoto);
            imgSave = itemView.findViewById(R.id.imgSave);
            btnSave = itemView.findViewById(R.id.btnSave);
            btnShare = itemView.findViewById(R.id.btnShare);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvViews = itemView.findViewById(R.id.tvViews);
            tvLikes = itemView.findViewById(R.id.tvLikes);
            tvDate = itemView.findViewById(R.id.tvDate);
        }
    }
}

package com.example.campuslife.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.Spanned;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.R;
import com.example.campuslife.adapter.ArticleAdapter;
import com.example.campuslife.adapter.ArticleCommentAdapter;
import com.example.campuslife.adapter.PostImageAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.auth.TokenStore;
import com.example.campuslife.entity.ActivityRegistrationRequest;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.example.campuslife.entity.Article;
import com.example.campuslife.entity.ArticleCommentCreateRequest;
import com.example.campuslife.entity.ArticleCommentPageResponse;
import com.example.campuslife.entity.ArticleCommentResponse;
import com.example.campuslife.entity.ArticleDetailResponse;
import com.example.campuslife.entity.ArticleImageResponse;
import com.example.campuslife.entity.ArticleWishListItemResponse;
import com.example.campuslife.entity.ArticleWishlistPageResponse;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PostDetailActivity extends AppCompatActivity {
    private static final int COMMENT_PAGE_SIZE = 10;

    private ImageView btnBack;
    private ImageView imgBanner;
    private TextView tvTitle;
    private TextView tvPostSubtitle;
    private TextView tvPostCategory;
    private TextView tvDate;
    private TextView tvViews;
    private TextView tvContent;
    private TextView tvStatus;
    private TextView tvLocation;
    private TextView tvTime;
    private TextView tvSeeMore;
    private TextView tvCommentMeta;
    private TextView tvCommentsEmpty;
    private MaterialButton btnJoin;
    private MaterialButton btnViewDetail;
    private MaterialButton btnLoadMoreComments;
    private MaterialButton btnSendComment;
    private MaterialCardView cardPostImages;
    private RecyclerView rvPostImages;
    private RecyclerView rvRelatedEvents;
    private RecyclerView rvComments;
    private ProgressBar progressComments;
    private TextInputEditText edtComment;

    private final List<Article> articleList = new ArrayList<>();
    private final List<ArticleCommentResponse> commentList = new ArrayList<>();
    private final Set<String> wishlistedSlugs = new HashSet<>();

    private PostImageAdapter postImageAdapter;
    private ArticleAdapter relatedAdapter;
    private ArticleCommentAdapter commentAdapter;

    private String slug;
    private boolean isExpanded = false;
    private boolean isLoadingComments = false;
    private boolean isSubmittingComment = false;
    private int currentCommentPage = 0;
    private int totalCommentPages = 0;
    private long totalCommentElements = 0;
    private ArticleDetailResponse article;
    private boolean hasActiveRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feed_detail);
        initViews();
        getIntentData();
        loadWishlistState();
        bindData();
        loadComments(true);
        loadRelatedArticles(slug);
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        imgBanner = findViewById(R.id.imgBanner);
        tvTitle = findViewById(R.id.tvPostTitle);
        tvPostSubtitle = findViewById(R.id.tvPostSubtitle);
        tvPostCategory = findViewById(R.id.tvPostCategory);
        tvDate = findViewById(R.id.tvDate);
        tvViews = findViewById(R.id.tvViews);
        tvContent = findViewById(R.id.tvContent);
        tvStatus = findViewById(R.id.tvStatus);
        tvLocation = findViewById(R.id.tvLocation);
        tvTime = findViewById(R.id.tvTime);
        tvSeeMore = findViewById(R.id.tvSeeMore);
        btnJoin = findViewById(R.id.btnJoin);
        btnViewDetail = findViewById(R.id.btnViewDetail);
        cardPostImages = findViewById(R.id.cardPostImages);
        rvPostImages = findViewById(R.id.rvPostImages);
        rvRelatedEvents = findViewById(R.id.rvRelatedEvents);
        rvComments = findViewById(R.id.rvComments);
        tvCommentMeta = findViewById(R.id.tvCommentMeta);
        tvCommentsEmpty = findViewById(R.id.tvCommentsEmpty);
        progressComments = findViewById(R.id.progressComments);
        btnLoadMoreComments = findViewById(R.id.btnLoadMoreComments);
        btnSendComment = findViewById(R.id.btnSendComment);
        edtComment = findViewById(R.id.edtComment);

        postImageAdapter = new PostImageAdapter();
        postImageAdapter.setOnImageClickListener((position, imageUrls) -> {
            Intent intent = new Intent(PostDetailActivity.this, PhotoViewerActivity.class);
            intent.putStringArrayListExtra(PhotoViewerActivity.EXTRA_PHOTOS, imageUrls);
            intent.putExtra(PhotoViewerActivity.EXTRA_START_INDEX, position);
            intent.putExtra(
                    PhotoViewerActivity.EXTRA_UPLOADER,
                    getString(R.string.feed_detail_gallery_source)
            );
            startActivity(intent);
        });

        rvPostImages.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPostImages.setAdapter(postImageAdapter);

        relatedAdapter = new ArticleAdapter(this, articleList);
        rvRelatedEvents.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        rvRelatedEvents.setAdapter(relatedAdapter);

        commentAdapter = new ArticleCommentAdapter(commentList);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setNestedScrollingEnabled(false);
        rvComments.setAdapter(commentAdapter);

        btnBack.setOnClickListener(v -> finish());
        btnLoadMoreComments.setOnClickListener(v -> loadComments(false));
        btnSendComment.setOnClickListener(v -> submitComment());

        syncCommentComposerState();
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
                                    if (item != null && item.getSlug() != null) {
                                        wishlistedSlugs.add(item.getSlug());
                                    }
                                }
                            }
                            relatedAdapter.setWishlistedSlugs(wishlistedSlugs);
                        }
                    }

                    @Override
                    public void onFailure(Call<ArticleWishlistPageResponse> call, Throwable t) {
                    }
                });
    }

    private void getIntentData() {
        Intent intent = getIntent();
        slug = intent.getStringExtra("slug");

        if (slug == null || slug.trim().isEmpty()) {
            Uri data = intent.getData();
            if (data != null) {
                slug = data.getLastPathSegment();
            }
        }

        if (slug == null || slug.trim().isEmpty()) {
            Toast.makeText(this, R.string.feed_detail_missing_slug, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void bindData() {
        ApiClient.article(this).getArticleBySlug(slug).enqueue(new Callback<ArticleDetailResponse>() {
            @Override
            public void onResponse(Call<ArticleDetailResponse> call, Response<ArticleDetailResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(PostDetailActivity.this, R.string.feed_detail_load_failed, Toast.LENGTH_SHORT).show();
                    return;
                }

                article = response.body();
                tvTitle.setText(buildPrimaryTitle(article));
                bindSubtitle(article);
                bindCategory(article);
                tvDate.setText(formatDate(article.getPublishedAt()));
                tvViews.setText(formatViews(article.getViewCount()));
                bindContent(article.getContent());
                bindBanner(article.getThumbnailUrl());
                bindGallery(article.getImages());
                bindActivityInfo(article);
            }

            @Override
            public void onFailure(Call<ArticleDetailResponse> call, Throwable throwable) {
                Toast.makeText(
                        PostDetailActivity.this,
                        getString(R.string.feed_detail_connection_error, safeMessage(throwable)),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void bindContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            tvContent.setText(R.string.feed_detail_content_empty);
            tvSeeMore.setVisibility(View.GONE);
            return;
        }

        String cleanedContent = content
                .replaceAll("<img[^>]*>", "")
                .replaceAll("</li>", "</li><br>")
                .replaceAll("<p>", "")
                .replaceAll("</p>", "<br><br>");

        Spanned htmlContent = Html.fromHtml(cleanedContent, Html.FROM_HTML_MODE_LEGACY);
        tvContent.setText(htmlContent);

        tvContent.post(() -> {
            if (tvContent.getLineCount() <= 8) {
                tvSeeMore.setVisibility(View.GONE);
                return;
            }

            tvContent.setMaxLines(8);
            tvContent.setEllipsize(TextUtils.TruncateAt.END);
            tvSeeMore.setVisibility(View.VISIBLE);
            tvSeeMore.setText(R.string.feed_detail_see_more);
            tvSeeMore.setOnClickListener(v -> toggleContentExpansion());
        });
    }

    private void toggleContentExpansion() {
        if (isExpanded) {
            tvContent.setMaxLines(8);
            tvContent.setEllipsize(TextUtils.TruncateAt.END);
            tvSeeMore.setText(R.string.feed_detail_see_more);
        } else {
            tvContent.setMaxLines(Integer.MAX_VALUE);
            tvContent.setEllipsize(null);
            tvSeeMore.setText(R.string.feed_detail_see_less);
        }
        isExpanded = !isExpanded;
    }

    private void bindBanner(String imageUrl) {
        Glide.with(this)
                .load(normalizeLocalhostUrl(imageUrl))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(imgBanner);
    }

    private void bindGallery(List<ArticleImageResponse> images) {
        List<String> imageUrls = new ArrayList<>();
        if (images != null) {
            for (ArticleImageResponse image : images) {
                if (image != null && image.getImageUrl() != null) {
                    imageUrls.add(normalizeLocalhostUrl(image.getImageUrl()));
                }
            }
        }

        if (imageUrls.isEmpty()) {
            cardPostImages.setVisibility(View.GONE);
            return;
        }

        cardPostImages.setVisibility(View.VISIBLE);
        postImageAdapter.setData(imageUrls);
    }

    private void bindActivityInfo(ArticleDetailResponse response) {
        ArticleDetailResponse.ArticleActivityInfo activityInfo = response.getActivityInfo();

        tvTime.setText(activityInfo != null
                ? safeText(formatDate(activityInfo.getStartDate()), getString(R.string.feed_detail_info_pending))
                : getString(R.string.feed_detail_info_pending));
        tvLocation.setText(activityInfo != null
                ? safeText(activityInfo.getLocation(), getString(R.string.feed_detail_info_pending))
                : getString(R.string.feed_detail_info_pending));

        applyStatusUi(response.getRegistrationStatus());
        applyJoinButtonState(response.getRegistrationStatus());
        hasActiveRegistration = false;

        if (activityInfo == null || activityInfo.getId() == null) {
            btnViewDetail.setEnabled(false);
            btnViewDetail.setAlpha(0.65f);
            btnJoin.setEnabled(false);
            btnJoin.setAlpha(0.65f);
            btnJoin.setText(R.string.feed_detail_info_pending);
            return;
        }

        btnViewDetail.setEnabled(true);
        btnViewDetail.setAlpha(1f);
        btnViewDetail.setOnClickListener(v -> {
            Intent intent = new Intent(PostDetailActivity.this, EventDetailActivity.class);
            intent.putExtra("activity_id", activityInfo.getId());
            startActivity(intent);
        });

        btnJoin.setOnClickListener(v -> handleJoinClick(activityInfo.getId()));
        syncExistingRegistrationState(activityInfo.getId());
    }

    private void loadComments(boolean reset) {
        if (slug == null || slug.trim().isEmpty() || isLoadingComments) {
            return;
        }

        if (reset) {
            currentCommentPage = 0;
            totalCommentPages = 0;
            totalCommentElements = 0;
            commentList.clear();
            commentAdapter.notifyDataSetChanged();
            updateCommentMeta();
        }

        isLoadingComments = true;
        progressComments.setVisibility(View.VISIBLE);
        btnLoadMoreComments.setEnabled(false);
        updateCommentMeta();

        ApiClient.article(this)
                .getArticleComments(slug, currentCommentPage, COMMENT_PAGE_SIZE)
                .enqueue(new Callback<ArticleCommentPageResponse>() {
                    @Override
                    public void onResponse(Call<ArticleCommentPageResponse> call,
                                           Response<ArticleCommentPageResponse> response) {
                        isLoadingComments = false;
                        progressComments.setVisibility(View.GONE);

                        if (response.isSuccessful() && response.body() != null) {
                            ArticleCommentPageResponse page = response.body();
                            List<ArticleCommentResponse> items = page.getContent();
                            totalCommentPages = Math.max(page.getTotalPages(), 0);
                            totalCommentElements = Math.max(page.getTotalElements(), 0);

                            if (items != null && !items.isEmpty()) {
                                commentList.addAll(items);
                                commentAdapter.notifyDataSetChanged();
                                currentCommentPage = page.getNumber() + 1;
                            }

                            updateCommentListState();
                            return;
                        }

                        updateCommentListState();
                        Toast.makeText(
                                PostDetailActivity.this,
                                R.string.feed_detail_comment_load_failed,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onFailure(Call<ArticleCommentPageResponse> call, Throwable t) {
                        isLoadingComments = false;
                        progressComments.setVisibility(View.GONE);
                        updateCommentListState();
                        Toast.makeText(
                                PostDetailActivity.this,
                                getString(R.string.feed_detail_comment_load_error, safeMessage(t)),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void updateCommentMeta() {
        if (isLoadingComments) {
            tvCommentMeta.setText(R.string.feed_detail_comments_loading);
            return;
        }

        if (totalCommentElements > 0) {
            tvCommentMeta.setText(getString(
                    R.string.feed_detail_comment_count,
                    totalCommentElements
            ));
            return;
        }

        tvCommentMeta.setText(R.string.feed_detail_comments_start);
    }

    private void updateCommentListState() {
        updateCommentMeta();

        boolean hasComments = !commentList.isEmpty();
        tvCommentsEmpty.setVisibility(hasComments ? View.GONE : View.VISIBLE);

        boolean hasMore = totalCommentPages > 0 && currentCommentPage < totalCommentPages;
        btnLoadMoreComments.setVisibility(hasMore ? View.VISIBLE : View.GONE);
        btnLoadMoreComments.setEnabled(!isLoadingComments);
    }

    private void submitComment() {
        String commentText = edtComment.getText() != null
                ? edtComment.getText().toString().trim()
                : "";

        if (commentText.isEmpty()) {
            edtComment.setError(getString(R.string.feed_detail_comment_error_empty));
            return;
        }

        edtComment.setError(null);

        if (!TokenStore.isLoggedIn(this)) {
            Toast.makeText(this, R.string.feed_detail_comment_login_required, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        setCommentSubmitting(true);

        ApiClient.article(this)
                .createArticleComment(slug, new ArticleCommentCreateRequest(commentText, null))
                .enqueue(new Callback<ArticleCommentResponse>() {
                    @Override
                    public void onResponse(Call<ArticleCommentResponse> call,
                                           Response<ArticleCommentResponse> response) {
                        setCommentSubmitting(false);

                        if (response.code() == 401 || response.code() == 403) {
                            Toast.makeText(
                                    PostDetailActivity.this,
                                    R.string.feed_detail_comment_session_expired,
                                    Toast.LENGTH_LONG
                            ).show();
                            startActivity(new Intent(PostDetailActivity.this, LoginActivity.class));
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null) {
                            ArticleCommentResponse newComment = response.body();
                            edtComment.setText("");
                            edtComment.clearFocus();
                            commentList.add(0, newComment);
                            commentAdapter.notifyItemInserted(0);
                            rvComments.scrollToPosition(0);
                            totalCommentElements += 1;
                            updateCommentListState();
                            Toast.makeText(
                                    PostDetailActivity.this,
                                    R.string.feed_detail_comment_send_success,
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        Toast.makeText(
                                PostDetailActivity.this,
                                R.string.feed_detail_comment_send_failed,
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onFailure(Call<ArticleCommentResponse> call, Throwable t) {
                        setCommentSubmitting(false);
                        Toast.makeText(
                                PostDetailActivity.this,
                                getString(R.string.feed_detail_comment_send_error, safeMessage(t)),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void syncCommentComposerState() {
        boolean loggedIn = TokenStore.isLoggedIn(this);
        btnSendComment.setEnabled(loggedIn && !isSubmittingComment);
        edtComment.setEnabled(!isSubmittingComment);
        btnSendComment.setText(isSubmittingComment
                ? R.string.feed_detail_sending_comment
                : R.string.feed_detail_send_comment);
        edtComment.setHint(loggedIn
                ? getString(R.string.feed_detail_comment_hint)
                : getString(R.string.feed_detail_comment_signin_hint));
    }

    private void setCommentSubmitting(boolean submitting) {
        isSubmittingComment = submitting;
        syncCommentComposerState();
    }

    private void tryJoinNow(long activityId) {
        setJoining(true);

        ApiClient.activityRegistrations(this)
                .register(new ActivityRegistrationRequest(activityId))
                .enqueue(new Callback<ApiResponse<ActivityRegistrationResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ActivityRegistrationResponse>> call,
                                           Response<ApiResponse<ActivityRegistrationResponse>> response) {
                        setJoining(false);

                        if (response.code() == 401 || response.code() == 403) {
                            Toast.makeText(
                                    PostDetailActivity.this,
                                    R.string.feed_detail_comment_session_expired,
                                    Toast.LENGTH_LONG
                            ).show();
                            startActivity(new Intent(PostDetailActivity.this, LoginActivity.class));
                            return;
                        }

                        boolean canOpenMiniGame = false;

                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<ActivityRegistrationResponse> api = response.body();
                            String message = api.getMessage();

                            if (message != null && !message.trim().isEmpty()) {
                                Toast.makeText(PostDetailActivity.this, message, Toast.LENGTH_LONG).show();
                            }

                            if (api.isStatus()) {
                                hasActiveRegistration = true;
                                setJoinedUI();
                                canOpenMiniGame = true;
                            } else if (message != null
                                    && message.toLowerCase(Locale.ROOT).contains("already")) {
                                hasActiveRegistration = true;
                                setJoinedUI();
                                canOpenMiniGame = true;
                            }
                        } else {
                            Toast.makeText(
                                    PostDetailActivity.this,
                                    R.string.feed_detail_joined,
                                    Toast.LENGTH_LONG
                            ).show();
                            hasActiveRegistration = true;
                            setJoinedUI();
                            canOpenMiniGame = true;
                        }

                        if (isMiniGameActivity() && canOpenMiniGame) {
                            openMiniGame(activityId);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityRegistrationResponse>> call, Throwable t) {
                        setJoining(false);
                        Toast.makeText(
                                PostDetailActivity.this,
                                getString(R.string.feed_detail_connection_error, safeMessage(t)),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void loadRelatedArticles(String articleSlug) {
        ApiClient.article(this)
                .getRelatedArticles(articleSlug, 3)
                .enqueue(new Callback<List<Article>>() {
                    @Override
                    public void onResponse(Call<List<Article>> call, Response<List<Article>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            articleList.clear();
                            articleList.addAll(response.body());
                            relatedAdapter.notifyDataSetChanged();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<Article>> call, Throwable throwable) {
                        Toast.makeText(
                                PostDetailActivity.this,
                                getString(R.string.feed_detail_related_load_error, safeMessage(throwable)),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private boolean isMiniGameActivity() {
        return article != null
                && article.getActivityInfo() != null
                && article.getActivityInfo().getScoreType() != null
                && "MINIGAME".equalsIgnoreCase(article.getActivityInfo().getScoreType());
    }

    private void handleJoinClick(long activityId) {
        if (isMiniGameActivity() && hasActiveRegistration) {
            openMiniGame(activityId);
            return;
        }
        tryJoinNow(activityId);
    }

    private void openMiniGame(long activityId) {
        Intent intent = new Intent(PostDetailActivity.this, MiniGameActivity.class);
        intent.putExtra("activity_id", activityId);
        startActivity(intent);
    }

    private void syncExistingRegistrationState(long activityId) {
        if (activityId <= 0 || !TokenStore.isLoggedIn(this)) {
            return;
        }

        ApiClient.activityRegistrations(this)
                .getMyRegistrations()
                .enqueue(new Callback<ApiResponse<List<ActivityRegistrationResponse>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<ActivityRegistrationResponse>>> call,
                            Response<ApiResponse<List<ActivityRegistrationResponse>>> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().getData() == null) {
                            return;
                        }

                        for (ActivityRegistrationResponse registration : response.body().getData()) {
                            if (isActiveRegistrationForActivity(registration, activityId)) {
                                hasActiveRegistration = true;
                                setJoinedUI();
                                return;
                            }
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<List<ActivityRegistrationResponse>>> call,
                            Throwable t) {
                    }
                });
    }

    private boolean isActiveRegistrationForActivity(ActivityRegistrationResponse registration, long activityId) {
        if (registration == null || registration.getActivityId() == null) {
            return false;
        }
        if (registration.getActivityId() != activityId) {
            return false;
        }

        String status = registration.getStatus();
        if (status == null) {
            return true;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return !normalized.contains("CANCEL") && !normalized.contains("REJECT");
    }

    private void setJoining(boolean joining) {
        btnJoin.setEnabled(!joining);
        btnJoin.setAlpha(joining ? 0.75f : 1f);
        btnJoin.setText(joining ? R.string.feed_detail_joining : R.string.feed_detail_join);
    }

    private void setJoinedUI() {
        if (isMiniGameActivity()) {
            btnJoin.setEnabled(true);
            btnJoin.setAlpha(1f);
            btnJoin.setText(R.string.minigame_open);
            btnJoin.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.feed_accent)
            ));
            return;
        }
        btnJoin.setEnabled(false);
        btnJoin.setAlpha(1f);
        btnJoin.setText(R.string.feed_detail_joined);
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.detail_status_open_text));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.detail_status_open_bg)
        ));
    }

    private String formatDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return "";
        }

        int tIndex = dateStr.indexOf('T');
        String normalized = tIndex > 0 ? dateStr.substring(0, tIndex) : dateStr;
        String[] parts = normalized.split("-");
        if (parts.length == 3) {
            return parts[2] + "/" + parts[1] + "/" + parts[0];
        }
        return normalized;
    }

    private String formatViews(Long views) {
        long safeViews = views != null ? views : 0L;

        if (safeViews >= 1_000_000) {
            double value = safeViews / 1_000_000.0;
            if (Math.abs(value - Math.round(value)) < 0.05) {
                return String.format(Locale.getDefault(), "%dM lượt xem", Math.round(value));
            }
            return String.format(Locale.getDefault(), "%.1fM lượt xem", value);
        }

        if (safeViews >= 1_000) {
            double value = safeViews / 1_000.0;
            if (Math.abs(value - Math.round(value)) < 0.05) {
                return String.format(Locale.getDefault(), "%dK lượt xem", Math.round(value));
            }
            return String.format(Locale.getDefault(), "%.1fK lượt xem", value);
        }

        return String.format(Locale.getDefault(), "%d lượt xem", safeViews);
    }

    private String buildPrimaryTitle(ArticleDetailResponse response) {
        if (response.getActivityInfo() != null
                && response.getActivityInfo().getName() != null
                && !response.getActivityInfo().getName().trim().isEmpty()) {
            return response.getActivityInfo().getName().trim();
        }

        String rawTitle = response.getTitle() != null ? response.getTitle().trim() : "";
        if (rawTitle.startsWith("[") && rawTitle.contains("]")) {
            int endBracket = rawTitle.indexOf(']');
            String parsed = rawTitle.substring(1, endBracket).trim();
            if (!parsed.isEmpty()) {
                return parsed;
            }
        }

        return rawTitle;
    }

    private void bindSubtitle(ArticleDetailResponse response) {
        String subtitle = "";
        String rawTitle = response.getTitle() != null ? response.getTitle().trim() : "";

        if (rawTitle.startsWith("[") && rawTitle.contains("]")) {
            int endBracket = rawTitle.indexOf(']');
            subtitle = rawTitle.substring(endBracket + 1)
                    .replaceFirst("^[\\s\\p{Pd}:|]+", "")
                    .trim();
        }

        if (subtitle.isEmpty() && response.getSeoDescription() != null) {
            subtitle = response.getSeoDescription().trim();
        }

        if (subtitle.isEmpty() || subtitle.equalsIgnoreCase(buildPrimaryTitle(response))) {
            tvPostSubtitle.setVisibility(View.GONE);
            tvPostSubtitle.setText("");
            return;
        }

        tvPostSubtitle.setVisibility(View.VISIBLE);
        tvPostSubtitle.setText(subtitle);
    }

    private void bindCategory(ArticleDetailResponse response) {
        String categoryText = "";

        if (response.getCategory() != null
                && response.getCategory().getName() != null
                && !response.getCategory().getName().trim().isEmpty()) {
            categoryText = response.getCategory().getName().trim().toUpperCase(Locale.ROOT);
        } else if (response.isFeatured()) {
            categoryText = "NỔI BẬT";
        } else if (response.isPinned()) {
            categoryText = "GHIM";
        }

        if (categoryText.isEmpty()) {
            tvPostCategory.setVisibility(View.GONE);
            tvPostCategory.setText("");
            return;
        }

        tvPostCategory.setVisibility(View.VISIBLE);
        tvPostCategory.setText(categoryText);
    }

    private void applyStatusUi(String status) {
        String normalized = status == null ? "" : status.trim();
        String upperStatus = normalized.toUpperCase(Locale.ROOT);

        int backgroundColor = ContextCompat.getColor(this, R.color.detail_status_neutral_bg);
        int textColor = ContextCompat.getColor(this, R.color.detail_status_neutral_text);
        String displayText = getString(R.string.feed_detail_status_unknown);

        if (upperStatus.contains("CLOSE")) {
            backgroundColor = ContextCompat.getColor(this, R.color.detail_status_closed_bg);
            textColor = ContextCompat.getColor(this, R.color.detail_status_closed_text);
            displayText = getString(R.string.feed_detail_status_closed);
        } else if (upperStatus.contains("OPEN")) {
            backgroundColor = ContextCompat.getColor(this, R.color.detail_status_open_bg);
            textColor = ContextCompat.getColor(this, R.color.detail_status_open_text);
            displayText = getString(R.string.feed_detail_status_open);
        } else if (upperStatus.contains("UPCOMING")) {
            backgroundColor = ContextCompat.getColor(this, R.color.detail_status_upcoming_bg);
            textColor = ContextCompat.getColor(this, R.color.detail_status_upcoming_text);
            displayText = getString(R.string.feed_detail_status_upcoming);
        } else if (!upperStatus.isEmpty()) {
            displayText = upperStatus.replace('_', ' ');
        }

        GradientDrawable badge = new GradientDrawable();
        badge.setShape(GradientDrawable.RECTANGLE);
        badge.setCornerRadius(getResources().getDisplayMetrics().density * 999);
        badge.setColor(backgroundColor);

        tvStatus.setBackground(badge);
        tvStatus.setTextColor(textColor);
        tvStatus.setText("• " + displayText);
    }

    private void applyJoinButtonState(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        boolean isClosed = normalized.contains("CLOSE");

        if (isClosed) {
            btnJoin.setEnabled(false);
            btnJoin.setAlpha(1f);
            btnJoin.setText(R.string.feed_detail_registration_closed);
            btnJoin.setTextColor(ContextCompat.getColor(this, R.color.detail_button_disabled_text));
            btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.detail_button_disabled_bg)
            ));
            return;
        }

        btnJoin.setEnabled(true);
        btnJoin.setAlpha(1f);
        btnJoin.setText(R.string.feed_detail_join);
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.feed_accent)
        ));
    }

    private String normalizeLocalhostUrl(String url) {
        if (url != null && url.contains("localhost")) {
            return url.replace("localhost", "10.0.2.2");
        }
        return url;
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private String safeMessage(Throwable throwable) {
        if (throwable == null || throwable.getMessage() == null || throwable.getMessage().trim().isEmpty()) {
            return getString(R.string.feed_detail_unknown_error);
        }
        return throwable.getMessage().trim();
    }
}

package com.example.campuslife.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.auth.TokenStore;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.ActivityRegistrationRequest;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.example.campuslife.entity.Department;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class EventDetailActivity extends AppCompatActivity {

    private ImageView imgBanner;
    private ImageView btnBack;

    private TextView tvTitle;
    private TextView tvAddress;
    private TextView tvDate;
    private TextView tvRegistrationDate;
    private TextView tvTime;
    private TextView tvOrganizerName;
    private TextView tvOrganizerRole;
    private TextView tvStatusBadge;
    private TextView tvDesc;
    private TextView tvBenefits;
    private TextView tvRequirements;
    private TextView tvContactInfo;
    private TextView tvLink;
    private View layoutLinkInline;

    private MaterialButton btnJoin;
    private MaterialButton btnCate;

    private MaterialCardView cardOrganizer;
    private MaterialCardView cardDescription;
    private MaterialCardView cardBenefits;
    private MaterialCardView cardRequirements;
    private MaterialCardView cardContactInfo;

    private long activityId = -1L;
    private String activityType;
    private boolean hasActiveRegistration;

    private final DateTimeFormatter outDate = DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault());

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        imgBanner = findViewById(R.id.imgBanner);
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        tvAddress = findViewById(R.id.tvLocation);
        tvDate = findViewById(R.id.tvDate);
        tvRegistrationDate = findViewById(R.id.tvRegistrationDate);
        tvTime = findViewById(R.id.tvTime);
        tvOrganizerName = findViewById(R.id.tvOrganiser);
        tvOrganizerRole = findViewById(R.id.tvOrganiserTilte);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvDesc = findViewById(R.id.tvDesc);
        tvBenefits = findViewById(R.id.tvBenefits);
        tvRequirements = findViewById(R.id.tvRequirements);
        tvContactInfo = findViewById(R.id.tvContactInfo);
        tvLink = findViewById(R.id.tvLink);
        layoutLinkInline = findViewById(R.id.layoutLinkInline);
        btnJoin = findViewById(R.id.btnJoin);
        btnCate = findViewById(R.id.btnCate);
        cardOrganizer = findViewById(R.id.cardOrganizer);
        cardDescription = findViewById(R.id.cardDescription);
        cardBenefits = findViewById(R.id.cardBenefits);
        cardRequirements = findViewById(R.id.cardRequirements);
        cardContactInfo = findViewById(R.id.cardContactInfo);

        btnBack.setOnClickListener(v -> finish());
        btnJoin.setOnClickListener(v -> handleJoinClick());

        long id = getIntent().getLongExtra("activity_id", -1);
        if (id <= 0) {
            Toast.makeText(this, "Thiếu activity_id", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        activityId = id;
        fetchDetail(id);
    }

    private void fetchDetail(long id) {
        ApiClient.activities(this).detail(id).enqueue(new Callback<ApiResponse<Activity>>() {
            @Override
            public void onResponse(Call<ApiResponse<Activity>> call, Response<ApiResponse<Activity>> resp) {
                if (!resp.isSuccessful() || resp.body() == null) {
                    Toast.makeText(EventDetailActivity.this, "HTTP " + resp.code(), Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                ApiResponse<Activity> api = resp.body();
                if (!api.isStatus() || api.getData() == null) {
                    Toast.makeText(
                            EventDetailActivity.this,
                            api.getMessage() != null ? api.getMessage() : "Không lấy được dữ liệu",
                            Toast.LENGTH_SHORT
                    ).show();
                    finish();
                    return;
                }

                bind(api.getData());
            }

            @Override
            public void onFailure(Call<ApiResponse<Activity>> call, Throwable t) {
                Toast.makeText(
                        EventDetailActivity.this,
                        "Lỗi mạng: " + (t.getMessage() != null ? t.getMessage() : ""),
                        Toast.LENGTH_SHORT
                ).show();
                finish();
            }
        });
    }

    private void bind(Activity activity) {
        if (activity.getId() != null && activity.getId() > 0) {
            activityId = activity.getId();
        }

        activityType = activity.getType();
        hasActiveRegistration = false;
        Log.d("EVENT_TYPE", "activityType = " + activityType);

        bindPointsChip(activity);
        setTextOrHide(tvTitle, activity.getName());
        setTextOrShowFallback(tvAddress, activity.getLocation(), getString(R.string.feed_detail_info_pending));
        String eventDate = buildDateRange(activity.getStartDate(), activity.getEndDate());
        setTextOrShowFallback(tvDate, eventDate, getString(R.string.feed_detail_info_pending));
        setTextOrShowFallback(tvRegistrationDate,
                buildDateRange(activity.getRegistrationStartDate(), activity.getRegistrationDeadline()),
                getString(R.string.feed_detail_info_pending));
        setTextOrShowFallback(tvTime, buildTimeRange(activity.getStartDate(), activity.getEndDate()), getString(R.string.feed_detail_info_pending));

        loadOrganizers(activity.getOrganizerIds());
        bindDescriptionSection(activity.getDescription(), activity.getShareLink());
        bindSection(cardBenefits, tvBenefits, activity.getBenefits());
        bindSection(cardRequirements, tvRequirements, activity.getRequirements());
        bindSection(cardContactInfo, tvContactInfo, activity.getContactInfo());

        applyRegistrationState(activity);
        syncExistingRegistrationState(activityId);

        Glide.with(this)
                .load(buildImageUrl(activity.getBannerUrl()))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(imgBanner);
    }

    private void applyRegistrationState(Activity activity) {
        LocalDate now = LocalDate.now();
        LocalDate regStart = parseDateOnly(activity.getRegistrationStartDate());
        LocalDate regEnd = parseDateOnly(activity.getRegistrationDeadline());

        if (regStart != null && now.isBefore(regStart)) {
            applyStatusBadge("UPCOMING");
            applyJoinButtonUpcoming();
            return;
        }

        if (regEnd != null && now.isAfter(regEnd)) {
            applyStatusBadge("CLOSED");
            applyJoinButtonClosed();
            return;
        }

        applyStatusBadge("OPEN");
        applyJoinButtonOpen();
    }

    private void showOrganizers(List<String> names) {
        if (names == null || names.isEmpty()) {
            cardOrganizer.setVisibility(View.GONE);
            tvOrganizerName.setText("");
            return;
        }

        cardOrganizer.setVisibility(View.VISIBLE);
        tvOrganizerName.setText(names.stream().collect(Collectors.joining(", ")));
        tvOrganizerRole.setText(R.string.event_detail_organized_by);
    }

    private void loadOrganizers(List<Long> organizerIds) {
        if (organizerIds == null || organizerIds.isEmpty()) {
            showOrganizers(null);
            return;
        }

        ApiClient.address(this).getAll().enqueue(new Callback<List<Department>>() {
            @Override
            public void onResponse(Call<List<Department>> call, Response<List<Department>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    showOrganizers(null);
                    return;
                }

                Map<Long, String> departmentMap = new HashMap<>();
                for (Department department : response.body()) {
                    if (department.getId() != null && department.getName() != null) {
                        departmentMap.put(department.getId(), department.getName());
                    }
                }

                List<String> organizerNames = new ArrayList<>();
                for (Long organizerId : organizerIds) {
                    String organizerName = departmentMap.get(organizerId);
                    if (organizerName != null && !organizerName.trim().isEmpty()) {
                        organizerNames.add(organizerName.trim());
                    }
                }

                showOrganizers(organizerNames);
            }

            @Override
            public void onFailure(Call<List<Department>> call, Throwable t) {
                showOrganizers(null);
            }
        });
    }

    private void tryJoinNow() {
        if (activityId <= 0) {
            Toast.makeText(this, "Thiếu activityId", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!hasJwtToken()) {
            Toast.makeText(this, "Vui lòng đăng nhập trước", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        setJoining(true);

        ApiClient.activityRegistrations(this)
                .register(new ActivityRegistrationRequest(activityId))
                .enqueue(new Callback<ApiResponse<ActivityRegistrationResponse>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivityRegistrationResponse>> call,
                            Response<ApiResponse<ActivityRegistrationResponse>> response) {
                        setJoining(false);

                        if (response.code() == 401 || response.code() == 403) {
                            Toast.makeText(
                                    EventDetailActivity.this,
                                    "Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.",
                                    Toast.LENGTH_LONG
                            ).show();
                            startActivity(new Intent(EventDetailActivity.this, LoginActivity.class));
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<ActivityRegistrationResponse> api = response.body();
                            if (api.getMessage() != null) {
                                Toast.makeText(EventDetailActivity.this, api.getMessage(), Toast.LENGTH_LONG).show();
                            }

                            if (api.isStatus() || isAlreadyRegistered(api.getMessage())) {
                                hasActiveRegistration = true;
                                setJoinedUI();
                            }
                        } else {
                            Toast.makeText(
                                    EventDetailActivity.this,
                                    "Already registered for this activity",
                                    Toast.LENGTH_LONG
                            ).show();
                            hasActiveRegistration = true;
                            setJoinedUI();
                        }

                        if ("MINIGAME".equalsIgnoreCase(activityType)) {
                            openMiniGame();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<ActivityRegistrationResponse>> call,
                            Throwable t) {
                        setJoining(false);
                        Toast.makeText(
                                EventDetailActivity.this,
                                "Lỗi mạng/Server: " + (t.getMessage() != null ? t.getMessage() : ""),
                                Toast.LENGTH_LONG
                        ).show();

                        if ("MINIGAME".equalsIgnoreCase(activityType)) {
                            openMiniGame();
                        }
                    }
                });
    }

    private boolean isAlreadyRegistered(String message) {
        return message != null && message.toLowerCase(Locale.ROOT).contains("already");
    }

    private void handleJoinClick() {
        if (isMiniGameActivity() && hasActiveRegistration) {
            openMiniGame();
            return;
        }
        tryJoinNow();
    }

    private boolean hasJwtToken() {
        String access = TokenStore.getToken(this);
        return access != null && !access.isEmpty();
    }

    private void syncExistingRegistrationState(long currentActivityId) {
        if (currentActivityId <= 0 || !hasJwtToken()) {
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
                            if (isActiveRegistrationForActivity(registration, currentActivityId)) {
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

    private boolean isActiveRegistrationForActivity(ActivityRegistrationResponse registration, long currentActivityId) {
        if (registration == null || registration.getActivityId() == null) {
            return false;
        }
        if (registration.getActivityId() != currentActivityId) {
            return false;
        }

        String status = registration.getStatus();
        if (status == null) {
            return true;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        return !normalized.contains("CANCEL") && !normalized.contains("REJECT");
    }

    private void setTextOrHide(TextView tv, String value) {
        if (value == null || value.trim().isEmpty()) {
            tv.setVisibility(View.GONE);
            return;
        }
        tv.setVisibility(View.VISIBLE);
        tv.setText(value.trim());
    }

    private void setTextOrShowFallback(TextView tv, String value, String fallback) {
        tv.setVisibility(View.VISIBLE);
        tv.setText(value == null || value.trim().isEmpty() ? fallback : value.trim());
    }

    private void setJoining(boolean joining) {
        btnJoin.setEnabled(!joining);
        btnJoin.setAlpha(joining ? 0.7f : 1f);
        btnJoin.setText(joining
                ? getString(R.string.feed_detail_joining)
                : getString(R.string.feed_detail_join));
    }

    private void setJoinedUI() {
        if (isMiniGameActivity()) {
            btnJoin.setEnabled(true);
            btnJoin.setAlpha(1f);
            btnJoin.setText(getString(R.string.minigame_open));
            btnJoin.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.feed_accent)
            ));
            return;
        }
        btnJoin.setEnabled(false);
        btnJoin.setAlpha(1f);
        btnJoin.setText(getString(R.string.feed_detail_joined));
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.detail_status_open_text));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.detail_status_open_bg)
        ));
    }

    private void bindSection(View container, TextView tv, String value) {
        if (value == null || value.trim().isEmpty()) {
            container.setVisibility(View.GONE);
            tv.setText("");
            return;
        }
        container.setVisibility(View.VISIBLE);
        tv.setText(value.trim());
    }

    private void bindDescriptionSection(String description, String link) {
        boolean hasDescription = description != null && !description.trim().isEmpty();
        boolean hasLink = link != null && !link.trim().isEmpty();

        if (!hasDescription && !hasLink) {
            cardDescription.setVisibility(View.GONE);
            layoutLinkInline.setVisibility(View.GONE);
            tvDesc.setText("");
            tvLink.setText("");
            return;
        }

        cardDescription.setVisibility(View.VISIBLE);
        tvDesc.setVisibility(hasDescription ? View.VISIBLE : View.GONE);
        tvDesc.setText(hasDescription ? description.trim() : "");
        layoutLinkInline.setVisibility(hasLink ? View.VISIBLE : View.GONE);
        tvLink.setText(hasLink ? link.trim() : "");
    }

    private void applyStatusBadge(String state) {
        String normalized = state == null ? "" : state.trim().toUpperCase(Locale.ROOT);

        int backgroundColor = ContextCompat.getColor(this, R.color.detail_status_neutral_bg);
        int textColor = ContextCompat.getColor(this, R.color.detail_status_neutral_text);
        String label = getString(R.string.feed_detail_status_unknown);

        switch (normalized) {
            case "OPEN":
                backgroundColor = ContextCompat.getColor(this, R.color.detail_status_open_bg);
                textColor = ContextCompat.getColor(this, R.color.detail_status_open_text);
                label = getString(R.string.feed_detail_status_open);
                break;
            case "CLOSED":
                backgroundColor = ContextCompat.getColor(this, R.color.detail_status_closed_bg);
                textColor = ContextCompat.getColor(this, R.color.detail_status_closed_text);
                label = getString(R.string.feed_detail_registration_closed);
                break;
            case "UPCOMING":
                backgroundColor = ContextCompat.getColor(this, R.color.detail_status_upcoming_bg);
                textColor = ContextCompat.getColor(this, R.color.detail_status_upcoming_text);
                label = getString(R.string.feed_detail_status_upcoming);
                break;
            default:
                break;
        }

        tvStatusBadge.setText(label);
        tvStatusBadge.setTextColor(textColor);
        tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(backgroundColor));
    }

    private void bindPointsChip(Activity activity) {
        BigDecimal points = activity != null ? activity.getMaxPoints() : null;
        if (points == null) {
            btnCate.setVisibility(View.GONE);
            return;
        }

        btnCate.setVisibility(View.VISIBLE);
        btnCate.setText(getString(
                R.string.event_detail_points_format,
                points.stripTrailingZeros().toPlainString(),
                resolveScoreLabel(activity.getScoreType())
        ));
    }

    private String resolveScoreLabel(String scoreType) {
        if (scoreType == null) {
            return getString(R.string.event_detail_points_generic);
        }

        switch (scoreType.trim().toUpperCase(Locale.ROOT)) {
            case "REN_LUYEN":
                return getString(R.string.home_series_type_training).toLowerCase(Locale.ROOT);
            case "CONG_TAC_XA_HOI":
                return getString(R.string.home_series_type_social).toLowerCase(Locale.ROOT);
            case "CHUYEN_DE":
                return getString(R.string.home_series_type_business).toLowerCase(Locale.ROOT);
            default:
                return getString(R.string.event_detail_points_generic);
        }
    }

    private void applyJoinButtonOpen() {
        btnJoin.setEnabled(true);
        btnJoin.setAlpha(1f);
        btnJoin.setText(getString(R.string.feed_detail_join));
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.white));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.feed_accent)
        ));
    }

    private void applyJoinButtonClosed() {
        btnJoin.setEnabled(false);
        btnJoin.setAlpha(1f);
        btnJoin.setText(getString(R.string.feed_detail_registration_closed));
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.detail_status_closed_text));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.detail_status_closed_bg)
        ));
    }

    private void applyJoinButtonUpcoming() {
        btnJoin.setEnabled(false);
        btnJoin.setAlpha(1f);
        btnJoin.setText(getString(R.string.event_detail_registration_not_open));
        btnJoin.setTextColor(ContextCompat.getColor(this, R.color.detail_status_upcoming_text));
        btnJoin.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.detail_status_upcoming_bg)
        ));
    }

    private boolean isMiniGameActivity() {
        return "MINIGAME".equalsIgnoreCase(activityType);
    }

    private void openMiniGame() {
        Intent intent = new Intent(this, MiniGameActivity.class);
        intent.putExtra("activity_id", activityId);
        startActivity(intent);
    }

    private String buildDateRange(String start, String end) {
        if (isEmpty(start) && isEmpty(end)) {
            return "";
        }
        if (isEmpty(end)) {
            return fmtDateValue(start);
        }
        if (isEmpty(start)) {
            return fmtDateValue(end);
        }
        return fmtDateValue(start) + " - " + fmtDateValue(end);
    }

    private String buildTimeRange(String start, String end) {
        if (isEmpty(start) && isEmpty(end)) {
            return "";
        }
        if (isEmpty(end)) {
            return fmtTime(start);
        }
        if (isEmpty(start)) {
            return fmtTime(end);
        }
        return fmtTime(start) + " - " + fmtTime(end);
    }

    private String fmtDateValue(String value) {
        if (isEmpty(value)) {
            return "";
        }
        try {
            return LocalDateTime.parse(value).format(outDate);
        } catch (Exception ignored) {
        }
        try {
            return LocalDate.parse(value.substring(0, 10)).format(outDate);
        } catch (Exception ignored) {
        }
        return value == null ? "" : value;
    }

    private LocalDate parseDateOnly(String value) {
        if (isEmpty(value)) {
            return null;
        }
        try {
            return LocalDateTime.parse(value).toLocalDate();
        } catch (Exception ignored) {
        }
        try {
            return LocalDate.parse(value.substring(0, 10));
        } catch (Exception ignored) {
        }
        return null;
    }

    private String buildImageUrl(String bannerUrl) {
        if (isEmpty(bannerUrl)) {
            return null;
        }

        String imageUrl = bannerUrl.trim().replace("http://localhost:8080", "http://10.0.2.2:8080");
        if (imageUrl.startsWith("http")) {
            return imageUrl;
        }

        String baseUrl = BuildConfig.BASE_URL.endsWith("/") ? BuildConfig.BASE_URL : BuildConfig.BASE_URL + "/";
        if (imageUrl.startsWith("/")) {
            imageUrl = imageUrl.substring(1);
        }
        if (!imageUrl.startsWith("uploads/")) {
            imageUrl = "uploads/" + imageUrl;
        }
        return baseUrl + imageUrl;
    }

    private String fmtTime(String value) {
        if (isEmpty(value)) {
            return "";
        }
        try {
            return LocalDateTime.parse(value).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception ignored) {
        }
        try {
            return LocalTime.parse(value).format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception ignored) {
        }
        return value;
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}

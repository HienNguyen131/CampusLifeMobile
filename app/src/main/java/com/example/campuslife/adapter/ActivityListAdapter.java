package com.example.campuslife.adapter;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.activity.EventDetailActivity;
import com.example.campuslife.activity.LoginActivity;
import com.example.campuslife.activity.MiniGameActivity;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.databinding.ItemEventListBinding;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.ActivityRegistrationRequest;
import com.example.campuslife.entity.ActivityRegistrationResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActivityListAdapter extends RecyclerView.Adapter<ActivityListAdapter.VH> {

    private final List<Activity> items = new ArrayList<>();

    public void updateData(List<Activity> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        ItemEventListBinding b;

        VH(ItemEventListBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEventListBinding b = ItemEventListBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Activity activity = items.get(position);
        Context context = h.itemView.getContext();
        StatusVisual statusVisual = resolveStatus(activity);
        String location = safeText(activity.getLocation());

        h.b.tvTitle.setText(safeText(activity.getName()));
        h.b.tvLocation.setText(location);
        h.b.tvDate.setText(formatDateRange(activity.getStartDate(), activity.getEndDate()));
        h.b.tvStatus.setText(statusVisual.label);
        h.b.tvStatus.setTextColor(ContextCompat.getColor(context, statusVisual.textColorRes));
        h.b.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, statusVisual.backgroundColorRes)
        ));
        h.b.layoutLocation.setVisibility(location.isEmpty() ? View.GONE : View.VISIBLE);

        h.b.flagCate.setVisibility(View.GONE);
        h.b.flagImport.setVisibility(activity.isImportant() ? View.VISIBLE : View.GONE);
        if (activity.isImportant()) {
            h.b.flagImport.setText(R.string.category_featured_badge);
            h.b.cardEvent.setStrokeColor(ContextCompat.getColor(context, R.color.feed_accent_soft));
        } else {
            h.b.cardEvent.setStrokeColor(ContextCompat.getColor(context, R.color.feed_card_stroke));
        }

        h.b.btnDangKy.setText(R.string.home_item_action_details_inline);

        Glide.with(context)
                .load(buildImageUrl(activity.getBannerUrl()))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(h.b.imgBanner);

        View.OnClickListener detailClick = v -> openEventDetail(context, activity);
        h.b.btnDangKy.setOnClickListener(detailClick);
        h.itemView.setOnClickListener(detailClick);
    }

    private String formatDateRange(String startRaw, String endRaw) {
        LocalDateTime start = parseDateTime(startRaw);
        LocalDateTime end = parseDateTime(endRaw);

        if (start == null && end == null) {
            return "Lịch sẽ được cập nhật";
        }
        if (start != null && end != null) {
            return start.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()))
                    + " - "
                    + end.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()));
        }
        LocalDateTime value = start != null ? start : end;
        return value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()));
    }

    private LocalDateTime parseDateTime(String value) {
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

        try {
            return LocalDate.parse(normalized.substring(0, 10)).atStartOfDay();
        } catch (Exception ignored) {
        }

        return null;
    }

    private StatusVisual resolveStatus(Activity activity) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime registrationStart = parseDateTime(activity.getRegistrationStartDate());
        LocalDateTime registrationDeadline = parseDateTime(activity.getRegistrationDeadline());
        LocalDateTime startDate = parseDateTime(activity.getStartDate());
        LocalDateTime endDate = parseDateTime(activity.getEndDate());

        if (registrationStart != null && now.isBefore(registrationStart)) {
            return new StatusVisual("Sắp diễn ra", R.color.detail_status_upcoming_bg, R.color.detail_status_upcoming_text);
        }
        if (registrationDeadline != null && now.isAfter(registrationDeadline)) {
            return new StatusVisual("Đã đóng", R.color.detail_status_closed_bg, R.color.detail_status_closed_text);
        }
        if (registrationStart != null || registrationDeadline != null) {
            return new StatusVisual("Mở đăng ký", R.color.detail_status_open_bg, R.color.detail_status_open_text);
        }
        if (startDate != null && now.isBefore(startDate)) {
            return new StatusVisual("Sắp diễn ra", R.color.detail_status_upcoming_bg, R.color.detail_status_upcoming_text);
        }
        if (endDate != null && now.isAfter(endDate)) {
            return new StatusVisual("Đã đóng", R.color.detail_status_closed_bg, R.color.detail_status_closed_text);
        }
        return new StatusVisual("Mở đăng ký", R.color.detail_status_open_bg, R.color.detail_status_open_text);
    }

    private String buildImageUrl(String bannerUrl) {
        if (bannerUrl == null || bannerUrl.trim().isEmpty()) {
            return null;
        }

        String imageUrl = bannerUrl.trim()
                .replace("http://localhost:8080", "http://10.0.2.2:8080");
        if (imageUrl.startsWith("http")) {
            return imageUrl;
        }

        String baseUrl = BuildConfig.BASE_URL.endsWith("/")
                ? BuildConfig.BASE_URL
                : BuildConfig.BASE_URL + "/";
        if (imageUrl.startsWith("/")) {
            imageUrl = imageUrl.substring(1);
        }
        if (!imageUrl.startsWith("uploads/")) {
            imageUrl = "uploads/" + imageUrl;
        }
        return baseUrl + imageUrl;
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private void openEventDetail(Context context, Activity activity) {
        Intent intent = new Intent(context, EventDetailActivity.class);
        intent.putExtra("activity_id", activity.getId());
        context.startActivity(intent);
    }

    private void tryJoinNow(Context context, Activity activity) {
        Long rawActivityId = activity.getId();
        long activityId = rawActivityId == null ? -1L : rawActivityId;
        String activityType = activity.getType();

        if (activityId <= 0) {
            Toast.makeText(context, "Thiáº¿u activityId", Toast.LENGTH_SHORT).show();
            return;
        }

        ActivityRegistrationRequest body = new ActivityRegistrationRequest(activityId);

        ApiClient.activityRegistrations(context)
                .register(body)
                .enqueue(new Callback<ApiResponse<ActivityRegistrationResponse>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivityRegistrationResponse>> call,
                            Response<ApiResponse<ActivityRegistrationResponse>> response) {
                        if (response.code() == 401 || response.code() == 403) {
                            Toast.makeText(context, "PhiĂªn Ä‘Äƒng nháº­p háº¿t háº¡n. HĂ£y Ä‘Äƒng nháº­p láº¡i.",
                                    Toast.LENGTH_LONG).show();
                            context.startActivity(new Intent(context, LoginActivity.class));
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<ActivityRegistrationResponse> api = response.body();

                            Toast.makeText(context,
                                    api.getMessage() != null ? api.getMessage() : "ÄÄƒng kĂ½ thĂ nh cĂ´ng",
                                    Toast.LENGTH_LONG).show();

                            if ("MINIGAME".equalsIgnoreCase(activityType)) {
                                Intent i = new Intent(context, MiniGameActivity.class);
                                i.putExtra("activity_id", activityId);
                                context.startActivity(i);
                            }

                        } else {
                            String msg = "Already registered for this activity";
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show();

                            if ("MINIGAME".equalsIgnoreCase(activityType)) {
                                Intent i = new Intent(context, MiniGameActivity.class);
                                i.putExtra("activity_id", activityId);
                                context.startActivity(i);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityRegistrationResponse>> call, Throwable t) {
                        Toast.makeText(context,
                                "Lá»—i máº¡ng/Server: " + (t.getMessage() != null ? t.getMessage() : ""),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static class StatusVisual {
        final String label;
        final int backgroundColorRes;
        final int textColorRes;

        StatusVisual(String label, int backgroundColorRes, int textColorRes) {
            this.label = label;
            this.backgroundColorRes = backgroundColorRes;
            this.textColorRes = textColorRes;
        }
    }
}

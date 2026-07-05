package com.example.campuslife.adapter;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.activity.EventDetailActivity;
import com.example.campuslife.entity.RecommendResponse;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
public class ActivityForYouAdapter extends RecyclerView.Adapter<ActivityForYouAdapter.VH> {
    private final List<RecommendResponse> items = new ArrayList<>();

    public void submit(List<RecommendResponse> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        ShapeableImageView imageEvent;
        TextView txtNameEvent;
        TextView textEventTime;
        TextView textEventLocation;
        TextView tvStatus;
        View layoutEventLocation;
        MaterialButton btnViewDetails;

        VH(@NonNull View itemView) {
            super(itemView);
            imageEvent = itemView.findViewById(R.id.imgEvent);
            txtNameEvent = itemView.findViewById(R.id.txtNameEvent);
            textEventTime = itemView.findViewById(R.id.textEventTime);
            textEventLocation = itemView.findViewById(R.id.textEventLocation);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            layoutEventLocation = itemView.findViewById(R.id.layoutEventLocation);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_foryou, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        RecommendResponse item = items.get(position);
        String location = safe(item.getLocation());

        h.txtNameEvent.setText(safe(item.getName()));
        h.textEventTime.setText(formatEventDate(h.itemView.getContext(), item.getStartDate()));
        h.textEventLocation.setText(location);
        h.layoutEventLocation.setVisibility(hasText(location) ? View.VISIBLE : View.GONE);
        bindStatus(h, item);
        h.btnViewDetails.setText(R.string.home_item_action_details_inline);

        Glide.with(h.itemView.getContext())
                .load(buildImageUrl(item.getBannerUrl()))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(h.imageEvent);

        View.OnClickListener clickListener = v -> {
            Intent i = new Intent(v.getContext(), EventDetailActivity.class);
            i.putExtra("activity_id", item.getId());
            v.getContext().startActivity(i);
        };
        h.itemView.setOnClickListener(clickListener);
        h.btnViewDetails.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        return Math.min(items.size(), 4);
    }

    private void bindStatus(@NonNull VH holder, RecommendResponse item) {
        StatusVisual visual = resolveStatus(holder.itemView.getContext(), item);
        holder.tvStatus.setText(visual.label);
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), visual.textColorRes));
        holder.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), visual.backgroundColorRes)
        ));
    }

    private StatusVisual resolveStatus(android.content.Context context, RecommendResponse item) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime registrationStart = parseDateTime(item.getRegistrationStart());
        LocalDateTime registrationDeadline = parseDateTime(item.getRegistrationDeadline());
        LocalDateTime eventStart = parseDateTime(item.getStartDate());

        if (registrationStart != null && now.isBefore(registrationStart)) {
            return new StatusVisual(
                    context.getString(R.string.home_item_status_upcoming),
                    R.color.detail_status_upcoming_bg,
                    R.color.detail_status_upcoming_text
            );
        }
        if (registrationDeadline != null && now.isAfter(registrationDeadline)) {
            return new StatusVisual(
                    context.getString(R.string.home_item_status_closed),
                    R.color.detail_status_closed_bg,
                    R.color.detail_status_closed_text
            );
        }
        if (registrationStart != null || registrationDeadline != null) {
            return new StatusVisual(
                    context.getString(R.string.home_upcoming_badge_open),
                    R.color.detail_status_upcoming_bg,
                    R.color.detail_status_upcoming_text
            );
        }
        if (eventStart != null && now.isBefore(eventStart)) {
            return new StatusVisual(
                    context.getString(R.string.home_item_status_upcoming),
                    R.color.detail_status_upcoming_bg,
                    R.color.detail_status_upcoming_text
            );
        }
        return new StatusVisual(
                context.getString(R.string.home_upcoming_badge_open),
                R.color.detail_status_upcoming_bg,
                R.color.detail_status_upcoming_text
        );
    }

    private String formatEventDate(android.content.Context context, String rawValue) {
        LocalDateTime dateTime = parseDateTime(rawValue);
        if (dateTime == null) {
            return context.getString(R.string.home_item_schedule_updating);
        }
        return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private LocalDateTime parseDateTime(String value) {
        if (!hasText(value)) {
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

    private String buildImageUrl(String bannerUrl) {
        if (!hasText(bannerUrl)) {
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

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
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

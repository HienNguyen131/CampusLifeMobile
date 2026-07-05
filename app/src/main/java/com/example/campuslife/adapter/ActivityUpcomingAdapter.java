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
import com.example.campuslife.entity.Activity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ActivityUpcomingAdapter extends RecyclerView.Adapter<ActivityUpcomingAdapter.VH> {
    private final List<Activity> items = new ArrayList<>();

    public void submit(List<Activity> data) {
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
        TextView tvUpcomingBadge;
        View layoutUpcomingLocation;
        MaterialButton btnJoinNowVisual;

        VH(@NonNull View itemView) {
            super(itemView);
            imageEvent = itemView.findViewById(R.id.imgEvent);
            txtNameEvent = itemView.findViewById(R.id.txtNameEvent);
            textEventTime = itemView.findViewById(R.id.textEventTime);
            textEventLocation = itemView.findViewById(R.id.textEventLocation);
            tvUpcomingBadge = itemView.findViewById(R.id.tvUpcomingBadge);
            layoutUpcomingLocation = itemView.findViewById(R.id.layoutUpcomingLocation);
            btnJoinNowVisual = itemView.findViewById(R.id.btnJoinNowVisual);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_upcoming, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Activity activity = items.get(position);
        String location = activity.getLocation() != null ? activity.getLocation().trim() : "";

        holder.txtNameEvent.setText(activity.getName());
        holder.textEventTime.setText(formatSchedule(activity.getStartDate(), activity.getEndDate()));
        holder.textEventLocation.setText(location);
        holder.layoutUpcomingLocation.setVisibility(hasText(location) ? View.VISIBLE : View.GONE);
        bindBadge(holder, activity);
        holder.btnJoinNowVisual.setText(R.string.home_item_action_details_inline);

        Glide.with(holder.itemView.getContext())
                .load(buildImageUrl(activity.getBannerUrl()))
                .placeholder(R.drawable.placeholder)
                .error(R.drawable.placeholder)
                .into(holder.imageEvent);

        View.OnClickListener clickListener = view -> {
            Intent intent = new Intent(view.getContext(), EventDetailActivity.class);
            intent.putExtra("activity_id", activity.getId());
            view.getContext().startActivity(intent);
        };
        holder.itemView.setOnClickListener(clickListener);
        holder.btnJoinNowVisual.setOnClickListener(clickListener);
    }

    private void bindBadge(@NonNull VH holder, Activity activity) {
        boolean registrationOpen = hasText(activity != null ? activity.getRegistrationDeadline() : null);
        int backgroundRes = registrationOpen ? R.color.detail_status_upcoming_bg : R.color.detail_status_neutral_bg;
        int textRes = registrationOpen ? R.color.detail_status_upcoming_text : R.color.detail_status_neutral_text;
        int labelRes = registrationOpen ? R.string.home_upcoming_badge_open : R.string.home_upcoming_badge_upcoming;

        holder.tvUpcomingBadge.setText(labelRes);
        holder.tvUpcomingBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), textRes));
        holder.tvUpcomingBadge.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), backgroundRes)
        ));
    }

    private String formatSchedule(String startValue, String endValue) {
        LocalDateTime start = parseDateTime(startValue);
        LocalDateTime end = parseDateTime(endValue);
        if (start != null) {
            String date = start.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()));
            String startTime = start.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()));
            if (end != null) {
                if (start.toLocalDate().equals(end.toLocalDate())) {
                    return date + " | " + startTime + " - "
                            + end.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()));
                }
                return date + " - " + end.format(DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault()));
            }
            return date + " | " + startTime;
        }
        if (hasText(startValue) && hasText(endValue)) {
            return startValue + " - " + endValue;
        }
        return hasText(startValue) ? startValue : "";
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

    private LocalDateTime parseDateTime(String isoDateTime) {
        if (!hasText(isoDateTime)) {
            return null;
        }
        try {
            return LocalDateTime.parse(isoDateTime);
        } catch (Exception ignored) {
        }
        try {
            return LocalDate.parse(isoDateTime.substring(0, 10)).atStartOfDay();
        } catch (Exception ignored) {
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    @Override
    public int getItemCount() {
        return Math.min(items.size(), 4);
    }
}

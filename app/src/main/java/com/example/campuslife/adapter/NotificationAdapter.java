package com.example.campuslife.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.AppNotification;
import com.google.android.material.card.MaterialCardView;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private final List<AppNotification> list;
    private final OnNotificationClick listener;

    public interface OnNotificationClick {
        void onClick(AppNotification noti);
    }

    public NotificationAdapter(List<AppNotification> list, OnNotificationClick listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public NotificationAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationAdapter.ViewHolder h, int pos) {
        AppNotification notification = list.get(pos);
        NotificationVisual visual = resolveVisual(notification);
        String sectionLabel = getSectionLabel(notification.getCreatedAt());
        boolean showSection = pos == 0
                || !sectionLabel.equals(getSectionLabel(list.get(pos - 1).getCreatedAt()));
        boolean unread = notification.isUnread();
        Context context = h.itemView.getContext();

        h.txtSectionLabel.setVisibility(showSection ? View.VISIBLE : View.GONE);
        h.txtSectionLabel.setText(sectionLabel);

        h.txtType.setText(formatTypeLabel(notification.getType()));
        h.txtType.setBackgroundResource(visual.badgeBackgroundRes);
        h.txtType.setTextColor(getColor(context, visual.badgeTextColorRes));

        h.txtTitle.setText(resolveTitle(notification));
        bindMessage(h.txtContent, notification.getContent());
        h.txtDate.setText(formatTime(notification.getCreatedAt()));

        h.imgTypeIcon.setImageResource(visual.iconRes);
        h.imgTypeIcon.setColorFilter(getColor(context, visual.iconTintRes));

        if (unread) {
            h.cardNotification.setCardBackgroundColor(getColor(context, R.color.feed_meta_bg));
            h.cardNotification.setStrokeColor(getColor(context, R.color.feed_accent_soft));
            h.viewAccent.setVisibility(View.VISIBLE);
            h.txtReadState.setText("New");
            h.txtReadState.setBackgroundResource(R.drawable.bg_feed_category_chip);
            h.txtReadState.setTextColor(getColor(context, R.color.feed_accent));
        } else {
            h.cardNotification.setCardBackgroundColor(getColor(context, R.color.feed_card_bg));
            h.cardNotification.setStrokeColor(getColor(context, R.color.feed_card_stroke));
            h.viewAccent.setVisibility(View.GONE);
            h.txtReadState.setText("Read");
            h.txtReadState.setBackgroundResource(R.drawable.bg_detail_status_neutral);
            h.txtReadState.setTextColor(getColor(context, R.color.detail_status_neutral_text));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(notification);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtSectionLabel;
        TextView txtType;
        TextView txtReadState;
        TextView txtTitle;
        TextView txtContent;
        TextView txtDate;
        ImageView imgTypeIcon;
        View viewAccent;
        MaterialCardView cardNotification;

        ViewHolder(@NonNull View v) {
            super(v);
            txtSectionLabel = v.findViewById(R.id.txtSectionLabel);
            txtType = v.findViewById(R.id.txtType);
            txtReadState = v.findViewById(R.id.txtReadState);
            txtTitle = v.findViewById(R.id.txtTitle);
            txtContent = v.findViewById(R.id.txtMessage);
            txtDate = v.findViewById(R.id.txtDate);
            imgTypeIcon = v.findViewById(R.id.imgTypeIcon);
            viewAccent = v.findViewById(R.id.viewAccent);
            cardNotification = v.findViewById(R.id.cardNotification);
        }
    }

    private void bindMessage(TextView textView, String message) {
        if (message == null || message.trim().isEmpty()) {
            textView.setVisibility(View.GONE);
            return;
        }
        textView.setVisibility(View.VISIBLE);
        textView.setText(message.trim());
    }

    private String resolveTitle(AppNotification notification) {
        String title = notification.getTitle();
        if (title != null && !title.trim().isEmpty()) {
            return title.trim();
        }
        return formatTypeLabel(notification.getType());
    }

    private String formatTypeLabel(String rawType) {
        if (rawType == null || rawType.trim().isEmpty()) {
            return "Notification";
        }

        String normalized = rawType.trim().replace('_', ' ').toLowerCase(Locale.ENGLISH);
        String[] parts = normalized.split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (builder.length() > 0) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.toString();
    }

    private String formatTime(String iso) {
        LocalDateTime time = parseDateTime(iso);
        if (time == null) return iso;

        LocalDateTime now = LocalDateTime.now();
        if (time.isAfter(now)) {
            return time.format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH));
        }

        long minutes = ChronoUnit.MINUTES.between(time, now);
        long hours = ChronoUnit.HOURS.between(time, now);
        long days = ChronoUnit.DAYS.between(time.toLocalDate(), now.toLocalDate());

        if (minutes <= 1) return "Just now";
        if (minutes < 60) return minutes + " min ago";
        if (days == 0) return hours + " h ago";
        if (days == 1) return "Yesterday";
        if (days < 7) return days + " days ago";

        return time.format(DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH));
    }

    private String getSectionLabel(String iso) {
        LocalDateTime time = parseDateTime(iso);
        if (time == null) return "Earlier";

        LocalDate today = LocalDate.now();
        LocalDate date = time.toLocalDate();
        if (date.isEqual(today)) return "Today";
        if (date.isEqual(today.minusDays(1))) return "Yesterday";
        return "Earlier";
    }

    private LocalDateTime parseDateTime(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }

        try {
            return LocalDateTime.parse(raw);
        } catch (DateTimeParseException ignored) {
        }

        try {
            return OffsetDateTime.parse(raw).toLocalDateTime();
        } catch (DateTimeParseException ignored) {
        }

        try {
            return LocalDateTime.ofInstant(Instant.parse(raw), ZoneId.systemDefault());
        } catch (DateTimeParseException ignored) {
        }

        return null;
    }

    private NotificationVisual resolveVisual(AppNotification notification) {
        String combined = (
                safe(notification.getType()) + " "
                        + safe(notification.getTitle()) + " "
                        + safe(notification.getContent())
        ).toLowerCase(Locale.ENGLISH);

        boolean success = containsAny(combined, "approved", "confirmed", "accepted", "success");
        boolean failure = containsAny(combined, "rejected", "denied", "declined", "failed", "cancelled");
        boolean warning = containsAny(combined, "upcoming", "reminder", "pending", "deadline");
        boolean score = containsAny(combined, "score", "grade");
        boolean ticket = combined.contains("ticket");
        boolean registration = combined.contains("registration");
        boolean task = containsAny(combined, "task", "report");

        int iconRes = R.drawable.ic_notify;
        if (score) {
            iconRes = R.drawable.ic_score;
        } else if (ticket) {
            iconRes = R.drawable.ic_ticket;
        } else if (registration) {
            iconRes = failure ? R.drawable.ic_fail : success ? R.drawable.ic_done : R.drawable.ic_pending;
        } else if (task) {
            iconRes = R.drawable.ic_tasks;
        } else if (containsAny(combined, "event", "activity")) {
            iconRes = R.drawable.ic_calendar;
        }

        if (failure) {
            return new NotificationVisual(
                    iconRes,
                    R.drawable.bg_badge_pending_soft,
                    R.color.error,
                    R.color.error
            );
        }

        if (success) {
            return new NotificationVisual(
                    iconRes,
                    R.drawable.bg_badge_accepted_soft,
                    R.color.detail_status_open_text,
                    R.color.detail_status_open_text
            );
        }

        if (warning) {
            return new NotificationVisual(
                    iconRes,
                    R.drawable.bg_badge_orange,
                    R.color.detail_remaining_chip_text,
                    R.color.detail_remaining_chip_text
            );
        }

        return new NotificationVisual(
                iconRes,
                R.drawable.bg_feed_category_chip,
                score ? R.color.feed_accent : R.color.feed_category_text,
                score ? R.color.feed_accent : R.color.feed_action_icon
        );
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) return true;
        }
        return false;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private int getColor(Context context, int colorRes) {
        return ContextCompat.getColor(context, colorRes);
    }

    private static class NotificationVisual {
        final int iconRes;
        final int badgeBackgroundRes;
        final int badgeTextColorRes;
        final int iconTintRes;

        NotificationVisual(int iconRes, int badgeBackgroundRes, int badgeTextColorRes, int iconTintRes) {
            this.iconRes = iconRes;
            this.badgeBackgroundRes = badgeBackgroundRes;
            this.badgeTextColorRes = badgeTextColorRes;
            this.iconTintRes = iconTintRes;
        }
    }
}

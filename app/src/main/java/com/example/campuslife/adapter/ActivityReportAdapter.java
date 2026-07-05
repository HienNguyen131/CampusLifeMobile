package com.example.campuslife.adapter;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.SubmitReportActivity;
import com.example.campuslife.entity.ActivityReportRespone;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ActivityReportAdapter extends RecyclerView.Adapter<ActivityReportAdapter.VH> {

    private final List<ActivityReportRespone> items = new ArrayList<>();

    public void submit(List<ActivityReportRespone> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvActivityName;
        TextView tvDate;
        TextView tvDateLabel;
        TextView tvDeadlineAux;
        TextView tvStatus;
        TextView tvMeta;
        TextView tvDueState;
        MaterialButton btnOpenTask;
        MaterialCardView cardTask;

        VH(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvActivityName = itemView.findViewById(R.id.tvActivityName);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvDateLabel = itemView.findViewById(R.id.tvDateLabel);
            tvDeadlineAux = itemView.findViewById(R.id.tvDeadlineAux);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvMeta = itemView.findViewById(R.id.tvMeta);
            tvDueState = itemView.findViewById(R.id.tvDueState);
            btnOpenTask = itemView.findViewById(R.id.btnOpenTask);
            cardTask = itemView.findViewById(R.id.cardTask);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_activity_report, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ActivityReportRespone item = items.get(position);
        Context context = holder.itemView.getContext();

        if (item != null && item.getTask() != null) {
            String title = item.getTask().getName() != null
                    ? item.getTask().getName()
                    : context.getString(R.string.report_task_untitled);
            String deadline = item.getDeadline();
            String submittedAt = item.getSubmittedAt();

            holder.tvTitle.setText(title);
            holder.tvActivityName.setText(formatActivityName(context, item.getActivityName()));
            holder.tvDateLabel.setText(hasText(submittedAt)
                    ? R.string.report_task_submitted_label
                    : R.string.report_task_due_label);
            holder.tvDate.setText(hasText(submittedAt)
                    ? formatDateTime(context, submittedAt)
                    : formatDateTime(context, deadline));
            if (hasText(submittedAt) && hasText(deadline)) {
                holder.tvDeadlineAux.setText(
                        context.getString(R.string.report_task_deadline_secondary, formatDateTime(context, deadline))
                );
                holder.tvDeadlineAux.setVisibility(View.VISIBLE);
            } else {
                holder.tvDeadlineAux.setVisibility(View.GONE);
            }

            StatusVisual statusVisual = resolveStatus(context, item);
            DueVisual dueVisual = resolveDue(context, deadline, statusVisual.completed);

            holder.tvStatus.setText(statusVisual.label);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, statusVisual.textColorRes));
            holder.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(context, statusVisual.backgroundColorRes)
            ));

            holder.tvDueState.setText(dueVisual.label);
            holder.tvDueState.setTextColor(ContextCompat.getColor(context, dueVisual.textColorRes));
            holder.tvDueState.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(context, dueVisual.backgroundColorRes)
            ));

            holder.tvMeta.setText(statusVisual.supportingText);
            holder.cardTask.setStrokeColor(ContextCompat.getColor(context, dueVisual.strokeColorRes));

            View.OnClickListener openTask = view -> {
                Intent intent = new Intent(view.getContext(), SubmitReportActivity.class);
                intent.putExtra("task_id", item.getTask().getId());
                intent.putExtra("task_name", item.getTask().getName());
                intent.putExtra("task_description", item.getDescription());
                intent.putExtra("task_deadline", item.getDeadline());
                intent.putExtra("activity_name", item.getActivityName());
                view.getContext().startActivity(intent);
            };

            holder.itemView.setOnClickListener(openTask);
            holder.btnOpenTask.setOnClickListener(openTask);
            return;
        }

        holder.tvTitle.setText(R.string.report_task_no_data);
        holder.tvActivityName.setText(formatActivityName(context, null));
        holder.tvDateLabel.setText(R.string.report_task_due_label);
        holder.tvDate.setText(R.string.report_task_due_none);
        holder.tvDeadlineAux.setVisibility(View.GONE);
        holder.tvStatus.setText(R.string.report_task_status_unknown);
        holder.tvMeta.setText(R.string.report_task_no_info);
        holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.detail_status_neutral_text));
        holder.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.detail_status_neutral_bg)
        ));
        holder.tvDueState.setText(R.string.home_item_schedule_updating);
        holder.tvDueState.setTextColor(ContextCompat.getColor(context, R.color.feed_category_text));
        holder.tvDueState.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.feed_category_bg)
        ));
        holder.cardTask.setStrokeColor(ContextCompat.getColor(context, R.color.feed_card_stroke));
        holder.itemView.setOnClickListener(null);
        holder.btnOpenTask.setOnClickListener(null);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private StatusVisual resolveStatus(Context context, ActivityReportRespone item) {
        if (hasSubmitted(item)) {
            return new StatusVisual(
                    context.getString(R.string.report_task_status_submitted),
                    context.getString(R.string.report_task_support_submitted),
                    R.color.detail_status_open_bg,
                    R.color.detail_status_open_text,
                    true
            );
        }

        String normalized = normalizeStatus(item == null ? null : item.getStatus());

        switch (normalized) {
            case "COMPLETED":
            case "GRADED":
            case "REVIEWED":
                return new StatusVisual(
                        context.getString(R.string.report_task_status_completed),
                        context.getString(R.string.report_task_support_completed),
                        R.color.detail_status_open_bg,
                        R.color.detail_status_open_text,
                        true
                );
            case "ACCEPTED":
            case "IN_PROGRESS":
                return new StatusVisual(
                        context.getString(R.string.report_task_status_in_progress),
                        context.getString(R.string.report_task_support_in_progress),
                        R.color.detail_status_upcoming_bg,
                        R.color.detail_status_upcoming_text,
                        false
                );
            case "CANCELLED":
            case "CANCELED":
                return new StatusVisual(
                        context.getString(R.string.report_task_status_canceled),
                        context.getString(R.string.report_task_support_canceled),
                        R.color.detail_status_closed_bg,
                        R.color.detail_status_closed_text,
                        false
                );
            case "OVERDUE":
                return new StatusVisual(
                        context.getString(R.string.report_task_status_overdue),
                        context.getString(R.string.report_task_support_overdue),
                        R.color.detail_status_closed_bg,
                        R.color.detail_status_closed_text,
                        false
                );
            case "PENDING":
            default:
                return new StatusVisual(
                        context.getString(R.string.report_task_status_pending),
                        context.getString(R.string.report_task_support_pending),
                        R.color.detail_status_neutral_bg,
                        R.color.detail_status_neutral_text,
                        false
                );
        }
    }

    private DueVisual resolveDue(Context context, String deadlineRaw, boolean completed) {
        if (deadlineRaw == null || deadlineRaw.trim().isEmpty()) {
            return new DueVisual(
                    context.getString(R.string.report_task_due_none),
                    R.color.feed_category_bg,
                    R.color.feed_category_text,
                    R.color.feed_card_stroke
            );
        }

        LocalDateTime deadline = parseDateTime(deadlineRaw);
        if (deadline == null) {
            return new DueVisual(
                    context.getString(R.string.report_task_due_set),
                    R.color.feed_category_bg,
                    R.color.feed_category_text,
                    R.color.feed_card_stroke
            );
        }

        if (completed) {
            return new DueVisual(
                    context.getString(R.string.report_task_due_completed),
                    R.color.detail_status_open_bg,
                    R.color.detail_status_open_text,
                    R.color.feed_card_stroke
            );
        }

        LocalDateTime now = LocalDateTime.now();
        long days = ChronoUnit.DAYS.between(now.toLocalDate(), deadline.toLocalDate());

        if (deadline.isBefore(now)) {
            return new DueVisual(
                    context.getString(R.string.report_task_status_overdue),
                    R.color.detail_status_closed_bg,
                    R.color.detail_status_closed_text,
                    R.color.detail_status_closed_bg
            );
        }
        if (days == 0) {
            return new DueVisual(
                    context.getString(R.string.report_task_due_today),
                    R.color.detail_remaining_chip_bg,
                    R.color.detail_remaining_chip_text,
                    R.color.detail_remaining_chip_bg
            );
        }
        if (days == 1) {
            return new DueVisual(
                    context.getString(R.string.report_task_due_tomorrow),
                    R.color.detail_remaining_chip_bg,
                    R.color.detail_remaining_chip_text,
                    R.color.detail_remaining_chip_bg
            );
        }

        return new DueVisual(
                context.getString(R.string.report_task_due_in_days, days),
                R.color.feed_category_bg,
                R.color.feed_category_text,
                R.color.feed_card_stroke
        );
    }

    private String formatDeadline(Context context, String raw) {
        LocalDateTime dateTime = parseDateTime(raw);
        if (dateTime == null) {
            return raw == null || raw.trim().isEmpty()
                    ? context.getString(R.string.report_task_due_none)
                    : raw;
        }
        return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy, HH:mm", new Locale("vi", "VN")));
    }

    private String formatDateTime(Context context, String raw) {
        return formatDeadline(context, raw);
    }

    private String formatActivityName(Context context, String activityName) {
        String value = hasText(activityName)
                ? activityName.trim()
                : context.getString(R.string.report_task_activity_fallback);
        return context.getString(R.string.report_task_activity_name, value);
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

        return null;
    }

    private String normalizeStatus(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean hasSubmitted(ActivityReportRespone item) {
        return item != null && hasText(item.getSubmittedAt());
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static class StatusVisual {
        final String label;
        final String supportingText;
        final int backgroundColorRes;
        final int textColorRes;
        final boolean completed;

        StatusVisual(String label, String supportingText, int backgroundColorRes, int textColorRes, boolean completed) {
            this.label = label;
            this.supportingText = supportingText;
            this.backgroundColorRes = backgroundColorRes;
            this.textColorRes = textColorRes;
            this.completed = completed;
        }
    }

    private static class DueVisual {
        final String label;
        final int backgroundColorRes;
        final int textColorRes;
        final int strokeColorRes;

        DueVisual(String label, int backgroundColorRes, int textColorRes, int strokeColorRes) {
            this.label = label;
            this.backgroundColorRes = backgroundColorRes;
            this.textColorRes = textColorRes;
            this.strokeColorRes = strokeColorRes;
        }
    }
}

package com.example.campuslife.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.entity.PostEventReportItem;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PostEventReportAdapter extends RecyclerView.Adapter<PostEventReportAdapter.VH> {

    public interface Listener {
        void onClick(PostEventReportItem item);
    }

    private final List<PostEventReportItem> items = new ArrayList<>();
    private final Listener listener;

    public PostEventReportAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<PostEventReportItem> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post_event_report, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        PostEventReportItem item = items.get(position);
        holder.tvName.setText(safe(item.getName(), "Báo cáo chưa có tiêu đề"));
        bindTime(holder, item);
        bindStatus(holder.chipStatus, item.getStatus());
        bindReportMeta(holder, item);
        bindGradeResult(holder, item);
        bindClicks(holder, item);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvTimeLabel;
        TextView tvDeadline;
        TextView tvDeadlineSecondary;
        TextView tvReportMeta;
        TextView tvGradeResult;
        TextView tvGradeFeedback;
        TextView tvGradedAt;
        Chip chipStatus;
        MaterialButton btnOpenReport;
        MaterialCardView cardGradeResult;

        VH(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvReportName);
            tvTimeLabel = itemView.findViewById(R.id.tvReportTimeLabel);
            tvDeadline = itemView.findViewById(R.id.tvReportDeadline);
            tvDeadlineSecondary = itemView.findViewById(R.id.tvReportDeadlineSecondary);
            tvReportMeta = itemView.findViewById(R.id.tvReportMeta);
            tvGradeResult = itemView.findViewById(R.id.tvGradeResult);
            tvGradeFeedback = itemView.findViewById(R.id.tvGradeFeedback);
            tvGradedAt = itemView.findViewById(R.id.tvGradedAt);
            chipStatus = itemView.findViewById(R.id.chipStatus);
            btnOpenReport = itemView.findViewById(R.id.btnOpenReport);
            cardGradeResult = itemView.findViewById(R.id.cardGradeResult);
        }
    }

    private void bindClicks(VH holder, PostEventReportItem item) {
        View.OnClickListener clickListener = v -> {
            if (listener != null) {
                listener.onClick(item);
            }
        };
        holder.itemView.setOnClickListener(clickListener);
        holder.btnOpenReport.setOnClickListener(clickListener);
    }

    private void bindTime(VH holder, PostEventReportItem item) {
        String status = normalizedStatus(item.getStatus());
        if (hasText(item.getSubmittedAt())) {
            holder.tvTimeLabel.setText("Đã nộp lúc");
            holder.tvDeadline.setText(formatDateTime(item.getSubmittedAt(), "Chưa có thời gian nộp"));
            holder.tvDeadline.setTextColor(color(holder.tvDeadline, R.color.feed_meta_text));
            if (hasText(item.getDeadline())) {
                holder.tvDeadlineSecondary.setText(holder.itemView.getContext().getString(
                        R.string.report_task_deadline_secondary,
                        formatDateTime(item.getDeadline(), "Chưa có hạn nộp")
                ));
                holder.tvDeadlineSecondary.setVisibility(View.VISIBLE);
            } else {
                holder.tvDeadlineSecondary.setVisibility(View.GONE);
            }
            return;
        }

        holder.tvTimeLabel.setText("Hạn nộp");
        holder.tvDeadline.setText(formatDeadline(item.getDeadline()));
        holder.tvDeadlineSecondary.setVisibility(View.GONE);
        if (PostEventReportItem.STATUS_OVERDUE.equals(status)) {
            holder.tvDeadline.setTextColor(color(holder.tvDeadline, R.color.detail_status_closed_text));
        } else if (isDueSoon(item.getDeadline())) {
            holder.tvDeadline.setTextColor(color(holder.tvDeadline, R.color.detail_status_pending_text));
        } else {
            holder.tvDeadline.setTextColor(color(holder.tvDeadline, R.color.feed_meta_text));
        }
    }

    private void bindReportMeta(VH holder, PostEventReportItem item) {
        if (item.isGraded()) {
            holder.tvReportMeta.setText("Đã có nhận xét và kết quả để bạn xem lại.");
            return;
        }
        if (hasText(item.getSubmittedAt())) {
            holder.tvReportMeta.setText("Bài nộp của bạn đã được ghi nhận và đang chờ chấm.");
            return;
        }

        String status = normalizedStatus(item.getStatus());
        switch (status) {
            case PostEventReportItem.STATUS_OVERDUE:
                holder.tvReportMeta.setText("Báo cáo đã quá hạn và cần được ưu tiên xử lý trước.");
                break;
            case PostEventReportItem.STATUS_IN_PROGRESS:
                holder.tvReportMeta.setText("Báo cáo đang được thực hiện, bạn có thể tiếp tục hoàn thiện.");
                break;
            case PostEventReportItem.STATUS_ASSIGNED:
                holder.tvReportMeta.setText("Báo cáo đã được giao và sẵn sàng để bạn bắt đầu.");
                break;
            default:
                holder.tvReportMeta.setText("Đang chờ bạn nộp báo cáo cảm nhận.");
                break;
        }
    }

    private void bindGradeResult(VH holder, PostEventReportItem item) {
        if (!item.isGraded()) {
            holder.cardGradeResult.setVisibility(View.GONE);
            return;
        }

        holder.cardGradeResult.setVisibility(View.VISIBLE);

        String result = safe(item.getResult(), item.getPassed() == null
                ? "Đã chấm"
                : item.getPassed() ? "Đạt" : "Chưa đạt");
        holder.tvGradeResult.setText("Kết quả: " + result + formatScore(item.getScore()));

        boolean passed = item.getPassed() == null
                ? !"NOT PASSED".equalsIgnoreCase(result) && !"FAILED".equalsIgnoreCase(result)
                : item.getPassed();
        holder.tvGradeResult.setTextColor(color(
                holder.tvGradeResult,
                passed ? R.color.detail_status_open_text : R.color.detail_status_closed_text
        ));

        if (hasText(item.getFeedback())) {
            holder.tvGradeFeedback.setVisibility(View.VISIBLE);
            holder.tvGradeFeedback.setText("Nhận xét: " + item.getFeedback().trim());
        } else {
            holder.tvGradeFeedback.setVisibility(View.GONE);
        }

        if (hasText(item.getGradedAt())) {
            holder.tvGradedAt.setVisibility(View.VISIBLE);
            holder.tvGradedAt.setText("Chấm lúc " + formatDateTime(item.getGradedAt(), item.getGradedAt()));
        } else {
            holder.tvGradedAt.setVisibility(View.GONE);
        }
    }

    private void bindStatus(Chip chip, String status) {
        String value = normalizedStatus(status);
        switch (value) {
            case "GRADED":
            case "REVIEWED":
                applyChipStyle(chip, "Đã chấm", R.color.detail_status_reviewed_bg, R.color.detail_status_reviewed_text);
                break;
            case PostEventReportItem.STATUS_COMPLETED:
                applyChipStyle(chip, "Hoàn thành", R.color.detail_status_open_bg, R.color.detail_status_open_text);
                break;
            case PostEventReportItem.STATUS_OVERDUE:
                applyChipStyle(chip, "Quá hạn", R.color.detail_status_closed_bg, R.color.detail_status_closed_text);
                break;
            case PostEventReportItem.STATUS_IN_PROGRESS:
                applyChipStyle(chip, "Đang làm", R.color.detail_status_pending_bg, R.color.detail_status_pending_text);
                break;
            case PostEventReportItem.STATUS_ASSIGNED:
                applyChipStyle(chip, "Đã giao", R.color.detail_status_neutral_bg, R.color.detail_status_neutral_text);
                break;
            default:
                applyChipStyle(chip, "Đang chờ", R.color.detail_status_pending_bg, R.color.detail_status_pending_text);
                break;
        }
    }

    private void applyChipStyle(Chip chip, String text, @ColorRes int backgroundColor, @ColorRes int textColor) {
        chip.setText(text);
        chip.setTextColor(color(chip, textColor));
        chip.setChipBackgroundColor(ColorStateList.valueOf(color(chip, backgroundColor)));
    }

    private int color(View view, @ColorRes int colorRes) {
        return ContextCompat.getColor(view.getContext(), colorRes);
    }

    private String formatDeadline(String value) {
        if (!hasText(value)) {
            return "Chưa có hạn nộp";
        }

        LocalDate date = parseDate(value);
        if (date != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
            if (days < 0) {
                return "Đã quá hạn";
            }
            if (days == 0) {
                return "Hạn hôm nay";
            }
        }

        return formatDateTime(value, "Chưa có hạn nộp");
    }

    private boolean isDueSoon(String value) {
        LocalDate date = parseDate(value);
        if (date == null) {
            return false;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
        return days >= 0 && days <= 2;
    }

    private String formatDateTime(String value, String fallback) {
        if (!hasText(value)) {
            return fallback;
        }
        try {
            return LocalDateTime.parse(value.trim())
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm", Locale.getDefault()));
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(value.trim())
                    .toLocalDateTime()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm", Locale.getDefault()));
        } catch (Exception ignored) {
        }
        LocalDate date = parseDate(value);
        if (date != null) {
            return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()));
        }
        return value;
    }

    private LocalDate parseDate(String value) {
        if (!hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        try {
            return LocalDateTime.parse(trimmed).toLocalDate();
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(trimmed).toLocalDate();
        } catch (Exception ignored) {
        }
        try {
            if (trimmed.length() >= 10) {
                return LocalDate.parse(trimmed.substring(0, 10));
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String normalizedStatus(String status) {
        return status == null ? PostEventReportItem.STATUS_PENDING : status.trim().toUpperCase(Locale.ROOT);
    }

    private String safe(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String formatScore(Double score) {
        if (score == null) {
            return "";
        }
        if (score == Math.rint(score)) {
            return " - " + score.intValue() + " điểm";
        }
        return " - " + score + " điểm";
    }
}

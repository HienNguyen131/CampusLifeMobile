package com.example.campuslife.adapter;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.SeriesDetailActivity;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.ActivitySeries;
import com.example.campuslife.entity.SeriesProgress;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SeriesAdapter extends RecyclerView.Adapter<SeriesAdapter.SeriesViewHolder> {

    private final List<ActivitySeries> series = new ArrayList<>();
    private final Map<Long, SeriesProgress> progressCache = new HashMap<>();
    private final Set<Long> loadingProgressIds = new HashSet<>();

    @NonNull
    @Override
    public SeriesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_series, parent, false);
        return new SeriesViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SeriesViewHolder holder, int position) {
        ActivitySeries item = series.get(position);
        Context context = holder.itemView.getContext();
        MilestoneSummary milestoneSummary = parseMilestones(item.getMilestonePoints());

        holder.txtNameEvent.setText(safe(item.getName()));
        bindDescription(holder, item.getDescription());
        bindStatus(holder, item, context);
        bindMeta(holder, item, context);
        bindInfoLines(holder, item, context);
        bindProgress(holder, item, milestoneSummary, context);
        bindMilestones(holder, milestoneSummary, context);
        holder.btnJoin.setText(R.string.home_series_explore);
        holder.btnSeriesTag.setText(R.string.home_series_tag);

        int strokeColor = Boolean.TRUE.equals(item.getRequiresApproval())
                ? R.color.feed_accent_soft
                : R.color.feed_card_stroke;
        holder.cardSeries.setStrokeColor(ContextCompat.getColor(context, strokeColor));

        View.OnClickListener clickListener = view -> {
            Intent intent = new Intent(view.getContext(), SeriesDetailActivity.class);
            intent.putExtra("series_id", item.getId());
            view.getContext().startActivity(intent);
        };
        holder.itemView.setOnClickListener(clickListener);
        holder.btnJoin.setOnClickListener(clickListener);

        loadProgressIfNeeded(context, item);
    }

    @Override
    public int getItemCount() {
        return Math.min(series.size(), 5);
    }

    public void submit(List<ActivitySeries> data) {
        series.clear();
        progressCache.clear();
        loadingProgressIds.clear();
        if (data != null) {
            series.addAll(data);
        }
        notifyDataSetChanged();
    }

    private void bindDescription(SeriesViewHolder holder, String description) {
        if (!hasText(description)) {
            holder.tvDescription.setVisibility(View.GONE);
            return;
        }
        holder.tvDescription.setVisibility(View.VISIBLE);
        holder.tvDescription.setText(description.trim());
    }

    private void bindStatus(SeriesViewHolder holder, ActivitySeries item, Context context) {
        StatusVisual visual = resolveStatus(item, context);
        holder.tvSeriesStatus.setText(visual.label);
        holder.tvSeriesStatus.setTextColor(ContextCompat.getColor(context, visual.textColorRes));
        holder.tvSeriesStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, visual.backgroundColorRes)
        ));
    }

    private void bindMeta(SeriesViewHolder holder, ActivitySeries item, Context context) {
        String scoreType = resolveScoreType(context, item.getScoreType());
        String secondaryMeta = Boolean.TRUE.equals(item.getRequiresApproval())
                ? context.getString(R.string.home_series_approval_required)
                : "";

        boolean hasScoreType = hasText(scoreType);
        boolean hasSecondaryMeta = hasText(secondaryMeta);

        if (!hasScoreType && !hasSecondaryMeta) {
            holder.layoutSeriesMeta.setVisibility(View.GONE);
            return;
        }

        holder.layoutSeriesMeta.setVisibility(View.VISIBLE);

        if (hasScoreType) {
            holder.flagSeriesType.setVisibility(View.VISIBLE);
            holder.flagSeriesType.setText(scoreType);
        } else {
            holder.flagSeriesType.setVisibility(View.GONE);
        }

        if (hasSecondaryMeta) {
            holder.flagSeriesMeta.setVisibility(View.VISIBLE);
            holder.flagSeriesMeta.setText(secondaryMeta);
        } else {
            holder.flagSeriesMeta.setVisibility(View.GONE);
        }
    }

    private void bindInfoLines(SeriesViewHolder holder, ActivitySeries item, Context context) {
        holder.tvSeriesCount.setText(item.getTotalActivities() != null
                ? context.getString(R.string.home_series_total_activities, item.getTotalActivities())
                : context.getString(R.string.home_series_metric_unknown));

        holder.tvRegistrationStart.setText(context.getString(
                R.string.home_series_registration_start,
                formatDateTime(item.getRegistrationStartDate(), context)
        ));
        holder.tvRegistrationDeadline.setText(context.getString(
                R.string.home_series_registration_deadline,
                formatDateTime(item.getRegistrationDeadline(), context)
        ));

        holder.tvApprovalState.setVisibility(Boolean.TRUE.equals(item.getRequiresApproval())
                ? View.VISIBLE
                : View.GONE);
    }

    private void bindProgress(
            SeriesViewHolder holder,
            ActivitySeries item,
            MilestoneSummary milestoneSummary,
            Context context
    ) {
        ProgressState progressState = resolveProgressState(item, milestoneSummary);

        holder.tvSeriesProgressFraction.setText(context.getString(
                R.string.home_series_progress_fraction,
                progressState.completedSteps,
                Math.max(progressState.totalSteps, 0)
        ));
        holder.tvSeriesProgressValue.setText(context.getString(
                R.string.home_series_progress_value,
                progressState.progressPercent
        ));
        holder.progressSeries.setIndeterminate(false);
        holder.progressSeries.setMax(100);
        holder.progressSeries.setProgressCompat(progressState.progressPercent, false);
    }

    private void bindMilestones(SeriesViewHolder holder, MilestoneSummary milestoneSummary, Context context) {
        holder.layoutMilestoneChips.removeAllViews();

        if (milestoneSummary.rules.isEmpty()) {
            holder.layoutMilestoneSection.setVisibility(View.GONE);
            return;
        }

        holder.layoutMilestoneSection.setVisibility(View.VISIBLE);
        int spacing = dpToPx(context, 8);

        for (int i = 0; i < milestoneSummary.rules.size(); i++) {
            MilestoneRule rule = milestoneSummary.rules.get(i);
            TextView chip = new TextView(context);
            chip.setText(context.getString(
                    R.string.home_series_milestone_chip,
                    rule.requiredActivities,
                    rule.points
            ));
            chip.setTextColor(ContextCompat.getColor(context, R.color.feed_title_text));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setPadding(dpToPx(context, 12), dpToPx(context, 8), dpToPx(context, 12), dpToPx(context, 8));
            chip.setBackgroundResource(R.drawable.bg_feed_detail_assist_chip);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            if (i < milestoneSummary.rules.size() - 1) {
                params.setMarginEnd(spacing);
            }
            chip.setLayoutParams(params);
            holder.layoutMilestoneChips.addView(chip);
        }
    }

    private StatusVisual resolveStatus(ActivitySeries item, Context context) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime registrationStart = parseDateTime(item.getRegistrationStartDate());
        LocalDateTime registrationDeadline = parseDateTime(item.getRegistrationDeadline());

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
                    context.getString(R.string.home_item_status_open),
                    R.color.detail_status_open_bg,
                    R.color.detail_status_open_text
            );
        }
        return new StatusVisual(
                context.getString(R.string.home_item_status_seasonal),
                R.color.detail_status_neutral_bg,
                R.color.detail_status_neutral_text
        );
    }

    private String resolveScoreType(Context context, String rawValue) {
        if (!hasText(rawValue)) {
            return "";
        }
        String value = rawValue.trim().toUpperCase(Locale.ROOT);
        switch (value) {
            case "REN_LUYEN":
                return context.getString(R.string.home_series_type_training);
            case "CONG_TAC_XA_HOI":
                return context.getString(R.string.home_series_type_social);
            case "CHUYEN_DE":
                return context.getString(R.string.home_series_type_business);
            default:
                return humanize(value);
        }
    }

    private int resolveProgressTotal(ActivitySeries item, MilestoneSummary milestoneSummary) {
        if (item.getTotalActivities() != null && item.getTotalActivities() > 0) {
            return item.getTotalActivities();
        }
        return milestoneSummary.rules.size();
    }

    private ProgressState resolveProgressState(ActivitySeries item, MilestoneSummary milestoneSummary) {
        SeriesProgress progress = item.getId() != null ? progressCache.get(item.getId()) : null;
        int totalSteps = progress != null && progress.getTotalActivities() != null && progress.getTotalActivities() > 0
                ? progress.getTotalActivities()
                : resolveProgressTotal(item, milestoneSummary);
        int completedSteps = progress != null && progress.getCompletedCount() != null
                ? Math.min(progress.getCompletedCount(), Math.max(totalSteps, 0))
                : 0;
        int progressPercent = totalSteps > 0
                ? Math.min(100, Math.round((completedSteps * 100f) / totalSteps))
                : 0;
        return new ProgressState(completedSteps, totalSteps, progressPercent);
    }

    private void loadProgressIfNeeded(Context context, ActivitySeries item) {
        Long seriesId = item.getId();
        if (seriesId == null || progressCache.containsKey(seriesId) || loadingProgressIds.contains(seriesId)) {
            return;
        }

        loadingProgressIds.add(seriesId);
        ApiClient.series(context.getApplicationContext())
                .getMyProgress(seriesId)
                .enqueue(new Callback<ApiResponse<SeriesProgress>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<SeriesProgress>> call,
                            Response<ApiResponse<SeriesProgress>> response
                    ) {
                        loadingProgressIds.remove(seriesId);
                        if (!response.isSuccessful() || response.body() == null) {
                            return;
                        }

                        SeriesProgress body = response.body().getData();
                        if (body == null) {
                            return;
                        }

                        progressCache.put(seriesId, body);
                        int index = findSeriesIndex(seriesId);
                        if (index >= 0) {
                            notifyItemChanged(index);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<SeriesProgress>> call, Throwable t) {
                        loadingProgressIds.remove(seriesId);
                        Log.w("SERIES_ADAPTER", "Unable to load series progress for id=" + seriesId, t);
                    }
                });
    }

    private int findSeriesIndex(Long seriesId) {
        for (int i = 0; i < series.size(); i++) {
            ActivitySeries item = series.get(i);
            if (item != null && seriesId.equals(item.getId())) {
                return i;
            }
        }
        return -1;
    }

    private String formatDateTime(String rawValue, Context context) {
        LocalDateTime dateTime = parseDateTime(rawValue);
        if (dateTime == null) {
            return context.getString(R.string.home_series_metric_unknown);
        }
        return dateTime.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.getDefault()));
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

    private MilestoneSummary parseMilestones(String rawValue) {
        if (!hasText(rawValue)) {
            return MilestoneSummary.empty();
        }

        String value = rawValue.trim();
        if (!value.startsWith("{")) {
            return MilestoneSummary.empty();
        }

        try {
            JSONObject object = new JSONObject(value);
            List<MilestoneRule> rules = new ArrayList<>();
            int totalPoints = 0;
            Iterator<String> keys = object.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                int requiredActivities = parseIntSafely(key);
                int points = object.optInt(key, 0);
                totalPoints += points;
                if (requiredActivities > 0) {
                    rules.add(new MilestoneRule(requiredActivities, points));
                }
            }
            Collections.sort(rules, Comparator.comparingInt(rule -> rule.requiredActivities));
            return new MilestoneSummary(rules, totalPoints);
        } catch (Exception ignored) {
            return MilestoneSummary.empty();
        }
    }

    private int parseIntSafely(String rawValue) {
        if (!hasText(rawValue)) {
            return 0;
        }
        try {
            return Integer.parseInt(rawValue.trim());
        } catch (Exception ignored) {
            return 0;
        }
    }

    private int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    private String humanize(String rawValue) {
        String normalized = rawValue.toLowerCase(Locale.ENGLISH).replace('_', ' ');
        String[] parts = normalized.split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.toString();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    static class SeriesViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardSeries;
        final TextView txtNameEvent;
        final TextView tvSeriesStatus;
        final TextView tvDescription;
        final TextView tvSeriesCount;
        final TextView tvRegistrationStart;
        final TextView tvRegistrationDeadline;
        final TextView tvApprovalState;
        final TextView tvSeriesProgressFraction;
        final TextView tvSeriesProgressValue;
        final MaterialButton btnJoin;
        final MaterialButton btnSeriesTag;
        final MaterialButton flagSeriesType;
        final MaterialButton flagSeriesMeta;
        final LinearLayout layoutSeriesMeta;
        final LinearLayout layoutMilestoneSection;
        final LinearLayout layoutMilestoneChips;
        final LinearProgressIndicator progressSeries;

        SeriesViewHolder(@NonNull View itemView) {
            super(itemView);
            cardSeries = itemView.findViewById(R.id.cardSeries);
            txtNameEvent = itemView.findViewById(R.id.txtNameEvent);
            tvSeriesStatus = itemView.findViewById(R.id.tvSeriesStatus);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvSeriesCount = itemView.findViewById(R.id.tvSeriesCount);
            tvRegistrationStart = itemView.findViewById(R.id.tvRegistrationStart);
            tvRegistrationDeadline = itemView.findViewById(R.id.tvRegistrationDeadline);
            tvApprovalState = itemView.findViewById(R.id.tvApprovalState);
            tvSeriesProgressFraction = itemView.findViewById(R.id.tvSeriesProgressFraction);
            tvSeriesProgressValue = itemView.findViewById(R.id.tvSeriesProgressValue);
            btnJoin = itemView.findViewById(R.id.btnJoin);
            btnSeriesTag = itemView.findViewById(R.id.btnSeriesTag);
            flagSeriesType = itemView.findViewById(R.id.flagSeriesType);
            flagSeriesMeta = itemView.findViewById(R.id.flagSeriesMeta);
            layoutSeriesMeta = itemView.findViewById(R.id.layoutSeriesMeta);
            layoutMilestoneSection = itemView.findViewById(R.id.layoutMilestoneSection);
            layoutMilestoneChips = itemView.findViewById(R.id.layoutMilestoneChips);
            progressSeries = itemView.findViewById(R.id.progressSeries);
        }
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

    private static class MilestoneRule {
        final int requiredActivities;
        final int points;

        MilestoneRule(int requiredActivities, int points) {
            this.requiredActivities = requiredActivities;
            this.points = points;
        }
    }

    private static class MilestoneSummary {
        final List<MilestoneRule> rules;
        final int totalPoints;

        MilestoneSummary(List<MilestoneRule> rules, int totalPoints) {
            this.rules = rules;
            this.totalPoints = totalPoints;
        }

        static MilestoneSummary empty() {
            return new MilestoneSummary(new ArrayList<>(), 0);
        }
    }

    private static class ProgressState {
        final int completedSteps;
        final int totalSteps;
        final int progressPercent;

        ProgressState(int completedSteps, int totalSteps, int progressPercent) {
            this.completedSteps = completedSteps;
            this.totalSteps = totalSteps;
            this.progressPercent = progressPercent;
        }
    }
}

package com.example.campuslife.activity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.ActivitySeries;
import com.example.campuslife.entity.SeriesProgress;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONObject;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SeriesDetailActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView txtSeriesName;
    private TextView txtSeriesDate;
    private TextView txtSeriesDescription;
    private TextView txtSeriesCount;
    private TextView txtRegistrationStart;
    private TextView txtRegistrationDeadline;
    private TextView txtApprovalState;
    private TextView txtRewardPoints;
    private TextView txtMinimumSessions;
    private TextView txtPointsEarned;
    private TextView tvSeriesProgressFraction;
    private TextView tvSeriesProgressValue;
    private LinearLayout layoutMilestoneSection;
    private LinearLayout layoutMilestoneChips;
    private LinearLayout layoutSeriesEvents;
    private LinearProgressIndicator progressSeries;
    private long id;
    private ActivitySeries currentSeries;
    private Integer resolvedTotalActivities = 0;
    private int resolvedCompletedCount = 0;
    private boolean hasProgressData = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.series_detail);

        bindViews();
        btnBack.setOnClickListener(v -> finish());

        id = getIntent().getLongExtra("series_id", -1);
        if (id == -1) {
            Toast.makeText(this, "Thiếu series_id", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fetchDetail(id);
        fetchProgress(id);
        fetchActivities(id);
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btnBack);
        txtSeriesName = findViewById(R.id.txtSeriesName);
        txtSeriesDate = findViewById(R.id.txtSeriesDate);
        txtSeriesDescription = findViewById(R.id.txtSeriesDescription);
        txtSeriesCount = findViewById(R.id.txtSeriesCount);
        txtRegistrationStart = findViewById(R.id.txtRegistrationStart);
        txtRegistrationDeadline = findViewById(R.id.txtRegistrationDeadline);
        txtApprovalState = findViewById(R.id.txtApprovalState);
        txtRewardPoints = findViewById(R.id.txtRewardPoints);
        txtMinimumSessions = findViewById(R.id.txtMinimumSessions);
        txtPointsEarned = findViewById(R.id.txtPointsEarned);
        tvSeriesProgressFraction = findViewById(R.id.tvSeriesProgressFraction);
        tvSeriesProgressValue = findViewById(R.id.tvSeriesProgressValue);
        layoutMilestoneSection = findViewById(R.id.layoutMilestoneSection);
        layoutMilestoneChips = findViewById(R.id.layoutMilestoneChips);
        layoutSeriesEvents = findViewById(R.id.layoutSeriesEvents);
        progressSeries = findViewById(R.id.progressSeries);
    }

    private void fetchDetail(Long seriesId) {
        ApiClient.series(this)
                .detail(seriesId)
                .enqueue(new Callback<ApiResponse<ActivitySeries>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivitySeries>> call,
                            Response<ApiResponse<ActivitySeries>> response
                    ) {
                        if (!response.isSuccessful() || response.body() == null) {
                            Toast.makeText(SeriesDetailActivity.this, "HTTP " + response.code(), Toast.LENGTH_SHORT).show();
                            finish();
                            return;
                        }

                        ApiResponse<ActivitySeries> body = response.body();
                        if (body.isStatus() && body.getData() != null) {
                            currentSeries = body.getData();
                            bindSeries(currentSeries);
                            return;
                        }

                        Toast.makeText(SeriesDetailActivity.this, body.getMessage(), Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivitySeries>> call, Throwable t) {
                        Toast.makeText(SeriesDetailActivity.this, "Lỗi: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void fetchProgress(long seriesId) {
        ApiClient.series(this)
                .getMyProgress(seriesId)
                .enqueue(new Callback<ApiResponse<SeriesProgress>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<SeriesProgress>> call,
                            Response<ApiResponse<SeriesProgress>> response
                    ) {
                        if (!response.isSuccessful() || response.body() == null || response.body().getData() == null) {
                            return;
                        }
                        bindProgress(response.body().getData());
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<SeriesProgress>> call, Throwable t) {
                    }
                });
    }

    private void fetchActivities(long seriesId) {
        ApiClient.series(this)
                .getActivitySeries(seriesId)
                .enqueue(new Callback<ApiResponse<List<Activity>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<Activity>>> call,
                            Response<ApiResponse<List<Activity>>> response
                    ) {
                        if (!response.isSuccessful() || response.body() == null) {
                            return;
                        }

                        List<Activity> list = response.body().getData();
                        if (list != null) {
                            bindActivities(list);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Activity>>> call, Throwable t) {
                        Toast.makeText(SeriesDetailActivity.this, "Lỗi: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void bindSeries(ActivitySeries series) {
        txtSeriesName.setText(safe(series.getName()));
        txtSeriesDate.setText(
                fmtDateOnly(series.getRegistrationStartDate()) + " - " + fmtDateOnly(series.getRegistrationDeadline())
        );
        txtSeriesDescription.setText(safe(series.getDescription()));
        resolvedTotalActivities = series.getTotalActivities() != null ? series.getTotalActivities() : resolvedTotalActivities;
        updateSeriesCount();
        txtRegistrationStart.setText(getString(
                R.string.home_series_registration_start,
                formatDateTime(series.getRegistrationStartDate())
        ));
        txtRegistrationDeadline.setText(getString(
                R.string.home_series_registration_deadline,
                formatDateTime(series.getRegistrationDeadline())
        ));
        txtApprovalState.setVisibility(Boolean.TRUE.equals(series.getRequiresApproval()) ? View.VISIBLE : View.GONE);

        MilestoneSummary milestoneSummary = parseMilestones(series.getMilestonePoints());
        txtRewardPoints.setText(getString(
                R.string.series_detail_total_points,
                String.valueOf(milestoneSummary.totalPoints)
        ));
        txtMinimumSessions.setText(getString(
                R.string.series_detail_required_sessions,
                milestoneSummary.rules.size()
        ));
        txtPointsEarned.setText(getString(R.string.series_detail_points_earned, "0"));

        bindMilestones(this, milestoneSummary.rules);
        updateProgressUi();
    }

    private void bindProgress(SeriesProgress progress) {
        hasProgressData = true;
        resolvedCompletedCount = progress.getCompletedCount() != null ? progress.getCompletedCount() : 0;
        if (progress.getTotalActivities() != null && progress.getTotalActivities() > 0) {
            resolvedTotalActivities = progress.getTotalActivities();
        }

        updateSeriesCount();
        updateProgressUi();

        String pointsEarnedText = progress.getPointsEarned() != null
                ? stripTrailingZeros(progress.getPointsEarned())
                : "0";
        txtPointsEarned.setText(getString(R.string.series_detail_points_earned, pointsEarnedText));

        List<MilestoneRule> rules = parseMilestones(progress.getMilestonePoints());
        if (!rules.isEmpty()) {
            bindMilestones(this, rules);
        }
    }

    private void bindActivities(List<Activity> activities) {
        layoutSeriesEvents.removeAllViews();
        int activityCount = activities.size();
        if (activityCount > 0 && (resolvedTotalActivities == null || resolvedTotalActivities <= 0)) {
            resolvedTotalActivities = activityCount;
        } else if (resolvedTotalActivities != null) {
            resolvedTotalActivities = Math.max(resolvedTotalActivities, activityCount);
        }
        updateSeriesCount();
        if (!hasProgressData) {
            updateProgressUi();
        }

        for (Activity activity : activities) {
            View itemView = getLayoutInflater().inflate(R.layout.item_series_session, layoutSeriesEvents, false);
            TextView txtTitle = itemView.findViewById(R.id.txtTitle);
            TextView txtTime = itemView.findViewById(R.id.txtTime);
            TextView txtLocation = itemView.findViewById(R.id.txtLocation);

            txtTitle.setText(safe(activity.getName()));
            txtTime.setText(fmtDateOnly(activity.getStartDate()) + " - " + fmtDateOnly(activity.getEndDate()));
            txtLocation.setText(safe(activity.getLocation()));
            itemView.setOnClickListener(v -> {
                Intent intent = new Intent(SeriesDetailActivity.this, EventDetailActivity.class);
                intent.putExtra("activity_id", activity.getId());
                startActivity(intent);
            });

            layoutSeriesEvents.addView(itemView);
        }
    }

    private void updateSeriesCount() {
        if (resolvedTotalActivities != null && resolvedTotalActivities > 0) {
            txtSeriesCount.setText(getString(R.string.home_series_total_activities, resolvedTotalActivities));
        } else {
            txtSeriesCount.setText(getString(R.string.home_series_metric_unknown));
        }
    }

    private void updateProgressUi() {
        int totalActivities = resolvedTotalActivities != null ? resolvedTotalActivities : 0;
        int completedCount = Math.min(resolvedCompletedCount, Math.max(totalActivities, 0));
        int percent = totalActivities > 0
                ? Math.min(100, Math.round((completedCount * 100f) / totalActivities))
                : 0;
        tvSeriesProgressFraction.setText(getString(
                R.string.home_series_progress_fraction,
                completedCount,
                Math.max(totalActivities, 0)
        ));
        tvSeriesProgressValue.setText(getString(R.string.home_series_progress_value, percent));
        progressSeries.setIndeterminate(false);
        progressSeries.setMax(100);
        progressSeries.setProgressCompat(percent, false);
    }

    private void bindMilestones(Context context, List<MilestoneRule> rules) {
        layoutMilestoneChips.removeAllViews();
        if (rules.isEmpty()) {
            layoutMilestoneSection.setVisibility(View.GONE);
            return;
        }

        layoutMilestoneSection.setVisibility(View.VISIBLE);
        int spacing = dpToPx(context, 8);
        for (int i = 0; i < rules.size(); i++) {
            MilestoneRule rule = rules.get(i);
            TextView chip = new TextView(context);
            chip.setText(getString(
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
            if (i < rules.size() - 1) {
                params.setMarginEnd(spacing);
            }
            chip.setLayoutParams(params);
            layoutMilestoneChips.addView(chip);
        }
    }

    private MilestoneSummary parseMilestones(String json) {
        if (json == null || json.trim().isEmpty()) {
            return MilestoneSummary.empty();
        }

        try {
            JSONObject object = new JSONObject(json.trim());
            List<MilestoneRule> rules = new ArrayList<>();
            int totalPoints = 0;
            Iterator<String> keys = object.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                int requiredActivities = parseInt(key);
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

    private List<MilestoneRule> parseMilestones(Map<String, Integer> map) {
        if (map == null || map.isEmpty()) {
            return new ArrayList<>();
        }

        List<MilestoneRule> rules = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            int requiredActivities = parseInt(entry.getKey());
            int points = entry.getValue() != null ? entry.getValue() : 0;
            if (requiredActivities > 0) {
                rules.add(new MilestoneRule(requiredActivities, points));
            }
        }
        Collections.sort(rules, Comparator.comparingInt(rule -> rule.requiredActivities));
        return rules;
    }

    private int parseInt(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String formatDateTime(String rawValue) {
        LocalDateTime dateTime = parseDateTime(rawValue);
        if (dateTime == null) {
            return getString(R.string.home_series_metric_unknown);
        }
        return dateTime.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.getDefault()));
    }

    private String fmtDateOnly(String rawValue) {
        LocalDateTime dateTime = parseDateTime(rawValue);
        if (dateTime == null) {
            return safe(rawValue);
        }
        return dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()));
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

    private int dpToPx(Context context, int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    private String stripTrailingZeros(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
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
}

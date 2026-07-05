package com.example.campuslife.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.ActivityReportAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.ActivityReportRespone;
import com.example.campuslife.entity.MyTaskAssignmentResponse;
import com.example.campuslife.entity.SubmissionResponse;
import com.example.campuslife.entity.Task;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReportActivity extends AppCompatActivity {
    private ActivityReportAdapter adapter;
    private RecyclerView rvTasks;
    private ImageView btnBack;
    private TextView txtTilte;
    private TextView txtSubtitle;
    private TextView tvTaskCount;
    private TextView tvTotalValue;
    private TextView tvCompletedValue;
    private TextView tvPendingValue;
    private TextView tvOverdueValue;
    private TextView tvListSubtitle;
    private TextView tvEmpty;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        rvTasks = findViewById(R.id.rvTask);
        btnBack = findViewById(R.id.btnBack);
        txtTilte = findViewById(R.id.txtTilte);
        txtSubtitle = findViewById(R.id.txtSubtitle);
        tvTaskCount = findViewById(R.id.tvTaskCount);
        tvTotalValue = findViewById(R.id.tvTotalValue);
        tvCompletedValue = findViewById(R.id.tvCompletedValue);
        tvPendingValue = findViewById(R.id.tvPendingValue);
        tvOverdueValue = findViewById(R.id.tvOverdueValue);
        tvListSubtitle = findViewById(R.id.tvListSubtitle);
        tvEmpty = findViewById(R.id.tvEmpty);

        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ActivityReportAdapter();
        rvTasks.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());
        txtTilte.setText(R.string.report_dashboard_title);
        txtSubtitle.setText(R.string.report_dashboard_subtitle);
        updateSummary(null);
        updateEmptyState(false);

        loadAssignments();
    }

    private void loadAssignments() {
        ApiClient.activityReports(this)
                .getMyTasks()
                .enqueue(new Callback<ApiResponse<List<MyTaskAssignmentResponse>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<MyTaskAssignmentResponse>>> call,
                                           Response<ApiResponse<List<MyTaskAssignmentResponse>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            List<MyTaskAssignmentResponse> assignments = response.body().getData();
                            bindAssignments(assignments);
                        } else {
                            Toast.makeText(ReportActivity.this, R.string.report_load_failed, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<MyTaskAssignmentResponse>>> call, Throwable t) {
                        Toast.makeText(
                                ReportActivity.this,
                                getString(R.string.report_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void bindAssignments(List<MyTaskAssignmentResponse> assignments) {
        List<ActivityReportRespone> mapped = new ArrayList<>();
        if (assignments != null) {
            for (MyTaskAssignmentResponse assignment : assignments) {
                if (assignment == null) {
                    continue;
                }
                mapped.add(mapAssignment(assignment));
            }
        }

        if (mapped.isEmpty()) {
            applyItems(mapped);
            return;
        }

        AtomicInteger remaining = new AtomicInteger(mapped.size());
        for (ActivityReportRespone item : mapped) {
            Long taskId = item.getTask() != null ? item.getTask().getId() : null;
            if (taskId == null || taskId <= 0) {
                completeSubmissionLoad(mapped, remaining);
                continue;
            }

            ApiClient.activityReports(this)
                    .getMySubmissions(taskId)
                    .enqueue(new Callback<ApiResponse<SubmissionResponse>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<SubmissionResponse>> call,
                                               Response<ApiResponse<SubmissionResponse>> response) {
                            if (response.isSuccessful()
                                    && response.body() != null
                                    && response.body().isStatus()
                                    && response.body().getData() != null) {
                                SubmissionResponse submission = response.body().getData();
                                item.setSubmittedAt(submission.getSubmittedAt());
                                if (submission.isGraded()) {
                                    item.setStatus("GRADED");
                                } else if (hasText(submission.getStatus())) {
                                    item.setStatus(submission.getStatus());
                                }
                            }
                            completeSubmissionLoad(mapped, remaining);
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<SubmissionResponse>> call, Throwable t) {
                            completeSubmissionLoad(mapped, remaining);
                        }
                    });
        }
    }

    private void completeSubmissionLoad(List<ActivityReportRespone> items, AtomicInteger remaining) {
        if (remaining.decrementAndGet() == 0) {
            applyItems(items);
        }
    }

    private void applyItems(List<ActivityReportRespone> items) {
        adapter.submit(items);
        updateSummary(items);
        updateEmptyState(items != null && !items.isEmpty());
    }

    private ActivityReportRespone mapAssignment(MyTaskAssignmentResponse assignment) {
        Task task = new Task();
        task.setId(assignment.getTaskId());
        task.setName(assignment.getTaskName());
        task.setDescription(assignment.getDescription());
        task.setDeadline(assignment.getDeadline());

        ActivityReportRespone item = new ActivityReportRespone();
        item.setId(assignment.getId());
        item.setTask(task);
        item.setStatus(assignment.getStatus());
        item.setDescription(assignment.getDescription());
        item.setDeadline(assignment.getDeadline());
        item.setActivityName(assignment.getActivityName());
        return item;
    }

    private void updateSummary(List<ActivityReportRespone> items) {
        int total = items == null ? 0 : items.size();
        int completed = 0;
        int pending = 0;
        int overdue = 0;

        if (items != null) {
            for (ActivityReportRespone item : items) {
                if (isCompleted(item)) {
                    completed++;
                } else {
                    pending++;
                }

                if (isOverdue(item)) {
                    overdue++;
                }
            }
        }

        tvTotalValue.setText(String.valueOf(total));
        tvCompletedValue.setText(String.valueOf(completed));
        tvPendingValue.setText(String.valueOf(pending));
        tvOverdueValue.setText(String.valueOf(overdue));

        tvTaskCount.setText(total == 1
                ? getString(R.string.report_task_count_single)
                : getString(R.string.report_task_count_plural, total));

        if (total == 0) {
            txtSubtitle.setText(R.string.report_no_tasks);
            tvListSubtitle.setText(R.string.report_no_tasks_subtitle);
        } else {
            txtSubtitle.setText(getString(R.string.report_summary_progress, completed, pending));
            tvListSubtitle.setText(overdue > 0
                    ? getString(R.string.report_summary_attention, overdue)
                    : getString(R.string.report_list_subtitle));
        }
    }

    private void updateEmptyState(boolean hasItems) {
        rvTasks.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        tvEmpty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
    }

    private boolean isCompleted(ActivityReportRespone item) {
        if (item != null && item.getSubmittedAt() != null && !item.getSubmittedAt().trim().isEmpty()) {
            return true;
        }
        String normalized = normalizeStatus(item != null ? item.getStatus() : null);
        return "COMPLETED".equals(normalized)
                || "GRADED".equals(normalized)
                || "REVIEWED".equals(normalized);
    }

    private boolean isOverdue(ActivityReportRespone item) {
        if (item == null || isCompleted(item)) {
            return false;
        }
        LocalDateTime deadline = parseDateTime(item.getDeadline());
        return deadline != null && deadline.isBefore(LocalDateTime.now());
    }

    private String normalizeStatus(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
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
}

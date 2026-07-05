package com.example.campuslife.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.SubmitReportActivity;
import com.example.campuslife.adapter.PostEventReportAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.MyTaskAssignmentResponse;
import com.example.campuslife.entity.PostEventReportItem;
import com.example.campuslife.entity.SubmissionResponse;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PostEventReportsFragment extends Fragment {

    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_DONE = "DONE";
    private static final String FILTER_PENDING = "PENDING";
    private static final String FILTER_OVERDUE = "OVERDUE";

    private final List<PostEventReportItem> items = new ArrayList<>();
    private String currentFilter = FILTER_ALL;
    private PostEventReportAdapter adapter;
    private TextView tvEmpty;
    private TextView tvListSubtitle;
    private View progress;
    private MaterialButton btnFilterAll;
    private MaterialButton btnFilterDone;
    private MaterialButton btnFilterPending;
    private MaterialButton btnFilterOverdue;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_post_event_reports, container, false);

        RecyclerView rvReports = view.findViewById(R.id.rvReports);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvListSubtitle = view.findViewById(R.id.tvListSubtitle);
        progress = view.findViewById(R.id.progress);
        btnFilterAll = view.findViewById(R.id.btnFilterAll);
        btnFilterDone = view.findViewById(R.id.btnFilterDone);
        btnFilterPending = view.findViewById(R.id.btnFilterPending);
        btnFilterOverdue = view.findViewById(R.id.btnFilterOverdue);

        btnFilterAll.setCheckable(true);
        btnFilterDone.setCheckable(true);
        btnFilterPending.setCheckable(true);
        btnFilterOverdue.setCheckable(true);
        btnFilterAll.setChecked(true);

        adapter = new PostEventReportAdapter(item -> {
            long taskId = item.getTaskId() != null ? item.getTaskId() : -1L;
            if (taskId <= 0) {
                toast("Không tìm thấy công việc.");
                return;
            }
            Intent intent = new Intent(requireContext(), SubmitReportActivity.class);
            intent.putExtra("task_id", taskId);
            intent.putExtra("task_name", item.getName());
            intent.putExtra("activity_name", item.getActivityName());
            intent.putExtra("task_description", item.getDescription());
            intent.putExtra("task_deadline", item.getDeadline());
            startActivity(intent);
        });

        rvReports.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.VERTICAL, false));
        rvReports.setAdapter(adapter);

        btnFilterAll.setOnClickListener(v -> {
            currentFilter = FILTER_ALL;
            render();
        });
        btnFilterDone.setOnClickListener(v -> {
            currentFilter = FILTER_DONE;
            render();
        });
        btnFilterPending.setOnClickListener(v -> {
            currentFilter = FILTER_PENDING;
            render();
        });
        btnFilterOverdue.setOnClickListener(v -> {
            currentFilter = FILTER_OVERDUE;
            render();
        });

        loadReports();
        return view;
    }

    public void submitReports(List<PostEventReportItem> reports) {
        items.clear();
        if (reports != null) {
            items.addAll(reports);
        }
        render();
    }

    private void render() {
        if (adapter == null || tvEmpty == null) {
            return;
        }

        List<PostEventReportItem> filtered = applyFilter(items);
        adapter.submit(filtered);
        updateFilterSummary(filtered);
        tvEmpty.setText(getEmptyMessage());
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadReports() {
        if (!isAdded()) {
            return;
        }

        showLoading(true);
        tvEmpty.setVisibility(View.GONE);

        ApiClient.activityReports(requireContext())
                .getMyTasks()
                .enqueue(new Callback<ApiResponse<List<MyTaskAssignmentResponse>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<MyTaskAssignmentResponse>>> call,
                                           Response<ApiResponse<List<MyTaskAssignmentResponse>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (!response.isSuccessful() || response.body() == null || !response.body().isStatus()) {
                            showLoading(false);
                            toast("Không thể tải danh sách báo cáo cảm nhận.");
                            render();
                            return;
                        }

                        List<MyTaskAssignmentResponse> assignments = response.body().getData();
                        if (assignments == null || assignments.isEmpty()) {
                            items.clear();
                            showLoading(false);
                            render();
                            return;
                        }

                        List<PostEventReportItem> mapped = new ArrayList<>();
                        for (MyTaskAssignmentResponse assignment : assignments) {
                            if (assignment == null) {
                                continue;
                            }

                            PostEventReportItem item = new PostEventReportItem(
                                    assignment.getId(),
                                    assignment.getTaskId(),
                                    assignment.getTaskName(),
                                    assignment.getDeadline(),
                                    normalizeStatus(assignment.getStatus())
                            );
                            item.setActivityName(assignment.getActivityName());
                            item.setDescription(assignment.getDescription());
                            mapped.add(item);
                        }
                        loadSubmissionResults(mapped);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<MyTaskAssignmentResponse>>> call, Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        showLoading(false);
                        toast("Lỗi mạng: " + (t.getMessage() != null ? t.getMessage() : ""));
                        render();
                    }
                });
    }

    private void loadSubmissionResults(List<PostEventReportItem> mapped) {
        if (mapped.isEmpty()) {
            finishLoading(mapped);
            return;
        }

        AtomicInteger remaining = new AtomicInteger(mapped.size());
        for (PostEventReportItem item : mapped) {
            Long taskId = item.getTaskId();
            if (taskId == null || taskId <= 0) {
                completeSubmissionLoad(mapped, remaining);
                continue;
            }

            ApiClient.activityReports(requireContext())
                    .getMySubmissions(taskId)
                    .enqueue(new Callback<ApiResponse<SubmissionResponse>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<SubmissionResponse>> call,
                                               Response<ApiResponse<SubmissionResponse>> response) {
                            if (response.isSuccessful()
                                    && response.body() != null
                                    && response.body().isStatus()
                                    && response.body().getData() != null) {
                                bindSubmission(item, response.body().getData());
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

    private void bindSubmission(PostEventReportItem item, SubmissionResponse submission) {
        item.setSubmittedAt(submission.getSubmittedAt());
        item.setGradedAt(submission.getGradedAt());
        item.setPassed(submission.getPassed());
        item.setScore(submission.getScore());
        item.setResult(submission.getResultLabel());
        item.setFeedback(submission.getFeedback());
        if (submission.isGraded()) {
            item.setStatus("GRADED");
        } else if (hasText(submission.getStatus())) {
            item.setStatus(normalizeStatus(submission.getStatus()));
        }
    }

    private void completeSubmissionLoad(List<PostEventReportItem> mapped, AtomicInteger remaining) {
        if (remaining.decrementAndGet() == 0 && isAdded()) {
            finishLoading(mapped);
        }
    }

    private void finishLoading(List<PostEventReportItem> mapped) {
        items.clear();
        items.addAll(mapped);
        showLoading(false);
        render();
    }

    private void showLoading(boolean loading) {
        if (progress != null) {
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    private void toast(String message) {
        if (!isAdded()) {
            return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private List<PostEventReportItem> applyFilter(List<PostEventReportItem> source) {
        if (FILTER_ALL.equals(currentFilter)) {
            return new ArrayList<>(source);
        }

        List<PostEventReportItem> filtered = new ArrayList<>();
        for (PostEventReportItem item : source) {
            if (item == null || item.getStatus() == null) {
                continue;
            }
            if (FILTER_DONE.equals(currentFilter) && item.isCompleted()) {
                filtered.add(item);
            } else if (FILTER_PENDING.equals(currentFilter) && isPending(item)) {
                filtered.add(item);
            } else if (FILTER_OVERDUE.equals(currentFilter) && isOverdue(item)) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private String normalizeStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.trim().isEmpty()) {
            return PostEventReportItem.STATUS_PENDING;
        }

        String value = rawStatus.trim().toUpperCase();
        switch (value) {
            case PostEventReportItem.STATUS_ASSIGNED:
            case PostEventReportItem.STATUS_IN_PROGRESS:
            case PostEventReportItem.STATUS_COMPLETED:
            case PostEventReportItem.STATUS_OVERDUE:
            case PostEventReportItem.STATUS_PENDING:
            case "GRADED":
            case "REVIEWED":
                return value;
            case "SUBMITTED":
                return PostEventReportItem.STATUS_COMPLETED;
            case "OPEN":
                return PostEventReportItem.STATUS_PENDING;
            default:
                return PostEventReportItem.STATUS_PENDING;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private void updateFilterSummary(List<PostEventReportItem> filtered) {
        int total = items.size();
        int completed = 0;
        int pending = 0;
        int overdue = 0;

        for (PostEventReportItem item : items) {
            if (item == null) {
                continue;
            }
            if (item.isCompleted()) {
                completed++;
            } else if (isOverdue(item)) {
                overdue++;
            } else {
                pending++;
            }
        }

        if (btnFilterAll != null) {
            btnFilterAll.setText("Tất cả " + total);
        }
        if (btnFilterDone != null) {
            btnFilterDone.setText("Xong " + completed);
        }
        if (btnFilterPending != null) {
            btnFilterPending.setText("Đang chờ " + pending);
        }
        if (btnFilterOverdue != null) {
            btnFilterOverdue.setText("Quá hạn " + overdue);
        }
        if (tvListSubtitle != null) {
            tvListSubtitle.setText(buildListSubtitle(filtered, total));
        }
    }

    private String buildListSubtitle(List<PostEventReportItem> filtered, int total) {
        int visibleCount = filtered == null ? 0 : filtered.size();
        if (FILTER_DONE.equals(currentFilter)) {
            return visibleCount + " báo cáo đã hoàn thành sẵn sàng để bạn xem nhanh.";
        }
        if (FILTER_PENDING.equals(currentFilter)) {
            return visibleCount + " báo cáo đang chờ vẫn cần bạn xử lý.";
        }
        if (FILTER_OVERDUE.equals(currentFilter)) {
            return visibleCount + " báo cáo quá hạn cần được ưu tiên xử lý trước.";
        }
        return "Đang hiển thị toàn bộ " + total + " báo cáo trong bảng theo dõi.";
    }

    private String getEmptyMessage() {
        if (FILTER_DONE.equals(currentFilter)) {
            return "Chưa có báo cáo cảm nhận nào hoàn thành.";
        }
        if (FILTER_PENDING.equals(currentFilter)) {
            return "Hiện không có báo cáo cảm nhận nào đang chờ.";
        }
        if (FILTER_OVERDUE.equals(currentFilter)) {
            return "Hiện không có báo cáo cảm nhận nào quá hạn.";
        }
        return "Chưa có báo cáo cảm nhận nào.";
    }

    private boolean isPending(PostEventReportItem item) {
        return item != null && !item.isCompleted() && !isOverdue(item);
    }

    private boolean isOverdue(PostEventReportItem item) {
        return item != null && PostEventReportItem.STATUS_OVERDUE.equalsIgnoreCase(item.getStatus());
    }
}

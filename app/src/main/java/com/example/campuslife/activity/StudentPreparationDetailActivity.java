package com.example.campuslife.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.PreparationTaskAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.Student;
import com.example.campuslife.entity.preparation.OrganizerDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StudentPreparationDetailActivity extends AppCompatActivity {

    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_PENDING = "PENDING";
    private static final String FILTER_ACCEPTED = "ACCEPTED";
    private static final String FILTER_COMPLETED = "COMPLETED";

    private long activityId;
    private long studentId = -1;
    private boolean isPrepSupervisor = false;

    private ProgressBar progress;
    private TextView tvName;
    private TextView tvTime;
    private TextView tvLocation;
    private TextView tvEmpty;
    private TextView tvPreparationRole;
    private TextView tvTaskSectionTitle;
    private MaterialButton btnSupervisorCenter;
    private ChipGroup filterGroup;
    private RecyclerView rvTasks;

    private final List<PreparationTaskDto> allTasks = new ArrayList<>();
    private String activeFilter = FILTER_ALL;
    private PreparationTaskAdapter taskAdapter;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_preparation_detail);

        activityId = getIntent().getLongExtra("activityId", -1);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        progress = findViewById(R.id.progress);
        tvName = findViewById(R.id.tvName);
        tvTime = findViewById(R.id.tvTime);
        tvLocation = findViewById(R.id.tvLocation);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvPreparationRole = findViewById(R.id.tvPreparationRole);
        tvTaskSectionTitle = findViewById(R.id.tvTaskSectionTitle);
        btnSupervisorCenter = findViewById(R.id.btnSupervisorCenter);
        filterGroup = findViewById(R.id.filterGroup);
        rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setNestedScrollingEnabled(false);

        setupFilterControls();

        btnSupervisorCenter.setOnClickListener(v -> {
            Intent intent = new Intent(this, SupervisorPreparationCenterActivity.class);
            intent.putExtra("activityId", activityId);
            startActivity(intent);
        });

        loadHeader();
        loadStudentId();
        applyPreparationModeUi();
    }

    private void setupFilterControls() {
        if (filterGroup == null) {
            return;
        }

        filterGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == View.NO_ID) {
                return;
            }

            if (checkedId == R.id.btnFilterPending) {
                activeFilter = FILTER_PENDING;
            } else if (checkedId == R.id.btnFilterAccepted) {
                activeFilter = FILTER_ACCEPTED;
            } else if (checkedId == R.id.btnFilterCompleted) {
                activeFilter = FILTER_COMPLETED;
            } else {
                activeFilter = FILTER_ALL;
            }

            applyTaskFilter();
        });

        filterGroup.check(R.id.btnFilterAll);
    }

    private void setupRecycler() {
        taskAdapter = new PreparationTaskAdapter(activityId, studentId, false, (task, newStatus) -> {
            if (task == null || task.id == null) {
                return;
            }
        });
        taskAdapter.setExpanded(true);

        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        rvTasks.setAdapter(taskAdapter);
    }

    private void loadHeader() {
        ApiClient.activities(this).detail(activityId).enqueue(new Callback<ApiResponse<Activity>>() {
            @Override
            public void onResponse(Call<ApiResponse<Activity>> call, Response<ApiResponse<Activity>> resp) {
                if (!resp.isSuccessful() || resp.body() == null || !resp.body().isStatus()) {
                    return;
                }

                Activity activity = resp.body().getData();
                if (activity == null) {
                    return;
                }

                tvName.setText(safe(activity.getName()));
                tvTime.setText(fmtDateOnly(activity.getStartDate()) + " - " + fmtDateOnly(activity.getEndDate()));
                tvLocation.setText(safe(activity.getLocation()));

            }

            @Override
            public void onFailure(Call<ApiResponse<Activity>> call, Throwable t) {
            }
        });
    }

    private void loadStudentId() {
        ApiClient.profile(this).getMyProfile().enqueue(new Callback<ApiResponse<Student>>() {
            @Override
            public void onResponse(Call<ApiResponse<Student>> call, Response<ApiResponse<Student>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                    Student student = resp.body().getData();
                    studentId = student != null && student.getId() != null ? student.getId() : -1;
                }

                Log.d("DEBUG", "studentId AFTER API = " + studentId);

                setupRecycler();
                resolvePreparationRoleAndLoadTasks();
            }

            @Override
            public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                Log.e("DEBUG", "getMyProfile FAIL", t);
                setupRecycler();
                loadMyTasks();
            }
        });
    }

    private void resolvePreparationRoleAndLoadTasks() {
        if (studentId <= 0) {
            loadMyTasks();
            return;
        }

        ApiClient.preparation(this)
                .listOrganizers(activityId)
                .enqueue(new Callback<ApiResponse<List<OrganizerDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<OrganizerDto>>> call,
                                           Response<ApiResponse<List<OrganizerDto>>> resp) {

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<OrganizerDto> organizers = resp.body().getBody();
                            isPrepSupervisor = isCurrentUserPrepSupervisor(organizers);
                            applyPreparationModeUi();
                        }

                        loadMyTasks();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<OrganizerDto>>> call, Throwable t) {
                        isPrepSupervisor = false;
                        applyPreparationModeUi();
                        loadMyTasks();
                    }
                });
    }

    private boolean isCurrentUserPrepSupervisor(List<OrganizerDto> organizers) {
        if (organizers == null || organizers.isEmpty()) {
            return false;
        }

        for (OrganizerDto organizer : organizers) {
            if (organizer == null || organizer.getStudentId() == null) {
                continue;
            }

            if (organizer.getStudentId() == studentId && organizer.isPrepSupervisor()) {
                return true;
            }
        }

        return false;
    }

    private void loadMyTasks() {
        showLoading(true);

        ApiClient.preparation(this)
                .getMyTasks(activityId)
                .enqueue(new Callback<ApiResponse<List<PreparationTaskDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<PreparationTaskDto>>> call,
                                           Response<ApiResponse<List<PreparationTaskDto>>> resp) {

                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null) {
                            bindTasks(resp.body().getBody());
                        } else {
                            showEmptyState("Hiện chưa có nhiệm vụ nào.");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<PreparationTaskDto>>> call, Throwable t) {
                        showLoading(false);
                        showEmptyState("Hiện chưa có nhiệm vụ nào.");
                    }
                });
    }

    private void bindTasks(List<PreparationTaskDto> tasks) {
        allTasks.clear();
        if (tasks != null) {
            allTasks.addAll(tasks);
        }

        if (filterGroup != null) {
            filterGroup.setVisibility(allTasks.isEmpty() ? View.GONE : View.VISIBLE);
        }

        applyTaskFilter();
    }

    private void applyTaskFilter() {
        if (taskAdapter == null) {
            return;
        }

        List<PreparationTaskDto> filtered = new ArrayList<>();
        for (PreparationTaskDto task : allTasks) {
            if (matchesFilter(task)) {
                filtered.add(task);
            }
        }

        taskAdapter.submit(filtered);

        if (filtered.isEmpty()) {
            String message = allTasks.isEmpty()
                    ? "Hiện chưa có nhiệm vụ nào."
                    : "Không có nhiệm vụ phù hợp với bộ lọc đã chọn.";
            showEmptyState(message);
            return;
        }

        tvEmpty.setVisibility(View.GONE);
        rvTasks.setVisibility(View.VISIBLE);
    }

    private boolean matchesFilter(PreparationTaskDto task) {
        if (FILTER_ALL.equals(activeFilter)) {
            return true;
        }
        return activeFilter.equals(normalizeStatus(task == null ? null : task.getStatus()));
    }

    private String normalizeStatus(String status) {
        if (status == null) {
            return FILTER_PENDING;
        }

        String normalized = status.trim().toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "TODO":
                return FILTER_PENDING;
            case "IN_PROGRESS":
                return FILTER_ACCEPTED;
            case "COMPLETION_REQUESTED":
            case "PENDING_APPROVAL":
                return FILTER_PENDING;
            case FILTER_ACCEPTED:
            case FILTER_COMPLETED:
            case FILTER_PENDING:
                return normalized;
            default:
                return FILTER_PENDING;
        }
    }

    private void showEmptyState(String message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
        rvTasks.setVisibility(View.GONE);
    }

    private void applyPreparationModeUi() {
        if (tvPreparationRole == null || tvTaskSectionTitle == null) {
            return;
        }

        if (isPrepSupervisor) {
            tvPreparationRole.setVisibility(View.VISIBLE);
            tvPreparationRole.setText("Phụ trách chuẩn bị");
            btnSupervisorCenter.setVisibility(View.VISIBLE);
            tvTaskSectionTitle.setText("Nhiệm vụ của tôi");
            if (allTasks.isEmpty()) {
                tvEmpty.setText("Bạn chưa có nhiệm vụ nào được giao.");
            }
            return;
        }

        tvPreparationRole.setVisibility(View.GONE);
        btnSupervisorCenter.setVisibility(View.GONE);
        tvTaskSectionTitle.setText("Nhiệm vụ của tôi");
        if (allTasks.isEmpty()) {
            tvEmpty.setText("Hiện chưa có nhiệm vụ nào.");
        }
    }

    private void showLoading(boolean show) {
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private String fmtDateOnly(String iso) {
        if (iso == null) {
            return "-";
        }
        try {
            return LocalDateTime.parse(iso)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return iso;
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

}

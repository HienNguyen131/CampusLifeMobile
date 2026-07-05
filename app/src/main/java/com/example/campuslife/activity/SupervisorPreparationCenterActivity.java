package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.Student;
import com.example.campuslife.entity.preparation.ActivityBudgetDetailDto;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.AllocationAdjustmentRequestDto;
import com.example.campuslife.entity.preparation.BudgetCategoryDto;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.OrganizerDto;
import com.example.campuslife.entity.preparation.PreparationDashboardDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.google.android.material.imageview.ShapeableImageView;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SupervisorPreparationCenterActivity extends AppCompatActivity {

    private long activityId;
    private long studentId = -1;
    private boolean isPrepSupervisor = false;

    private ProgressBar progress;
    private ShapeableImageView imgBanner;
    private TextView tvName;
    private TextView tvRoleBadge;
    private TextView tvTime;
    private TextView tvLocation;
    private TextView tvTasksValue;
    private TextView tvTasksMeta;
    private TextView tvBudgetValue;
    private TextView tvBudgetMeta;
    private TextView tvAdvanceValue;
    private TextView tvAdvanceMeta;
    private TextView tvExpenseValue;
    private TextView tvExpenseMeta;
    private TextView tvPeopleValue;
    private TextView tvPeopleMeta;
    private TextView tvPeopleCardTitle;
    private TextView tvAdjustmentsValue;
    private TextView tvAdjustmentsMeta;

    private final List<OrganizerDto> organizerPool = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supervisor_preparation_center);

        activityId = getIntent().getLongExtra("activityId", -1);
        if (activityId <= 0) {
            toast("Thiếu activityId");
            finish();
            return;
        }

        bindViews();
        setupClicks();
        setMenuLoadingState();
        loadHeader();
        loadProfileAndVerifySupervisor();
    }

    private void bindViews() {
        progress = findViewById(R.id.progress);
        imgBanner = findViewById(R.id.imgBanner);
        tvName = findViewById(R.id.tvName);
        tvRoleBadge = findViewById(R.id.tvRoleBadge);
        tvTime = findViewById(R.id.tvTime);
        tvLocation = findViewById(R.id.tvLocation);
        tvTasksValue = findViewById(R.id.tvTasksValue);
        tvTasksMeta = findViewById(R.id.tvTasksMeta);
        tvBudgetValue = findViewById(R.id.tvBudgetValue);
        tvBudgetMeta = findViewById(R.id.tvBudgetMeta);
        tvAdvanceValue = findViewById(R.id.tvAdvanceValue);
        tvAdvanceMeta = findViewById(R.id.tvAdvanceMeta);
        tvExpenseValue = findViewById(R.id.tvExpenseValue);
        tvExpenseMeta = findViewById(R.id.tvExpenseMeta);
        tvPeopleValue = findViewById(R.id.tvPeopleValue);
        tvPeopleMeta = findViewById(R.id.tvPeopleMeta);
        tvPeopleCardTitle = findViewById(R.id.tvPeopleCardTitle);
        tvAdjustmentsValue = findViewById(R.id.tvAdjustmentsValue);
        tvAdjustmentsMeta = findViewById(R.id.tvAdjustmentsMeta);

        tvRoleBadge.setText("Trung tâm supervisor");
        if (tvPeopleCardTitle != null) {
            tvPeopleCardTitle.setText("Danh sách ban tổ chức");
        }
    }

    private void setupClicks() {
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        ((CardView) findViewById(R.id.cardTasks)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_TASKS
        ));
        ((CardView) findViewById(R.id.cardBudget)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_BUDGET
        ));
        ((CardView) findViewById(R.id.cardAdvance)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_ADVANCE
        ));
        ((CardView) findViewById(R.id.cardExpense)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_EXPENSE
        ));
        ((CardView) findViewById(R.id.cardPeople)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_PEOPLE
        ));
        ((CardView) findViewById(R.id.cardAdjustments)).setOnClickListener(v -> openSection(
                SupervisorPreparationSectionActivity.SECTION_ADJUSTMENT
        ));
    }

    private void openSection(String section) {
        Intent intent = new Intent(this, SupervisorPreparationSectionActivity.class);
        intent.putExtra("activityId", activityId);
        intent.putExtra(SupervisorPreparationSectionActivity.EXTRA_SECTION, section);
        startActivity(intent);
    }

    private void setMenuLoadingState() {
        tvTasksValue.setText("Đang tải...");
        tvTasksMeta.setText("Đang cập nhật tổng quan công việc");
        tvBudgetValue.setText("Đang tải...");
        tvBudgetMeta.setText("Đang cập nhật tổng quan ngân sách");
        tvAdvanceValue.setText("Đang tải...");
        tvAdvanceMeta.setText("Đang cập nhật duyệt tạm ứng");
        tvExpenseValue.setText("Đang tải...");
        tvExpenseMeta.setText("Đang cập nhật duyệt chi tiêu");
        tvPeopleValue.setText("Đang tải...");
        tvPeopleMeta.setText("Đang cập nhật danh sách ban tổ chức");
        tvAdjustmentsValue.setText("Đang tải...");
        tvAdjustmentsMeta.setText("Đang cập nhật yêu cầu điều chỉnh");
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

                Glide.with(SupervisorPreparationCenterActivity.this)
                        .load(buildImageUrl(activity.getBannerUrl()))
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .into(imgBanner);
            }

            @Override
            public void onFailure(Call<ApiResponse<Activity>> call, Throwable t) {
            }
        });
    }

    private void loadProfileAndVerifySupervisor() {
        showLoading(true);
        ApiClient.profile(this).getMyProfile().enqueue(new Callback<ApiResponse<Student>>() {
            @Override
            public void onResponse(Call<ApiResponse<Student>> call, Response<ApiResponse<Student>> resp) {
                if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                    Student student = resp.body().getData();
                    studentId = student != null && student.getId() != null ? student.getId() : -1;
                }
                verifySupervisorAccess();
            }

            @Override
            public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                showLoading(false);
                toast("Không thể xác minh tài khoản");
                finish();
            }
        });
    }

    private void verifySupervisorAccess() {
        ApiClient.preparation(this)
                .listOrganizers(activityId)
                .enqueue(new Callback<ApiResponse<List<OrganizerDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<OrganizerDto>>> call,
                            Response<ApiResponse<List<OrganizerDto>>> resp) {
                        organizerPool.clear();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<OrganizerDto> organizers = resp.body().getBody();
                            if (organizers != null) {
                                organizerPool.addAll(organizers);
                            }
                            isPrepSupervisor = isCurrentUserPrepSupervisor(organizers);
                        }

                        if (!isPrepSupervisor) {
                            showLoading(false);
                            toast("Bạn không có quyền supervisor cho hoạt động này");
                            finish();
                            return;
                        }

                        updatePeopleCard();
                        loadDashboard();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<OrganizerDto>>> call, Throwable t) {
                        showLoading(false);
                        toast("Không thể xác minh quyền supervisor");
                        finish();
                    }
                });
    }

    private void loadDashboard() {
        ApiClient.preparation(this)
                .getDashboard(activityId)
                .enqueue(new Callback<ApiResponse<PreparationDashboardDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationDashboardDto>> call,
                            Response<ApiResponse<PreparationDashboardDto>> resp) {
                        showLoading(false);

                        List<PreparationTaskDto> tasks = new ArrayList<>();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            PreparationDashboardDto dashboard = resp.body().getBody();
                            if (dashboard != null && dashboard.tasks != null) {
                                tasks.addAll(dashboard.tasks);
                            }
                        }

                        updateTaskCard(tasks);

                        List<PreparationTaskDto> financialTasks = getFinancialTasks(tasks);
                        if (financialTasks.isEmpty()) {
                            setFinancialCardsUnavailable();
                            return;
                        }

                        loadBudgetSummary();
                        loadFundAdvanceSummary(financialTasks);
                        loadExpenseSummary();
                        loadAdjustmentSummary();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationDashboardDto>> call, Throwable t) {
                        showLoading(false);
                        tvTasksValue.setText("0 công việc");
                        tvTasksMeta.setText("Không thể tải danh sách công việc");
                        setFinancialCardsUnavailable();
                    }
                });
    }

    private void updateTaskCard(List<PreparationTaskDto> tasks) {
        int activeCount = 0;
        int pendingCount = 0;

        for (PreparationTaskDto task : tasks) {
            String status = safe(task != null ? task.getStatus() : null).toUpperCase(Locale.ROOT);
            if (!"COMPLETED".equals(status)) {
                activeCount++;
            }
            if ("PENDING".equals(status)
                    || "TODO".equals(status)
                    || "COMPLETION_REQUESTED".equals(status)
                    || "PENDING_APPROVAL".equals(status)) {
                pendingCount++;
            }
        }

        tvTasksValue.setText(activeCount + " đang thực hiện");
        tvTasksMeta.setText(pendingCount + " công việc cần xử lý");
    }

    private void updatePeopleCard() {
        int supervisorCount = 0;
        for (OrganizerDto organizer : organizerPool) {
            if (organizer != null && organizer.isPrepSupervisor()) {
                supervisorCount++;
            }
        }

        tvPeopleValue.setText(supervisorCount + " supervisor");
        tvPeopleMeta.setText(organizerPool.size() + " thành viên ban tổ chức");
    }

    private void loadBudgetSummary() {
        ApiClient.finance(this)
                .getActivityBudget(activityId)
                .enqueue(new Callback<ApiResponse<ActivityBudgetDetailDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivityBudgetDetailDto>> call,
                            Response<ApiResponse<ActivityBudgetDetailDto>> resp) {
                        double total = 0d;
                        int walletCount = 0;

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            ActivityBudgetDetailDto data = resp.body().getBody();
                            if (data != null) {
                                total = data.getTotalAmount() != null ? data.getTotalAmount() : 0d;
                                List<BudgetCategoryDto> categories = data.getCategories();
                                walletCount = categories.size();
                                if (total <= 0d) {
                                    for (BudgetCategoryDto category : categories) {
                                        total += category != null && category.getAllocatedAmount() != null
                                                ? category.getAllocatedAmount()
                                                : 0d;
                                    }
                                }
                            }
                        }

                        tvBudgetValue.setText(formatMoneyValue(total));
                        tvBudgetMeta.setText(walletCount + " wallet(s)");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityBudgetDetailDto>> call, Throwable t) {
                        tvBudgetValue.setText("Không khả dụng");
                        tvBudgetMeta.setText("Không thể tải ngân sách");
                    }
                });
    }

    private void loadFundAdvanceSummary(List<PreparationTaskDto> financialTasks) {
        final int[] requestedCount = {0};
        final int[] holdingCount = {0};
        final int[] pendingCalls = {financialTasks.size()};

        for (PreparationTaskDto task : financialTasks) {
            if (task == null || task.getId() == null) {
                pendingCalls[0] -= 1;
                updateAdvanceSummaryWhenDone(pendingCalls[0], requestedCount[0], holdingCount[0]);
                continue;
            }

            ApiClient.finance(this)
                    .getFundAdvances(task.getId())
                    .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                        @Override
                        public void onResponse(
                                Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                Response<ApiResponse<List<AdvanceHistoryDto>>> resp) {
                            if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                                List<AdvanceHistoryDto> items = resp.body().getBody();
                                if (items != null) {
                                    for (AdvanceHistoryDto item : items) {
                                        String status = safe(item != null ? item.getStatus() : null)
                                                .toUpperCase(Locale.ROOT);
                                        if ("REQUESTED".equals(status)) {
                                            requestedCount[0]++;
                                        } else if ("HOLDING".equals(status)) {
                                            holdingCount[0]++;
                                        }
                                    }
                                }
                            }

                            pendingCalls[0] -= 1;
                            updateAdvanceSummaryWhenDone(pendingCalls[0], requestedCount[0], holdingCount[0]);
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                            pendingCalls[0] -= 1;
                            updateAdvanceSummaryWhenDone(pendingCalls[0], requestedCount[0], holdingCount[0]);
                        }
                    });
        }
    }

    private void updateAdvanceSummaryWhenDone(int pendingCalls, int requestedCount, int holdingCount) {
        if (pendingCalls > 0) {
            return;
        }
        tvAdvanceValue.setText(requestedCount + " yêu cầu");
        tvAdvanceMeta.setText(holdingCount + " đang giữ");
    }

    private void loadExpenseSummary() {
        ApiClient.finance(this)
                .listExpenses(activityId, null)
                .enqueue(new Callback<ApiResponse<List<ExpenseDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<ExpenseDto>>> call,
                            Response<ApiResponse<List<ExpenseDto>>> resp) {
                        int pendingCount = 0;
                        int totalCount = 0;

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<ExpenseDto> items = resp.body().getBody();
                            if (items != null) {
                                totalCount = items.size();
                                for (ExpenseDto item : items) {
                                    String status = safe(item != null ? item.getStatus() : null)
                                            .toUpperCase(Locale.ROOT);
                                    if ("PENDING_ADMIN".equals(status)) {
                                        pendingCount++;
                                    }
                                }
                            }
                        }

                        tvExpenseValue.setText(pendingCount + " chờ duyệt");
                        tvExpenseMeta.setText(totalCount + " khoản chi");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseDto>>> call, Throwable t) {
                        tvExpenseValue.setText("Không khả dụng");
                        tvExpenseMeta.setText("Không thể tải chi tiêu");
                    }
                });
    }

    private void loadAdjustmentSummary() {
        ApiClient.finance(this)
                .listAllocationAdjustmentRequests(activityId, null)
                .enqueue(new Callback<ApiResponse<List<AllocationAdjustmentRequestDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<AllocationAdjustmentRequestDto>>> call,
                            Response<ApiResponse<List<AllocationAdjustmentRequestDto>>> resp) {
                        int pendingCount = 0;
                        int totalCount = 0;

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<AllocationAdjustmentRequestDto> items = resp.body().getBody();
                            if (items != null) {
                                totalCount = items.size();
                                for (AllocationAdjustmentRequestDto item : items) {
                                    if ("PENDING".equalsIgnoreCase(safe(item != null ? item.getStatus() : null))) {
                                        pendingCount++;
                                    }
                                }
                            }
                        }

                        tvAdjustmentsValue.setText(pendingCount + " chờ duyệt");
                        tvAdjustmentsMeta.setText(totalCount + " yêu cầu");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AllocationAdjustmentRequestDto>>> call, Throwable t) {
                        tvAdjustmentsValue.setText("Không khả dụng");
                        tvAdjustmentsMeta.setText("Không thể tải yêu cầu");
                    }
                });
    }

    private void setFinancialCardsUnavailable() {
        tvBudgetValue.setText("Chưa có");
        tvBudgetMeta.setText("Chưa có công việc tài chính");
        tvAdvanceValue.setText("Chưa có");
        tvAdvanceMeta.setText("Chưa có công việc tài chính");
        tvExpenseValue.setText("Chưa có");
        tvExpenseMeta.setText("Chưa có công việc tài chính");
        tvAdjustmentsValue.setText("Chưa có");
        tvAdjustmentsMeta.setText("Chưa có công việc tài chính");
    }

    private List<PreparationTaskDto> getFinancialTasks(List<PreparationTaskDto> tasks) {
        List<PreparationTaskDto> financialTasks = new ArrayList<>();
        for (PreparationTaskDto task : tasks) {
            if (task != null && task.isFinancial() && task.getId() != null) {
                financialTasks.add(task);
            }
        }
        return financialTasks;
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

    private void showLoading(boolean show) {
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private String fmtDateOnly(String iso) {
        if (iso == null) {
            return "-";
        }
        try {
            return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return iso;
        }
    }

    private String formatMoneyValue(Double amount) {
        if (amount == null) {
            return "0 VND";
        }
        return String.format(Locale.getDefault(), "%,.0f VND", amount);
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private void toast(String message) {
        if (message != null && !message.trim().isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    private String buildImageUrl(String img) {
        img = fixLocalhost(img);
        if (img == null || img.isEmpty()) {
            return null;
        }
        if (img.startsWith("http")) {
            return img;
        }

        String base = BuildConfig.BASE_URL;
        if (!base.endsWith("/")) {
            base += "/";
        }
        if (img.startsWith("/")) {
            img = img.substring(1);
        }
        if (!img.startsWith("uploads/")) {
            img = "uploads/" + img;
        }
        return base + img;
    }

    private String fixLocalhost(String url) {
        if (url == null) {
            return null;
        }
        return url.replace("http://localhost:8080", "http://10.0.2.2:8080");
    }
}

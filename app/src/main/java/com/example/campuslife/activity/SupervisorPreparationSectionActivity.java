package com.example.campuslife.activity;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.adapter.PreparationTaskAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.Student;
import com.example.campuslife.entity.preparation.ActivityBudgetDetailDto;
import com.example.campuslife.entity.preparation.AdminDecisionAllocationAdjustmentRequest;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.AllocationAdjustmentDecisionSourceRequest;
import com.example.campuslife.entity.preparation.AllocationAdjustmentRequestDto;
import com.example.campuslife.entity.preparation.AllocationAdjustmentSourcePlanItemDto;
import com.example.campuslife.entity.preparation.ApproveExpenseRequest;
import com.example.campuslife.entity.preparation.BudgetCategoryDto;
import com.example.campuslife.entity.preparation.CreatePreparationTaskRequest;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.FundAdvanceDebtDto;
import com.example.campuslife.entity.preparation.OrganizerDto;
import com.example.campuslife.entity.preparation.PreparationDashboardDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SupervisorPreparationSectionActivity extends AppCompatActivity {

    public static final String EXTRA_SECTION = "section";
    public static final String SECTION_TASKS = "tasks";
    public static final String SECTION_BUDGET = "budget";
    public static final String SECTION_ADVANCE = "advance";
    public static final String SECTION_EXPENSE = "expense";
    public static final String SECTION_PEOPLE = "people";
    public static final String SECTION_ADJUSTMENT = "adjustment";

    private static final DateTimeFormatter API_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
    private static final DateTimeFormatter DISPLAY_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault());

    private long activityId;
    private long studentId = -1;
    private boolean isPrepSupervisor = false;
    private String sectionType = SECTION_TASKS;

    private ProgressBar progress;
    private ShapeableImageView imgBanner;
    private TextView tvToolbarTitle;
    private TextView tvToolbarSubtitle;
    private TextView tvName;
    private TextView tvRoleBadge;
    private TextView tvTime;
    private TextView tvLocation;

    private LinearLayout layoutTaskHeader;
    private TextView tvTaskSectionTitle;
    private TextView tvEmpty;
    private TextView btnViewAllTask;
    private RecyclerView rvTasks;
    private MaterialButton btnCreateTask;

    private TextView tvSupervisorFundAdvanceLoading;
    private TextView tvSupervisorRequestedEmpty;
    private TextView tvSupervisorHoldingEmpty;
    private TextView tvSupervisorDebtEmpty;
    private TextView tvAdjustmentLoading;
    private TextView tvAdjustmentEmpty;
    private TextView tvBudgetLoading;
    private TextView tvBudgetEmpty;
    private TextView tvBudgetTotal;
    private TextView tvBudgetUsed;
    private TextView tvBudgetRemaining;
    private TextView tvBudgetCategoryCount;
    private TextView tvOrganizerAccessSummary;
    private TextView tvOrganizerAccessLoading;
    private TextView tvOrganizerAccessEmpty;
    private TextView tvAdminExpenseSummary;
    private TextView tvAdminExpenseLoading;
    private TextView tvAdminExpenseEmpty;
    private AutoCompleteTextView actAdminExpenseFilter;
    private AutoCompleteTextView actAdjustmentFilter;

    private LinearLayout layoutBudgetOverview;
    private LinearLayout layoutBudgetSummary;
    private LinearLayout layoutBudgetCategories;
    private LinearLayout layoutOrganizerAccess;
    private LinearLayout layoutOrganizerAccessRows;
    private LinearLayout layoutSupervisorFundAdvanceReview;
    private LinearLayout layoutSupervisorRequestedAdvances;
    private LinearLayout layoutSupervisorHoldingAdvances;
    private LinearLayout layoutSupervisorDebts;
    private LinearLayout layoutAdjustmentReview;
    private LinearLayout layoutAdjustmentRequests;
    private LinearLayout layoutAdminExpenseReview;
    private LinearLayout layoutPendingAdminExpenses;
    private LinearLayout layoutCompletedAdminExpenses;

    private PreparationTaskAdapter taskAdapter;
    private final List<OrganizerDto> organizerPool = new ArrayList<>();
    private final List<PreparationTaskDto> dashboardTasks = new ArrayList<>();
    private final List<AdvanceHistoryDto> supervisorFundAdvances = new ArrayList<>();
    private final List<FundAdvanceDebtDto> supervisorFundAdvanceDebts = new ArrayList<>();
    private final List<AllocationAdjustmentRequestDto> adjustmentRequests = new ArrayList<>();
    private final List<ExpenseDto> adminExpenses = new ArrayList<>();
    private final List<BudgetCategoryDto> budgetCategories = new ArrayList<>();
    private final Map<Long, List<AllocationAdjustmentDecisionSourceRequest>> decisionSourcesByRequest = new HashMap<>();
    private final Map<Long, Boolean> sourcePlanLoadedByRequest = new HashMap<>();
    private final Map<Long, Boolean> sourcePlanLoadingByRequest = new HashMap<>();
    private final Map<Long, String> sourcePlanErrorByRequest = new HashMap<>();
    private boolean loadingFundAdvances = false;
    private boolean loadingFundAdvanceDebts = false;
    private boolean loadingAdjustments = false;
    private boolean loadingBudgetOverview = false;
    private boolean loadingOrganizerAccess = false;
    private boolean loadingAdminExpenses = false;
    private Double activityBudgetTotalAmount = 0d;
    private String expenseFilter = "ALL";
    private String adjustmentFilter = "ALL";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_supervisor_preparation_section);

        activityId = getIntent().getLongExtra("activityId", -1);
        if (activityId <= 0) {
            toast("Thiếu activityId");
            finish();
            return;
        }

        sectionType = safe(getIntent().getStringExtra(EXTRA_SECTION));
        if (sectionType.isEmpty()) {
            sectionType = SECTION_TASKS;
        }

        bindViews();
        setupSectionUi();
        setupClicks();
        setupSupervisorExpenseFilter();
        setupAdjustmentFilter();

        loadHeader();
        loadProfileAndVerifySupervisor();
    }

    private void bindViews() {
        progress = findViewById(R.id.progress);
        imgBanner = findViewById(R.id.imgBanner);
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        tvToolbarSubtitle = findViewById(R.id.tvToolbarSubtitle);
        tvName = findViewById(R.id.tvName);
        tvRoleBadge = findViewById(R.id.tvRoleBadge);
        tvTime = findViewById(R.id.tvTime);
        tvLocation = findViewById(R.id.tvLocation);

        layoutTaskHeader = findViewById(R.id.layoutTaskHeader);
        tvTaskSectionTitle = findViewById(R.id.tvTaskSectionTitle);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnViewAllTask = findViewById(R.id.btnViewAllTask);
        rvTasks = findViewById(R.id.rvTasks);
        btnCreateTask = findViewById(R.id.btnCreateTask);

        tvSupervisorFundAdvanceLoading = findViewById(R.id.tvSupervisorFundAdvanceLoading);
        tvSupervisorRequestedEmpty = findViewById(R.id.tvSupervisorRequestedEmpty);
        tvSupervisorHoldingEmpty = findViewById(R.id.tvSupervisorHoldingEmpty);
        tvSupervisorDebtEmpty = findViewById(R.id.tvSupervisorDebtEmpty);
        tvAdjustmentLoading = findViewById(R.id.tvAdjustmentLoading);
        tvAdjustmentEmpty = findViewById(R.id.tvAdjustmentEmpty);
        tvBudgetLoading = findViewById(R.id.tvBudgetLoading);
        tvBudgetEmpty = findViewById(R.id.tvBudgetEmpty);
        tvBudgetTotal = findViewById(R.id.tvBudgetTotal);
        tvBudgetUsed = findViewById(R.id.tvBudgetUsed);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        tvBudgetCategoryCount = findViewById(R.id.tvBudgetCategoryCount);
        tvOrganizerAccessSummary = findViewById(R.id.tvOrganizerAccessSummary);
        tvOrganizerAccessLoading = findViewById(R.id.tvOrganizerAccessLoading);
        tvOrganizerAccessEmpty = findViewById(R.id.tvOrganizerAccessEmpty);
        tvAdminExpenseSummary = findViewById(R.id.tvAdminExpenseSummary);
        tvAdminExpenseLoading = findViewById(R.id.tvAdminExpenseLoading);
        tvAdminExpenseEmpty = findViewById(R.id.tvAdminExpenseEmpty);
        actAdminExpenseFilter = findViewById(R.id.actAdminExpenseFilter);
        actAdjustmentFilter = findViewById(R.id.actAdjustmentFilter);

        layoutBudgetOverview = findViewById(R.id.layoutBudgetOverview);
        layoutBudgetSummary = findViewById(R.id.layoutBudgetSummary);
        layoutBudgetCategories = findViewById(R.id.layoutBudgetCategories);
        layoutOrganizerAccess = findViewById(R.id.layoutOrganizerAccess);
        layoutOrganizerAccessRows = findViewById(R.id.layoutOrganizerAccessRows);
        layoutSupervisorFundAdvanceReview = findViewById(R.id.layoutSupervisorFundAdvanceReview);
        layoutSupervisorRequestedAdvances = findViewById(R.id.layoutSupervisorRequestedAdvances);
        layoutSupervisorHoldingAdvances = findViewById(R.id.layoutSupervisorHoldingAdvances);
        layoutSupervisorDebts = findViewById(R.id.layoutSupervisorDebts);
        layoutAdjustmentReview = findViewById(R.id.layoutAdjustmentReview);
        layoutAdjustmentRequests = findViewById(R.id.layoutAdjustmentRequests);
        layoutAdminExpenseReview = findViewById(R.id.layoutAdminExpenseReview);
        layoutPendingAdminExpenses = findViewById(R.id.layoutPendingAdminExpenses);
        layoutCompletedAdminExpenses = findViewById(R.id.layoutCompletedAdminExpenses);
    }

    private void setupSectionUi() {
        tvToolbarTitle.setText(getScreenTitle());
        tvToolbarSubtitle.setText(getScreenSubtitle());
        tvRoleBadge.setText(getScreenTitle());

        boolean isTaskSection = isTaskSection();
        layoutTaskHeader.setVisibility(isTaskSection ? View.VISIBLE : View.GONE);
        btnCreateTask.setVisibility(isTaskSection ? View.VISIBLE : View.GONE);
        rvTasks.setVisibility(isTaskSection ? View.VISIBLE : View.GONE);
        tvEmpty.setVisibility(View.GONE);
        btnViewAllTask.setVisibility(View.GONE);
        tvTaskSectionTitle.setText(getScreenTitle());

        layoutBudgetOverview.setVisibility(View.GONE);
        layoutOrganizerAccess.setVisibility(View.GONE);
        layoutSupervisorFundAdvanceReview.setVisibility(View.GONE);
        layoutAdjustmentReview.setVisibility(View.GONE);
        layoutAdminExpenseReview.setVisibility(View.GONE);
    }

    private void setupClicks() {
        ImageView btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        if (rvTasks != null) {
            rvTasks.setLayoutManager(new LinearLayoutManager(this));
            rvTasks.setNestedScrollingEnabled(false);
        }

        btnViewAllTask.setOnClickListener(v -> {
            if (taskAdapter == null || !taskAdapter.canExpand()) {
                return;
            }
            taskAdapter.setExpanded(!taskAdapter.isExpanded());
            updateTaskToggleText();
        });

        btnCreateTask.setOnClickListener(v -> showCreateTaskDialog());
        btnCreateTask.setEnabled(false);
        btnCreateTask.setAlpha(0.7f);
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

                Glide.with(SupervisorPreparationSectionActivity.this)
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
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<OrganizerDto> organizers = resp.body().getBody();
                            organizerPool.clear();
                            if (organizers != null) {
                                organizerPool.addAll(organizers);
                            }
                            isPrepSupervisor = isCurrentUserPrepSupervisor(organizers);
                            renderOrganizerAccessSection();
                        }

                        if (!isPrepSupervisor) {
                            showLoading(false);
                            toast("Bạn không có quyền supervisor cho hoạt động này");
                            finish();
                            return;
                        }

                        if (isTaskSection()) {
                            btnCreateTask.setEnabled(true);
                            btnCreateTask.setAlpha(1f);
                            setupRecycler();
                        }

                        loadDashboardData();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<OrganizerDto>>> call, Throwable t) {
                        showLoading(false);
                        renderOrganizerAccessSection();
                        toast("Không thể xác minh quyền supervisor");
                        finish();
                    }
                });
    }

    private void setupRecycler() {
        taskAdapter = new PreparationTaskAdapter(activityId, studentId, true, (task, newStatus) -> {
        });
        rvTasks.setAdapter(taskAdapter);
        updateTaskToggleText();
    }

    private void loadDashboardData() {
        showLoading(true);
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

                        bindTasks(tasks);
                        refreshSelectedSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationDashboardDto>> call, Throwable t) {
                        showLoading(false);
                        bindTasks(new ArrayList<>());
                        refreshSelectedSection();
                    }
                });
    }

    private void bindTasks(List<PreparationTaskDto> tasks) {
        dashboardTasks.clear();
        if (tasks != null) {
            dashboardTasks.addAll(tasks);
        }

        if (!isTaskSection() || taskAdapter == null) {
            return;
        }

        taskAdapter.submit(tasks);
        if (tasks != null && !tasks.isEmpty()) {
            tvEmpty.setVisibility(View.GONE);
            rvTasks.setVisibility(View.VISIBLE);
            updateTaskToggleText();
        } else {
            tvEmpty.setText("Chưa có công việc nào trong hoạt động này.");
            tvEmpty.setVisibility(View.VISIBLE);
            rvTasks.setVisibility(View.GONE);
            btnViewAllTask.setVisibility(View.GONE);
        }
    }

    private void refreshSelectedSection() {
        if (isBudgetSection()) {
            if (getFinancialTasks().isEmpty()) {
                loadingBudgetOverview = false;
                renderBudgetOverviewSection();
                return;
            }
            loadBudgetCategories();
            return;
        }

        if (isAdvanceSection()) {
            if (getFinancialTasks().isEmpty()) {
                loadingFundAdvances = false;
                loadingFundAdvanceDebts = false;
                renderFundAdvanceReviewSection();
                return;
            }
            loadFundAdvanceReviewData();
            return;
        }

        if (isExpenseSection()) {
            if (getFinancialTasks().isEmpty()) {
                loadingAdminExpenses = false;
                renderAdminExpenseSection();
                return;
            }
            loadAdminExpenses();
            return;
        }

        if (isAdjustmentSection()) {
            if (getFinancialTasks().isEmpty()) {
                loadingBudgetOverview = false;
                loadingAdjustments = false;
                renderBudgetOverviewSection();
                renderAdjustmentRequestsSection();
                return;
            }
            loadBudgetCategories();
            loadAdjustmentRequests();
            return;
        }

        if (isPeopleSection()) {
            renderOrganizerAccessSection();
        }
    }

    private void updateTaskToggleText() {
        if (btnViewAllTask == null || taskAdapter == null) {
            return;
        }
        if (!taskAdapter.canExpand()) {
            btnViewAllTask.setVisibility(View.GONE);
            return;
        }
        btnViewAllTask.setVisibility(View.VISIBLE);
            btnViewAllTask.setText(taskAdapter.isExpanded() ? "Thu gọn" : "Tất cả");
    }

    private void setupExpenseFilter() {
        setupSupervisorExpenseFilter();
    }

    private void setupSupervisorExpenseFilter() {
        if (actAdminExpenseFilter == null) {
            return;
        }

        actAdminExpenseFilter.setVisibility(isExpenseSection() ? View.VISIBLE : View.GONE);
        if (!isExpenseSection()) {
            return;
        }

        String[] labels = {"Tất cả", "Chờ duyệt", "Đã duyệt", "Từ chối"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                labels
        );
        actAdminExpenseFilter.setAdapter(adapter);
        actAdminExpenseFilter.setText(labels[0], false);
        actAdminExpenseFilter.setOnClickListener(v -> actAdminExpenseFilter.showDropDown());
        actAdminExpenseFilter.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                actAdminExpenseFilter.showDropDown();
            }
        });
        actAdminExpenseFilter.setOnItemClickListener((parent, view, position, id) -> {
            switch (position) {
                case 1:
                    expenseFilter = "PENDING_ADMIN";
                    break;
                case 2:
                    expenseFilter = "APPROVED";
                    break;
                case 3:
                    expenseFilter = "REJECTED";
                    break;
                case 0:
                default:
                    expenseFilter = "ALL";
                    break;
            }
            loadAdminExpenses();
        });
    }

    private void setupAdjustmentFilter() {
        if (actAdjustmentFilter == null) {
            return;
        }

        actAdjustmentFilter.setVisibility(isAdjustmentSection() ? View.VISIBLE : View.GONE);
        if (!isAdjustmentSection()) {
            return;
        }

        String[] labels = {"Tất cả", "Chờ xử lý", "Đã duyệt", "Từ chối"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                labels
        );
        actAdjustmentFilter.setAdapter(adapter);
        actAdjustmentFilter.setText(labels[0], false);
        actAdjustmentFilter.setOnClickListener(v -> actAdjustmentFilter.showDropDown());
        actAdjustmentFilter.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                actAdjustmentFilter.showDropDown();
            }
        });
        actAdjustmentFilter.setOnItemClickListener((parent, view, position, id) -> {
            switch (position) {
                case 1:
                    adjustmentFilter = "PENDING";
                    break;
                case 2:
                    adjustmentFilter = "APPROVED";
                    break;
                case 3:
                    adjustmentFilter = "REJECTED";
                    break;
                case 0:
                default:
                    adjustmentFilter = "ALL";
                    break;
            }
            loadAdjustmentRequests();
        });
    }

    private List<PreparationTaskDto> getFinancialTasks() {
        List<PreparationTaskDto> tasks = new ArrayList<>();
        for (PreparationTaskDto task : dashboardTasks) {
            if (task != null && task.isFinancial() && task.getId() != null) {
                tasks.add(task);
            }
        }
        return tasks;
    }

    private void loadBudgetCategories() {
        loadingBudgetOverview = true;
        renderBudgetOverviewSection();
        ApiClient.finance(this)
                .getActivityBudget(activityId)
                .enqueue(new Callback<ApiResponse<ActivityBudgetDetailDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivityBudgetDetailDto>> call,
                            Response<ApiResponse<ActivityBudgetDetailDto>> resp) {
                        budgetCategories.clear();
                        activityBudgetTotalAmount = 0d;
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            ActivityBudgetDetailDto data = resp.body().getBody();
                            if (data != null) {
                                activityBudgetTotalAmount = data.getTotalAmount();
                                budgetCategories.addAll(data.getCategories());
                            }
                        }
                        loadingBudgetOverview = false;
                        renderBudgetOverviewSection();
                        renderAdjustmentRequestsSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityBudgetDetailDto>> call, Throwable t) {
                        budgetCategories.clear();
                        activityBudgetTotalAmount = 0d;
                        loadingBudgetOverview = false;
                        renderBudgetOverviewSection();
                        renderAdjustmentRequestsSection();
                    }
                });
    }

    private void renderBudgetOverviewSection() {
        if (layoutBudgetOverview == null || layoutBudgetCategories == null) {
            return;
        }

        boolean visible = isBudgetSection();
        layoutBudgetOverview.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }

        if (tvBudgetLoading != null) {
            tvBudgetLoading.setVisibility(loadingBudgetOverview ? View.VISIBLE : View.GONE);
        }

        boolean noFinancialTasks = getFinancialTasks().isEmpty();
        boolean isEmpty = !loadingBudgetOverview && (noFinancialTasks || budgetCategories.isEmpty());
        if (tvBudgetEmpty != null) {
            tvBudgetEmpty.setText(noFinancialTasks
                    ? "Chưa có công việc tài chính cho hoạt động này."
                    : "Chưa có dữ liệu ngân sách cho hoạt động này.");
            tvBudgetEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        }
        if (layoutBudgetSummary != null) {
            layoutBudgetSummary.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }

        double total = activityBudgetTotalAmount != null ? activityBudgetTotalAmount : 0d;
        if (total <= 0d) {
            for (BudgetCategoryDto category : budgetCategories) {
                total += valueOrZero(category != null ? category.getAllocatedAmount() : null);
            }
        }

        double used = 0d;
        double remaining = 0d;
        for (BudgetCategoryDto category : budgetCategories) {
            if (category == null) {
                continue;
            }
            used += valueOrZero(category.getUsedAmount());
            remaining += valueOrZero(category.getRemainingAmount());
        }

        tvBudgetTotal.setText("Tổng ngân sách: " + formatMoneyValue(total));
        tvBudgetUsed.setText("Đã sử dụng: " + formatMoneyValue(used));
        tvBudgetRemaining.setText("Còn lại: " + formatMoneyValue(remaining));
        tvBudgetCategoryCount.setText(budgetCategories.size() + " ví");

        layoutBudgetCategories.removeAllViews();
        if (isEmpty) {
            return;
        }

        List<BudgetCategoryDto> sortedCategories = new ArrayList<>(budgetCategories);
        Collections.sort(sortedCategories, (left, right) -> Double.compare(
                valueOrZero(right != null ? right.getAllocatedAmount() : null),
                valueOrZero(left != null ? left.getAllocatedAmount() : null)
        ));

        for (BudgetCategoryDto category : sortedCategories) {
            if (category == null) {
                continue;
            }

            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_budget_overview_category,
                    layoutBudgetCategories,
                    false
            );

            TextView tvCategoryName = row.findViewById(R.id.tvCategoryName);
            TextView tvCategoryAllocated = row.findViewById(R.id.tvCategoryAllocated);
            TextView tvCategoryMeta = row.findViewById(R.id.tvCategoryMeta);

            tvCategoryName.setText(safe(category.getName()).isEmpty() ? "Ví ngân sách" : category.getName());
            tvCategoryAllocated.setText(formatMoneyValue(category.getAllocatedAmount()));
            tvCategoryMeta.setText("Đã dùng: " + formatMoneyValue(category.getUsedAmount())
                    + " - Còn lại: " + formatMoneyValue(category.getRemainingAmount()));

            layoutBudgetCategories.addView(row);
        }
    }

    private void renderOrganizerAccessSection() {
        if (layoutOrganizerAccess == null || layoutOrganizerAccessRows == null) {
            return;
        }

        boolean visible = isPeopleSection() && isPrepSupervisor;
        layoutOrganizerAccess.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }

        if (tvOrganizerAccessLoading != null) {
            tvOrganizerAccessLoading.setVisibility(loadingOrganizerAccess ? View.VISIBLE : View.GONE);
        }

        int supervisorCount = 0;
        for (OrganizerDto organizer : organizerPool) {
            if (organizer != null && organizer.isPrepSupervisor()) {
                supervisorCount++;
            }
        }

        tvOrganizerAccessSummary.setText(
                organizerPool.size() + " thành viên ban tổ chức • " + supervisorCount + " supervisor"
        );
        boolean isEmpty = !loadingOrganizerAccess && organizerPool.isEmpty();
        tvOrganizerAccessEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);

        layoutOrganizerAccessRows.removeAllViews();
        if (isEmpty) {
            return;
        }

        List<OrganizerDto> sortedOrganizers = new ArrayList<>(organizerPool);
        Collections.sort(sortedOrganizers, (left, right) -> {
            boolean leftSupervisor = left != null && left.isPrepSupervisor();
            boolean rightSupervisor = right != null && right.isPrepSupervisor();
            if (leftSupervisor != rightSupervisor) {
                return rightSupervisor ? 1 : -1;
            }
            String leftName = left != null ? safe(left.getFullName()) : "";
            String rightName = right != null ? safe(right.getFullName()) : "";
            return leftName.compareToIgnoreCase(rightName);
        });

        for (OrganizerDto organizer : sortedOrganizers) {
            if (organizer == null || organizer.getStudentId() == null) {
                continue;
            }

            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_supervisor_organizer_access,
                    layoutOrganizerAccessRows,
                    false
            );

            bindOrganizerAccessRow(row, organizer);
            layoutOrganizerAccessRows.addView(row);
        }
    }

    private void bindOrganizerAccessRow(View row, OrganizerDto organizer) {
        TextView tvOrganizerName = row.findViewById(R.id.tvOrganizerName);
        TextView tvOrganizerMeta = row.findViewById(R.id.tvOrganizerMeta);
        TextView tvSupervisorBadge = row.findViewById(R.id.tvSupervisorBadge);
        MaterialButton btnToggleSupervisor = row.findViewById(R.id.btnToggleSupervisor);

        String name = safe(organizer.getFullName()).isEmpty()
                ? "#" + organizer.getStudentId()
                : organizer.getFullName();
        boolean isCurrentUser = organizer.getStudentId() == studentId;
        boolean isSupervisor = organizer.isPrepSupervisor();

        tvOrganizerName.setText(name);
        tvOrganizerMeta.setText("MSSV #" + organizer.getStudentId()
                + (isCurrentUser ? " • Bạn" : " • Organizer"));
        tvSupervisorBadge.setText(isSupervisor ? "Giám sát" : "Organizer");
        tvSupervisorBadge.setBackgroundResource(isSupervisor
                ? R.drawable.bg_student_preparation_all
                : R.drawable.bg_stat_blue_pill);
        tvSupervisorBadge.setTextColor(ContextCompat.getColor(this, R.color.primary_dark));

        btnToggleSupervisor.setVisibility(View.GONE);
        btnToggleSupervisor.setOnClickListener(null);
        if (!canManageSupervisorAccess()) {
            return;
        }

        btnToggleSupervisor.setVisibility(View.VISIBLE);
        if (isCurrentUser) {
            btnToggleSupervisor.setText("Hiện tại");
            btnToggleSupervisor.setEnabled(false);
            btnToggleSupervisor.setAlpha(0.7f);
            btnToggleSupervisor.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.gray_light));
            btnToggleSupervisor.setTextColor(ContextCompat.getColor(this, R.color.white));
            return;
        }

        btnToggleSupervisor.setEnabled(true);
        btnToggleSupervisor.setAlpha(1f);
        if (isSupervisor) {
            btnToggleSupervisor.setText("Thu hồi");
            btnToggleSupervisor.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.red));
            btnToggleSupervisor.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnToggleSupervisor.setOnClickListener(v -> confirmSupervisorAccessChange(organizer, false));
        } else {
            btnToggleSupervisor.setText("Cấp quyền");
            btnToggleSupervisor.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_dark));
            btnToggleSupervisor.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnToggleSupervisor.setOnClickListener(v -> confirmSupervisorAccessChange(organizer, true));
        }
    }

    private void confirmSupervisorAccessChange(OrganizerDto organizer, boolean grant) {
        if (!canManageSupervisorAccess()) {
            toast("Chỉ admin hoặc manager mới được cấp hoặc thu hồi quyền supervisor.");
            return;
        }
        if (organizer == null || organizer.getStudentId() == null) {
            return;
        }

        String name = safe(organizer.getFullName()).isEmpty()
                ? "#" + organizer.getStudentId()
                : organizer.getFullName();

        new AlertDialog.Builder(this)
                .setTitle(grant ? "Cấp quyền giám sát" : "Thu hồi quyền giám sát")
                .setMessage((grant ? "Cấp" : "Thu hồi") + " quyền supervisor cho " + name + "?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(grant ? "Cấp quyền" : "Thu hồi",
                        (dialog, which) -> updateSupervisorAccess(organizer.getStudentId(), grant))
                .show();
    }

    private void updateSupervisorAccess(Long organizerStudentId, boolean grant) {
        if (!canManageSupervisorAccess()) {
            toast("Chỉ admin hoặc manager mới được cấp hoặc thu hồi quyền supervisor.");
            return;
        }
        if (organizerStudentId == null || organizerStudentId <= 0) {
            return;
        }

        loadingOrganizerAccess = true;
        renderOrganizerAccessSection();

        Call<ApiResponse<Object>> call = grant
                ? ApiClient.preparation(this).grantPrepSupervisor(activityId, organizerStudentId)
                : ApiClient.preparation(this).revokePrepSupervisor(activityId, organizerStudentId);

        call.enqueue(new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> resp) {
                loadingOrganizerAccess = false;
                if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                    toast(grant ? "Đã cấp quyền giám sát" : "Đã thu hồi quyền giám sát");
                    reloadOrganizerAccess();
                    return;
                }

                renderOrganizerAccessSection();
                toast(extractResponseMessage(resp, "Không thể cập nhật quyền giám sát"));
            }

            @Override
            public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                loadingOrganizerAccess = false;
                renderOrganizerAccessSection();
                toast("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    private void reloadOrganizerAccess() {
        loadingOrganizerAccess = true;
        renderOrganizerAccessSection();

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
                        }
                        loadingOrganizerAccess = false;
                        renderOrganizerAccessSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<OrganizerDto>>> call, Throwable t) {
                        loadingOrganizerAccess = false;
                        renderOrganizerAccessSection();
                        toast("Không thể tải lại danh sách thành viên");
                    }
                });
    }

    private void loadFundAdvanceReviewData() {
        List<PreparationTaskDto> financialTasks = getFinancialTasks();
        supervisorFundAdvances.clear();
        supervisorFundAdvanceDebts.clear();

        if (financialTasks.isEmpty()) {
            loadingFundAdvances = false;
            loadingFundAdvanceDebts = false;
            renderFundAdvanceReviewSection();
            return;
        }

        loadingFundAdvances = true;
        loadingFundAdvanceDebts = true;
        renderFundAdvanceReviewSection();

        final int[] pendingCalls = {financialTasks.size()};
        for (PreparationTaskDto task : financialTasks) {
            if (task == null || task.getId() == null) {
                pendingCalls[0] -= 1;
                if (pendingCalls[0] <= 0) {
                    loadingFundAdvances = false;
                    renderFundAdvanceReviewSection();
                }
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
                                    supervisorFundAdvances.addAll(items);
                                }
                            }
                            pendingCalls[0] -= 1;
                            if (pendingCalls[0] <= 0) {
                                loadingFundAdvances = false;
                                renderFundAdvanceReviewSection();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                            pendingCalls[0] -= 1;
                            if (pendingCalls[0] <= 0) {
                                loadingFundAdvances = false;
                                renderFundAdvanceReviewSection();
                            }
                        }
                    });
        }

        ApiClient.finance(this)
                .getFundAdvanceDebts(activityId, null)
                .enqueue(new Callback<ApiResponse<List<FundAdvanceDebtDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<FundAdvanceDebtDto>>> call,
                            Response<ApiResponse<List<FundAdvanceDebtDto>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<FundAdvanceDebtDto> items = resp.body().getBody();
                            if (items != null) {
                                supervisorFundAdvanceDebts.addAll(items);
                            }
                        }
                        loadingFundAdvanceDebts = false;
                        renderFundAdvanceReviewSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<FundAdvanceDebtDto>>> call, Throwable t) {
                        loadingFundAdvanceDebts = false;
                        renderFundAdvanceReviewSection();
                    }
                });
    }

    private void renderFundAdvanceReviewSection() {
        if (layoutSupervisorFundAdvanceReview == null || layoutSupervisorRequestedAdvances == null
                || layoutSupervisorHoldingAdvances == null || layoutSupervisorDebts == null) {
            return;
        }

        boolean visible = isAdvanceSection();
        layoutSupervisorFundAdvanceReview.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }

        boolean noFinancialTasks = getFinancialTasks().isEmpty();
        boolean isLoading = loadingFundAdvances || loadingFundAdvanceDebts;
        tvSupervisorFundAdvanceLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);

        List<AdvanceHistoryDto> requestedItems = filterFundAdvancesByStatus("REQUESTED");
        List<AdvanceHistoryDto> holdingItems = filterFundAdvancesByStatus("HOLDING");
        Map<Long, Double> debtByStudentId = buildDebtByStudentId();

        bindFundAdvanceGroup(layoutSupervisorRequestedAdvances, requestedItems, true, debtByStudentId);
        bindFundAdvanceGroup(layoutSupervisorHoldingAdvances, holdingItems, false, debtByStudentId);
        bindFundAdvanceDebtSummary();

        tvSupervisorRequestedEmpty.setText(noFinancialTasks
                ? "Chưa có công việc tài chính cho hoạt động này."
                : "Không có yêu cầu tạm ứng nào đang chờ duyệt.");
        tvSupervisorHoldingEmpty.setText(noFinancialTasks
                ? "Chưa có công việc tài chính cho hoạt động này."
                : "Không có khoản tạm ứng nào đang giữ.");
        tvSupervisorDebtEmpty.setText(noFinancialTasks
                ? "Chưa có công việc tài chính cho hoạt động này."
                : "Không có khoản giữ quỹ nào trong hoạt động này.");

        tvSupervisorRequestedEmpty.setVisibility(!isLoading && requestedItems.isEmpty() ? View.VISIBLE : View.GONE);
        tvSupervisorHoldingEmpty.setVisibility(!isLoading && holdingItems.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<AdvanceHistoryDto> filterFundAdvancesByStatus(String status) {
        List<AdvanceHistoryDto> filtered = new ArrayList<>();
        for (AdvanceHistoryDto item : supervisorFundAdvances) {
            if (item != null && status.equalsIgnoreCase(safe(item.getStatus()))) {
                filtered.add(item);
            }
        }
        return filtered;
    }

    private Map<Long, Double> buildDebtByStudentId() {
        Map<Long, Double> map = new HashMap<>();
        for (FundAdvanceDebtDto debt : supervisorFundAdvanceDebts) {
            if (debt == null || debt.getStudentId() == null) {
                continue;
            }
            map.put(debt.getStudentId(), parseAmountToDouble(debt.getHoldingAmount()));
        }
        return map;
    }

    private void bindFundAdvanceGroup(
            LinearLayout container,
            List<AdvanceHistoryDto> items,
            boolean requested,
            Map<Long, Double> debtByStudentId) {
        container.removeAllViews();
        for (AdvanceHistoryDto item : items) {
            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_supervisor_fund_advance,
                    container,
                    false
            );
            bindFundAdvanceRow(row, item, requested, debtByStudentId);
            container.addView(row);
        }
    }

    private void bindFundAdvanceRow(
            View row,
            AdvanceHistoryDto item,
            boolean requested,
            Map<Long, Double> debtByStudentId) {
        TextView tvHeadline = row.findViewById(R.id.tvHeadline);
        TextView tvMetaLineOne = row.findViewById(R.id.tvMetaLineOne);
        TextView tvMetaLineTwo = row.findViewById(R.id.tvMetaLineTwo);
        TextView tvWarning = row.findViewById(R.id.tvWarning);
        MaterialButton btnPrimary = row.findViewById(R.id.btnPrimary);
        MaterialButton btnSecondary = row.findViewById(R.id.btnSecondary);
        View layoutRoot = row.findViewById(R.id.layoutRoot);

        if (layoutRoot != null) {
            layoutRoot.setBackgroundResource(requested
                    ? R.drawable.bg_fund_advance_requested_item
                    : R.drawable.bg_fund_advance_holding_item);
        }

        String memberName = safe(item.getStudentName()).isEmpty()
                ? "#" + (item.getStudentId() != null ? item.getStudentId() : "-")
                : item.getStudentName();
        String walletName = safe(item.getCategoryName()).isEmpty() ? "Ví không xác định" : item.getCategoryName();
        String requestedBy = safe(item.getRequestedByName()).isEmpty()
                ? "#" + (item.getRequestedById() != null ? item.getRequestedById() : "-")
                : item.getRequestedByName();

        tvHeadline.setText(requested
                ? memberName + " - " + formatMoneyValue(item.getAmount())
                : memberName + " - Đang giữ: " + formatMoneyValue(item.getRemainingAmount()));
        tvMetaLineOne.setText("Công việc #" + (item.getTaskId() != null ? item.getTaskId() : "-")
                + " - Ví: " + walletName
                + " - Yêu cầu bởi: " + requestedBy);
        tvMetaLineTwo.setText(requested
                ? "Tạo lúc: " + formatDateTime(item.getCreatedAt())
                : "Duyệt lúc: " + formatDateTime(item.getDecidedAt()));

        double holdingDebt = item.getStudentId() != null && debtByStudentId.containsKey(item.getStudentId())
                ? debtByStudentId.get(item.getStudentId())
                : 0d;
        boolean showWarning = requested && holdingDebt > 0d;
        tvWarning.setVisibility(showWarning ? View.VISIBLE : View.GONE);
        if (showWarning) {
            tvWarning.setText("Thành viên này vẫn còn khoản tạm ứng chưa hoàn trong hoạt động.");
        }

        if (requested) {
            btnPrimary.setText("Duyệt");
            btnPrimary.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnPrimary.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_dark));
            btnPrimary.setEnabled(!showWarning);
            btnPrimary.setAlpha(showWarning ? 0.5f : 1f);
            btnPrimary.setOnClickListener(showWarning ? null : v -> confirmFundAdvanceDecision(item, true));

            btnSecondary.setVisibility(View.VISIBLE);
            btnSecondary.setEnabled(true);
            btnSecondary.setAlpha(1f);
            btnSecondary.setOnClickListener(v -> confirmFundAdvanceDecision(item, false));
        } else {
            btnPrimary.setText("Xác nhận hoàn");
            btnPrimary.setTextColor(ContextCompat.getColor(this, R.color.primary_dark));
            btnPrimary.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.blue_light));
            btnPrimary.setEnabled(true);
            btnPrimary.setAlpha(1f);
            btnPrimary.setOnClickListener(v -> confirmReturnFundAdvance(item));

            btnSecondary.setVisibility(View.GONE);
        }
    }

    private void bindFundAdvanceDebtSummary() {
        layoutSupervisorDebts.removeAllViews();

        List<FundAdvanceDebtDto> positiveDebts = new ArrayList<>();
        for (FundAdvanceDebtDto debt : supervisorFundAdvanceDebts) {
            if (debt != null && parseAmountToDouble(debt.getHoldingAmount()) > 0d) {
                positiveDebts.add(debt);
            }
        }

        Collections.sort(positiveDebts, (left, right) -> Double.compare(
                parseAmountToDouble(right != null ? right.getHoldingAmount() : null),
                parseAmountToDouble(left != null ? left.getHoldingAmount() : null)
        ));

        for (FundAdvanceDebtDto debt : positiveDebts) {
            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_fund_advance_debt,
                    layoutSupervisorDebts,
                    false
            );
            TextView tvStudentName = row.findViewById(R.id.tvStudentName);
            TextView tvHoldingAmount = row.findViewById(R.id.tvHoldingAmount);

            tvStudentName.setText(safe(debt.getStudentName()).isEmpty()
                    ? "#" + (debt.getStudentId() != null ? debt.getStudentId() : "-")
                    : debt.getStudentName());
            tvHoldingAmount.setText(formatMoneyText(debt.getHoldingAmount()));
            layoutSupervisorDebts.addView(row);
        }

        if (tvSupervisorDebtEmpty != null) {
            tvSupervisorDebtEmpty.setVisibility(!loadingFundAdvanceDebts && positiveDebts.isEmpty()
                    ? View.VISIBLE
                    : View.GONE);
        }
    }

    private void confirmFundAdvanceDecision(AdvanceHistoryDto item, boolean approved) {
        if (item == null || item.getId() == null) {
            return;
        }

        String memberName = safe(item.getStudentName()).isEmpty() ? "thành viên này" : item.getStudentName();
        String amount = formatMoneyValue(item.getAmount());

        new AlertDialog.Builder(this)
                .setTitle(approved ? "Duyệt tạm ứng" : "Từ chối tạm ứng")
                .setMessage((approved ? "Duyệt" : "Từ chối") + " yêu cầu của " + memberName + " với số tiền " + amount + "?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(approved ? "Duyệt" : "Từ chối",
                        (dialog, which) -> decideFundAdvance(item.getId(), approved))
                .show();
    }

    private void confirmReturnFundAdvance(AdvanceHistoryDto item) {
        if (item == null || item.getId() == null) {
            return;
        }

        String memberName = safe(item.getStudentName()).isEmpty() ? "thành viên này" : item.getStudentName();
        String remaining = formatMoneyValue(item.getRemainingAmount());

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận hoàn tạm ứng")
                .setMessage("Xác nhận " + memberName + " đã hoàn " + remaining + " để tất toán khoản này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xác nhận", (dialog, which) -> returnFundAdvance(item.getId()))
                .show();
    }

    private void decideFundAdvance(Long fundAdvanceId, boolean approved) {
        showLoading(true);
        ApiClient.finance(this)
                .adminDecideFundAdvance(fundAdvanceId, new ApproveExpenseRequest(approved))
                .enqueue(new Callback<ApiResponse<AdvanceHistoryDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<AdvanceHistoryDto>> call,
                            Response<ApiResponse<AdvanceHistoryDto>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast(approved ? "Đã duyệt tạm ứng" : "Đã từ chối tạm ứng");
                            loadFundAdvanceReviewData();
                            return;
                        }

                        toast(extractResponseMessage(resp, "Không thể cập nhật yêu cầu tạm ứng"));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AdvanceHistoryDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void returnFundAdvance(Long fundAdvanceId) {
        showLoading(true);
        ApiClient.finance(this)
                .returnFundAdvance(fundAdvanceId)
                .enqueue(new Callback<ApiResponse<AdvanceHistoryDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<AdvanceHistoryDto>> call,
                            Response<ApiResponse<AdvanceHistoryDto>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Đã xác nhận hoàn tạm ứng");
                            loadFundAdvanceReviewData();
                            return;
                        }

                        toast(extractResponseMessage(resp, "Không thể tất toán khoản tạm ứng này"));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AdvanceHistoryDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void loadAdjustmentRequests() {
        loadingAdjustments = true;
        adjustmentRequests.clear();
        renderAdjustmentRequestsSection();

        String status = "ALL".equals(adjustmentFilter) ? null : adjustmentFilter;
        ApiClient.finance(this)
                .listAllocationAdjustmentRequests(activityId, status)
                .enqueue(new Callback<ApiResponse<List<AllocationAdjustmentRequestDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<AllocationAdjustmentRequestDto>>> call,
                            Response<ApiResponse<List<AllocationAdjustmentRequestDto>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<AllocationAdjustmentRequestDto> items = resp.body().getBody();
                            if (items != null) {
                                adjustmentRequests.addAll(items);
                            }
                        }
                        loadingAdjustments = false;
                        renderAdjustmentRequestsSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AllocationAdjustmentRequestDto>>> call, Throwable t) {
                        loadingAdjustments = false;
                        renderAdjustmentRequestsSection();
                    }
                });
    }

    private void renderAdjustmentRequestsSection() {
        if (layoutAdjustmentReview == null || layoutAdjustmentRequests == null) {
            return;
        }

        boolean visible = isAdjustmentSection();
        layoutAdjustmentReview.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }

        boolean noFinancialTasks = getFinancialTasks().isEmpty();
        tvAdjustmentLoading.setVisibility(loadingAdjustments ? View.VISIBLE : View.GONE);
        tvAdjustmentEmpty.setText(noFinancialTasks
                ? "Chưa có công việc tài chính cho hoạt động này."
                : "Chưa có yêu cầu điều chỉnh phân bổ.");
        tvAdjustmentEmpty.setText(noFinancialTasks
                ? "Chưa có công việc tài chính cho hoạt động này."
                : ("ALL".equals(adjustmentFilter)
                ? "Chưa có yêu cầu điều chỉnh phân bổ."
                : "Không có yêu cầu phù hợp với bộ lọc hiện tại."));
        tvAdjustmentEmpty.setVisibility(!loadingAdjustments && adjustmentRequests.isEmpty() ? View.VISIBLE : View.GONE);

        layoutAdjustmentRequests.removeAllViews();
        for (AllocationAdjustmentRequestDto request : adjustmentRequests) {
            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_adjustment_request,
                    layoutAdjustmentRequests,
                    false
            );
            bindAdjustmentRequestRow(row, request);
            layoutAdjustmentRequests.addView(row);
        }
    }

    private void bindAdjustmentRequestRow(View row, AllocationAdjustmentRequestDto request) {
        if (request == null || request.getId() == null) {
            return;
        }

        TextView tvTaskTitle = row.findViewById(R.id.tvTaskTitle);
        TextView tvAmount = row.findViewById(R.id.tvAmount);
        TextView tvDescription = row.findViewById(R.id.tvDescription);
        TextView tvMeta = row.findViewById(R.id.tvMeta);
        TextView tvStatus = row.findViewById(R.id.tvStatus);
        LinearLayout layoutPendingArea = row.findViewById(R.id.layoutPendingArea);
        MaterialButton btnLoadSourcePlan = row.findViewById(R.id.btnLoadSourcePlan);
        MaterialButton btnAddSource = row.findViewById(R.id.btnAddSource);
        TextView tvSourcePlanError = row.findViewById(R.id.tvSourcePlanError);
        TextView tvNoSources = row.findViewById(R.id.tvNoSources);
        LinearLayout layoutSources = row.findViewById(R.id.layoutSources);
        LinearLayout layoutSourceSummary = row.findViewById(R.id.layoutSourceSummary);
        TextView tvSummaryTotal = row.findViewById(R.id.tvSummaryTotal);
        TextView tvSummaryRequested = row.findViewById(R.id.tvSummaryRequested);
        MaterialButton btnApprove = row.findViewById(R.id.btnApprove);
        MaterialButton btnReject = row.findViewById(R.id.btnReject);
        TextView tvApproveBlockReason = row.findViewById(R.id.tvApproveBlockReason);

        String taskTitle = findTaskTitle(request.getTaskId());
        String requesterName = safe(request.getRequestedByName()).isEmpty()
                ? "#" + (request.getRequestedById() != null ? request.getRequestedById() : "-")
                : request.getRequestedByName();

        tvTaskTitle.setText(taskTitle);
        tvAmount.setText("Số tiền yêu cầu: " + formatMoneyText(request.getAmount()));
        tvDescription.setText(safe(request.getDescription()).isEmpty() ? "-" : request.getDescription());
        tvMeta.setText("Yêu cầu bởi: " + requesterName + " - Tạo lúc: " + formatDateTime(request.getCreatedAt()));

        String status = safe(request.getStatus()).toUpperCase(Locale.ROOT);
        tvStatus.setText(status.isEmpty() ? "UNKNOWN" : status);
        applyAdjustmentStatusStyle(tvStatus, status);

        boolean pending = "PENDING".equals(status);
        layoutPendingArea.setVisibility(pending ? View.VISIBLE : View.GONE);
        if (!pending) {
            return;
        }

        boolean isSourcePlanLoading = Boolean.TRUE.equals(sourcePlanLoadingByRequest.get(request.getId()));
        boolean isSourcePlanLoaded = Boolean.TRUE.equals(sourcePlanLoadedByRequest.get(request.getId()));
        String sourcePlanError = sourcePlanErrorByRequest.get(request.getId());
        List<AllocationAdjustmentDecisionSourceRequest> sources = getDecisionSources(request.getId());

        btnLoadSourcePlan.setText(isSourcePlanLoading
                ? "Đang tải nguồn..."
                : (isSourcePlanLoaded ? "Tải lại phương án nguồn" : "Tải phương án nguồn"));
        btnLoadSourcePlan.setEnabled(!isSourcePlanLoading);
        btnLoadSourcePlan.setOnClickListener(v -> loadSourcePlanForRequest(request.getId()));
        btnAddSource.setOnClickListener(v -> showAdjustmentSourceEditor(request.getId(), -1));

        tvSourcePlanError.setVisibility(sourcePlanError != null && !sourcePlanError.trim().isEmpty()
                ? View.VISIBLE
                : View.GONE);
        if (tvSourcePlanError.getVisibility() == View.VISIBLE) {
            tvSourcePlanError.setText(sourcePlanError);
        }

        tvNoSources.setVisibility(sources.isEmpty() ? View.VISIBLE : View.GONE);
        layoutSources.removeAllViews();
        for (int i = 0; i < sources.size(); i++) {
            View sourceRow = LayoutInflater.from(this).inflate(
                    R.layout.item_adjustment_source,
                    layoutSources,
                    false
            );
            bindAdjustmentSourceRow(sourceRow, request.getId(), i, sources.get(i));
            layoutSources.addView(sourceRow);
        }

        double total = 0d;
        for (AllocationAdjustmentDecisionSourceRequest source : sources) {
            total += parseAmountToDouble(source.getAmount());
        }
        double requestedAmount = parseAmountToDouble(request.getAmount());
        boolean matched = Math.abs(total - requestedAmount) <= 0.0001d;

        layoutSourceSummary.setBackgroundResource(matched
                ? R.drawable.bg_adjustment_summary_match
                : R.drawable.bg_adjustment_summary_mismatch);
        int summaryTextColor = ContextCompat.getColor(this, matched ? R.color.green : R.color.dark_orange);
        tvSummaryTotal.setTextColor(summaryTextColor);
        tvSummaryRequested.setTextColor(summaryTextColor);
        tvSummaryTotal.setText("Tổng nguồn: " + formatMoneyValue(total));
        tvSummaryRequested.setText("Yêu cầu: " + formatMoneyText(request.getAmount())
                + (matched ? " - Khớp" : " - Chưa khớp"));

        String blockReason = getApproveBlockReason(request);
        boolean canApprove = blockReason == null;
        btnApprove.setEnabled(canApprove);
        btnApprove.setAlpha(canApprove ? 1f : 0.6f);
        btnApprove.setOnClickListener(v -> decideAdjustmentRequest(request, true));
        btnReject.setOnClickListener(v -> decideAdjustmentRequest(request, false));

        tvApproveBlockReason.setVisibility(canApprove ? View.GONE : View.VISIBLE);
        if (!canApprove) {
            tvApproveBlockReason.setText(blockReason);
        }
    }

    private void bindAdjustmentSourceRow(
            View row,
            long requestId,
            int sourceIndex,
            AllocationAdjustmentDecisionSourceRequest source) {
        TextView tvCategoryName = row.findViewById(R.id.tvCategoryName);
        TextView tvAmount = row.findViewById(R.id.tvAmount);
        MaterialButton btnEdit = row.findViewById(R.id.btnEdit);
        MaterialButton btnRemove = row.findViewById(R.id.btnRemove);

        tvCategoryName.setText(findBudgetCategoryName(source != null ? source.getCategoryId() : null));
        tvAmount.setText(formatMoneyText(source != null ? source.getAmount() : null));
        btnEdit.setOnClickListener(v -> showAdjustmentSourceEditor(requestId, sourceIndex));
        btnRemove.setOnClickListener(v -> removeDecisionSource(requestId, sourceIndex));
    }

    private void loadSourcePlanForRequest(long requestId) {
        sourcePlanLoadingByRequest.put(requestId, true);
        sourcePlanErrorByRequest.put(requestId, null);
        renderAdjustmentRequestsSection();

        ApiClient.finance(this)
                .getAllocationAdjustmentSourcePlan(requestId)
                .enqueue(new Callback<ApiResponse<List<AllocationAdjustmentSourcePlanItemDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<AllocationAdjustmentSourcePlanItemDto>>> call,
                            Response<ApiResponse<List<AllocationAdjustmentSourcePlanItemDto>>> resp) {
                        sourcePlanLoadingByRequest.put(requestId, false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<AllocationAdjustmentDecisionSourceRequest> normalized = new ArrayList<>();
                            List<AllocationAdjustmentSourcePlanItemDto> planItems = resp.body().getBody();
                            if (planItems != null) {
                                for (AllocationAdjustmentSourcePlanItemDto item : planItems) {
                                    normalized.add(new AllocationAdjustmentDecisionSourceRequest(
                                            item != null ? item.getCategoryId() : null,
                                            normalizeAmountInput(item != null ? item.getAmount() : null)
                                    ));
                                }
                            }
                            decisionSourcesByRequest.put(requestId, normalized);
                            sourcePlanLoadedByRequest.put(requestId, true);
                            sourcePlanErrorByRequest.put(requestId, null);
                            renderAdjustmentRequestsSection();
                            return;
                        }

                        String message = extractResponseMessage(resp, "Không thể tải phương án nguồn");
                        sourcePlanLoadedByRequest.put(requestId, false);
                        sourcePlanErrorByRequest.put(requestId, message);
                        toast(message);
                        renderAdjustmentRequestsSection();
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<List<AllocationAdjustmentSourcePlanItemDto>>> call,
                            Throwable t) {
                        sourcePlanLoadingByRequest.put(requestId, false);
                        sourcePlanLoadedByRequest.put(requestId, false);
                        sourcePlanErrorByRequest.put(requestId, t.getMessage());
                        toast(t.getMessage());
                        renderAdjustmentRequestsSection();
                    }
                });
    }

    private List<AllocationAdjustmentDecisionSourceRequest> getDecisionSources(long requestId) {
        List<AllocationAdjustmentDecisionSourceRequest> sources = decisionSourcesByRequest.get(requestId);
        return sources != null ? sources : new ArrayList<>();
    }

    private void showAdjustmentSourceEditor(long requestId, int sourceIndex) {
        if (budgetCategories.isEmpty()) {
            toast("Danh mục ngân sách hiện chưa khả dụng");
            return;
        }

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_task_allocate_budget, null, false);
        AutoCompleteTextView actSourceWallet = view.findViewById(R.id.actSourceWallet);
        EditText edtAllocateAmount = view.findViewById(R.id.edtAllocateAmount);

        List<String> options = new ArrayList<>();
        for (BudgetCategoryDto category : budgetCategories) {
            options.add(category != null ? safe(category.getName()) : "");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                options
        );
        actSourceWallet.setAdapter(adapter);
        actSourceWallet.setOnClickListener(v -> actSourceWallet.showDropDown());
        actSourceWallet.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                actSourceWallet.showDropDown();
            }
        });

        final BudgetCategoryDto[] selectedCategory = {null};
        List<AllocationAdjustmentDecisionSourceRequest> existingSources = getDecisionSources(requestId);
        if (sourceIndex >= 0 && sourceIndex < existingSources.size()) {
            AllocationAdjustmentDecisionSourceRequest existing = existingSources.get(sourceIndex);
            selectedCategory[0] = findBudgetCategory(existing.getCategoryId());
            if (selectedCategory[0] != null) {
                actSourceWallet.setText(safe(selectedCategory[0].getName()), false);
            }
            edtAllocateAmount.setText(normalizeAmountInput(existing.getAmount()));
        }

        actSourceWallet.setOnItemClickListener((parent, dropdownView, position, id) -> {
            if (position >= 0 && position < budgetCategories.size()) {
                selectedCategory[0] = budgetCategories.get(position);
                actSourceWallet.setError(null);
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(sourceIndex >= 0 ? "Chỉnh sửa nguồn" : "Thêm nguồn")
                .setView(view)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String amount = edtAllocateAmount.getText() != null
                            ? edtAllocateAmount.getText().toString().trim()
                            : "";
                    if (selectedCategory[0] == null || selectedCategory[0].getId() == null) {
                        actSourceWallet.setError("Vui lòng chọn ví nguồn");
                        return;
                    }
                    if (parseAmountToDouble(amount) <= 0d) {
                        edtAllocateAmount.setError("Vui lòng nhập số tiền lớn hơn 0");
                        return;
                    }

                    upsertDecisionSource(requestId, sourceIndex, selectedCategory[0].getId(), amount);
                    dialog.dismiss();
                }));

        dialog.show();
    }

    private void upsertDecisionSource(long requestId, int sourceIndex, Long categoryId, String amount) {
        List<AllocationAdjustmentDecisionSourceRequest> current = new ArrayList<>(getDecisionSources(requestId));
        AllocationAdjustmentDecisionSourceRequest source = new AllocationAdjustmentDecisionSourceRequest(
                categoryId,
                normalizeAmountInput(amount)
        );

        if (sourceIndex >= 0 && sourceIndex < current.size()) {
            current.set(sourceIndex, source);
        } else {
            current.add(source);
        }

        decisionSourcesByRequest.put(requestId, current);
        renderAdjustmentRequestsSection();
    }

    private void removeDecisionSource(long requestId, int sourceIndex) {
        List<AllocationAdjustmentDecisionSourceRequest> current = new ArrayList<>(getDecisionSources(requestId));
        if (sourceIndex < 0 || sourceIndex >= current.size()) {
            return;
        }
        current.remove(sourceIndex);
        decisionSourcesByRequest.put(requestId, current);
        renderAdjustmentRequestsSection();
    }

    private String getApproveBlockReason(AllocationAdjustmentRequestDto request) {
        if (request == null || request.getId() == null) {
            return "Yêu cầu không khả dụng.";
        }
        long requestId = request.getId();
        if (Boolean.TRUE.equals(sourcePlanLoadingByRequest.get(requestId))) {
            return "Đang tải phương án nguồn...";
        }
        if (!Boolean.TRUE.equals(sourcePlanLoadedByRequest.get(requestId))) {
            return "Hãy tải phương án nguồn trước khi duyệt.";
        }

        String sourcePlanError = sourcePlanErrorByRequest.get(requestId);
        if (sourcePlanError != null && !sourcePlanError.trim().isEmpty()) {
            return sourcePlanError;
        }

        List<AllocationAdjustmentDecisionSourceRequest> sources = getDecisionSources(requestId);
        if (sources.isEmpty()) {
            return "Chưa có nguồn. Hãy tải phương án nguồn trước khi duyệt.";
        }

        for (AllocationAdjustmentDecisionSourceRequest source : sources) {
            if (source == null || source.getCategoryId() == null || source.getCategoryId() <= 0
                    || parseAmountToDouble(source.getAmount()) <= 0d) {
                return "Mỗi nguồn cần có ví và số tiền lớn hơn 0.";
            }
        }

        double requestedAmount = parseAmountToDouble(request.getAmount());
        double total = 0d;
        for (AllocationAdjustmentDecisionSourceRequest source : sources) {
            total += parseAmountToDouble(source.getAmount());
        }
        if (Math.abs(total - requestedAmount) > 0.0001d) {
            return "Tổng nguồn phải bằng số tiền yêu cầu.";
        }

        return null;
    }

    private void decideAdjustmentRequest(AllocationAdjustmentRequestDto request, boolean approved) {
        if (request == null || request.getId() == null) {
            return;
        }

        String blockReason = approved ? getApproveBlockReason(request) : null;
        if (approved && blockReason != null) {
            toast(blockReason);
            return;
        }

        List<AllocationAdjustmentDecisionSourceRequest> sources = approved
                ? new ArrayList<>(getDecisionSources(request.getId()))
                : null;

        showLoading(true);
        ApiClient.finance(this)
                .adminDecideAllocationAdjustment(
                        request.getId(),
                        new AdminDecisionAllocationAdjustmentRequest(approved, sources)
                )
                .enqueue(new Callback<ApiResponse<AllocationAdjustmentRequestDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<AllocationAdjustmentRequestDto>> call,
                            Response<ApiResponse<AllocationAdjustmentRequestDto>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast(approved ? "Đã duyệt yêu cầu điều chỉnh" : "Đã từ chối yêu cầu điều chỉnh");
                            clearDecisionStateForRequest(request.getId());
                            loadAdjustmentRequests();
                            return;
                        }

                        toast(extractResponseMessage(resp, "Không thể cập nhật yêu cầu điều chỉnh"));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AllocationAdjustmentRequestDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void clearDecisionStateForRequest(long requestId) {
        decisionSourcesByRequest.remove(requestId);
        sourcePlanLoadedByRequest.remove(requestId);
        sourcePlanLoadingByRequest.remove(requestId);
        sourcePlanErrorByRequest.remove(requestId);
    }

    private void loadAdminExpenses() {
        loadingAdminExpenses = true;
        adminExpenses.clear();
        renderAdminExpenseSection();

        String status = "ALL".equals(expenseFilter)
                ? null
                : expenseFilter;
        ApiClient.finance(this)
                .listExpenses(activityId, status)
                .enqueue(new Callback<ApiResponse<List<ExpenseDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<ExpenseDto>>> call,
                            Response<ApiResponse<List<ExpenseDto>>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<ExpenseDto> items = resp.body().getBody();
                            if (items != null) {
                                adminExpenses.addAll(items);
                            }
                        }
                        loadingAdminExpenses = false;
                        renderAdminExpenseSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseDto>>> call, Throwable t) {
                        loadingAdminExpenses = false;
                        renderAdminExpenseSection();
                    }
                });
    }

    private void renderAdminExpenseSection() {
        if (layoutAdminExpenseReview == null || layoutPendingAdminExpenses == null || layoutCompletedAdminExpenses == null) {
            return;
        }

        boolean visible = isExpenseSection();
        layoutAdminExpenseReview.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            return;
        }

        List<ExpenseDto> pendingExpenses = new ArrayList<>();
        List<ExpenseDto> completedExpenses = new ArrayList<>();
        for (ExpenseDto expense : adminExpenses) {
            if (expense == null) {
                continue;
            }
            String normalizedStatus = safe(expense.getStatus()).toUpperCase(Locale.ROOT);
            if ("PENDING_ADMIN".equals(normalizedStatus)) {
                pendingExpenses.add(expense);
            } else {
                completedExpenses.add(expense);
            }
        }

        tvAdminExpenseLoading.setVisibility(loadingAdminExpenses ? View.VISIBLE : View.GONE);
        tvAdminExpenseSummary.setText(adminExpenses.isEmpty()
                ? "Không có khoản chi nào."
                : "Tổng số: " + adminExpenses.size() + " khoản chi");

        layoutPendingAdminExpenses.removeAllViews();
        layoutCompletedAdminExpenses.removeAllViews();
        boolean hasVisibleItems = false;

        if (("ALL".equals(expenseFilter) || "PENDING_ADMIN".equals(expenseFilter)) && !pendingExpenses.isEmpty()) {
            for (ExpenseDto expense : pendingExpenses) {
                View row = LayoutInflater.from(this).inflate(
                        R.layout.item_admin_expense_review,
                        layoutPendingAdminExpenses,
                        false
                );
                bindAdminExpenseRow(row, expense, true);
                layoutPendingAdminExpenses.addView(row);
                hasVisibleItems = true;
            }
        }

        if (("ALL".equals(expenseFilter) || "APPROVED".equals(expenseFilter) || "REJECTED".equals(expenseFilter))
                && !completedExpenses.isEmpty()) {
            for (ExpenseDto expense : completedExpenses) {
                String normalizedStatus = safe(expense.getStatus()).toUpperCase(Locale.ROOT);
                if ("APPROVED".equals(expenseFilter) && !"APPROVED".equals(normalizedStatus)) {
                    continue;
                }
                if ("REJECTED".equals(expenseFilter) && !"REJECTED".equals(normalizedStatus)) {
                    continue;
                }

                View row = LayoutInflater.from(this).inflate(
                        R.layout.item_admin_expense_review,
                        layoutCompletedAdminExpenses,
                        false
                );
                bindAdminExpenseRow(row, expense, false);
                layoutCompletedAdminExpenses.addView(row);
                hasVisibleItems = true;
            }
        }

        String emptyMessage;
        if (getFinancialTasks().isEmpty()) {
            emptyMessage = "Chưa có công việc tài chính cho hoạt động này.";
        } else if ("PENDING_ADMIN".equals(expenseFilter)) {
            emptyMessage = "Không có khoản chi nào đang chờ supervisor duyệt.";
        } else if ("APPROVED".equals(expenseFilter) || "REJECTED".equals(expenseFilter)) {
            emptyMessage = "Không có khoản chi nào phù hợp với bộ lọc hiện tại.";
        } else {
            emptyMessage = "Chưa có khoản chi nào cho hoạt động này.";
        }
        tvAdminExpenseEmpty.setText(emptyMessage);
        tvAdminExpenseEmpty.setVisibility(!loadingAdminExpenses && !hasVisibleItems ? View.VISIBLE : View.GONE);
    }

    private void bindAdminExpenseRow(View row, ExpenseDto expense, boolean pendingReview) {
        if (expense == null) {
            return;
        }

        LinearLayout layoutRoot = row.findViewById(R.id.layoutRoot);
        TextView tvAmount = row.findViewById(R.id.tvAmount);
        TextView tvCategory = row.findViewById(R.id.tvCategory);
        TextView tvDescription = row.findViewById(R.id.tvDescription);
        TextView tvMeta = row.findViewById(R.id.tvMeta);
        TextView tvStatusChip = row.findViewById(R.id.tvStatusChip);
        View viewDivider = row.findViewById(R.id.viewDivider);
        LinearLayout layoutActions = row.findViewById(R.id.layoutActions);
        MaterialButton btnEvidence = row.findViewById(R.id.btnEvidence);
        MaterialButton btnReject = row.findViewById(R.id.btnReject);
        MaterialButton btnApprove = row.findViewById(R.id.btnApprove);

        if (layoutRoot != null) {
            layoutRoot.setBackgroundResource(pendingReview
                    ? R.drawable.bg_fund_advance_holding_item
                    : R.drawable.bg_adjustment_request_item);
        }

        tvAmount.setText(formatMoneyValue(expense.getAmount() != null ? expense.getAmount().doubleValue() : 0d));
        tvCategory.setText("Danh mục: " + (safe(expense.getCategoryName()).isEmpty() ? "-" : expense.getCategoryName()));
        tvDescription.setText("Mô tả: " + (safe(expense.getDescription()).isEmpty() ? "-" : expense.getDescription()));
        String creatorName = safe(expense.getCreatedByName()).isEmpty()
                ? "#" + (expense.getCreatedById() != null ? expense.getCreatedById() : "-")
                : expense.getCreatedByName();
        tvMeta.setText("Tạo bởi: " + creatorName + " - Tạo lúc: " + formatDateTime(expense.getCreatedAt()));

        applyExpenseStatusStyle(tvStatusChip, safe(expense.getStatus()).toUpperCase(Locale.ROOT));

        boolean hasEvidence = !safe(expense.getEvidenceUrl()).isEmpty();
        btnEvidence.setVisibility(hasEvidence ? View.VISIBLE : View.GONE);
        btnEvidence.setOnClickListener(hasEvidence
                ? v -> openExpenseEvidencePreview(expense.getEvidenceUrl())
                : null);

        boolean canReview = pendingReview && "PENDING_ADMIN".equalsIgnoreCase(safe(expense.getStatus()));
        layoutActions.setVisibility(canReview ? View.VISIBLE : View.GONE);
        viewDivider.setVisibility(canReview ? View.VISIBLE : View.GONE);

        if (canReview) {
            btnReject.setOnClickListener(v -> approveExpense(expense.getId(), false));
            btnApprove.setOnClickListener(v -> approveExpense(expense.getId(), true));
        } else {
            btnReject.setOnClickListener(null);
            btnApprove.setOnClickListener(null);
        }
    }

    private void approveExpense(Long expenseId, boolean approved) {
        if (expenseId == null || expenseId <= 0) {
            return;
        }

        showLoading(true);
        ApiClient.finance(this)
                .adminDecision(expenseId, new ApproveExpenseRequest(approved))
                .enqueue(new Callback<ApiResponse<ExpenseDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ExpenseDto>> call,
                            Response<ApiResponse<ExpenseDto>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast(approved ? "Đã duyệt khoản chi" : "Đã từ chối khoản chi");
                            loadAdminExpenses();
                            return;
                        }

                        toast(extractResponseMessage(resp, "Không thể cập nhật trạng thái khoản chi"));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ExpenseDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private String findTaskTitle(Long taskId) {
        if (taskId == null) {
            return "Task";
        }
        for (PreparationTaskDto task : dashboardTasks) {
            if (task != null && task.getId() != null && task.getId().equals(taskId)) {
                return safe(task.getTitle()).isEmpty() ? "#" + taskId : task.getTitle();
            }
        }
        return "#" + taskId;
    }

    private BudgetCategoryDto findBudgetCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        for (BudgetCategoryDto category : budgetCategories) {
            if (category != null && category.getId() != null && category.getId().equals(categoryId)) {
                return category;
            }
        }
        return null;
    }

    private String findBudgetCategoryName(Long categoryId) {
        BudgetCategoryDto category = findBudgetCategory(categoryId);
        if (category != null && !safe(category.getName()).isEmpty()) {
            return category.getName();
        }
        return categoryId != null && categoryId > 0 ? "Ví #" + categoryId : "Chọn ví";
    }

    private void applyAdjustmentStatusStyle(TextView tvStatus, String status) {
        if (tvStatus == null) {
            return;
        }

        if ("APPROVED".equals(status)) {
            tvStatus.setBackgroundResource(R.drawable.chip_green);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.green));
            return;
        }
        if ("REJECTED".equals(status)) {
            tvStatus.setBackgroundResource(R.drawable.chip_red);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.red));
            return;
        }

        tvStatus.setBackgroundResource(R.drawable.bg_stat_orange_pill);
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.dark_orange));
    }

    private void applyExpenseStatusStyle(TextView tvStatus, String status) {
        if (tvStatus == null) {
            return;
        }

        if ("APPROVED".equals(status)) {
            tvStatus.setText("ĐÃ DUYỆT");
            tvStatus.setBackgroundResource(R.drawable.chip_green);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.green));
            return;
        }
        if ("REJECTED".equals(status)) {
            tvStatus.setText("TỪ CHỐI");
            tvStatus.setBackgroundResource(R.drawable.chip_red);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.red));
            return;
        }
        if ("PENDING_ADMIN".equals(status)) {
            tvStatus.setText("CHỜ SUPERVISOR");
            tvStatus.setBackgroundResource(R.drawable.bg_stat_blue_pill);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.primary_dark));
            return;
        }
        if ("PENDING_LEADER".equals(status)) {
            tvStatus.setText("CHỜ TRƯỞNG NHÓM");
            tvStatus.setBackgroundResource(R.drawable.bg_stat_orange_pill);
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.dark_orange));
            return;
        }

        tvStatus.setText(status.isEmpty() ? "KHÔNG RÕ" : status);
        tvStatus.setBackgroundResource(R.drawable.bg_stat_orange_pill);
        tvStatus.setTextColor(ContextCompat.getColor(this, R.color.dark_orange));
    }

    private String extractResponseMessage(Response<?> response, String fallback) {
        if (response == null) {
            return fallback;
        }
        if (response.body() instanceof ApiResponse) {
            ApiResponse<?> apiResponse = (ApiResponse<?>) response.body();
            if (apiResponse.getMessage() != null && !apiResponse.getMessage().trim().isEmpty()) {
                return apiResponse.getMessage();
            }
        }

        ResponseBody errorBody = response.errorBody();
        if (errorBody == null) {
            return fallback;
        }

        try {
            String raw = errorBody.string();
            if (raw == null || raw.trim().isEmpty()) {
                return fallback;
            }

            JsonElement json = JsonParser.parseString(raw);
            if (json.isJsonObject()) {
                JsonObject object = json.getAsJsonObject();
                if (object.has("message") && !object.get("message").isJsonNull()) {
                    return object.get("message").getAsString();
                }
            }
        } catch (Exception ignored) {
        }

        return fallback;
    }

    private String normalizeAmountInput(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            return "";
        }

        double parsed = parseAmountToDouble(amount);
        if (Math.abs(parsed - Math.rint(parsed)) < 0.0001d) {
            return String.valueOf((long) Math.rint(parsed));
        }
        return String.valueOf(parsed);
    }

    private void showCreateTaskDialog() {
        if (organizerPool.isEmpty()) {
            toast("Danh sách thành viên hiện chưa khả dụng");
            return;
        }

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_create_preparation_task, null, false);
        EditText edtTaskTitle = view.findViewById(R.id.edtTaskTitle);
        EditText edtTaskDescription = view.findViewById(R.id.edtTaskDescription);
        EditText edtTaskDeadline = view.findViewById(R.id.edtTaskDeadline);
        AutoCompleteTextView actTaskOwner = view.findViewById(R.id.actTaskOwner);
        RadioGroup radioTaskType = view.findViewById(R.id.radioTaskType);
        CheckBox cbCheckinScanner = view.findViewById(R.id.cbCheckinScanner);

        final OrganizerDto[] selectedOwner = {null};
        final LocalDateTime[] selectedDeadline = {null};

        List<OrganizerDto> selectableOwners = new ArrayList<>();
        List<String> ownerLabels = new ArrayList<>();
        for (OrganizerDto organizer : organizerPool) {
            if (organizer == null || organizer.getStudentId() == null) {
                continue;
            }
            selectableOwners.add(organizer);
            String label = organizer.getFullName() + " (" + organizer.getStudentId() + ")";
            if (organizer.isPrepSupervisor()) {
                label += " - Giám sát";
            }
            ownerLabels.add(label);
        }

        ArrayAdapter<String> ownerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                ownerLabels
        );
        actTaskOwner.setAdapter(ownerAdapter);
        actTaskOwner.setOnClickListener(v -> actTaskOwner.showDropDown());
        actTaskOwner.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                actTaskOwner.showDropDown();
            }
        });
        actTaskOwner.setOnItemClickListener((parent, dropdownView, position, id) -> {
            if (position >= 0 && position < selectableOwners.size()) {
                selectedOwner[0] = selectableOwners.get(position);
                actTaskOwner.setError(null);
            }
        });

        edtTaskDeadline.setOnClickListener(v -> showDeadlinePicker(selectedDeadline, edtTaskDeadline));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tạo công việc")
                .setView(view)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tạo", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String title = edtTaskTitle.getText() != null
                            ? edtTaskTitle.getText().toString().trim()
                            : "";
                    String description = edtTaskDescription.getText() != null
                            ? edtTaskDescription.getText().toString().trim()
                            : "";
                    boolean isFinancial = radioTaskType.getCheckedRadioButtonId() == R.id.radioFinancialTask;
                    boolean isCheckinScanner = cbCheckinScanner != null && cbCheckinScanner.isChecked();

                    if (title.isEmpty()) {
                        edtTaskTitle.setError("Vui lòng nhập tiêu đề");
                        return;
                    }

                    if (selectedOwner[0] == null || selectedOwner[0].getStudentId() == null) {
                        actTaskOwner.setError("Vui lòng chọn người phụ trách");
                        return;
                    }

                    if (selectedDeadline[0] == null) {
                        edtTaskDeadline.setError("Vui lòng chọn hạn chót");
                        return;
                    }

                    createTask(
                            selectedOwner[0].getStudentId(),
                            title,
                            description,
                            selectedDeadline[0].format(API_DATE_TIME_FORMATTER),
                            isFinancial,
                            isCheckinScanner,
                            dialog
                    );
                }));

        dialog.show();
    }

    private void showDeadlinePicker(LocalDateTime[] selectedDeadline, EditText edtTaskDeadline) {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    TimePickerDialog timePickerDialog = new TimePickerDialog(
                            this,
                            (timeView, hourOfDay, minute) -> {
                                LocalDateTime deadline = LocalDateTime.of(
                                        year,
                                        month + 1,
                                        dayOfMonth,
                                        hourOfDay,
                                        minute,
                                        0
                                );
                                selectedDeadline[0] = deadline;
                                edtTaskDeadline.setText(deadline.format(DISPLAY_DATE_TIME_FORMATTER));
                                edtTaskDeadline.setError(null);
                            },
                            calendar.get(Calendar.HOUR_OF_DAY),
                            calendar.get(Calendar.MINUTE),
                            true
                    );
                    timePickerDialog.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void createTask(
            Long ownerId,
            String title,
            String description,
            String deadline,
            boolean isFinancial,
            boolean isCheckinScanner,
            AlertDialog dialog) {
        showLoading(true);
        btnCreateTask.setEnabled(false);
        btnCreateTask.setAlpha(0.7f);

        ApiClient.preparation(this)
                .createTask(
                        activityId,
                        new CreatePreparationTaskRequest(
                                ownerId,
                                title,
                                description,
                                deadline,
                                isFinancial,
                                isCheckinScanner
                        )
                )
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {
                        showLoading(false);
                        btnCreateTask.setEnabled(true);
                        btnCreateTask.setAlpha(1f);

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast(isFinancial ? "Đã tạo công việc tài chính" : "Đã tạo công việc");
                            if (isCheckinScanner) {
                                toast("Đã tạo nhiệm vụ quét QR check-in");
                            }
                            dialog.dismiss();
                            loadDashboardData();
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể tạo công việc");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        showLoading(false);
                        btnCreateTask.setEnabled(true);
                        btnCreateTask.setAlpha(1f);
                        toast("Lỗi kết nối: " + t.getMessage());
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

    private boolean isTaskSection() {
        return SECTION_TASKS.equals(sectionType);
    }

    private boolean isBudgetSection() {
        return SECTION_BUDGET.equals(sectionType);
    }

    private boolean isAdvanceSection() {
        return SECTION_ADVANCE.equals(sectionType);
    }

    private boolean isExpenseSection() {
        return SECTION_EXPENSE.equals(sectionType);
    }

    private boolean isPeopleSection() {
        return SECTION_PEOPLE.equals(sectionType);
    }

    private boolean isAdjustmentSection() {
        return SECTION_ADJUSTMENT.equals(sectionType);
    }

    private boolean canManageSupervisorAccess() {
        return false;
    }

    private String getScreenTitle() {
        switch (sectionType) {
            case SECTION_BUDGET:
                return "Tổng quan ngân sách";
            case SECTION_ADVANCE:
                return "Duyệt tạm ứng";
            case SECTION_EXPENSE:
                return "Duyệt chi tiêu";
            case SECTION_PEOPLE:
                return "Danh sách ban tổ chức";
            case SECTION_ADJUSTMENT:
                return "Điều chỉnh phân bổ";
            case SECTION_TASKS:
            default:
                return "Quản lý công việc";
        }
    }

    private String getScreenSubtitle() {
        switch (sectionType) {
            case SECTION_BUDGET:
                return "Theo dõi ngân sách tổng và từng ví hoạt động";
            case SECTION_ADVANCE:
                return "Xử lý yêu cầu tạm ứng và theo dõi khoản đang giữ";
            case SECTION_EXPENSE:
                return "Duyệt các khoản chi đang chờ supervisor và xem minh chứng";
            case SECTION_PEOPLE:
                return "Xem danh sách organizer và supervisor của hoạt động";
            case SECTION_ADJUSTMENT:
                return "Duyệt source-plan và xử lý yêu cầu điều chỉnh phân bổ";
            case SECTION_TASKS:
            default:
                return "Theo dõi nội dung công việc và tạo đầu việc mới";
        }
    }

    private void openExpenseEvidencePreview(String rawUrl) {
        String previewUrl = buildImageUrl(rawUrl);
        if (previewUrl == null || previewUrl.trim().isEmpty()) {
            toast("Không có minh chứng để xem");
            return;
        }

        if (isImageUrl(previewUrl)) {
            Intent intent = new Intent(this, PhotoViewerActivity.class);
            ArrayList<String> photos = new ArrayList<>();
            photos.add(previewUrl);
            intent.putStringArrayListExtra(PhotoViewerActivity.EXTRA_PHOTOS, photos);
            intent.putExtra(PhotoViewerActivity.EXTRA_START_INDEX, 0);
            intent.putExtra(PhotoViewerActivity.EXTRA_UPLOADER, "Minh chứng chi tiêu");
            startActivity(intent);
            return;
        }

        Intent intent = new Intent(Intent.ACTION_VIEW);
        Uri uri = Uri.parse(previewUrl);
        String mimeType = resolveMimeTypeFromUrl(previewUrl);
        if (mimeType != null && !mimeType.trim().isEmpty()) {
            intent.setDataAndType(uri, mimeType);
        } else {
            intent.setData(uri);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            toast("Thiết bị chưa có ứng dụng phù hợp để mở minh chứng này");
        }
    }

    private boolean isImageUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        String lower = url.toLowerCase(Locale.ROOT).split("\\?")[0];
        return lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".gif")
                || lower.endsWith(".webp")
                || lower.endsWith(".bmp");
    }

    private String resolveMimeTypeFromUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return null;
        }
        String normalized = url.toLowerCase(Locale.ROOT).split("\\?")[0];
        if (normalized.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (normalized.endsWith(".png")) {
            return "image/png";
        }
        if (normalized.endsWith(".jpg") || normalized.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (normalized.endsWith(".gif")) {
            return "image/gif";
        }
        if (normalized.endsWith(".webp")) {
            return "image/webp";
        }
        return null;
    }

    private void showLoading(boolean show) {
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toast(String message) {
        if (message != null && !message.trim().isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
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

    private String formatDateTime(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "-";
        }
        try {
            return LocalDateTime.parse(raw)
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.getDefault()));
        } catch (Exception e) {
            return raw;
        }
    }

    private String formatMoneyText(String amount) {
        return formatMoneyValue(parseAmountToDouble(amount));
    }

    private String formatMoneyValue(Double amount) {
        if (amount == null) {
            return "0 VND";
        }
        return String.format(Locale.getDefault(), "%,.0f VND", amount);
    }

    private double valueOrZero(Double amount) {
        return amount == null ? 0d : amount;
    }

    private double parseAmountToDouble(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            return 0d;
        }

        String normalized = amount
                .replace("VND", "")
                .replace("vnd", "")
                .replace(",", "")
                .replaceAll("[^0-9.\\-]", "")
                .trim();

        if (normalized.isEmpty()) {
            return 0d;
        }

        try {
            return Double.parseDouble(normalized);
        } catch (Exception e) {
            return 0d;
        }
    }

    private String safe(String text) {
        return text == null ? "" : text;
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

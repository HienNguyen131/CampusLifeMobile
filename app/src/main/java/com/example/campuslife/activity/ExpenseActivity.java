package com.example.campuslife.activity;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.PreparationTaskMemberDto;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.example.campuslife.fragment.ApprovalFragment;
import com.example.campuslife.fragment.ExpensesFragment;
import com.example.campuslife.fragment.HoldingFragment;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_START_TAB = "start_tab";
    public static final String TAB_EXPENSE = "expense";
    public static final String TAB_HOLDING = "holding";
    public static final String TAB_APPROVAL = "approval";

    private TextView tabExpense;
    private TextView tabHolding;
    private TextView tabApproval;
    private TextView badgeExpense;
    private TextView badgeHolding;
    private TextView badgeApproval;
    private ImageView btnBack;

    private long activityId = -1;
    private long taskId = -1;
    private long studentId = -1;
    private String startTab = TAB_EXPENSE;
    private boolean canManageFinanceTask = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_management);

        activityId = getIntent().getLongExtra("activityId", -1);
        taskId = getIntent().getLongExtra("task_id", -1);
        studentId = getIntent().getLongExtra("studentId", -1);
        startTab = getIntent().getStringExtra(EXTRA_START_TAB);
        if (startTab == null || startTab.trim().isEmpty()) {
            startTab = TAB_EXPENSE;
        }

        tabExpense = findViewById(R.id.tabExpense);
        tabHolding = findViewById(R.id.tabHolding);
        tabApproval = findViewById(R.id.tabApproval);
        badgeExpense = findViewById(R.id.badgeExpense);
        badgeHolding = findViewById(R.id.badgeHolding);
        badgeApproval = findViewById(R.id.badgeApproval);
        btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());
        checkLeaderAndSetupTabs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTabBadges();
    }

    private void checkLeaderAndSetupTabs() {
        if (taskId <= 0 || studentId <= 0) {
            setupTabs(false);
            return;
        }

        ApiClient.preparation(this)
                .listTaskMembers(taskId)
                .enqueue(new Callback<ApiResponse<List<PreparationTaskMemberDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<PreparationTaskMemberDto>>> call,
                                           Response<ApiResponse<List<PreparationTaskMemberDto>>> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            resolveOwnerPermission(false);
                            return;
                        }

                        ApiResponse<List<PreparationTaskMemberDto>> result = response.body();
                        if (!result.isStatus() || result.getBody() == null) {
                            resolveOwnerPermission(false);
                            return;
                        }

                        resolveOwnerPermission(isTaskLeader(result.getBody()));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<PreparationTaskMemberDto>>> call, Throwable t) {
                        Log.e("ExpenseActivity", "Cannot load task members", t);
                        resolveOwnerPermission(false);
                    }
                });
    }

    private boolean isTaskLeader(List<PreparationTaskMemberDto> members) {
        if (members == null) {
            return false;
        }

        for (PreparationTaskMemberDto item : members) {
            boolean matchRole = item != null
                    && item.getRole() != null
                    && "LEADER".equalsIgnoreCase(item.getRole());
            boolean matchUser = item != null
                    && item.getStudentId() != null
                    && item.getStudentId() == studentId;

            if (matchRole && matchUser) {
                return true;
            }
        }

        return false;
    }

    private void resolveOwnerPermission(boolean isLeader) {
        if (isLeader) {
            setupTabs(true);
            return;
        }

        ApiClient.preparation(this)
                .detail(taskId)
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<PreparationTaskDto>> call,
                                           Response<ApiResponse<PreparationTaskDto>> response) {
                        boolean isOwner = false;

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isStatus()
                                && response.body().getBody() != null) {
                            PreparationTaskDto task = response.body().getBody();
                            isOwner = task.getOwnerId() != null && task.getOwnerId() == studentId;
                        }

                        setupTabs(isOwner);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        Log.e("ExpenseActivity", "Cannot load task detail", t);
                        setupTabs(false);
                    }
                });
    }

    private void setupTabs(boolean canManageFinanceTask) {
        this.canManageFinanceTask = canManageFinanceTask;

        if (!canManageFinanceTask) {
            tabHolding.setVisibility(View.GONE);
            tabApproval.setVisibility(View.GONE);
            badgeHolding.setVisibility(View.GONE);
            badgeApproval.setVisibility(View.GONE);

            loadFragment(ExpensesFragment.newInstance(activityId, studentId, taskId));
            setActiveTab(tabExpense);
        } else {
            tabHolding.setVisibility(View.VISIBLE);
            tabApproval.setVisibility(View.VISIBLE);

            openInitialLeaderTab();
        }

        tabExpense.setOnClickListener(v -> {
            loadFragment(ExpensesFragment.newInstance(activityId, studentId, taskId));
            setActiveTab(tabExpense);
        });

        tabHolding.setOnClickListener(v -> {
            if (!this.canManageFinanceTask) {
                return;
            }
            loadFragment(HoldingFragment.newInstance(activityId, taskId));
            setActiveTab(tabHolding);
        });

        tabApproval.setOnClickListener(v -> {
            if (!this.canManageFinanceTask) {
                return;
            }
            loadFragment(ApprovalFragment.newInstance(activityId, taskId));
            setActiveTab(tabApproval);
        });

        refreshTabBadges();
    }

    public void refreshTabBadges() {
        if (activityId <= 0 || taskId <= 0) {
            return;
        }

        loadExpenseAndApprovalBadges();
        if (canManageFinanceTask) {
            loadHoldingBadge();
        }
    }

    private void loadExpenseAndApprovalBadges() {
        ApiClient.finance(this)
                .listExpenses(activityId, null)
                .enqueue(new Callback<ApiResponse<List<ExpenseDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ExpenseDto>>> call,
                                           Response<ApiResponse<List<ExpenseDto>>> response) {
                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()
                                || response.body().getBody() == null) {
                            showBadge(badgeExpense, 0);
                            showBadge(badgeApproval, 0);
                            return;
                        }

                        int myExpenseCount = 0;
                        int approvalCount = 0;

                        for (ExpenseDto item : response.body().getBody()) {
                            boolean sameTask = item != null
                                    && item.getTaskId() != null
                                    && item.getTaskId().equals(taskId);
                            if (!sameTask) {
                                continue;
                            }

                            if (item.getCreatedById() != null && item.getCreatedById().equals(studentId)) {
                                myExpenseCount++;
                            }

                            if (item.getStatus() != null && "PENDING_LEADER".equalsIgnoreCase(item.getStatus())) {
                                approvalCount++;
                            }
                        }

                        showBadge(badgeExpense, myExpenseCount);
                        if (canManageFinanceTask) {
                            showBadge(badgeApproval, approvalCount);
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseDto>>> call, Throwable t) {
                        showBadge(badgeExpense, 0);
                        showBadge(badgeApproval, 0);
                    }
                });
    }

    private void loadHoldingBadge() {
        ApiClient.finance(this)
                .getFundAdvances(taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                           Response<ApiResponse<List<AdvanceHistoryDto>>> response) {
                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()
                                || response.body().getBody() == null) {
                            showBadge(badgeHolding, 0);
                            return;
                        }

                        showBadge(badgeHolding, response.body().getBody().size());
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                        showBadge(badgeHolding, 0);
                    }
                });
    }

    private void showBadge(TextView badgeView, int count) {
        if (badgeView == null) {
            return;
        }

        if (count <= 0) {
            badgeView.setVisibility(View.GONE);
            return;
        }

        badgeView.setText(count > 99 ? "99+" : String.valueOf(count));
        badgeView.setVisibility(View.VISIBLE);
    }

    private void openInitialLeaderTab() {
        if (TAB_APPROVAL.equalsIgnoreCase(startTab)) {
            loadFragment(ApprovalFragment.newInstance(activityId, taskId));
            setActiveTab(tabApproval);
            return;
        }

        if (TAB_HOLDING.equalsIgnoreCase(startTab)) {
            loadFragment(HoldingFragment.newInstance(activityId, taskId));
            setActiveTab(tabHolding);
            return;
        }

        loadFragment(ExpensesFragment.newInstance(activityId, studentId, taskId));
        setActiveTab(tabExpense);
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void setActiveTab(TextView activeTab) {
        int inactiveColor = ContextCompat.getColor(this, R.color.finance_text_secondary);
        int activeColor = ContextCompat.getColor(this, R.color.white);

        tabExpense.setSelected(false);
        tabHolding.setSelected(false);
        tabApproval.setSelected(false);

        tabExpense.setTextColor(inactiveColor);
        tabHolding.setTextColor(inactiveColor);
        tabApproval.setTextColor(inactiveColor);

        activeTab.setSelected(true);
        activeTab.setTextColor(activeColor);
    }
}

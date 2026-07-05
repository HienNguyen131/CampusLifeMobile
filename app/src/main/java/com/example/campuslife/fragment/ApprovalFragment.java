package com.example.campuslife.fragment;

import android.os.Bundle;
import android.util.Log;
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
import com.example.campuslife.activity.ExpenseActivity;
import com.example.campuslife.adapter.ApprovalAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.preparation.ApproveExpenseRequest;
import com.example.campuslife.entity.preparation.ExpenseDto;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ApprovalFragment extends Fragment {

    private static final String ARG_ACTIVITY_ID = "activityId";
    private static final String ARG_TASK_ID = "taskId";
    private static final String PENDING_LEADER = "PENDING_LEADER";

    private long activityId = -1;
    private long taskId = -1;

    private RecyclerView rvApproval;
    private TextView tvApprovalEmpty;
    private ApprovalAdapter approvalAdapter;

    public ApprovalFragment() {
    }

    public static ApprovalFragment newInstance(long activityId, long taskId) {
        ApprovalFragment fragment = new ApprovalFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_ACTIVITY_ID, activityId);
        args.putLong(ARG_TASK_ID, taskId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_approval, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            activityId = getArguments().getLong(ARG_ACTIVITY_ID, -1);
            taskId = getArguments().getLong(ARG_TASK_ID, -1);
        }

        initViews(view);

        if (activityId > 0 && taskId > 0) {
            loadApproval();
        } else {
            Log.e("ApprovalFragment", "Invalid finance approval context");
            approvalAdapter.setItems(new ArrayList<>());
            updateEmptyState(true);
        }
    }

    private void initViews(View view) {
        rvApproval = view.findViewById(R.id.rvApproval);
        tvApprovalEmpty = view.findViewById(R.id.tvApprovalEmpty);
        approvalAdapter = new ApprovalAdapter(this::leaderDecision);

        rvApproval.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvApproval.setNestedScrollingEnabled(false);
        rvApproval.setHasFixedSize(false);
        rvApproval.setAdapter(approvalAdapter);
    }

    private void leaderDecision(Long expenseId, boolean approved) {
        ApproveExpenseRequest request = new ApproveExpenseRequest(approved);

        ApiClient.finance(requireContext())
                .leaderDecision(expenseId, request)
                .enqueue(new Callback<ApiResponse<ExpenseDto>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ExpenseDto>> call,
                                           Response<ApiResponse<ExpenseDto>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isStatus()) {
                            Toast.makeText(
                                    requireContext(),
                                    approved
                                            ? "\u0110\u00e3 duy\u1ec7t th\u00e0nh c\u00f4ng"
                                            : "\u0110\u00e3 t\u1eeb ch\u1ed1i th\u00e0nh c\u00f4ng",
                                    Toast.LENGTH_SHORT
                            ).show();
                            if (getActivity() instanceof ExpenseActivity) {
                                ((ExpenseActivity) getActivity()).refreshTabBadges();
                            }
                            loadApproval();
                            return;
                        }

                        String message = response.body() != null
                                ? response.body().getMessage()
                                : "Kh\u00f4ng th\u1ec3 c\u1eadp nh\u1eadt kho\u1ea3n chi";
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ExpenseDto>> call, Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        Toast.makeText(requireContext(), t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadApproval() {
        ApiClient.finance(requireContext())
                .listExpenses(activityId, PENDING_LEADER)
                .enqueue(new Callback<ApiResponse<List<ExpenseDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ExpenseDto>>> call,
                                           Response<ApiResponse<List<ExpenseDto>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()
                                || response.body().getBody() == null) {
                            approvalAdapter.setItems(new ArrayList<>());
                            updateEmptyState(true);
                            return;
                        }

                        List<ExpenseDto> filtered = new ArrayList<>();
                        for (ExpenseDto item : response.body().getBody()) {
                            boolean matchTask = item != null
                                    && item.getTaskId() != null
                                    && item.getTaskId().equals(taskId);
                            boolean matchStatus = item != null
                                    && item.getStatus() != null
                                    && PENDING_LEADER.equalsIgnoreCase(item.getStatus());

                            if (matchTask && matchStatus) {
                                filtered.add(item);
                            }
                        }

                        approvalAdapter.setItems(filtered);
                        updateEmptyState(filtered.isEmpty());
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseDto>>> call, Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        approvalAdapter.setItems(new ArrayList<>());
                        updateEmptyState(true);
                        Log.e("ApprovalFragment", "loadApproval fail", t);
                    }
                });
    }

    private void updateEmptyState(boolean isEmpty) {
        if (tvApprovalEmpty != null) {
            tvApprovalEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        }
        if (rvApproval != null) {
            rvApproval.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        }
    }
}

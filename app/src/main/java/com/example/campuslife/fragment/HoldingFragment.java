package com.example.campuslife.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.ExpenseActivity;
import com.example.campuslife.adapter.HoldingHistoryAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.PreparationApi;
import com.example.campuslife.api.PreparationFinanceApi;
import com.example.campuslife.entity.PreparationTaskMemberDto;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.CreateFundAdvanceRequest;
import com.example.campuslife.entity.preparation.FundAdvanceDebtDto;
import com.example.campuslife.entity.preparation.FundAdvanceSourceSuggestionDto;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HoldingFragment extends Fragment {

    private static final String ARG_ACTIVITY_ID = "activityId";
    private static final String ARG_TASK_ID = "taskId";

    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_PENDING = "PENDING";
    private static final String FILTER_APPROVED = "APPROVED";
    private static final String FILTER_COMPLETED = "COMPLETED";
    private static final String FILTER_REJECTED = "REJECTED";
    private static final String FILTER_CANCELLED = "CANCELLED";

    private static final String DEFAULT_HINT = "Nhập số tiền để xem nguồn quỹ gợi ý.";

    private AutoCompleteTextView actMember;
    private TextInputEditText edtAmount;
    private AutoCompleteTextView actSource;
    private TextView tvHint;
    private TextView tvHistoryCount;
    private TextView tvHistoryEmpty;
    private MaterialButton btnCreateRequest;
    private MaterialButton btnToggleForm;
    private View layoutFormContent;
    private RecyclerView rvHistory;
    private ChipGroup chipGroupHistoryFilters;

    private HoldingHistoryAdapter historyAdapter;
    private PreparationFinanceApi financeApiService;
    private PreparationApi preparationApi;

    private long activityId = -1;
    private long taskId = -1;
    private boolean isFormExpanded = false;
    private String selectedHistoryFilter = FILTER_ALL;
    @Nullable
    private Double currentHoldingDebt;
    private boolean noSuggestedSource;

    private final List<PreparationTaskMemberDto> selectableMembers = new ArrayList<>();
    private final List<FundAdvanceSourceSuggestionDto> sourceSuggestions = new ArrayList<>();
    private final List<AdvanceHistoryDto> allHistoryItems = new ArrayList<>();
    private PreparationTaskMemberDto selectedMember;
    private FundAdvanceSourceSuggestionDto selectedSourceSuggestion;

    public HoldingFragment() {
        super(R.layout.fragment_holding_request);
    }

    public static HoldingFragment newInstance(Long activityId, Long taskId) {
        HoldingFragment fragment = new HoldingFragment();
        Bundle args = new Bundle();
        if (activityId != null) {
            args.putLong(ARG_ACTIVITY_ID, activityId);
        }
        if (taskId != null) {
            args.putLong(ARG_TASK_ID, taskId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            activityId = getArguments().getLong(ARG_ACTIVITY_ID, -1L);
            taskId = getArguments().getLong(ARG_TASK_ID, -1L);
        }

        initViews(view);
        initApi();
        setupRecyclerView();
        initEvents();
        setFormExpanded(false);
        loadFundAdvanceHistory();
        loadTaskMembers();
    }

    private void initViews(View view) {
        actMember = view.findViewById(R.id.actMember);
        edtAmount = view.findViewById(R.id.edtAmount);
        actSource = view.findViewById(R.id.actSource);
        tvHint = view.findViewById(R.id.tvHint);
        tvHistoryCount = view.findViewById(R.id.tvHistoryCount);
        tvHistoryEmpty = view.findViewById(R.id.tvHistoryEmpty);
        btnCreateRequest = view.findViewById(R.id.btnCreateRequest);
        btnToggleForm = view.findViewById(R.id.btnToggleForm);
        layoutFormContent = view.findViewById(R.id.layoutFormContent);
        rvHistory = view.findViewById(R.id.rvHistory);
        chipGroupHistoryFilters = view.findViewById(R.id.chipGroupHistoryFilters);

        updateHint();
        updateHistoryCount(0);
    }

    private void initApi() {
        financeApiService = ApiClient.finance(requireContext());
        preparationApi = ApiClient.preparation(requireContext());
    }

    private void setupRecyclerView() {
        historyAdapter = new HoldingHistoryAdapter(requireContext());
        rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHistory.setAdapter(historyAdapter);
    }

    private void initEvents() {
        btnToggleForm.setOnClickListener(v -> setFormExpanded(!isFormExpanded));
        btnCreateRequest.setOnClickListener(v -> submitFundAdvanceRequest());

        actSource.setOnClickListener(v -> loadSourceSuggestions());
        actSource.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                loadSourceSuggestions();
            }
        });

        chipGroupHistoryFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            selectedHistoryFilter = mapHistoryFilter(group.getCheckedChipId());
            applyHistoryFilter();
        });

        edtAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                clearSelectedSource();
                noSuggestedSource = false;
                updateHint();
            }
        });
    }

    private void setFormExpanded(boolean expanded) {
        isFormExpanded = expanded;
        layoutFormContent.setVisibility(expanded ? View.VISIBLE : View.GONE);
        btnToggleForm.setText(expanded ? "Thu gọn" : "Mở form");
    }

    private void loadTaskMembers() {
        if (taskId <= 0) {
            return;
        }

        preparationApi.listTaskMembers(taskId)
                .enqueue(new Callback<ApiResponse<List<PreparationTaskMemberDto>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<PreparationTaskMemberDto>>> call,
                                           @NonNull Response<ApiResponse<List<PreparationTaskMemberDto>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            selectableMembers.clear();

                            List<PreparationTaskMemberDto> data = response.body().getBody();
                            if (data != null) {
                                for (PreparationTaskMemberDto item : data) {
                                    if (isSelectableMember(item)) {
                                        selectableMembers.add(item);
                                    }
                                }
                            }

                            bindMemberDropdown();
                            return;
                        }

                        showToast("Không thể tải thành viên công việc");
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<PreparationTaskMemberDto>>> call,
                                          @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        showToast(t.getMessage());
                    }
                });
    }

    private boolean isSelectableMember(PreparationTaskMemberDto item) {
        if (item == null || item.getStudentId() == null) {
            return false;
        }

        String role = item.getRole();
        return role == null || (!"LEADER".equalsIgnoreCase(role) && !"OWNER".equalsIgnoreCase(role));
    }

    private void bindMemberDropdown() {
        List<String> names = new ArrayList<>();
        for (PreparationTaskMemberDto item : selectableMembers) {
            String role = item.getRole();
            if (TextUtils.isEmpty(role)) {
                names.add(item.getStudentName());
            } else {
                names.add(item.getStudentName() + " - " + role);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                names
        );

        actMember.setAdapter(adapter);
        actMember.setEnabled(!selectableMembers.isEmpty());

        if (selectableMembers.isEmpty()) {
            tvHint.setText("Hiện chưa có thành viên phù hợp để tạo yêu cầu tạm ứng.");
        } else {
            updateHint();
        }

        actMember.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < selectableMembers.size()) {
                selectedMember = selectableMembers.get(position);
                clearSelectedSource();
                loadMemberDebtWarning();
            }
        });
    }

    private void submitFundAdvanceRequest() {
        if (taskId <= 0) {
            showToast("Mã công việc không hợp lệ");
            return;
        }

        if (selectedMember == null) {
            showToast("Vui lòng chọn thành viên");
            return;
        }

        if (selectedSourceSuggestion == null) {
            showToast("Vui lòng chọn nguồn quỹ");
            return;
        }

        String amountText = getText(edtAmount);
        if (amountText.isEmpty()) {
            edtAmount.setError("Vui lòng nhập số tiền");
            edtAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText.replace(",", "").trim());
        } catch (Exception e) {
            edtAmount.setError("Số tiền không hợp lệ");
            edtAmount.requestFocus();
            return;
        }

        if (amount <= 0) {
            edtAmount.setError("Số tiền phải lớn hơn 0");
            edtAmount.requestFocus();
            return;
        }

        CreateFundAdvanceRequest request = new CreateFundAdvanceRequest(
                selectedMember.getStudentId(),
                selectedSourceSuggestion.getCategoryId(),
                amount
        );

        financeApiService.createFundAdvance(taskId, request)
                .enqueue(new Callback<ApiResponse<AdvanceHistoryDto>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<AdvanceHistoryDto>> call,
                                           @NonNull Response<ApiResponse<AdvanceHistoryDto>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            showToast("Tạo yêu cầu tạm ứng thành công");
                            if (getActivity() instanceof ExpenseActivity) {
                                ((ExpenseActivity) getActivity()).refreshTabBadges();
                            }
                            clearForm();
                            setFormExpanded(false);
                            loadFundAdvanceHistory();
                            return;
                        }

                        String msg = response.body() != null
                                ? response.body().getMessage()
                                : "Tạo yêu cầu tạm ứng thất bại";
                        showToast(msg);
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<AdvanceHistoryDto>> call,
                                          @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        showToast(t.getMessage());
                    }
                });
    }

    private void clearForm() {
        actMember.setText("", false);
        actSource.setText("", false);
        edtAmount.setText("");

        selectedMember = null;
        selectedSourceSuggestion = null;
        currentHoldingDebt = null;
        noSuggestedSource = false;
        sourceSuggestions.clear();

        updateHint();
    }

    private void clearSelectedSource() {
        selectedSourceSuggestion = null;
        sourceSuggestions.clear();
        actSource.setText("", false);
    }

    private void loadSourceSuggestions() {
        if (taskId <= 0) {
            showToast("Mã công việc không hợp lệ");
            return;
        }

        financeApiService.suggestFundAdvanceSources(taskId, getText(edtAmount))
                .enqueue(new Callback<ApiResponse<List<FundAdvanceSourceSuggestionDto>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<FundAdvanceSourceSuggestionDto>>> call,
                                           @NonNull Response<ApiResponse<List<FundAdvanceSourceSuggestionDto>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            sourceSuggestions.clear();

                            List<FundAdvanceSourceSuggestionDto> data = response.body().getBody();
                            if (data != null) {
                                sourceSuggestions.addAll(data);
                            }

                            noSuggestedSource = sourceSuggestions.isEmpty();
                            bindSourceDropdown();
                            updateHint();
                            return;
                        }

                        showToast("Không thể tải nguồn quỹ gợi ý");
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<FundAdvanceSourceSuggestionDto>>> call,
                                          @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        showToast(t.getMessage());
                    }
                });
    }

    private void bindSourceDropdown() {
        List<String> displayItems = new ArrayList<>();
        for (FundAdvanceSourceSuggestionDto item : sourceSuggestions) {
            displayItems.add(item.getCategoryName() + " (tối đa " + formatMoney(item.getMaxAdvanceAmount()) + ")");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                displayItems
        );

        actSource.setAdapter(adapter);
        actSource.setEnabled(!sourceSuggestions.isEmpty());
        actSource.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < sourceSuggestions.size()) {
                selectedSourceSuggestion = sourceSuggestions.get(position);
            }
        });

        if (!sourceSuggestions.isEmpty()) {
            actSource.showDropDown();
        }
    }

    private void loadMemberDebtWarning() {
        if (activityId <= 0 || selectedMember == null || selectedMember.getStudentId() == null) {
            currentHoldingDebt = null;
            updateHint();
            return;
        }

        financeApiService.getFundAdvanceDebts(activityId, selectedMember.getStudentId())
                .enqueue(new Callback<ApiResponse<List<FundAdvanceDebtDto>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<FundAdvanceDebtDto>>> call,
                                           @NonNull Response<ApiResponse<List<FundAdvanceDebtDto>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()
                                || response.body().getBody() == null) {
                            currentHoldingDebt = null;
                            updateHint();
                            return;
                        }

                        double holdingDebt = 0d;
                        for (FundAdvanceDebtDto item : response.body().getBody()) {
                            boolean matchStudent = item != null
                                    && item.getStudentId() != null
                                    && item.getStudentId().equals(selectedMember.getStudentId());
                            if (matchStudent) {
                                holdingDebt += parseAmount(item.getHoldingAmount());
                            }
                        }

                        currentHoldingDebt = holdingDebt > 0d ? holdingDebt : null;
                        updateHint();
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<FundAdvanceDebtDto>>> call,
                                          @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        currentHoldingDebt = null;
                        updateHint();
                    }
                });
    }

    private void updateHint() {
        if (selectedMember != null && currentHoldingDebt != null && currentHoldingDebt > 0d) {
            String studentName = selectedMember.getStudentName() == null
                    ? "Thành viên này"
                    : selectedMember.getStudentName();

            String debtMessage = studentName + " đang giữ " + formatMoney(currentHoldingDebt) + ".";
            if (noSuggestedSource) {
                tvHint.setText(debtMessage + " Hiện chưa có nguồn quỹ phù hợp với số tiền đã nhập.");
            } else {
                tvHint.setText(debtMessage + " " + DEFAULT_HINT);
            }
            return;
        }

        if (noSuggestedSource) {
            tvHint.setText("Hiện chưa có nguồn quỹ phù hợp với số tiền đã nhập.");
            return;
        }

        tvHint.setText(DEFAULT_HINT);
    }

    private void loadFundAdvanceHistory() {
        if (taskId <= 0) {
            showToast("Mã công việc không hợp lệ");
            return;
        }

        financeApiService.getFundAdvances(taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                           @NonNull Response<ApiResponse<List<AdvanceHistoryDto>>> response) {
                        if (!isAdded()) {
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            allHistoryItems.clear();
                            if (response.body().getBody() != null) {
                                allHistoryItems.addAll(response.body().getBody());
                            }
                            applyHistoryFilter();
                            return;
                        }

                        String msg = response.body() != null
                                ? response.body().getMessage()
                                : "Không thể tải lịch sử tạm ứng";
                        showToast(msg);
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                          @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }

                        showToast(t.getMessage());
                    }
                });
    }

    private void applyHistoryFilter() {
        List<AdvanceHistoryDto> filteredItems = new ArrayList<>();

        for (AdvanceHistoryDto item : allHistoryItems) {
            if (matchesHistoryFilter(item.getStatus())) {
                filteredItems.add(item);
            }
        }

        historyAdapter.setItems(filteredItems);
        updateHistoryCount(filteredItems.size());

        boolean isEmpty = filteredItems.isEmpty();
        tvHistoryEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private boolean matchesHistoryFilter(String status) {
        if (FILTER_ALL.equals(selectedHistoryFilter)) {
            return true;
        }

        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        switch (selectedHistoryFilter) {
            case FILTER_PENDING:
                return "REQUESTED".equals(normalized) || "PENDING".equals(normalized);
            case FILTER_APPROVED:
                return "HOLDING".equals(normalized) || "APPROVED".equals(normalized);
            case FILTER_COMPLETED:
                return "SETTLED".equals(normalized) || "COMPLETED".equals(normalized);
            case FILTER_REJECTED:
                return "REJECTED".equals(normalized);
            case FILTER_CANCELLED:
                return "CANCELLED".equals(normalized) || "CANCELED".equals(normalized);
            default:
                return true;
        }
    }

    private String mapHistoryFilter(int checkedId) {
        if (checkedId == R.id.chipHistoryPending) {
            return FILTER_PENDING;
        }
        if (checkedId == R.id.chipHistoryApproved) {
            return FILTER_APPROVED;
        }
        if (checkedId == R.id.chipHistoryCompleted) {
            return FILTER_COMPLETED;
        }
        if (checkedId == R.id.chipHistoryRejected) {
            return FILTER_REJECTED;
        }
        if (checkedId == R.id.chipHistoryCancelled) {
            return FILTER_CANCELLED;
        }
        return FILTER_ALL;
    }

    private void updateHistoryCount(int count) {
        tvHistoryCount.setText(count + " yêu cầu");
    }

    private void showToast(String message) {
        if (!isAdded()) {
            return;
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private String getText(TextInputEditText view) {
        return view.getText() == null ? "" : view.getText().toString().trim();
    }

    private double parseAmount(String amount) {
        if (TextUtils.isEmpty(amount)) {
            return 0d;
        }

        try {
            String normalized = amount.replaceAll("[^0-9]", "");
            if (normalized.isEmpty()) {
                return 0d;
            }
            return Double.parseDouble(normalized);
        } catch (Exception e) {
            return 0d;
        }
    }

    private String formatMoney(@Nullable Double amount) {
        if (amount == null) {
            return "0 đ";
        }

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');

        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " đ";
    }
}

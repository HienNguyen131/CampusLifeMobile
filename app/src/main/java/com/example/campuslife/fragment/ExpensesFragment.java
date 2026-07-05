package com.example.campuslife.fragment;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.campuslife.R;
import com.example.campuslife.activity.ExpenseActivity;
import com.example.campuslife.adapter.AdvanceHistoryAdapter;
import com.example.campuslife.adapter.ExpenseAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.databinding.FragmentExpenseBinding;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.CreateExpenseRequest;
import com.example.campuslife.entity.preparation.ExpenseCategorySuggestionDto;
import com.example.campuslife.entity.preparation.ExpenseDto;
import com.example.campuslife.entity.preparation.UploadResultDto;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ExpensesFragment extends Fragment {

    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_PENDING_LEADER = "PENDING_LEADER";
    private static final String FILTER_APPROVED = "APPROVED";
    private static final String FILTER_REJECTED = "REJECTED";
    private static final String FILTER_CANCELLED = "CANCELLED";

    private FragmentExpenseBinding binding;
    private AdvanceHistoryAdapter advanceHistoryAdapter;
    private ExpenseAdapter expenseAdapter;

    private Long activityId = -1L;
    private Long studentId = -1L;
    private Long taskId = -1L;

    private boolean isHistoryVisible = false;
    private boolean isShowAllExpenses = false;
    private boolean isFormExpanded = false;
    private String selectedStatusFilter = FILTER_ALL;

    private final List<ExpenseDto> allExpenses = new ArrayList<>();
    private final List<ExpenseCategorySuggestionDto> expenseCategorySuggestions = new ArrayList<>();

    private ExpenseCategorySuggestionDto selectedCategorySuggestion;
    private Uri selectedImageUri;
    private String uploadedEvidenceUrl;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    binding.tvChooseFile.setText("\u0110ang t\u1ea3i l\u00ean...");
                    binding.tvUploadHint.setText("Vui l\u00f2ng ch\u1edd");
                    uploadExpenseEvidence(uri);
                }
            });

    public ExpensesFragment() {
        super(R.layout.fragment_expense);
    }

    public static ExpensesFragment newInstance(Long activityId, Long studentId, Long taskId) {
        ExpensesFragment fragment = new ExpensesFragment();
        Bundle args = new Bundle();
        args.putLong("activityId", activityId);
        args.putLong("studentId", studentId);
        args.putLong("taskId", taskId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            activityId = getArguments().getLong("activityId", -1L);
            studentId = getArguments().getLong("studentId", -1L);
            taskId = getArguments().getLong("taskId", -1L);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = FragmentExpenseBinding.bind(view);
        initRecyclerView();
        initEvents();

        loadHoldingSummary();
        loadMyExpenses();
    }

    private void initRecyclerView() {
        advanceHistoryAdapter = new AdvanceHistoryAdapter(new ArrayList<>());
        binding.rvAdvanceHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAdvanceHistory.setAdapter(advanceHistoryAdapter);

        expenseAdapter = new ExpenseAdapter();
        binding.rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rv.setAdapter(expenseAdapter);
    }

    private void initEvents() {
        binding.btnToggleForm.setOnClickListener(v -> setFormExpanded(!isFormExpanded));

        binding.btnHis.setOnClickListener(v -> {
            if (isHistoryVisible) {
                binding.layoutAdvanceHistory.setVisibility(View.GONE);
                binding.btnHis.setText("Xem l\u1ecbch s\u1eed");
                isHistoryVisible = false;
            } else {
                binding.layoutAdvanceHistory.setVisibility(View.VISIBLE);
                binding.btnHis.setText("\u1ea8n l\u1ecbch s\u1eed");
                loadFundAdvanceHistory();
                isHistoryVisible = true;
            }
        });

        binding.tvAll.setOnClickListener(v -> {
            isShowAllExpenses = !isShowAllExpenses;
            applyExpenseDisplay();
        });

        binding.chipGroupFilters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == View.NO_ID) {
                selectedStatusFilter = FILTER_ALL;
                binding.chipFilterAll.setChecked(true);
            } else {
                selectedStatusFilter = mapFilter(checkedId);
            }

            isShowAllExpenses = false;
            applyExpenseDisplay();
        });

        binding.edtCategogy.setOnClickListener(v -> loadExpenseCategorySuggestions());
        binding.edtCategogy.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                loadExpenseCategorySuggestions();
            }
        });

        binding.btnSubmit.setOnClickListener(v -> submitExpense());
        binding.uploadField.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
    }

    private void loadMyExpenses() {
        if (activityId == null || activityId <= 0) {
            expenseAdapter.submit(new ArrayList<>());
            return;
        }

        ApiClient.finance(requireContext())
                .listExpenses(activityId, null)
                .enqueue(new Callback<ApiResponse<List<ExpenseDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ExpenseDto>>> call,
                                           Response<ApiResponse<List<ExpenseDto>>> response) {
                        if (binding == null) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()
                                || response.body().getBody() == null) {
                            expenseAdapter.submit(new ArrayList<>());
                            return;
                        }

                        List<ExpenseDto> filtered = new ArrayList<>();
                        for (ExpenseDto item : response.body().getBody()) {
                            boolean sameCreator = item != null
                                    && item.getCreatedById() != null
                                    && item.getCreatedById().equals(studentId);
                            boolean sameTask = item != null
                                    && item.getTaskId() != null
                                    && item.getTaskId().equals(taskId);

                            if (sameCreator && sameTask) {
                                filtered.add(item);
                            }
                        }

                        allExpenses.clear();
                        allExpenses.addAll(filtered);
                        applyExpenseDisplay();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseDto>>> call, Throwable t) {
                        if (binding == null) {
                            return;
                        }

                        expenseAdapter.submit(new ArrayList<>());
                    }
                });
    }

    private void applyExpenseDisplay() {
        List<ExpenseDto> filteredExpenses = buildFilteredExpenses();

        if (filteredExpenses.isEmpty()) {
            expenseAdapter.submit(new ArrayList<>());
            binding.tvAll.setVisibility(View.GONE);
            binding.tvAll.setText("Xem t\u1ea5t c\u1ea3");
            return;
        }

        binding.tvAll.setVisibility(filteredExpenses.size() > 3 ? View.VISIBLE : View.GONE);

        if (isShowAllExpenses) {
            expenseAdapter.submit(new ArrayList<>(filteredExpenses));
            binding.tvAll.setText("Thu g\u1ecdn");
            return;
        }

        List<ExpenseDto> limited = new ArrayList<>();
        int limit = Math.min(3, filteredExpenses.size());
        for (int i = 0; i < limit; i++) {
            limited.add(filteredExpenses.get(i));
        }

        expenseAdapter.submit(limited);
        binding.tvAll.setText("Xem t\u1ea5t c\u1ea3");
    }

    private List<ExpenseDto> buildFilteredExpenses() {
        List<ExpenseDto> filtered = new ArrayList<>();

        for (ExpenseDto item : allExpenses) {
            if (item == null) {
                continue;
            }

            if (FILTER_ALL.equals(selectedStatusFilter)) {
                filtered.add(item);
                continue;
            }

            if (item.getStatus() != null && selectedStatusFilter.equalsIgnoreCase(item.getStatus())) {
                filtered.add(item);
            }
        }

        return filtered;
    }

    private void clearExpenseForm() {
        binding.edtTaskName.setText("");
        binding.edtAmount.setText("");
        binding.edtDescription.setText("");
        binding.edtCategogy.setText("");
        binding.tvChooseFile.setText("Ch\u1ecdn \u1ea3nh");
        binding.tvUploadHint.setText("T\u1ea3i l\u00ean h\u00f3a \u0111\u01a1n ho\u1eb7c minh ch\u1ee9ng");

        selectedImageUri = null;
        uploadedEvidenceUrl = null;
        selectedCategorySuggestion = null;
        expenseCategorySuggestions.clear();
    }

    private void submitExpense() {
        if (taskId == null || taskId <= 0) {
            Toast.makeText(requireContext(), "M\u00e3 c\u00f4ng vi\u1ec7c kh\u00f4ng h\u1ee3p l\u1ec7", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedCategorySuggestion == null) {
            Toast.makeText(requireContext(), "Vui l\u00f2ng ch\u1ecdn danh m\u1ee5c", Toast.LENGTH_SHORT).show();
            return;
        }

        String amountText = getText(binding.edtAmount);
        String description = getText(binding.edtDescription);

        if (amountText.isEmpty()) {
            Toast.makeText(requireContext(), "Vui l\u00f2ng nh\u1eadp s\u1ed1 ti\u1ec1n", Toast.LENGTH_SHORT).show();
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountText.replace(",", "").trim());
        } catch (Exception e) {
            Toast.makeText(requireContext(), "S\u1ed1 ti\u1ec1n kh\u00f4ng h\u1ee3p l\u1ec7", Toast.LENGTH_SHORT).show();
            return;
        }

        CreateExpenseRequest request = new CreateExpenseRequest(
                selectedCategorySuggestion.getCategoryId(),
                amount,
                description,
                uploadedEvidenceUrl
        );

        ApiClient.finance(requireContext())
                .createExpense(taskId, request)
                .enqueue(new Callback<ApiResponse<ExpenseDto>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ExpenseDto>> call,
                                           Response<ApiResponse<ExpenseDto>> response) {
                        if (binding == null) {
                            return;
                        }

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isStatus()) {
                            Toast.makeText(requireContext(), "T\u1ea1o kho\u1ea3n chi th\u00e0nh c\u00f4ng", Toast.LENGTH_SHORT).show();
                            if (getActivity() instanceof ExpenseActivity) {
                                ((ExpenseActivity) getActivity()).refreshTabBadges();
                            }
                            clearExpenseForm();
                            setFormExpanded(false);
                            loadMyExpenses();
                            loadHoldingSummary();
                            if (isHistoryVisible) {
                                loadFundAdvanceHistory();
                            }
                            return;
                        }

                        String message = response.body() != null
                                ? response.body().getMessage()
                                : "T\u1ea1o kho\u1ea3n chi th\u1ea5t b\u1ea1i";
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ExpenseDto>> call, Throwable t) {
                        if (binding == null) {
                            return;
                        }

                        Toast.makeText(requireContext(), t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loadExpenseCategorySuggestions() {
        if (taskId == null || taskId <= 0) {
            Toast.makeText(requireContext(), "M\u00e3 c\u00f4ng vi\u1ec7c kh\u00f4ng h\u1ee3p l\u1ec7", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedCategorySuggestion = null;
        String amount = getText(binding.edtAmount);
        String amountQuery = amount.isEmpty() ? null : amount.replace(",", "").trim();

        ApiClient.finance(requireContext())
                .getExpenseCategorySuggestions(taskId, amountQuery)
                .enqueue(new Callback<ApiResponse<List<ExpenseCategorySuggestionDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ExpenseCategorySuggestionDto>>> call,
                                           Response<ApiResponse<List<ExpenseCategorySuggestionDto>>> response) {
                        if (binding == null || !isAdded()) {
                            return;
                        }

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isStatus()) {
                            expenseCategorySuggestions.clear();

                            List<ExpenseCategorySuggestionDto> data = response.body().getBody();
                            if (data != null) {
                                expenseCategorySuggestions.addAll(data);
                            }

                            bindCategoryDropdown();
                            return;
                        }

                        Toast.makeText(requireContext(), "Kh\u00f4ng th\u1ec3 t\u1ea3i danh m\u1ee5c g\u1ee3i \u00fd", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ExpenseCategorySuggestionDto>>> call,
                                          Throwable t) {
                        if (binding == null || !isAdded()) {
                            return;
                        }

                        Toast.makeText(requireContext(), t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void bindCategoryDropdown() {
        List<String> displayItems = new ArrayList<>();
        for (ExpenseCategorySuggestionDto item : expenseCategorySuggestions) {
            Double displayLimit = item.getDisplayLimitAmount();
            if (displayLimit != null) {
                displayItems.add(item.getCategoryName() + " (kh\u1ea3 d\u1ee5ng " + formatMoney(displayLimit) + ")");
            } else {
                displayItems.add(item.getCategoryName());
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                displayItems
        );

        binding.edtCategogy.setAdapter(adapter);
        binding.edtCategogy.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < expenseCategorySuggestions.size()) {
                selectedCategorySuggestion = expenseCategorySuggestions.get(position);
                binding.edtCategogy.setText(selectedCategorySuggestion.getCategoryName(), false);
            }
        });
        binding.edtCategogy.showDropDown();
    }

    private void uploadExpenseEvidence(Uri uri) {
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) {
                Toast.makeText(requireContext(), "Kh\u00f4ng th\u1ec3 m\u1edf t\u1ec7p", Toast.LENGTH_SHORT).show();
                return;
            }

            byte[] bytes = readBytes(inputStream);
            RequestBody requestFile = RequestBody.create(bytes, MediaType.parse("image/*"));
            MultipartBody.Part filePart = MultipartBody.Part.createFormData(
                    "file",
                    "expense_evidence.jpg",
                    requestFile
            );

            ApiClient.finance(requireContext())
                    .uploadExpenseEvidence(taskId, filePart)
                    .enqueue(new Callback<ApiResponse<UploadResultDto>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<UploadResultDto>> call,
                                               Response<ApiResponse<UploadResultDto>> response) {
                            if (binding == null) {
                                return;
                            }

                            if (response.isSuccessful()
                                    && response.body() != null
                                    && response.body().isStatus()
                                    && response.body().getBody() != null) {
                                uploadedEvidenceUrl = response.body().getBody().getUrl();
                                binding.tvChooseFile.setText("\u0110\u00e3 t\u1ea3i \u1ea3nh l\u00ean");
                                binding.tvUploadHint.setText(uploadedEvidenceUrl);
                                Toast.makeText(requireContext(), "T\u1ea3i l\u00ean th\u00e0nh c\u00f4ng", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            binding.tvChooseFile.setText("Ch\u1ecdn \u1ea3nh");
                            binding.tvUploadHint.setText("T\u1ea3i l\u00ean th\u1ea5t b\u1ea1i");
                            Toast.makeText(requireContext(), "T\u1ea3i l\u00ean th\u1ea5t b\u1ea1i", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<UploadResultDto>> call, Throwable t) {
                            if (binding == null) {
                                return;
                            }

                            binding.tvChooseFile.setText("Ch\u1ecdn \u1ea3nh");
                            binding.tvUploadHint.setText("T\u1ea3i l\u00ean th\u1ea5t b\u1ea1i");
                            Toast.makeText(requireContext(), t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });

        } catch (Exception e) {
            Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadHoldingSummary() {
        if (activityId == null || activityId <= 0 || taskId == null || taskId <= 0) {
            if (binding != null) {
                binding.tvCount.setText("0đ");
            }
            return;
        }

        ApiClient.finance(requireContext())
                .listMyFundAdvances(activityId, taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                           Response<ApiResponse<List<AdvanceHistoryDto>>> response) {
                        if (binding == null) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()) {
                            binding.tvCount.setText("0đ");
                            return;
                        }

                        List<AdvanceHistoryDto> data = response.body().getBody();
                        if (data == null) {
                            binding.tvCount.setText("0đ");
                            return;
                        }

                        double holdingTotal = 0d;
                        for (AdvanceHistoryDto item : data) {
                            if (item != null && "HOLDING".equalsIgnoreCase(item.getStatus())) {
                                holdingTotal += item.getRemainingAmount() != null ? item.getRemainingAmount() : 0d;
                            }
                        }

                        binding.tvCount.setText(formatMoney(holdingTotal));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                        if (binding == null) {
                            return;
                        }

                        binding.tvCount.setText("0đ");
                    }
                });
    }

    private void loadFundAdvanceHistory() {
        if (activityId == null || activityId <= 0 || taskId == null || taskId <= 0) {
            advanceHistoryAdapter.setItems(new ArrayList<>());
            return;
        }

        ApiClient.finance(requireContext())
                .listMyFundAdvances(activityId, taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                                           Response<ApiResponse<List<AdvanceHistoryDto>>> response) {
                        if (binding == null) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null
                                || !response.body().isStatus()) {
                            advanceHistoryAdapter.setItems(new ArrayList<>());
                            return;
                        }

                        List<AdvanceHistoryDto> data = response.body().getBody();
                        if (data == null) {
                            data = new ArrayList<>();
                        }

                        advanceHistoryAdapter.setItems(data);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                        if (binding == null) {
                            return;
                        }

                        advanceHistoryAdapter.setItems(new ArrayList<>());
                    }
                });
    }

    private String getText(TextView view) {
        if (view == null || view.getText() == null) {
            return "";
        }
        return view.getText().toString().trim();
    }

    private void setFormExpanded(boolean expanded) {
        isFormExpanded = expanded;

        if (binding == null) {
            return;
        }

        binding.layoutFormContent.setVisibility(expanded ? View.VISIBLE : View.GONE);
        binding.btnToggleForm.setText(expanded ? "Thu g\u1ecdn" : "M\u1edf form");
    }

    private String mapFilter(int checkedId) {
        if (checkedId == R.id.chipFilterLeader) {
            return FILTER_PENDING_LEADER;
        }
        if (checkedId == R.id.chipFilterApproved) {
            return FILTER_APPROVED;
        }
        if (checkedId == R.id.chipFilterRejected) {
            return FILTER_REJECTED;
        }
        if (checkedId == R.id.chipFilterCancelled) {
            return FILTER_CANCELLED;
        }
        return FILTER_ALL;
    }

    private String formatMoney(Double amount) {
        if (amount == null) {
            return "0đ";
        }

        try {
            return NumberFormat
                    .getCurrencyInstance(new Locale("vi", "VN"))
                    .format(amount);
        } catch (Exception e) {
            return amount + "đ";
        }
    }

    private byte[] readBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[4096];

        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }

        buffer.flush();
        return buffer.toByteArray();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

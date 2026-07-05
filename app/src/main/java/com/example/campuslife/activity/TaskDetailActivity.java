package com.example.campuslife.activity;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.MemberAdapter;
import com.example.campuslife.adapter.TaskOrganizerAdapter;
import com.example.campuslife.adapter.TaskProofAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.PreparationTaskMemberDto;
import com.example.campuslife.entity.Student;
import com.example.campuslife.entity.preparation.AdvanceHistoryDto;
import com.example.campuslife.entity.preparation.ActivityBudgetDetailDto;
import com.example.campuslife.entity.preparation.AllocateTaskFromCategoryRequest;
import com.example.campuslife.entity.preparation.ApproveExpenseRequest;
import com.example.campuslife.entity.preparation.ApproveTaskCompletionRequest;
import com.example.campuslife.entity.preparation.BudgetCategoryDto;
import com.example.campuslife.entity.preparation.FundAdvanceDebtDto;
import com.example.campuslife.entity.preparation.OrganizerDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.example.campuslife.entity.preparation.RequestTaskCompletionRequest;
import com.example.campuslife.entity.preparation.TaskAllocationSourceDto;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TaskDetailActivity extends AppCompatActivity {

    private TextView tvStatus;
    private TextView tvDeadline;
    private TextView tvAsigness;
    private TextView tvDesc;
    private TextView tvTilte;
    private TextView tvAdvanceAmount;
    private TextView tvProofHint;
    private TextView tvFinancialHint;
    private TextView tvMemberManagerHint;
    private TextView tvOrganizerPoolEmpty;
    private TextView tvFundAdvanceLoading;
    private TextView tvRequestedFundAdvanceEmpty;
    private TextView tvHoldingFundAdvanceEmpty;
    private TextView tvFundAdvanceDebtEmpty;
    private MaterialButton btnAcceptTask;
    private MaterialButton btnRejectTask;
    private MaterialButton btnAddProof;
    private MaterialButton btnViewSource;
    private MaterialButton btnAllocateFund;
    private MaterialButton btnViewFundHistory;
    private ImageView btnBack;
    private ProgressBar progressBar;
    private View layoutFinancialActions;
    private View layoutFundAdvanceReview;
    private View layoutTaskMemberManager;
    private EditText edtOrganizerSearch;
    private PreparationTaskDto currentTask;
    private long taskId = -1;
    private long currentStudentId = -1;
    private boolean isTaskPrepSupervisor = false;
    private boolean supervisorManageMode = false;
    private MemberAdapter memberAdapter;
    private TaskOrganizerAdapter organizerAdapter;
    private TaskProofAdapter proofAdapter;
    private RecyclerView rvMembers;
    private RecyclerView rvProofs;
    private RecyclerView rvOrganizerCandidates;
    private LinearLayout layoutRequestedFundAdvances;
    private LinearLayout layoutHoldingFundAdvances;
    private LinearLayout layoutFundAdvanceDebts;
    private final List<PreparationTaskMemberDto> memberItems = new ArrayList<>();
    private final List<OrganizerDto> organizerPool = new ArrayList<>();
    private final List<TaskAllocationSourceDto> allocationSources = new ArrayList<>();
    private final List<BudgetCategoryDto> budgetCategories = new ArrayList<>();
    private final List<String> proofUrls = new ArrayList<>();
    private final List<AdvanceHistoryDto> supervisorFundAdvances = new ArrayList<>();
    private final List<FundAdvanceDebtDto> supervisorFundAdvanceDebts = new ArrayList<>();
    private boolean isLoadingFundAdvances = false;
    private boolean isLoadingFundAdvanceDebts = false;
    private boolean isUploadingProofs = false;

    private final ActivityResultLauncher<String> pickProofImagesLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.GetMultipleContents(),
                    uris -> {
                        if (uris == null || uris.isEmpty()) {
                            return;
                        }
                        handlePickedProofUris(uris);
                    }
            );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        initViews();
        initActions();
        initReviewActions();
        initRecyclerViews();
        syncProofUi();
        supervisorManageMode = getIntent().getBooleanExtra("supervisor_manage_mode", false);

        long id = getIntent().getLongExtra("task_id", -1);
        if (id > 0) {
            taskId = id;
            fetchDetail(id);
            fetchMember(id);
        } else {
            toast("Thiếu task_id");
            finish();
        }
    }

    private void initViews() {
        tvTilte = findViewById(R.id.tvTilte);
        tvStatus = findViewById(R.id.tvStatus);
        tvDeadline = findViewById(R.id.tvDeadline);
        tvAsigness = findViewById(R.id.tvAsigness);
        tvDesc = findViewById(R.id.tvDesc);
        tvAdvanceAmount = findViewById(R.id.tvAdvanceAmount);
        tvProofHint = findViewById(R.id.tvProofHint);
        tvFinancialHint = findViewById(R.id.tvFinancialHint);
        tvMemberManagerHint = findViewById(R.id.tvMemberManagerHint);
        tvOrganizerPoolEmpty = findViewById(R.id.tvOrganizerPoolEmpty);
        tvFundAdvanceLoading = findViewById(R.id.tvFundAdvanceLoading);
        tvRequestedFundAdvanceEmpty = findViewById(R.id.tvRequestedFundAdvanceEmpty);
        tvHoldingFundAdvanceEmpty = findViewById(R.id.tvHoldingFundAdvanceEmpty);
        tvFundAdvanceDebtEmpty = findViewById(R.id.tvFundAdvanceDebtEmpty);
        rvMembers = findViewById(R.id.rvMember);
        rvProofs = findViewById(R.id.rvProofs);
        rvOrganizerCandidates = findViewById(R.id.rvOrganizerCandidates);
        btnAcceptTask = findViewById(R.id.btnAcceptTask);
        btnRejectTask = findViewById(R.id.btnRejectTask);
        btnAddProof = findViewById(R.id.btnAddProof);
        btnViewSource = findViewById(R.id.btnViewSource);
        btnAllocateFund = findViewById(R.id.btnAllocateFund);
        btnViewFundHistory = findViewById(R.id.btnViewFundHistory);
        btnBack = findViewById(R.id.btnBack);
        progressBar = findViewById(R.id.progressBar);
        layoutFinancialActions = findViewById(R.id.layoutFinancialActions);
        layoutFundAdvanceReview = findViewById(R.id.layoutFundAdvanceReview);
        layoutTaskMemberManager = findViewById(R.id.layoutTaskMemberManager);
        edtOrganizerSearch = findViewById(R.id.edtOrganizerSearch);
        layoutRequestedFundAdvances = findViewById(R.id.layoutRequestedFundAdvances);
        layoutHoldingFundAdvances = findViewById(R.id.layoutHoldingFundAdvances);
        layoutFundAdvanceDebts = findViewById(R.id.layoutFundAdvanceDebts);
    }

    private void initActions() {
        btnBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        btnAddProof.setOnClickListener(v -> {
            String status = getNormalizedStatus();
            if (!canEditProofs(status)) {
                if ("PENDING".equals(status) || "TODO".equals(status)) {
                    toast("Hãy nhận công việc trước khi tải minh chứng");
                    return;
                }
                if ("ACCEPTED".equals(status) || "IN_PROGRESS".equals(status)) {
                    toast("Chỉ leader hoặc owner mới được tải minh chứng");
                    return;
                }
                toast("Công việc chưa sẵn sàng để tải minh chứng");
                return;
            }
            if (proofUrls.size() >= 10) {
                toast("Tối đa 10 ảnh minh chứng");
                return;
            }
            pickProofImagesLauncher.launch("image/*");
        });

        btnViewSource.setOnClickListener(v -> loadTaskAllocationSources());
        btnAllocateFund.setOnClickListener(v -> loadBudgetCategoriesForAllocation());
        btnViewFundHistory.setOnClickListener(v -> showFundAdvanceHistoryDialog());

        edtOrganizerSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshOrganizerCandidates();
            }
        });
    }

    private void initReviewActions() {
        btnAcceptTask.setOnClickListener(v -> {
            if (currentTask == null) {
                toast("Không có dữ liệu công việc");
                return;
            }

            String status = getNormalizedStatus();
            switch (status) {
                case "PENDING":
                case "TODO":
                    if (!canAcceptCurrentTask()) {
                        toast("Chỉ member hoặc leader mới được nhận công việc này");
                        break;
                    }
                    acceptTask(currentTask.getId());
                    break;

                case "ACCEPTED":
                case "IN_PROGRESS":
                    if (!canRequestCompleteCurrentTask()) {
                        toast("Chỉ leader hoặc owner mới được gửi yêu cầu hoàn thành");
                        break;
                    }
                    requestComplete(currentTask.getId());
                    break;

                case "COMPLETION_REQUESTED":
                case "PENDING_APPROVAL":
                    if (canReviewCompletionInThisScreen()) {
                        completeDecision(currentTask.getId(), true);
                    } else {
                        toast("Công việc này đang chờ duyệt hoàn thành");
                    }
                    break;

                case "COMPLETED":
                    toast("Công việc này đã hoàn thành");
                    break;

                default:
                    toast("Trạng thái công việc không được hỗ trợ");
                    break;
            }
        });

        btnRejectTask.setOnClickListener(v -> {
            if (currentTask == null) {
                return;
            }
            if (!canReviewCompletionInThisScreen()) {
                toast("Chỉ reviewer hoặc supervisor mới được từ chối yêu cầu này");
                return;
            }
            if (!"COMPLETION_REQUESTED".equals(getNormalizedStatus())) {
                toast("Chỉ có thể từ chối khi công việc đang chờ duyệt hoàn thành");
                return;
            }
            completeDecision(currentTask.getId(), false);
        });
    }

    private void initRecyclerViews() {
        memberAdapter = new MemberAdapter();
        memberAdapter.setActionListener(new MemberAdapter.ActionListener() {
            @Override
            public void onToggleLeader(PreparationTaskMemberDto member) {
                toggleLeader(member);
            }

            @Override
            public void onRemoveMember(PreparationTaskMemberDto member) {
                confirmRemoveMember(member);
            }
        });
        rvMembers.setLayoutManager(new LinearLayoutManager(this));
        rvMembers.setNestedScrollingEnabled(false);
        rvMembers.setAdapter(memberAdapter);

        organizerAdapter = new TaskOrganizerAdapter();
        organizerAdapter.setListener(this::addMemberToTask);
        rvOrganizerCandidates.setLayoutManager(new LinearLayoutManager(this));
        rvOrganizerCandidates.setNestedScrollingEnabled(false);
        rvOrganizerCandidates.setAdapter(organizerAdapter);

        proofAdapter = new TaskProofAdapter();
        proofAdapter.setListener(new TaskProofAdapter.Listener() {
            @Override
            public void onPreview(int position, ArrayList<String> urls) {
                Intent intent = new Intent(TaskDetailActivity.this, PhotoViewerActivity.class);
                intent.putStringArrayListExtra(PhotoViewerActivity.EXTRA_PHOTOS, urls);
                intent.putExtra(PhotoViewerActivity.EXTRA_START_INDEX, position);
                intent.putExtra(PhotoViewerActivity.EXTRA_UPLOADER, "Minh chứng hoàn thành công việc");
                startActivity(intent);
            }

            @Override
            public void onRemove(int position) {
                if (!canEditProofs(getNormalizedStatus())) {
                    return;
                }
                if (position < 0 || position >= proofUrls.size()) {
                    return;
                }
                proofUrls.remove(position);
                proofAdapter.submit(proofUrls);
                syncProofUi();
            }
        });
        rvProofs.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvProofs.setNestedScrollingEnabled(false);
        rvProofs.setAdapter(proofAdapter);
        applyMemberManagerUi();
    }

    private void handlePickedProofUris(List<Uri> uris) {
        if (taskId <= 0) {
            toast("Công việc không hợp lệ");
            return;
        }

        int remainingSlots = 10 - proofUrls.size();
        if (remainingSlots <= 0) {
            toast("Tối đa 10 ảnh minh chứng");
            return;
        }

        List<Uri> limitedUris = new ArrayList<>();
        for (int i = 0; i < uris.size() && i < remainingSlots; i++) {
            limitedUris.add(uris.get(i));
        }

        if (uris.size() > remainingSlots) {
            toast("Chỉ chọn " + remainingSlots + " ảnh đầu tiên");
        }

        uploadProofSequentially(limitedUris, 0, 0);
    }

    private void uploadProofSequentially(List<Uri> uris, int index, int uploadedCount) {
        if (uris == null || uris.isEmpty()) {
            return;
        }

        if (index >= uris.size()) {
            isUploadingProofs = false;
            showLoading(false);
            syncProofUi();

            if (uploadedCount > 0) {
                toast("Đã tải lên " + uploadedCount + " ảnh minh chứng");
            }
            return;
        }

        isUploadingProofs = true;
        showLoading(true);
        syncProofUi();
        tvProofHint.setText(String.format(
                Locale.getDefault(),
                "Đang tải minh chứng %d/%d...",
                index + 1,
                uris.size()
        ));

        Uri uri = uris.get(index);

        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                uploadProofSequentially(uris, index + 1, uploadedCount);
                return;
            }

            byte[] bytes = readBytes(inputStream);
            RequestBody requestFile = RequestBody.create(bytes, MediaType.parse("image/*"));
            MultipartBody.Part filePart = MultipartBody.Part.createFormData(
                    "file",
                    "task_completion_proof_" + System.currentTimeMillis() + ".jpg",
                    requestFile
            );

            ApiClient.preparation(this)
                    .uploadCompletionProof(taskId, filePart)
                    .enqueue(new Callback<ResponseBody>() {
                        @Override
                        public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                            int nextUploadedCount = uploadedCount;

                            if (response.isSuccessful() && response.body() != null) {
                                String uploadedUrl = parseUploadedProofUrl(response.body());
                                if (uploadedUrl != null && !uploadedUrl.trim().isEmpty()) {
                                    proofUrls.add(uploadedUrl.trim());
                                    proofAdapter.submit(proofUrls);
                                    nextUploadedCount += 1;
                                } else {
                                    toast("Tải minh chứng thất bại: URL trống");
                                }
                            } else {
                                toast("Tải minh chứng thất bại");
                            }

                            uploadProofSequentially(uris, index + 1, nextUploadedCount);
                        }

                        @Override
                        public void onFailure(Call<ResponseBody> call, Throwable t) {
                            toast("Lỗi tải minh chứng: " + t.getMessage());
                            uploadProofSequentially(uris, index + 1, uploadedCount);
                        }
                    });
        } catch (Exception e) {
            toast("Không thể đọc ảnh: " + e.getMessage());
            uploadProofSequentially(uris, index + 1, uploadedCount);
        }
    }

    private String parseUploadedProofUrl(ResponseBody body) {
        try {
            String raw = body.string();
            if (raw == null) {
                return null;
            }

            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                return null;
            }

            if (trimmed.startsWith("{")) {
                JsonObject json = JsonParser.parseString(trimmed).getAsJsonObject();

                if (json.has("url")) {
                    return json.get("url").getAsString();
                }

                if (json.has("body")) {
                    JsonElement bodyElement = json.get("body");
                    if (bodyElement != null) {
                        if (bodyElement.isJsonPrimitive()) {
                            return bodyElement.getAsString();
                        }
                        if (bodyElement.isJsonObject() && bodyElement.getAsJsonObject().has("url")) {
                            return bodyElement.getAsJsonObject().get("url").getAsString();
                        }
                    }
                }

                if (json.has("data")) {
                    JsonElement dataElement = json.get("data");
                    if (dataElement != null) {
                        if (dataElement.isJsonPrimitive()) {
                            return dataElement.getAsString();
                        }
                        if (dataElement.isJsonObject() && dataElement.getAsJsonObject().has("url")) {
                            return dataElement.getAsJsonObject().get("url").getAsString();
                        }
                    }
                }
            }

            if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
                trimmed = trimmed.substring(1, trimmed.length() - 1);
            }

            return trimmed;
        } catch (Exception e) {
            return null;
        }
    }

    private void requestComplete(long id) {
        if (proofUrls.isEmpty()) {
            toast("Vui lòng tải lên ít nhất 1 ảnh minh chứng");
            return;
        }

        btnAcceptTask.setEnabled(false);
        showLoading(true);

        ApiClient.preparation(this)
                .requestCompleteTask(id, new RequestTaskCompletionRequest(new ArrayList<>(proofUrls)))
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {
                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Đã gửi yêu cầu hoàn thành");
                            PreparationTaskDto data = resp.body().getBody();
                            if (data != null) {
                                updateUI(data);
                            } else {
                                fetchDetail(id);
                            }
                        } else {
                            btnAcceptTask.setEnabled(true);
                            String message = resp.body() != null ? resp.body().getMessage() : null;
                            toast(message != null && !message.trim().isEmpty()
                                    ? message
                                    : "Không thể gửi yêu cầu hoàn thành công việc");
                            syncProofUi();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        showLoading(false);
                        btnAcceptTask.setEnabled(true);
                        toast("Lỗi kết nối: " + t.getMessage());
                        syncProofUi();
                    }
                });
    }

    private void acceptTask(long id) {
        btnAcceptTask.setEnabled(false);
        showLoading(true);

        ApiClient.preparation(this)
                .acceptTask(id)
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {
                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Đã nhận công việc");
                            PreparationTaskDto data = resp.body().getBody();
                            if (data != null) {
                                updateUI(data);
                            } else {
                                fetchDetail(id);
                            }
                        } else {
                            btnAcceptTask.setEnabled(true);
                            String message = resp.body() != null ? resp.body().getMessage() : null;
                            toast(message != null && !message.trim().isEmpty()
                                    ? message
                                    : "Không thể nhận công việc");
                            syncProofUi();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        showLoading(false);
                        btnAcceptTask.setEnabled(true);
                        toast("Lỗi kết nối: " + t.getMessage());
                        syncProofUi();
                    }
                });
    }

    private void completeDecision(long id, boolean approved) {
        btnAcceptTask.setEnabled(false);
        btnRejectTask.setEnabled(false);
        showLoading(true);

        ApiClient.preparation(this)
                .completeDecision(id, new ApproveTaskCompletionRequest(approved))
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {
                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast(approved ? "Đã duyệt hoàn thành" : "Đã từ chối hoàn thành");
                            PreparationTaskDto data = resp.body().getBody();
                            if (data != null) {
                                updateUI(data);
                            } else {
                                fetchDetail(id);
                            }
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể duyệt yêu cầu hoàn thành");
                        updateAcceptButton(currentTask);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                        updateAcceptButton(currentTask);
                    }
                });
    }

    private void showLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }

    private void resolveCurrentUserAndSupervisor() {
        ApiClient.profile(this)
                .getMyProfile()
                .enqueue(new Callback<ApiResponse<Student>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<Student>> call,
                            Response<ApiResponse<Student>> resp) {
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            Student student = resp.body().getBody();
                            currentStudentId = student != null && student.getId() != null
                                    ? student.getId()
                                    : -1;
                        } else {
                            currentStudentId = -1;
                        }
                        resolveSupervisorFromTask();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                        currentStudentId = -1;
                        resolveSupervisorFromTask();
                    }
                });
    }

    private void resolveSupervisorFromTask() {
        if (currentTask == null || currentTask.getActivityId() == null) {
            isTaskPrepSupervisor = false;
            organizerPool.clear();
            applyMemberManagerUi();
            refreshTaskActionUi();
            return;
        }

        ApiClient.preparation(this)
                .listOrganizers(currentTask.getActivityId())
                .enqueue(new Callback<ApiResponse<List<OrganizerDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<OrganizerDto>>> call,
                            Response<ApiResponse<List<OrganizerDto>>> resp) {
                        isTaskPrepSupervisor = false;
                        organizerPool.clear();

                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<OrganizerDto> organizers = resp.body().getBody();
                            if (organizers != null) {
                                organizerPool.addAll(organizers);
                                for (OrganizerDto organizer : organizers) {
                                    if (organizer == null || organizer.getStudentId() == null) {
                                        continue;
                                    }
                                    if (currentStudentId > 0
                                            && organizer.getStudentId() == currentStudentId
                                            && organizer.isPrepSupervisor()) {
                                        isTaskPrepSupervisor = true;
                                        break;
                                    }
                                }
                            }
                        }

                        applyMemberManagerUi();
                        refreshTaskActionUi();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<OrganizerDto>>> call, Throwable t) {
                        isTaskPrepSupervisor = false;
                        organizerPool.clear();
                        applyMemberManagerUi();
                        refreshTaskActionUi();
                    }
                });
    }

    private void fetchDetail(long id) {
        Context context = TaskDetailActivity.this;
        showLoading(true);

        ApiClient.preparation(context)
                .detail(id)
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null) {
                            ApiResponse<PreparationTaskDto> apiResponse = resp.body();

                            if (apiResponse.isStatus()) {
                                PreparationTaskDto data = apiResponse.getBody();
                                if (data != null) {
                                    updateUI(data);
                                } else {
                                    toast("Dữ liệu công việc trống");
                                }
                            } else {
                                toast(apiResponse.getMessage());
                            }
                        } else {
                            toast("Lỗi hệ thống: " + resp.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void fetchMember(long id) {
        Context context = TaskDetailActivity.this;
        showLoading(true);

        ApiClient.preparation(context)
                .listTaskMembers(id)
                .enqueue(new Callback<ApiResponse<List<PreparationTaskMemberDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<PreparationTaskMemberDto>>> call,
                            Response<ApiResponse<List<PreparationTaskMemberDto>>> resp) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        showLoading(false);

                        if (resp.isSuccessful() && resp.body() != null) {
                            ApiResponse<List<PreparationTaskMemberDto>> apiResponse = resp.body();
                            if (apiResponse.isStatus()) {
                                List<PreparationTaskMemberDto> data = apiResponse.getBody();
                                memberItems.clear();
                                if (data != null) {
                                    memberItems.addAll(data);
                                }
                                if (memberAdapter != null) {
                                    memberAdapter.setItems(memberItems);
                                }
                                refreshOrganizerCandidates();
                                refreshTaskActionUi();
                            } else {
                                toast(apiResponse.getMessage());
                            }
                        } else {
                            toast("Lỗi hệ thống: " + resp.code());
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<List<PreparationTaskMemberDto>>> call,
                            Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void updateUI(PreparationTaskDto task) {
        if (task == null) {
            return;
        }

        currentTask = task;

        tvTilte.setText(getSafeText(task.getTitle(), "Tên công việc"));
        tvDesc.setText(getSafeText(task.getDescription(), "Không có mô tả"));
        tvAsigness.setText(getSafeText(task.getAssigneeName(), "Chưa phân công"));
        tvAdvanceAmount.setText(formatMoney(task.getAllocatedAmount()));
        tvStatus.setText(formatStatus(task.getStatus()));

        if (task.getDeadline() != null && !task.getDeadline().trim().isEmpty()) {
            tvDeadline.setText(formatDateTime(task.getDeadline()));
        } else {
            tvDeadline.setText("--/--/----");
        }

        proofUrls.clear();
        proofUrls.addAll(task.getCompletionProofUrls());
        proofAdapter.submit(proofUrls);

        applyFinancialUi(task);
        updateAcceptButton(task);
        syncProofUi();
        resolveCurrentUserAndSupervisor();
    }

    private void applyFinancialUi(PreparationTaskDto task) {
        boolean isFinancialTask = canManageSupervisorFeatures(task);
        if (layoutFinancialActions != null) {
            layoutFinancialActions.setVisibility(isFinancialTask ? View.VISIBLE : View.GONE);
        }
        if (layoutFundAdvanceReview != null) {
            layoutFundAdvanceReview.setVisibility(isFinancialTask ? View.VISIBLE : View.GONE);
        }
        if (tvFinancialHint != null) {
            if (isFinancialTask) {
                tvFinancialHint.setText(task.getAllocatedAmount() != null && task.getAllocatedAmount() > 0
                        ? "Đã phân bổ: " + formatMoney(task.getAllocatedAmount())
                        : "Chưa có quỹ nào được phân bổ.");
            } else {
                tvFinancialHint.setText("Đây không phải công việc tài chính.");
            }
        }
        btnViewSource.setEnabled(isFinancialTask);
        btnAllocateFund.setEnabled(isFinancialTask);
        btnViewFundHistory.setEnabled(isFinancialTask);

        if (isFinancialTask) {
            loadSupervisorFundAdvanceData();
        } else {
            supervisorFundAdvances.clear();
            supervisorFundAdvanceDebts.clear();
            isLoadingFundAdvances = false;
            isLoadingFundAdvanceDebts = false;
            renderSupervisorFundAdvanceSection();
        }
    }

    private void loadSupervisorFundAdvanceData() {
        if (!canManageSupervisorFeatures()) {
            return;
        }
        if (taskId <= 0) {
            return;
        }

        Long activityId = currentTask.getActivityId();
        if (activityId == null || activityId <= 0) {
            return;
        }

        supervisorFundAdvances.clear();
        supervisorFundAdvanceDebts.clear();
        isLoadingFundAdvances = true;
        isLoadingFundAdvanceDebts = true;
        renderSupervisorFundAdvanceSection();

        ApiClient.finance(this)
                .getFundAdvances(taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                            Response<ApiResponse<List<AdvanceHistoryDto>>> resp) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        supervisorFundAdvances.clear();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<AdvanceHistoryDto> items = resp.body().getBody();
                            if (items != null) {
                                supervisorFundAdvances.addAll(items);
                            }
                        }

                        isLoadingFundAdvances = false;
                        renderSupervisorFundAdvanceSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        supervisorFundAdvances.clear();
                        isLoadingFundAdvances = false;
                        renderSupervisorFundAdvanceSection();
                    }
                });

        ApiClient.finance(this)
                .getFundAdvanceDebts(activityId, null)
                .enqueue(new Callback<ApiResponse<List<FundAdvanceDebtDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<FundAdvanceDebtDto>>> call,
                            Response<ApiResponse<List<FundAdvanceDebtDto>>> resp) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        supervisorFundAdvanceDebts.clear();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<FundAdvanceDebtDto> items = resp.body().getBody();
                            if (items != null) {
                                supervisorFundAdvanceDebts.addAll(items);
                            }
                        }

                        isLoadingFundAdvanceDebts = false;
                        renderSupervisorFundAdvanceSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<FundAdvanceDebtDto>>> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        supervisorFundAdvanceDebts.clear();
                        isLoadingFundAdvanceDebts = false;
                        renderSupervisorFundAdvanceSection();
                    }
                });
    }

    private void renderSupervisorFundAdvanceSection() {
        if (layoutFundAdvanceReview == null) {
            return;
        }

        boolean canShow = canManageSupervisorFeatures();
        layoutFundAdvanceReview.setVisibility(canShow ? View.VISIBLE : View.GONE);
        if (!canShow) {
            return;
        }

        boolean isLoading = isLoadingFundAdvances || isLoadingFundAdvanceDebts;
        if (tvFundAdvanceLoading != null) {
            tvFundAdvanceLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }

        List<AdvanceHistoryDto> requestedItems = filterFundAdvancesByStatus("REQUESTED");
        List<AdvanceHistoryDto> holdingItems = filterFundAdvancesByStatus("HOLDING");
        Map<Long, Double> debtByStudentId = buildDebtByStudentId();

        bindFundAdvanceGroup(layoutRequestedFundAdvances, requestedItems, true, debtByStudentId);
        bindFundAdvanceGroup(layoutHoldingFundAdvances, holdingItems, false, debtByStudentId);
        bindFundAdvanceDebtSummary();

        if (tvRequestedFundAdvanceEmpty != null) {
            tvRequestedFundAdvanceEmpty.setVisibility(!isLoading && requestedItems.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (tvHoldingFundAdvanceEmpty != null) {
            tvHoldingFundAdvanceEmpty.setVisibility(!isLoading && holdingItems.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private List<AdvanceHistoryDto> filterFundAdvancesByStatus(String status) {
        List<AdvanceHistoryDto> filtered = new ArrayList<>();
        for (AdvanceHistoryDto item : supervisorFundAdvances) {
            if (item == null) {
                continue;
            }
            if (status.equalsIgnoreCase(getSafeText(item.getStatus(), ""))) {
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
        if (container == null) {
            return;
        }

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
        if (row == null || item == null) {
            return;
        }

        View layoutRoot = row.findViewById(R.id.layoutRoot);
        TextView tvHeadline = row.findViewById(R.id.tvHeadline);
        TextView tvMetaLineOne = row.findViewById(R.id.tvMetaLineOne);
        TextView tvMetaLineTwo = row.findViewById(R.id.tvMetaLineTwo);
        TextView tvWarning = row.findViewById(R.id.tvWarning);
        MaterialButton btnPrimary = row.findViewById(R.id.btnPrimary);
        MaterialButton btnSecondary = row.findViewById(R.id.btnSecondary);

        if (layoutRoot != null) {
            layoutRoot.setBackgroundResource(requested
                    ? R.drawable.bg_fund_advance_requested_item
                    : R.drawable.bg_fund_advance_holding_item);
        }

        String memberName = getSafeText(item.getStudentName(), "#" + getSafeText(item.getStudentId() != null ? String.valueOf(item.getStudentId()) : null, "-"));
        String walletName = getSafeText(item.getCategoryName(), "Ví không xác định");
        String createdBy = getSafeText(item.getRequestedByName(), item.getRequestedById() != null ? "#" + item.getRequestedById() : "-");

        if (tvHeadline != null) {
            tvHeadline.setText(requested
                    ? memberName + " - " + formatMoneyValue(item.getAmount())
                    : memberName + " - Đang giữ: " + formatMoneyValue(item.getRemainingAmount()));
        }

        if (tvMetaLineOne != null) {
            tvMetaLineOne.setText("Công việc #" + getSafeText(item.getTaskId() != null ? String.valueOf(item.getTaskId()) : null, "-")
                    + " - Ví: " + walletName
                    + " - Yêu cầu bởi: " + createdBy);
        }

        if (tvMetaLineTwo != null) {
            tvMetaLineTwo.setText(requested
                    ? "Tạo lúc: " + formatDateTime(getSafeText(item.getCreatedAt(), "-"))
                    : "Duyệt lúc: " + formatDateTime(getSafeText(item.getDecidedAt(), "-")));
        }

        double holdingDebt = 0d;
        if (item.getStudentId() != null && debtByStudentId.containsKey(item.getStudentId())) {
            holdingDebt = debtByStudentId.get(item.getStudentId());
        }

        if (tvWarning != null) {
            boolean showWarning = requested && holdingDebt > 0d;
            tvWarning.setVisibility(showWarning ? View.VISIBLE : View.GONE);
            if (showWarning) {
                tvWarning.setText("Cảnh báo: thành viên vẫn đang giữ " + formatMoneyValue(holdingDebt) + ".");
            }
        }

        if (btnPrimary != null) {
            btnPrimary.setText(requested ? "Duyệt" : "Hoàn trả");
            if (requested) {
                btnPrimary.setTextColor(ContextCompat.getColor(this, R.color.white));
                btnPrimary.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.primary_dark));
                btnPrimary.setOnClickListener(v -> confirmFundAdvanceDecision(item, true));
            } else {
                btnPrimary.setTextColor(ContextCompat.getColor(this, R.color.primary_dark));
                btnPrimary.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.blue_light));
                btnPrimary.setOnClickListener(v -> confirmReturnFundAdvance(item));
            }
        }

        if (btnSecondary != null) {
            if (requested) {
                btnSecondary.setVisibility(View.VISIBLE);
                btnSecondary.setOnClickListener(v -> confirmFundAdvanceDecision(item, false));
            } else {
                btnSecondary.setVisibility(View.GONE);
            }
        }
    }

    private void bindFundAdvanceDebtSummary() {
        if (layoutFundAdvanceDebts == null) {
            return;
        }

        layoutFundAdvanceDebts.removeAllViews();

        List<FundAdvanceDebtDto> items = new ArrayList<>();
        for (FundAdvanceDebtDto debt : supervisorFundAdvanceDebts) {
            if (debt == null) {
                continue;
            }
            if (parseAmountToDouble(debt.getHoldingAmount()) > 0d) {
                items.add(debt);
            }
        }

        Collections.sort(items, (left, right) -> Double.compare(
                parseAmountToDouble(right != null ? right.getHoldingAmount() : null),
                parseAmountToDouble(left != null ? left.getHoldingAmount() : null)
        ));

        for (FundAdvanceDebtDto debt : items) {
            View row = LayoutInflater.from(this).inflate(
                    R.layout.item_fund_advance_debt,
                    layoutFundAdvanceDebts,
                    false
            );

            TextView tvStudentName = row.findViewById(R.id.tvStudentName);
            TextView tvHoldingAmount = row.findViewById(R.id.tvHoldingAmount);

            if (tvStudentName != null) {
                String studentName = getSafeText(debt.getStudentName(), debt.getStudentId() != null ? "#" + debt.getStudentId() : "Thành viên");
                tvStudentName.setText(studentName);
            }
            if (tvHoldingAmount != null) {
                tvHoldingAmount.setText(formatMoneyText(debt.getHoldingAmount()));
            }

            layoutFundAdvanceDebts.addView(row);
        }

        if (tvFundAdvanceDebtEmpty != null) {
            boolean showEmpty = !isLoadingFundAdvanceDebts && items.isEmpty();
            tvFundAdvanceDebtEmpty.setVisibility(showEmpty ? View.VISIBLE : View.GONE);
        }
    }

    private void confirmFundAdvanceDecision(AdvanceHistoryDto item, boolean approved) {
        if (item == null || item.getId() == null) {
            return;
        }

        String memberName = getSafeText(item.getStudentName(), "thành viên này");
        String amount = formatMoneyValue(item.getAmount());

        new AlertDialog.Builder(this)
                .setTitle(approved ? "Duyệt tạm ứng" : "Từ chối tạm ứng")
                .setMessage((approved ? "Duyệt" : "Từ chối") + " yêu cầu tạm ứng " + amount + " của " + memberName + "?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(approved ? "Duyệt" : "Từ chối",
                        (dialog, which) -> decideFundAdvance(item.getId(), approved))
                .show();
    }

    private void confirmReturnFundAdvance(AdvanceHistoryDto item) {
        if (item == null || item.getId() == null) {
            return;
        }

        String memberName = getSafeText(item.getStudentName(), "thành viên này");
        String remaining = formatMoneyValue(item.getRemainingAmount());

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận hoàn tạm ứng")
                .setMessage("Xác nhận " + memberName + " đã hoàn trả " + remaining + " để tất toán khoản tạm ứng này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xác nhận", (dialog, which) -> returnFundAdvance(item.getId()))
                .show();
    }

    private void decideFundAdvance(Long fundAdvanceId, boolean approved) {
        if (fundAdvanceId == null || fundAdvanceId <= 0) {
            return;
        }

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
                            loadSupervisorFundAdvanceData();
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể cập nhật yêu cầu tạm ứng");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AdvanceHistoryDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void returnFundAdvance(Long fundAdvanceId) {
        if (fundAdvanceId == null || fundAdvanceId <= 0) {
            return;
        }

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
                            toast("Đã ghi nhận hoàn tạm ứng");
                            loadSupervisorFundAdvanceData();
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể tất toán khoản tạm ứng này");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AdvanceHistoryDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void loadTaskAllocationSources() {
        if (!canManageSupervisorFeatures()) {
            toast("Chức năng phân bổ tài chính chỉ có trong chế độ giám sát");
            return;
        }
        if (taskId <= 0) {
            toast("Công việc không hợp lệ");
            return;
        }

        showLoading(true);
        ApiClient.preparation(this)
                .getTaskAllocationSources(taskId)
                .enqueue(new Callback<ApiResponse<List<TaskAllocationSourceDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<TaskAllocationSourceDto>>> call,
                            Response<ApiResponse<List<TaskAllocationSourceDto>>> resp) {
                        showLoading(false);
                        allocationSources.clear();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<TaskAllocationSourceDto> items = resp.body().getBody();
                            if (items != null) {
                                allocationSources.addAll(items);
                            }
                            showAllocationSourcesDialog();
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể tải danh sách ví nguồn");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<TaskAllocationSourceDto>>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void loadBudgetCategoriesForAllocation() {
        if (!canManageSupervisorFeatures()) {
            toast("Chức năng phân bổ tài chính chỉ có trong chế độ giám sát");
            return;
        }

        Long activityId = currentTask.getActivityId();
        if (activityId == null || activityId <= 0) {
            toast("Hoạt động không hợp lệ");
            return;
        }

        showLoading(true);
        ApiClient.finance(this)
                .getActivityBudget(activityId)
                .enqueue(new Callback<ApiResponse<ActivityBudgetDetailDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<ActivityBudgetDetailDto>> call,
                            Response<ApiResponse<ActivityBudgetDetailDto>> resp) {
                        showLoading(false);
                        budgetCategories.clear();
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            ActivityBudgetDetailDto data = resp.body().getBody();
                            if (data != null) {
                                budgetCategories.addAll(data.getCategories());
                            }
                            showAllocateBudgetDialog();
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể tải ngân sách hoạt động");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityBudgetDetailDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void showAllocationSourcesDialog() {
        if (allocationSources.isEmpty()) {
            toast("Không tìm thấy ví nguồn cho công việc này");
            return;
        }

        StringBuilder message = new StringBuilder();
        for (TaskAllocationSourceDto source : allocationSources) {
            if (source == null) {
                continue;
            }
            if (message.length() > 0) {
                message.append("\n\n");
            }
            message.append(source.getCategoryName()).append("\n")
                    .append("Đã phân bổ: ").append(formatMoneyText(source.getAllocatedAmount())).append("\n")
                    .append("Đang giữ: ").append(formatMoneyText(source.getHoldingAdvanceAmount())).append("\n")
                    .append("Còn lại: ").append(formatMoneyText(source.getAllocationRemainingAmount()));
        }

        new AlertDialog.Builder(this)
                .setTitle("Danh sách ví nguồn")
                .setMessage(message.toString())
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void showAllocateBudgetDialog() {
        if (budgetCategories.isEmpty()) {
            toast("Không có ví nguồn nào để phân bổ");
            return;
        }

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_task_allocate_budget, null, false);
        AutoCompleteTextView actSourceWallet = view.findViewById(R.id.actSourceWallet);
        EditText edtAllocateAmount = view.findViewById(R.id.edtAllocateAmount);
        final BudgetCategoryDto[] selectedSource = {null};

        List<BudgetCategoryDto> selectableSources = new ArrayList<>();
        List<String> options = new ArrayList<>();
        for (BudgetCategoryDto source : budgetCategories) {
            if (source == null || source.getId() == null) {
                continue;
            }
            Double availableToAllocate = source.getAvailableToAllocateAmount();
            if (availableToAllocate == null || availableToAllocate <= 0d) {
                continue;
            }
            selectableSources.add(source);
            options.add(source.getName() + " (" + formatMoneyValue(availableToAllocate) + ")");
        }

        if (selectableSources.isEmpty()) {
            toast("Không có ví nguồn nào còn ngân sách khả dụng");
            return;
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                R.layout.item_dropdown_wallet_option,
                options
        );
        actSourceWallet.setAdapter(adapter);
        actSourceWallet.setOnClickListener(v -> actSourceWallet.showDropDown());
        actSourceWallet.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                actSourceWallet.showDropDown();
            }
        });
        actSourceWallet.setOnItemClickListener((parent, itemView, position, id) -> {
            if (position >= 0 && position < selectableSources.size()) {
                selectedSource[0] = selectableSources.get(position);
                actSourceWallet.setError(null);
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Phân bổ ngân sách")
                .setView(view)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String amount = edtAllocateAmount.getText() != null
                            ? edtAllocateAmount.getText().toString().trim()
                            : "";
                    if (selectedSource[0] == null || selectedSource[0].getId() == null) {
                        actSourceWallet.setError("Vui lòng chọn ví nguồn");
                        return;
                    }
                    if (amount.isEmpty()) {
                        edtAllocateAmount.setError("Vui lòng nhập số tiền");
                        return;
                    }

                    allocateBudgetToTask(selectedSource[0].getId(), amount, dialog);
                }));

        dialog.show();
    }

    private void allocateBudgetToTask(Long categoryId, String amount, AlertDialog dialog) {
        if (taskId <= 0 || categoryId == null) {
            return;
        }

        showLoading(true);
        ApiClient.preparation(this)
                .allocateTaskFromCategory(taskId, new AllocateTaskFromCategoryRequest(categoryId, amount))
                .enqueue(new Callback<ApiResponse<PreparationTaskDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<PreparationTaskDto>> call,
                            Response<ApiResponse<PreparationTaskDto>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Phân bổ ngân sách thành công");
                            dialog.dismiss();
                            PreparationTaskDto data = resp.body().getBody();
                            if (data != null) {
                                updateUI(data);
                            } else {
                                fetchDetail(taskId);
                            }
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể phân bổ ngân sách");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<PreparationTaskDto>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void showFundAdvanceHistoryDialog() {
        if (!canManageSupervisorFeatures()) {
            toast("Lịch sử tạm ứng chỉ có trong chế độ giám sát");
            return;
        }

        showLoading(true);
        ApiClient.finance(this)
                .getFundAdvances(taskId)
                .enqueue(new Callback<ApiResponse<List<AdvanceHistoryDto>>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<List<AdvanceHistoryDto>>> call,
                            Response<ApiResponse<List<AdvanceHistoryDto>>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            List<AdvanceHistoryDto> items = resp.body().getBody();
                            showFundAdvanceHistoryContent(items);
                            return;
                        }

                        String message = resp.body() != null ? resp.body().getMessage() : null;
                        toast(message != null && !message.trim().isEmpty()
                                ? message
                                : "Không thể tải lịch sử tạm ứng");
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AdvanceHistoryDto>>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void showFundAdvanceHistoryContent(List<AdvanceHistoryDto> items) {
        if (items == null || items.isEmpty()) {
            toast("Không tìm thấy lịch sử tạm ứng");
            return;
        }

        StringBuilder message = new StringBuilder();
        for (AdvanceHistoryDto item : items) {
            if (item == null) {
                continue;
            }
            if (message.length() > 0) {
                message.append("\n\n");
            }
            message.append(item.getStudentName() != null ? item.getStudentName() : "Thành viên").append("\n")
                    .append("Ví: ").append(getSafeText(item.getCategoryName(), "Không xác định")).append("\n")
                    .append("Số tiền: ").append(formatMoneyValue(item.getAmount())).append("\n")
                    .append("Còn lại: ").append(formatMoneyValue(item.getRemainingAmount())).append("\n")
                    .append("Trạng thái: ").append(formatFundAdvanceStatus(item.getStatus()));
        }

        new AlertDialog.Builder(this)
                .setTitle("Lịch sử tạm ứng")
                .setMessage(message.toString())
                .setPositiveButton("Đóng", null)
                .show();
    }

    private void updateAcceptButton(PreparationTaskDto task) {
        if (btnAcceptTask == null || task == null) {
            return;
        }

        String status = normalizeStatus(task.getStatus());
        boolean canAccept = canAcceptCurrentTask();
        boolean canRequestComplete = canRequestCompleteCurrentTask();
        boolean canReviewCompletion = canReviewCompletionInThisScreen();

        switch (status) {
            case "PENDING":
            case "TODO":
                btnAcceptTask.setEnabled(canAccept);
                btnAcceptTask.setText("Nhận công việc");
                btnAcceptTask.setAlpha(canAccept ? 1f : 0.7f);
                break;

            case "ACCEPTED":
            case "IN_PROGRESS":
                btnAcceptTask.setEnabled(canRequestComplete && !isUploadingProofs);
                if (!canRequestComplete) {
                    btnAcceptTask.setText("Đang thực hiện");
                    btnAcceptTask.setAlpha(0.7f);
                    break;
                }
                btnAcceptTask.setText("Yêu cầu hoàn thành");
                btnAcceptTask.setAlpha(1f);
                break;

            case "COMPLETION_REQUESTED":
            case "PENDING_APPROVAL":
                btnAcceptTask.setEnabled(canReviewCompletion);
                btnAcceptTask.setText(isTaskPrepSupervisor ? "Duyệt hoàn thành" : "Đã yêu cầu hoàn thành");
                btnAcceptTask.setAlpha(canReviewCompletion ? 1f : 0.7f);
                if (!canReviewCompletion) {
                    btnAcceptTask.setText("Chá» admin duyá»‡t");
                }
                if (!canReviewCompletion) {
                    btnAcceptTask.setText("Ch\u1edd admin duy\u1ec7t");
                }
                break;

            case "COMPLETED":
                btnAcceptTask.setEnabled(false);
                btnAcceptTask.setText("Đã hoàn thành");
                btnAcceptTask.setAlpha(0.7f);
                break;

            default:
                btnAcceptTask.setEnabled(false);
                btnAcceptTask.setText("Không khả dụng");
                btnAcceptTask.setAlpha(0.7f);
                break;
        }

        updateSupervisorActions();
    }

    private void syncProofUi() {
        String status = getNormalizedStatus();
        boolean editable = canEditProofs(status) && !isUploadingProofs;
        proofAdapter.setEditable(editable);
        btnAddProof.setEnabled(editable && proofUrls.size() < 10);
        btnAddProof.setAlpha(btnAddProof.isEnabled() ? 1f : 0.7f);

        if (isUploadingProofs) {
            btnAddProof.setText("Đang tải lên...");
            return;
        }

        btnAddProof.setText(proofUrls.isEmpty() ? "Thêm ảnh minh chứng" : "Thêm ảnh");

        if (currentTask == null) {
            tvProofHint.setText("Đang tải chi tiết công việc...");
            return;
        }

        if ("PENDING".equals(status) || "TODO".equals(status)) {
            tvProofHint.setText("Hãy nhận công việc trước, sau đó bạn mới có thể tải ảnh minh chứng.");
            return;
        }

        if (("ACCEPTED".equals(status) || "IN_PROGRESS".equals(status))
                && !canRequestCompleteCurrentTask()) {
            tvProofHint.setText("Chỉ leader hoặc owner mới quản lý minh chứng và gửi yêu cầu hoàn thành.");
            return;
        }

        if ("COMPLETION_REQUESTED".equals(status) || "PENDING_APPROVAL".equals(status)) {
            tvProofHint.setText(canReviewCompletionInThisScreen()
                    ? "Xem minh chứng đính kèm và duyệt hoặc từ chối yêu cầu hoàn thành này."
                    : "Minh chứng đang bị khóa trong khi yêu cầu hoàn thành chờ duyệt.");
            return;
        }

        if ("COMPLETED".equals(status)) {
            tvProofHint.setText(proofUrls.isEmpty()
                    ? "Công việc này đã hoàn thành."
                    : String.format(Locale.getDefault(), "Đã nộp %d ảnh minh chứng.", proofUrls.size()));
            return;
        }

        if (!proofUrls.isEmpty()) {
            tvProofHint.setText(String.format(
                    Locale.getDefault(),
                    "Đã sẵn sàng %d/10 ảnh minh chứng",
                    proofUrls.size()
            ));
            return;
        }

        tvProofHint.setText("Tải lên tối đa 10 ảnh trước khi yêu cầu hoàn thành.");
    }

    private void applyMemberManagerUi() {
        boolean canManageMembers = isTaskPrepSupervisor && supervisorManageMode;
        if (layoutTaskMemberManager != null) {
            layoutTaskMemberManager.setVisibility(canManageMembers ? View.VISIBLE : View.GONE);
        }
        if (tvMemberManagerHint != null) {
            tvMemberManagerHint.setText(canManageMembers
                    ? "Thêm ban tổ chức, phân công trưởng nhóm hoặc xóa thành viên cho công việc này."
                    : "Chỉ người giám sát mới có thể quản lý thành viên công việc.");
        }
        if (memberAdapter != null) {
            memberAdapter.setEditable(canManageMembers);
        }
        refreshOrganizerCandidates();
    }

    private void refreshOrganizerCandidates() {
        if (organizerAdapter == null) {
            return;
        }

        Set<Long> memberIds = buildExistingMemberIdSet();
        String keyword = edtOrganizerSearch != null && edtOrganizerSearch.getText() != null
                ? edtOrganizerSearch.getText().toString().trim().toLowerCase(Locale.ROOT)
                : "";

        List<OrganizerDto> filtered = new ArrayList<>();
        for (OrganizerDto organizer : organizerPool) {
            if (organizer == null || organizer.getStudentId() == null) {
                continue;
            }

            String name = organizer.getFullName() != null ? organizer.getFullName().trim() : "";
            String studentId = String.valueOf(organizer.getStudentId());
            boolean matched = keyword.isEmpty()
                    || name.toLowerCase(Locale.ROOT).contains(keyword)
                    || studentId.contains(keyword);

            if (matched) {
                filtered.add(organizer);
            }
        }

        Collections.sort(filtered, new Comparator<OrganizerDto>() {
            @Override
            public int compare(OrganizerDto left, OrganizerDto right) {
                boolean leftExists = left != null
                        && left.getStudentId() != null
                        && memberIds.contains(left.getStudentId());
                boolean rightExists = right != null
                        && right.getStudentId() != null
                        && memberIds.contains(right.getStudentId());

                if (leftExists != rightExists) {
                    return leftExists ? 1 : -1;
                }

                String leftName = left != null && left.getFullName() != null ? left.getFullName() : "";
                String rightName = right != null && right.getFullName() != null ? right.getFullName() : "";
                return leftName.compareToIgnoreCase(rightName);
            }
        });

        organizerAdapter.setExistingMemberIds(memberIds);
        organizerAdapter.setItems(filtered);

        if (tvOrganizerPoolEmpty != null) {
            boolean isEmpty = filtered.isEmpty();
            boolean canManageMembers = isTaskPrepSupervisor && supervisorManageMode;
            tvOrganizerPoolEmpty.setVisibility(canManageMembers && isEmpty ? View.VISIBLE : View.GONE);
            if (isEmpty && !keyword.isEmpty()) {
                tvOrganizerPoolEmpty.setText("Không có người tổ chức nào khớp tìm kiếm.");
            } else {
                tvOrganizerPoolEmpty.setText("Không tìm thấy người tổ chức nào.");
            }
        }
    }

    private Set<Long> buildExistingMemberIdSet() {
        Set<Long> ids = new HashSet<>();
        for (PreparationTaskMemberDto member : memberItems) {
            if (member != null && member.getStudentId() != null) {
                ids.add(member.getStudentId());
            }
        }
        return ids;
    }

    private void addMemberToTask(OrganizerDto organizer) {
        if (!isTaskPrepSupervisor || !supervisorManageMode
                || taskId <= 0 || organizer == null || organizer.getStudentId() == null) {
            return;
        }

        showLoading(true);
        ApiClient.preparation(this)
                .addTaskMember(taskId, organizer.getStudentId())
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Đã thêm thành viên vào công việc");
                            fetchMember(taskId);
                        } else {
                            String message = resp.body() != null ? resp.body().getMessage() : null;
                            toast(message != null && !message.trim().isEmpty()
                                    ? message
                                    : "Không thể thêm thành viên vào công việc");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private void toggleLeader(PreparationTaskMemberDto member) {
        if (!isTaskPrepSupervisor || !supervisorManageMode
                || taskId <= 0 || member == null || member.getStudentId() == null) {
            return;
        }

        boolean isLeader = "LEADER".equalsIgnoreCase(member.getRole());
        Call<ApiResponse<Object>> call = isLeader
                ? ApiClient.preparation(this).removeTaskLeader(taskId, member.getStudentId())
                : ApiClient.preparation(this).assignTaskLeader(taskId, member.getStudentId());

        showLoading(true);
        call.enqueue(new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> resp) {
                showLoading(false);
                if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                    toast(isLeader ? "Đã gỡ vai trò trưởng nhóm" : "Đã phân công trưởng nhóm");
                    fetchMember(taskId);
                    fetchDetail(taskId);
                } else {
                    String message = resp.body() != null ? resp.body().getMessage() : null;
                    toast(message != null && !message.trim().isEmpty()
                            ? message
                            : "Không thể cập nhật vai trò trưởng nhóm");
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                showLoading(false);
                toast("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    private void confirmRemoveMember(PreparationTaskMemberDto member) {
        if (!isTaskPrepSupervisor || !supervisorManageMode || member == null) {
            return;
        }

        String memberName = getSafeText(member.getStudentName(), "thành viên này");
        new AlertDialog.Builder(this)
                .setTitle("Xóa thành viên")
                .setMessage("Xóa " + memberName + " khỏi công việc này?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> removeMemberFromTask(member))
                .show();
    }

    private void removeMemberFromTask(PreparationTaskMemberDto member) {
        if (!isTaskPrepSupervisor || !supervisorManageMode
                || taskId <= 0 || member == null || member.getStudentId() == null) {
            return;
        }

        showLoading(true);
        ApiClient.preparation(this)
                .deleteTaskMember(taskId, member.getStudentId())
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> resp) {
                        showLoading(false);
                        if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                            toast("Đã xóa thành viên khỏi công việc");
                            fetchMember(taskId);
                            fetchDetail(taskId);
                        } else {
                            String message = resp.body() != null ? resp.body().getMessage() : null;
                            toast(message != null && !message.trim().isEmpty()
                                    ? message
                                    : "Không thể xóa thành viên khỏi công việc");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        showLoading(false);
                        toast("Lỗi kết nối: " + t.getMessage());
                    }
                });
    }

    private boolean canEditProofs(String normalizedStatus) {
        return canRequestCompleteCurrentTask()
                && ("ACCEPTED".equals(normalizedStatus)
                || "IN_PROGRESS".equals(normalizedStatus));
    }

    private String getNormalizedStatus() {
        return currentTask == null ? "" : normalizeStatus(currentTask.getStatus());
    }

    private void refreshTaskActionUi() {
        applyFinancialUi(currentTask);
        updateAcceptButton(currentTask);
        syncProofUi();
    }

    private PreparationTaskMemberDto findCurrentTaskMember() {
        if (currentStudentId <= 0) {
            return null;
        }

        for (PreparationTaskMemberDto member : memberItems) {
            if (member == null || member.getStudentId() == null) {
                continue;
            }
            if (member.getStudentId().equals(currentStudentId)) {
                return member;
            }
        }
        return null;
    }

    private boolean isCurrentUserTaskLeader() {
        PreparationTaskMemberDto member = findCurrentTaskMember();
        return member != null && "LEADER".equalsIgnoreCase(member.getRole());
    }

    private boolean isCurrentUserTaskMember() {
        PreparationTaskMemberDto member = findCurrentTaskMember();
        if (member == null) {
            return false;
        }

        String role = member.getRole();
        return role == null
                || role.trim().isEmpty()
                || "MEMBER".equalsIgnoreCase(role)
                || "LEADER".equalsIgnoreCase(role);
    }

    private boolean isCurrentUserTaskOwner() {
        return currentStudentId > 0
                && currentTask != null
                && currentTask.getOwnerId() != null
                && currentTask.getOwnerId().equals(currentStudentId);
    }

    private boolean canAcceptCurrentTask() {
        if (currentTask == null || currentStudentId <= 0) {
            return false;
        }

        String status = getNormalizedStatus();
        if (!"PENDING".equals(status) && !"TODO".equals(status)) {
            return false;
        }

        Long assigneeId = currentTask.getAssigneeId();
        return assigneeId == null || assigneeId.equals(currentStudentId);
    }

    private boolean canRequestCompleteCurrentTask() {
        return isCurrentUserTaskLeader() || isCurrentUserTaskOwner();
    }

    private boolean canReviewCompletionInThisScreen() {
        return supervisorManageMode && isTaskPrepSupervisor;
    }

    private boolean canManageSupervisorFeatures() {
        return canManageSupervisorFeatures(currentTask);
    }

    private boolean canManageSupervisorFeatures(PreparationTaskDto task) {
        return task != null
                && task.isFinancial()
                && supervisorManageMode
                && isTaskPrepSupervisor;
    }

    private void updateSupervisorActions() {
        if (btnRejectTask == null) {
            return;
        }

        boolean canReject = currentTask != null
                && "COMPLETION_REQUESTED".equals(normalizeStatus(currentTask.getStatus()))
                && canReviewCompletionInThisScreen();

        btnRejectTask.setVisibility(canReject ? View.VISIBLE : View.GONE);
        btnRejectTask.setEnabled(canReject);
        btnRejectTask.setAlpha(canReject ? 1f : 0.7f);
    }

    private String normalizeStatus(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        switch (normalized) {
            case "TODO":
                return "PENDING";
            case "IN_PROGRESS":
                return "ACCEPTED";
            case "PENDING_APPROVAL":
                return "COMPLETION_REQUESTED";
            default:
                return normalized;
        }
    }

    private void toast(String message) {
        if (message != null && !message.trim().isEmpty()) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        }
    }

    private String getSafeText(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value.trim();
    }

    private String formatStatus(String status) {
        String normalized = normalizeStatus(status);

        switch (normalized) {
            case "PENDING":
            case "TODO":
                return "CHỜ XỬ LÝ";
            case "ACCEPTED":
            case "IN_PROGRESS":
                return "ĐANG THỰC HIỆN";
            case "COMPLETION_REQUESTED":
            case "PENDING_APPROVAL":
                return "CHỜ DUYỆT HOÀN THÀNH";
            case "COMPLETED":
                return "ĐÃ HOÀN THÀNH";
            default:
                return normalized.isEmpty() ? "KHÔNG XÁC ĐỊNH" : normalized;
        }
    }

    private String formatFundAdvanceStatus(String status) {
        String normalized = normalizeStatus(status);

        switch (normalized) {
            case "REQUESTED":
                return "ĐÃ YÊU CẦU";
            case "APPROVED":
                return "ĐÃ DUYỆT";
            case "REJECTED":
                return "ĐÃ TỪ CHỐI";
            case "HOLDING":
                return "ĐANG GIỮ";
            case "RETURNED":
                return "ĐÃ HOÀN TRẢ";
            default:
                return normalized.isEmpty() ? "KHÔNG XÁC ĐỊNH" : normalized;
        }
    }

    private String formatDateTime(String raw) {
        try {
            String value = raw.replace("T", " ");
            if (value.length() >= 16) {
                return value.substring(0, 16);
            }
            return value;
        } catch (Exception e) {
            return raw;
        }
    }

    private String formatMoney(Double amount) {
        if (amount == null || amount <= 0) {
            return "Chưa tạm ứng";
        }

        DecimalFormat formatter = new DecimalFormat("#,###.##");
        return formatter.format(amount) + " VND";
    }

    private String formatMoneyText(String amount) {
        if (amount == null || amount.trim().isEmpty()) {
            return "0 VND";
        }
        try {
            double value = parseAmountToDouble(amount);
            return formatMoneyValue(value);
        } catch (Exception e) {
            return amount;
        }
    }

    private String formatMoneyValue(Double amount) {
        if (amount == null) {
            return "0 VND";
        }
        DecimalFormat formatter = new DecimalFormat("#,###.##");
        return formatter.format(amount) + " VND";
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

    private byte[] readBytes(InputStream inputStream) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int nRead;
        byte[] data = new byte[4096];

        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }

        buffer.flush();
        return buffer.toByteArray();
    }
}

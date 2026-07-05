package com.example.campuslife.activity;

import android.database.Cursor;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.SubmissionResponse;
import com.example.campuslife.utils.FileUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import android.provider.OpenableColumns;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SubmitReportActivity extends AppCompatActivity {

    private static final int REQUEST_PICK_FILE = 100;

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvActivityName;
    private TextView tvGradedLocked;
    private TextView tvGradeResult;
    private TextView tvGradeScore;
    private TextView tvGradeFeedback;
    private TextView tvGradedAt;
    private TextView tvTaskDescription;
    private TextView tvTaskDeadline;
    private TextView tvSubmittedAt;
    private TextView tvAttachmentName;
    private TextView tvAttachmentHint;
    private TextView tvAttachmentType;
    private MaterialCardView cardGradeResult;
    private MaterialCardView cardAttachmentPreview;
    private TextInputEditText edtEmail;
    private MaterialButton btnUpload;
    private MaterialButton btnSubmit;
    private MaterialButton btnUpdate;
    private MaterialButton btnDelete;
    private ShapeableImageView imgAttachmentPreview;
    private LinearLayout layoutAttachmentFile;

    private File selectedFile;
    private Uri selectedFileUri;
    private Long currentSubmissionId;
    private long taskId;
    private boolean submissionLocked;
    private String activityName;
    private String taskDescription;
    private String taskDeadline;
    private String currentAttachmentUrl;
    private String currentAttachmentName;
    private boolean currentAttachmentImage;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_submit);

        btnBack = findViewById(R.id.btnBack);
        tvActivityName = findViewById(R.id.tvActivityName);
        tvTitle = findViewById(R.id.tvTitle);
        edtEmail = findViewById(R.id.edtEmail);
        btnUpload = findViewById(R.id.btnUpload);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        tvGradedLocked = findViewById(R.id.tvGradedLocked);
        cardGradeResult = findViewById(R.id.cardGradeResult);
        tvGradeResult = findViewById(R.id.tvGradeResult);
        tvGradeScore = findViewById(R.id.tvGradeScore);
        tvGradeFeedback = findViewById(R.id.tvGradeFeedback);
        tvGradedAt = findViewById(R.id.tvGradedAt);
        tvTaskDescription = findViewById(R.id.tvTaskDescription);
        tvTaskDeadline = findViewById(R.id.tvTaskDeadline);
        tvSubmittedAt = findViewById(R.id.tvSubmittedAt);
        cardAttachmentPreview = findViewById(R.id.cardAttachmentPreview);
        imgAttachmentPreview = findViewById(R.id.imgAttachmentPreview);
        layoutAttachmentFile = findViewById(R.id.layoutAttachmentFile);
        tvAttachmentName = findViewById(R.id.tvAttachmentName);
        tvAttachmentHint = findViewById(R.id.tvAttachmentHint);
        tvAttachmentType = findViewById(R.id.tvAttachmentType);

        String title = getIntent().getStringExtra("task_name");
        activityName = getIntent().getStringExtra("activity_name");
        taskDescription = getIntent().getStringExtra("task_description");
        taskDeadline = getIntent().getStringExtra("task_deadline");
        taskId = getIntent().getLongExtra("task_id", -1);
        if (title != null && !title.isEmpty()) {
            tvTitle.setText(title);
        }
        bindTaskOverview(activityName, taskDescription, taskDeadline, null);

        btnBack.setOnClickListener(v -> finish());
        cardAttachmentPreview.setOnClickListener(v -> openCurrentAttachment());
        bindUploadButtonForEdit();

        if (taskId != -1) {
            loadMySubmissions(taskId);
        }

        btnSubmit.setOnClickListener(v -> {
            if (submissionLocked) {
                showGradedMessage();
                return;
            }

            String content = getContentText();
            if (content.isEmpty() && selectedFile == null) {
                Toast.makeText(this, R.string.report_submit_need_content, Toast.LENGTH_SHORT).show();
                return;
            }
            submitTask(taskId, content, selectedFile);
        });

        btnUpdate.setOnClickListener(v -> {
            if (submissionLocked) {
                showGradedMessage();
                return;
            }

            String content = getContentText();
            if (currentSubmissionId == null) {
                Toast.makeText(this, R.string.report_submit_not_found, Toast.LENGTH_SHORT).show();
                return;
            }
            updateSubmission(currentSubmissionId, content, selectedFile);
        });

        btnDelete.setOnClickListener(v -> {
            if (submissionLocked) {
                showGradedMessage();
                return;
            }
            confirmDelete();
        });
    }

    private String getContentText() {
        return edtEmail.getText() != null ? edtEmail.getText().toString().trim() : "";
    }

    private void openFilePicker() {
        if (submissionLocked) {
            showGradedMessage();
            return;
        }

        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        startActivityForResult(Intent.createChooser(intent, getString(R.string.report_submit_picker_title)), REQUEST_PICK_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (submissionLocked) {
            return;
        }

        if (requestCode == REQUEST_PICK_FILE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String filePath = FileUtils.getPath(this, uri);
            if (filePath != null) {
                selectedFile = new File(filePath);
                selectedFileUri = uri;
                bindLocalAttachmentPreview(uri, selectedFile.getName());
                bindUploadButtonForEdit();
                btnUpload.setText(R.string.report_submit_replace_file);
                Toast.makeText(this, getString(R.string.report_submit_file_selected, selectedFile.getName()), Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.report_submit_file_error, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loadMySubmissions(long taskId) {
        ApiClient.activityReports(this)
                .getMySubmissions(taskId)
                .enqueue(new Callback<ApiResponse<SubmissionResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<SubmissionResponse>> call,
                                           Response<ApiResponse<SubmissionResponse>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                            SubmissionResponse submission = response.body().getData();
                            if (submission != null) {
                                currentSubmissionId = submission.getId();
                                edtEmail.setText(submission.getContent());
                                bindTaskOverview(activityName, taskDescription, taskDeadline, submission.getSubmittedAt());

                                btnSubmit.setVisibility(View.GONE);
                                applySubmissionLock(submission.isGraded());
                                bindGradeResult(submission);

                                if (submission.getFileUrls() != null && !submission.getFileUrls().isEmpty()) {
                                    bindRemoteAttachmentPreview(submission.getFileUrls().get(0));
                                    if (submissionLocked) {
                                        bindUploadButtonForView();
                                    } else {
                                        bindUploadButtonForEdit();
                                        btnUpload.setText(R.string.report_submit_replace_file);
                                    }
                                } else if (submissionLocked) {
                                    clearAttachmentPreview();
                                    btnUpload.setText(R.string.report_submit_no_attachment);
                                    btnUpload.setEnabled(false);
                                } else {
                                    clearAttachmentPreview();
                                    bindUploadButtonForEdit();
                                }
                                return;
                            }
                        }

                        applySubmissionLock(false);
                        bindTaskOverview(activityName, taskDescription, taskDeadline, null);
                        cardGradeResult.setVisibility(View.GONE);
                        btnSubmit.setVisibility(View.VISIBLE);
                        btnUpdate.setVisibility(View.GONE);
                        btnDelete.setVisibility(View.GONE);
                        clearAttachmentPreview();
                        bindUploadButtonForEdit();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<SubmissionResponse>> call, Throwable t) {
                        Toast.makeText(
                                SubmitReportActivity.this,
                                getString(R.string.report_submit_load_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void submitTask(long taskId, String content, File file) {
        MultipartBody.Part filePart = createFilePart(file);
        RequestBody textBody = RequestBody.create(MediaType.parse("text/plain"), content);

        ApiClient.activityReports(this)
                .submitTask(taskId, textBody, filePart)
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<Object> result = response.body();
                            if (result.isStatus()) {
                                Toast.makeText(SubmitReportActivity.this, R.string.report_submit_success, Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Toast.makeText(SubmitReportActivity.this, result.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        } else {
                            Toast.makeText(SubmitReportActivity.this, R.string.report_submit_failed, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        Toast.makeText(
                                SubmitReportActivity.this,
                                getString(R.string.report_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void updateSubmission(long submissionId, String content, File file) {
        if (submissionLocked) {
            showGradedMessage();
            return;
        }

        MultipartBody.Part filePart = createFilePart(file);
        RequestBody textBody = RequestBody.create(MediaType.parse("text/plain"), content);

        ApiClient.activityReports(this)
                .updateSubmission(submissionId, textBody, filePart)
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<Object> result = response.body();
                            if (result.isStatus()) {
                                Toast.makeText(SubmitReportActivity.this, R.string.report_submit_update_success, Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Toast.makeText(SubmitReportActivity.this, result.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        } else {
                            Toast.makeText(SubmitReportActivity.this, R.string.report_submit_update_failed, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        Toast.makeText(
                                SubmitReportActivity.this,
                                getString(R.string.report_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private MultipartBody.Part createFilePart(File file) {
        if (file != null && file.exists()) {
            RequestBody reqFile = RequestBody.create(MediaType.parse("multipart/form-data"), file);
            return MultipartBody.Part.createFormData("files", file.getName(), reqFile);
        }
        return null;
    }

    private void confirmDelete() {
        if (submissionLocked) {
            showGradedMessage();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.report_submit_delete_title)
                .setMessage(R.string.report_submit_delete_message)
                .setPositiveButton(R.string.report_submit_delete_confirm, (dialog, which) -> deleteSubmission())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void deleteSubmission() {
        if (submissionLocked || currentSubmissionId == null) {
            showGradedMessage();
            return;
        }

        ApiClient.activityReports(this)
                .deleteSubmission(currentSubmissionId)
                .enqueue(new Callback<ApiResponse<Object>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            ApiResponse<Object> result = response.body();
                            if (result.isStatus()) {
                                Toast.makeText(SubmitReportActivity.this, R.string.report_submit_delete_success, Toast.LENGTH_SHORT).show();
                                resetForm();
                            } else {
                                Toast.makeText(SubmitReportActivity.this, result.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        } else {
                            Toast.makeText(SubmitReportActivity.this, R.string.report_submit_delete_failed, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                        Toast.makeText(
                                SubmitReportActivity.this,
                                getString(R.string.report_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void resetForm() {
        applySubmissionLock(false);
        cardGradeResult.setVisibility(View.GONE);
        edtEmail.setText("");
        selectedFile = null;
        selectedFileUri = null;
        currentSubmissionId = null;
        btnSubmit.setVisibility(View.VISIBLE);
        btnUpdate.setVisibility(View.GONE);
        btnDelete.setVisibility(View.GONE);
        bindTaskOverview(activityName, taskDescription, taskDeadline, null);
        clearAttachmentPreview();
        bindUploadButtonForEdit();
        btnUpload.setText(R.string.report_submit_reset_upload);
    }

    private void applySubmissionLock(boolean locked) {
        submissionLocked = locked;
        edtEmail.setEnabled(!locked);
        edtEmail.setFocusable(!locked);
        edtEmail.setFocusableInTouchMode(!locked);
        edtEmail.setCursorVisible(!locked);

        btnUpdate.setVisibility(locked ? View.GONE : View.VISIBLE);
        btnDelete.setVisibility(locked ? View.GONE : View.VISIBLE);
        tvGradedLocked.setVisibility(locked ? View.VISIBLE : View.GONE);
    }

    private void showGradedMessage() {
        Toast.makeText(this, R.string.report_submit_locked_toast, Toast.LENGTH_LONG).show();
    }

    private void bindTaskOverview(String activityName, String description, String deadline, String submittedAt) {
        if (hasText(activityName)) {
            tvActivityName.setText(getString(R.string.report_submit_event_name, activityName.trim()));
            tvActivityName.setVisibility(View.VISIBLE);
        } else {
            tvActivityName.setVisibility(View.GONE);
        }

        tvTaskDescription.setText(hasText(description)
                ? description.trim()
                : getString(R.string.report_submit_intro));

        if (hasText(deadline)) {
            tvTaskDeadline.setText(getString(R.string.report_submit_deadline_time, formatDateTime(deadline)));
            tvTaskDeadline.setVisibility(View.VISIBLE);
        } else {
            tvTaskDeadline.setVisibility(View.GONE);
        }

        if (hasText(submittedAt)) {
            tvSubmittedAt.setText(getString(R.string.report_submit_submitted_time, formatDateTime(submittedAt)));
            tvSubmittedAt.setVisibility(View.VISIBLE);
        } else {
            tvSubmittedAt.setVisibility(View.GONE);
        }
    }

    private void bindGradeResult(SubmissionResponse submission) {
        if (!submission.isGraded()) {
            cardGradeResult.setVisibility(View.GONE);
            return;
        }

        cardGradeResult.setVisibility(View.VISIBLE);
        boolean passed = Boolean.TRUE.equals(submission.getCompleted());
        tvGradeResult.setText(passed ? R.string.report_submit_grade_passed : R.string.report_submit_grade_not_passed);

        int accentText = ContextCompat.getColor(
                this,
                passed ? R.color.detail_status_open_text : R.color.detail_status_closed_text
        );
        int accentBg = ContextCompat.getColor(
                this,
                passed ? R.color.detail_status_open_bg : R.color.detail_status_closed_bg
        );
        tvGradeResult.setTextColor(accentText);
        tvGradeScore.setTextColor(accentText);
        tvGradeScore.setBackgroundTintList(ColorStateList.valueOf(accentBg));

        if (submission.getScore() != null) {
            double score = submission.getScore();
            String scoreText = score == Math.rint(score)
                    ? String.valueOf((int) score)
                    : String.valueOf(score);
            tvGradeScore.setText(getString(R.string.report_submit_grade_points, scoreText));
            tvGradeScore.setVisibility(View.VISIBLE);
        } else {
            tvGradeScore.setVisibility(View.GONE);
        }

        if (hasText(submission.getFeedback())) {
            tvGradeFeedback.setText(getString(R.string.report_submit_grade_feedback, submission.getFeedback().trim()));
            tvGradeFeedback.setVisibility(View.VISIBLE);
        } else {
            tvGradeFeedback.setVisibility(View.GONE);
        }

        if (hasText(submission.getGradedAt())) {
            tvGradedAt.setText(getString(R.string.report_submit_grade_time, formatDateTime(submission.getGradedAt())));
            tvGradedAt.setVisibility(View.VISIBLE);
        } else {
            tvGradedAt.setVisibility(View.GONE);
        }
    }

    private String formatDateTime(String value) {
        if (!hasText(value)) {
            return value;
        }
        String normalized = value.trim().replace(" ", "T");
        try {
            return LocalDateTime.parse(normalized)
                    .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.getDefault()));
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(normalized)
                    .toLocalDateTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.getDefault()));
        } catch (Exception ignored) {
        }
        try {
            return ZonedDateTime.parse(normalized)
                    .toLocalDateTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.getDefault()));
        } catch (Exception ignored) {
        }
        return value;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private void bindLocalAttachmentPreview(Uri uri, String fallbackName) {
        currentAttachmentUrl = null;
        currentAttachmentName = resolveDisplayName(uri, fallbackName);
        currentAttachmentImage = isImageUri(uri, currentAttachmentName);
        showAttachmentPreview(currentAttachmentName, currentAttachmentImage, uri);
    }

    private void bindRemoteAttachmentPreview(String fileUrl) {
        selectedFileUri = null;
        currentAttachmentUrl = buildAbsoluteUrl(fileUrl);
        currentAttachmentName = extractFileName(currentAttachmentUrl);
        currentAttachmentImage = isImagePath(currentAttachmentName);
        showAttachmentPreview(currentAttachmentName, currentAttachmentImage, Uri.parse(currentAttachmentUrl));
    }

    private void showAttachmentPreview(String fileName, boolean isImage, Uri previewUri) {
        cardAttachmentPreview.setVisibility(View.VISIBLE);
        tvAttachmentName.setText(fileName);
        tvAttachmentHint.setText(R.string.report_submit_attachment_tap_to_view);
        tvAttachmentType.setVisibility(View.VISIBLE);

        if (isImage) {
            layoutAttachmentFile.setVisibility(View.GONE);
            imgAttachmentPreview.setVisibility(View.VISIBLE);
            tvAttachmentType.setText(R.string.report_submit_attachment_image);
            Glide.with(this)
                    .load(previewUri)
                    .placeholder(R.drawable.placeholder)
                    .centerCrop()
                    .into(imgAttachmentPreview);
        } else {
            imgAttachmentPreview.setVisibility(View.GONE);
            layoutAttachmentFile.setVisibility(View.VISIBLE);
            tvAttachmentType.setText(R.string.report_submit_attachment_file);
            Glide.with(this).clear(imgAttachmentPreview);
        }
    }

    private void clearAttachmentPreview() {
        currentAttachmentUrl = null;
        currentAttachmentName = null;
        currentAttachmentImage = false;
        imgAttachmentPreview.setVisibility(View.GONE);
        layoutAttachmentFile.setVisibility(View.GONE);
        tvAttachmentType.setVisibility(View.GONE);
        cardAttachmentPreview.setVisibility(View.GONE);
        Glide.with(this).clear(imgAttachmentPreview);
    }

    private void bindUploadButtonForEdit() {
        btnUpload.setEnabled(!submissionLocked);
        btnUpload.setText(R.string.report_submit_upload);
        btnUpload.setOnClickListener(v -> openFilePicker());
    }

    private void bindUploadButtonForView() {
        btnUpload.setEnabled(true);
        btnUpload.setText(R.string.report_submit_view_file);
        btnUpload.setOnClickListener(v -> openCurrentAttachment());
    }

    private void openCurrentAttachment() {
        if (!hasText(currentAttachmentName) && currentAttachmentUrl == null && selectedFileUri == null) {
            return;
        }

        try {
            Uri localAttachmentUri = getLocalAttachmentUri();
            Intent intent = new Intent(Intent.ACTION_VIEW);
            if (localAttachmentUri != null) {
                intent.setDataAndType(localAttachmentUri, resolveMimeType(localAttachmentUri, currentAttachmentName));
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else if (selectedFileUri != null) {
                intent.setDataAndType(selectedFileUri, resolveMimeType(selectedFileUri, currentAttachmentName));
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else if (currentAttachmentUrl != null) {
                Uri remoteUri = Uri.parse(currentAttachmentUrl);
                String mimeType = resolveMimeTypeFromName(currentAttachmentName);
                if (hasText(mimeType)) {
                    intent.setDataAndType(remoteUri, mimeType);
                } else {
                    intent.setData(remoteUri);
                }
            } else {
                return;
            }
            startActivity(intent);
        } catch (Exception ignored) {
            Toast.makeText(this, R.string.report_submit_open_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private String resolveDisplayName(Uri uri, String fallbackName) {
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String displayName = cursor.getString(index);
                    if (hasText(displayName)) {
                        return displayName;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return hasText(fallbackName) ? fallbackName : getString(R.string.report_submit_attachment_name_fallback);
    }

    private String buildAbsoluteUrl(String fileUrl) {
        if (!hasText(fileUrl)) {
            return "";
        }
        if (fileUrl.startsWith("http://") || fileUrl.startsWith("https://")) {
            return normalizeLocalhostUrl(fileUrl);
        }
        String baseUrl = normalizeLocalhostUrl(BuildConfig.BASE_URL);
        boolean baseEndsWithSlash = baseUrl.endsWith("/");
        boolean pathStartsWithSlash = fileUrl.startsWith("/");
        if (baseEndsWithSlash && pathStartsWithSlash) {
            return baseUrl.substring(0, baseUrl.length() - 1) + fileUrl;
        }
        if (!baseEndsWithSlash && !pathStartsWithSlash) {
            return baseUrl + "/" + fileUrl;
        }
        return baseUrl + fileUrl;
    }

    private String extractFileName(String source) {
        if (!hasText(source)) {
            return getString(R.string.report_submit_attachment_name_fallback);
        }
        String path = source.split("\\?")[0];
        int lastSlash = path.lastIndexOf('/');
        if (lastSlash >= 0 && lastSlash < path.length() - 1) {
            return Uri.decode(path.substring(lastSlash + 1));
        }
        return path;
    }

    private boolean isImageUri(Uri uri, String fallbackName) {
        String mimeType = getContentResolver().getType(uri);
        if (hasText(mimeType)) {
            return mimeType.startsWith("image/");
        }
        return isImagePath(fallbackName);
    }

    private boolean isImagePath(String source) {
        if (!hasText(source)) {
            return false;
        }
        String lower = source.toLowerCase(Locale.ROOT).split("\\?")[0];
        return lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".webp")
                || lower.endsWith(".gif")
                || lower.endsWith(".bmp");
    }

    private String resolveMimeType(Uri uri, String fallbackName) {
        String mimeType = getContentResolver().getType(uri);
        if (hasText(mimeType)) {
            return mimeType;
        }
        String fileNameMimeType = resolveMimeTypeFromName(fallbackName);
        if (hasText(fileNameMimeType)) {
            return fileNameMimeType;
        }
        if (isImagePath(fallbackName)) {
            return "image/*";
        }
        return "*/*";
    }

    private Uri getLocalAttachmentUri() {
        if (selectedFile == null || !selectedFile.exists()) {
            return null;
        }
        try {
            return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", selectedFile);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String resolveMimeTypeFromName(String fileName) {
        if (!hasText(fileName)) {
            return null;
        }
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot < 0 || lastDot >= fileName.length() - 1) {
            return null;
        }
        String extension = fileName.substring(lastDot + 1).toLowerCase(Locale.ROOT);
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
    }

    private String normalizeLocalhostUrl(String url) {
        if (!hasText(url) || !url.contains("localhost")) {
            return url;
        }
        return url.replace("http://localhost:8080", "http://10.0.2.2:8080")
                .replace("https://localhost:8080", "http://10.0.2.2:8080")
                .replace("://localhost", "://10.0.2.2");
    }
}

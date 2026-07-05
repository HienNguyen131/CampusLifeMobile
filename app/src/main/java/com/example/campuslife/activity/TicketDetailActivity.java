package com.example.campuslife.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.google.android.material.button.MaterialButton;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketDetailActivity extends AppCompatActivity {

    private ImageView btnBack;
    private ImageView btnReport;
    private TextView tvTicketTitle;
    private ImageView imgQrCode;
    private TextView tvHeroEventDate;
    private TextView tvQrHint;
    private TextView tvTicketCodeValue;
    private TextView tvDateValue;
    private TextView tvRegisteredDateValue;
    private TextView tvEventDateValue;
    private TextView tvAddressValue;
    private TextView tvStudentNameValue;
    private TextView tvStudentCodeValue;
    private TextView tvStatusValue;
    private MaterialButton btnCancel;

    private long activityId = -1;
    private long studentId = -1;
    private String currentStatus = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ticket_detail);

        btnBack = findViewById(R.id.btnBack);
        btnReport = findViewById(R.id.btnReport);
        tvTicketTitle = findViewById(R.id.tvTicketTitle);
        imgQrCode = findViewById(R.id.imgQrCode);
        tvHeroEventDate = findViewById(R.id.tvHeroEventDate);
        tvQrHint = findViewById(R.id.tvQrHint);
        tvTicketCodeValue = findViewById(R.id.TicketCode);
        tvDateValue = findViewById(R.id.tvDateValue);
        tvRegisteredDateValue = findViewById(R.id.tvRegisteredDateValue);
        tvEventDateValue = findViewById(R.id.tvEventDateValue);
        tvAddressValue = findViewById(R.id.tvAddressValue);
        tvStudentNameValue = findViewById(R.id.tvStudentNameValue);
        tvStudentCodeValue = findViewById(R.id.tvStudentCodeValue);
        tvStatusValue = findViewById(R.id.tvStatusValue);
        btnCancel = findViewById(R.id.btnCancel);

        btnBack.setOnClickListener(v -> finish());
        btnReport.setOnClickListener(v -> {
            Intent intent = new Intent(TicketDetailActivity.this, ReportActivity.class);
            intent.putExtra("activity_id", activityId);
            intent.putExtra("student_id", studentId);
            startActivity(intent);
        });
        btnCancel.setOnClickListener(v -> onCancelRegistration());

        long registrationId = getIntent().getLongExtra("registration_id", -1);
        if (registrationId == -1) {
            Toast.makeText(this, R.string.ticket_detail_missing_registration, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        updateCancelButtonState();
        fetchDetail(registrationId);
    }

    private void onCancelRegistration() {
        if (!canCancelRegistration()) {
            Toast.makeText(this, R.string.ticket_detail_cancel_pending_only, Toast.LENGTH_SHORT).show();
            return;
        }

        if (activityId == -1) {
            Toast.makeText(this, R.string.ticket_detail_invalid_operation, Toast.LENGTH_SHORT).show();
            return;
        }

        ApiClient.activityRegistrations(this)
                .cancelRegistration(activityId, null)
                .enqueue(new Callback<ApiResponse<Void>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> resp) {
                        if (!resp.isSuccessful() || resp.body() == null) {
                            Toast.makeText(
                                    TicketDetailActivity.this,
                                    getString(R.string.ticket_detail_http_error_with_message, resp.code(), resp.message()),
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }

                        ApiResponse<Void> result = resp.body();
                        String message = (result.getMessage() != null && !result.getMessage().isEmpty())
                                ? result.getMessage()
                                : getString(result.isStatus()
                                ? R.string.ticket_detail_cancel_success
                                : R.string.ticket_detail_cancel_failed);

                        Toast.makeText(TicketDetailActivity.this, message, Toast.LENGTH_LONG).show();
                        if (result.isStatus()) {
                            finish();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                        Toast.makeText(
                                TicketDetailActivity.this,
                                getString(R.string.ticket_detail_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void fetchDetail(long registrationId) {
        ApiClient.activityRegistrations(this)
                .detail(registrationId)
                .enqueue(new Callback<ApiResponse<ActivityRegistrationResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ActivityRegistrationResponse>> call,
                                           Response<ApiResponse<ActivityRegistrationResponse>> resp) {
                        if (!resp.isSuccessful() || resp.body() == null) {
                            Toast.makeText(
                                    TicketDetailActivity.this,
                                    getString(R.string.ticket_detail_http_error, resp.code()),
                                    Toast.LENGTH_SHORT
                            ).show();
                            finish();
                            return;
                        }

                        ApiResponse<ActivityRegistrationResponse> result = resp.body();
                        if (result.isStatus() && result.getData() != null) {
                            bind(result.getData());
                            return;
                        }

                        Toast.makeText(
                                TicketDetailActivity.this,
                                result.getMessage() == null
                                        ? getString(R.string.ticket_detail_load_failed)
                                        : result.getMessage(),
                                Toast.LENGTH_SHORT
                        ).show();
                        finish();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ActivityRegistrationResponse>> call, Throwable t) {
                        Toast.makeText(
                                TicketDetailActivity.this,
                                getString(R.string.ticket_detail_network_error, t.getMessage()),
                                Toast.LENGTH_SHORT
                        ).show();
                        finish();
                    }
                });
    }

    private void bind(ActivityRegistrationResponse registration) {
        tvTicketTitle.setText(safeText(registration.getActivityName()));
        tvTicketCodeValue.setText(safeText(registration.getTicketCode()));
        tvDateValue.setText(fmtDateOnly(registration.getCreatedAt()));
        tvRegisteredDateValue.setText(fmtDateOnly(registration.getRegisteredDate()));

        String eventDateText = fmtEventDateRange(
                registration.getActivityStartDate(),
                registration.getActivityEndDate()
        );
        tvEventDateValue.setText(eventDateText);
        tvHeroEventDate.setText(eventDateText);

        tvAddressValue.setText(safeText(registration.getActivityLocation()));
        tvStudentNameValue.setText(safeText(registration.getStudentName()));
        tvStudentCodeValue.setText(safeText(registration.getStudentCode()));

        activityId = registration.getActivityId();
        studentId = registration.getStudentId();
        currentStatus = normalizeStatus(registration.getStatus());

        applyStatusStyle(registration.getStatus());
        updateCancelButtonState();
        bindQrState(registration);
    }

    private void bindQrState(ActivityRegistrationResponse registration) {
        boolean invalidStatus = "PENDING".equals(currentStatus)
                || "REJECTED".equals(currentStatus)
                || "CANCELLED".equals(currentStatus)
                || "ATTENDED".equals(currentStatus);
        boolean expired = isExpired(registration.getActivityEndDate());

        if (invalidStatus || expired) {
            imgQrCode.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_qr_disabled));
            tvQrHint.setText(R.string.ticket_detail_qr_hint_inactive);
            tvQrHint.setTextColor(ContextCompat.getColor(this, R.color.detail_status_closed_text));
            return;
        }

        if (registration.getTicketCode() == null || registration.getTicketCode().trim().isEmpty()) {
            imgQrCode.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_qr_disabled));
            tvQrHint.setText(R.string.ticket_detail_qr_hint_unavailable);
            tvQrHint.setTextColor(ContextCompat.getColor(this, R.color.detail_status_closed_text));
            return;
        }

        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            Bitmap bitmap = encoder.encodeBitmap(
                    registration.getTicketCode(),
                    BarcodeFormat.QR_CODE,
                    600,
                    600
            );
            imgQrCode.setImageBitmap(bitmap);
            tvQrHint.setText(R.string.ticket_detail_qr_hint_active);
            tvQrHint.setTextColor(ContextCompat.getColor(this, R.color.feed_subtitle_text));
        } catch (Exception e) {
            imgQrCode.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_qr_disabled));
            tvQrHint.setText(R.string.ticket_detail_qr_hint_error);
            tvQrHint.setTextColor(ContextCompat.getColor(this, R.color.detail_status_closed_text));
        }
    }

    private void applyStatusStyle(String statusValue) {
        String status = normalizeStatus(statusValue);
        String label = getString(R.string.ticketcode_status_unknown);
        int backgroundColor = R.color.detail_status_neutral_bg;
        int textColor = R.color.detail_status_neutral_text;

        if ("ATTENDED".equals(status)) {
            label = getString(R.string.ticketcode_status_attended);
            backgroundColor = R.color.detail_status_open_bg;
            textColor = R.color.detail_status_open_text;
        } else if ("APPROVED".equals(status) || "CONFIRMED".equals(status)) {
            label = getString(R.string.ticketcode_status_approved);
            backgroundColor = R.color.detail_status_open_bg;
            textColor = R.color.detail_status_open_text;
        } else if ("PENDING".equals(status)) {
            label = getString(R.string.ticket_detail_status_pending);
            backgroundColor = R.color.detail_status_upcoming_bg;
            textColor = R.color.detail_status_upcoming_text;
        } else if ("REJECTED".equals(status)) {
            label = getString(R.string.ticket_detail_status_rejected);
            backgroundColor = R.color.detail_status_closed_bg;
            textColor = R.color.detail_status_closed_text;
        } else if ("CANCELLED".equals(status) || "CANCELED".equals(status)) {
            label = getString(R.string.ticketcode_status_canceled);
            backgroundColor = R.color.detail_status_closed_bg;
            textColor = R.color.detail_status_closed_text;
        }

        tvStatusValue.setText(label);
        tvStatusValue.setTextColor(ContextCompat.getColor(this, textColor));
        tvStatusValue.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, backgroundColor)
        ));
    }

    private void updateCancelButtonState() {
        boolean enabled = canCancelRegistration();
        btnCancel.setEnabled(enabled);
        btnCancel.setClickable(enabled);
        btnCancel.setText(enabled ? R.string.ticket_detail_cancel_action : R.string.ticket_detail_cancel_unavailable);
        btnCancel.setAlpha(enabled ? 1f : 0.7f);

        int textColor = ContextCompat.getColor(
                this,
                enabled ? R.color.error : R.color.detail_status_neutral_text
        );
        int strokeColor = ContextCompat.getColor(
                this,
                enabled ? R.color.error : R.color.feed_card_stroke
        );

        btnCancel.setTextColor(textColor);
        btnCancel.setStrokeColor(ColorStateList.valueOf(strokeColor));
        btnCancel.setIconTint(ColorStateList.valueOf(textColor));
    }

    private boolean canCancelRegistration() {
        return "PENDING".equals(currentStatus);
    }

    private boolean isExpired(String eventEndRaw) {
        LocalDate eventEnd = parseToLocalDate(eventEndRaw);
        return eventEnd != null && eventEnd.isBefore(LocalDate.now());
    }

    private LocalDate parseToLocalDate(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String normalized = value.trim().replace(" ", "T");
        try {
            return LocalDateTime.parse(normalized).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(normalized).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return ZonedDateTime.parse(normalized).toLocalDate();
        } catch (Exception ignored) {
        }

        try {
            return LocalDate.parse(normalized);
        } catch (Exception ignored) {
        }

        return null;
    }

    private String fmtEventDateRange(String startDate, String endDate) {
        String start = fmtDateOnly(startDate);
        String end = fmtDateOnly(endDate);

        if (start.isEmpty() && end.isEmpty()) {
            return "";
        }
        if (start.isEmpty()) {
            return end;
        }
        if (end.isEmpty() || start.equals(end)) {
            return start;
        }
        return start + " - " + end;
    }

    private String fmtDateOnly(String isoDateTime) {
        if (isoDateTime == null || isoDateTime.trim().isEmpty()) {
            return "";
        }

        String normalized = isoDateTime.trim().replace(" ", "T");
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        try {
            return LocalDateTime.parse(normalized).format(formatter);
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(normalized).format(formatter);
        } catch (Exception ignored) {
        }

        try {
            return ZonedDateTime.parse(normalized).format(formatter);
        } catch (Exception ignored) {
        }

        try {
            return LocalDate.parse(normalized).format(formatter);
        } catch (Exception ignored) {
        }

        return isoDateTime;
    }

    private String normalizeStatus(String statusValue) {
        return statusValue == null ? "" : statusValue.trim().toUpperCase(Locale.ROOT);
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }
}

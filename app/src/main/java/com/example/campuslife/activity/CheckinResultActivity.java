package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.CheckInQrRequest;
import com.example.campuslife.entity.CheckInRespone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CheckinResultActivity extends AppCompatActivity {

    private ImageView imgResult;
    private LinearLayout resultInfoCard;
    private TextView tvTitle, tvMessage, tvStudentName, tvStudentCode, tvActivityName;
    private Button btnBackHome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkin_result);

        imgResult = findViewById(R.id.imgResult);
        tvTitle = findViewById(R.id.tvResultTitle);
        tvMessage = findViewById(R.id.tvResultMessage);
        resultInfoCard = findViewById(R.id.resultInfoCard);
        tvStudentName = findViewById(R.id.tvStudentName);
        tvStudentCode = findViewById(R.id.tvStudentCode);
        tvActivityName = findViewById(R.id.tvActivityName);
        btnBackHome = findViewById(R.id.btnBackHome);
        btnBackHome.setOnClickListener(v -> backToHome());

        String qr = getIntent().getStringExtra("qr");
        if (qr == null || qr.trim().isEmpty()) {
            showError(getString(R.string.checkin_result_invalid_qr));
            return;
        }

        callCheckInApi(qr);
    }

    private void callCheckInApi(String qr) {

        CheckInQrRequest req = new CheckInQrRequest(qr);

        ApiClient.activityRegistrations(this)
                .checkInQr(req)
                .enqueue(new Callback<ApiResponse<CheckInRespone>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<CheckInRespone>> call,
                                           Response<ApiResponse<CheckInRespone>> response) {

                        if (!response.isSuccessful()) {
                            showError(getString(R.string.checkin_result_server_error));
                            return;
                        }

                        ApiResponse<CheckInRespone> res = response.body();

                        if (res != null && res.isStatus()) {
                            showSuccess(res.getData());
                        } else {
                            showError(res != null ? res.getMessage() : getString(R.string.checkin_result_unknown_error));
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<CheckInRespone>> call, Throwable t) {
                        showError(getString(R.string.checkin_result_network_error, t.getMessage()));
                    }
                });
    }


    private void showSuccess(CheckInRespone data) {

        tvTitle.setText(R.string.checkin_result_success_title);
        resultInfoCard.setVisibility(View.VISIBLE);

        String studentName = data != null && data.getStudentName() != null
                ? data.getStudentName()
                : getString(R.string.checkin_result_default_student);
        String studentCode = data != null && data.getStudentCode() != null
                ? String.valueOf(data.getStudentCode())
                : "--";
        String activityName = data != null && data.getActivityName() != null
                ? data.getActivityName()
                : "--";

        tvMessage.setText(getString(R.string.checkin_result_welcome, studentName));
        tvStudentName.setText(getString(R.string.checkin_result_student_name, studentName));
        tvStudentCode.setText(getString(R.string.checkin_result_student_code, studentCode));
        tvActivityName.setText(getString(R.string.checkin_result_activity_name, activityName));
    }


    private void showError(String msg) {
        tvTitle.setText(R.string.checkin_result_failed_title);
        tvMessage.setText(msg != null && !msg.isEmpty() ? msg : getString(R.string.checkin_result_try_again));
        resultInfoCard.setVisibility(View.GONE);
    }

    private void backToHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}

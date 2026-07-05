package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.ForgotApi;
import com.example.campuslife.entity.ForgotPasswordRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotActivity extends AppCompatActivity {
    private ImageView btnBack;
    private TextInputEditText edtEmail;
    private TextView btnSignIn;
    private MaterialButton btnSendCode;
    private ForgotApi forgotApi;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        btnBack = findViewById(R.id.btnBack);
        edtEmail = findViewById(R.id.edtEmail);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnSendCode = findViewById(R.id.btnSendCode);

        btnBack.setOnClickListener(v -> finish());
        btnSignIn.setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
        });

        btnSendCode.setEnabled(false);
        forgotApi = ApiClient.forgot(this);

        edtEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String email = s.toString().trim();
                btnSendCode.setEnabled(!email.isEmpty());
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnSendCode.setOnClickListener(v -> forgotPass());
    }

    private void forgotPass() {
        String email = edtEmail.getText() != null ? edtEmail.getText().toString().trim() : "";

        if (email.isEmpty()) {
            Toast.makeText(this, R.string.forgot_password_empty_email, Toast.LENGTH_SHORT).show();
            return;
        }

        ForgotPasswordRequest request = new ForgotPasswordRequest(email);
        forgotApi.forgotPassword(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(ForgotActivity.this, R.string.forgot_password_sent_success, Toast.LENGTH_SHORT)
                            .show();

                    Intent intent = new Intent(ForgotActivity.this, LoginActivity.class);
                    intent.putExtra("email", email);
                    startActivity(intent);
                } else {
                    Toast.makeText(ForgotActivity.this, R.string.forgot_password_send_failed, Toast.LENGTH_SHORT)
                            .show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Toast.makeText(
                        ForgotActivity.this,
                        getString(R.string.forgot_password_connection_error, t.getMessage()),
                        Toast.LENGTH_SHORT)
                        .show();
            }
        });
    }
}

package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.AttemptDetailResponse;
import com.google.android.material.button.MaterialButton;

import java.time.Duration;
import java.time.LocalDateTime;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MiniGameResultActivity extends AppCompatActivity {

    private TextView tvResultTitle;
    private TextView tvScore;
    private TextView tvCorrectSummary;
    private TextView tvTP;
    private TextView tvCorrect;
    private TextView tvIncorrect;
    private TextView tvAverage;

    private ImageView imgResultIcon;
    private MaterialButton btnPlayAgain;
    private MaterialButton btnBackToEvent;

    private long attemptId;
    private long activityId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minigame_result);

        attemptId = getIntent().getLongExtra("attemptId", 0L);
        activityId = getIntent().getLongExtra("activity_id", -1L);

        initViews();
        setupActions();
        loadResult();
    }

    private void initViews() {
        tvResultTitle = findViewById(R.id.tvResultTitle);
        tvScore = findViewById(R.id.tvScore);
        tvCorrectSummary = findViewById(R.id.tvCorrectSummary);
        tvTP = findViewById(R.id.tvTP);
        tvCorrect = findViewById(R.id.tvCorrect);
        tvIncorrect = findViewById(R.id.tvIncorrect);
        tvAverage = findViewById(R.id.tvAverage);

        imgResultIcon = findViewById(R.id.imgResultIcon);

        btnPlayAgain = findViewById(R.id.btnPlayAgain);
        btnBackToEvent = findViewById(R.id.btnBackToEvent);
    }

    private void setupActions() {
        btnBackToEvent.setOnClickListener(v -> finish());

        if (activityId <= 0) {
            btnPlayAgain.setVisibility(View.GONE);
        } else {
            btnPlayAgain.setOnClickListener(v -> {
                Intent intent = new Intent(MiniGameResultActivity.this, MiniGameActivity.class);
                intent.putExtra("activity_id", activityId);
                startActivity(intent);
                finish();
            });
        }
    }

    private void loadResult() {
        if (attemptId <= 0) {
            applyFallbackFromIntent();
            return;
        }

        ApiClient.miniGames(this)
                .result(attemptId)
                .enqueue(new Callback<ApiResponse<AttemptDetailResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<AttemptDetailResponse>> call,
                                           Response<ApiResponse<AttemptDetailResponse>> response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            applyFallbackFromIntent();
                            return;
                        }

                        AttemptDetailResponse data = response.body().getData();
                        if (data == null) {
                            applyFallbackFromIntent();
                            return;
                        }

                        updateUI(data);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AttemptDetailResponse>> call, Throwable t) {
                        applyFallbackFromIntent();
                    }
                });
    }

    private void applyFallbackFromIntent() {
        int correctCount = getIntent().getIntExtra("correctCount", 0);
        int totalCount = getIntent().getIntExtra("totalCount", 0);
        boolean passed = getIntent().getBooleanExtra("passed", false);

        tvScore.setText(getString(R.string.minigame_result_score_value, 0));
        tvTP.setText(getString(R.string.minigame_result_reward_value, 0));
        tvCorrect.setText(String.valueOf(correctCount));
        tvIncorrect.setText(String.valueOf(Math.max(0, totalCount - correctCount)));
        tvAverage.setText(formatDurationText(0));
        tvCorrectSummary.setText(getString(R.string.minigame_result_summary, correctCount, totalCount));

        applyResultState(passed);
    }

    private void updateUI(AttemptDetailResponse data) {
        int total = safeInt(data.getTotalQuestions());
        int correct = safeInt(data.getCorrectCount());
        int points = safeInt(data.getPointsEarned());
        int required = safeInt(data.getRequiredCorrectAnswers());

        tvScore.setText(getString(R.string.minigame_result_score_value, points));
        tvTP.setText(getString(R.string.minigame_result_reward_value, points));
        tvCorrect.setText(String.valueOf(correct));
        tvIncorrect.setText(String.valueOf(Math.max(0, total - correct)));

        long totalSeconds = calcDurationSeconds(data.getStartedAt(), data.getSubmittedAt());
        long avgSeconds = total > 0 ? totalSeconds / total : 0L;
        tvAverage.setText(formatDurationText(avgSeconds));

        tvCorrectSummary.setText(getString(R.string.minigame_result_summary, correct, total));

        boolean passed = required > 0 ? correct >= required : correct > 0;
        applyResultState(passed);
    }

    private void applyResultState(boolean passed) {
        tvResultTitle.setText(passed ? R.string.minigame_result_title_pass : R.string.minigame_result_title_retry);

    }

    private long calcDurationSeconds(String start, String end) {
        try {
            LocalDateTime s = LocalDateTime.parse(start);
            LocalDateTime e = LocalDateTime.parse(end);
            return Math.max(0L, Duration.between(s, e).getSeconds());
        } catch (Exception ex) {
            return 0L;
        }
    }

    private String formatDurationText(long totalSeconds) {
        long safeSeconds = Math.max(0L, totalSeconds);
        long hours = safeSeconds / 3600;
        long minutes = (safeSeconds % 3600) / 60;
        long seconds = safeSeconds % 60;

        if (hours > 0) {
            return String.format(java.util.Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(java.util.Locale.getDefault(), "%d:%02d", minutes, seconds);
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}

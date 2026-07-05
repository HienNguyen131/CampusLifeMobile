package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.LongSparseArray;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campuslife.R;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.AttemptDetailResponse;
import com.example.campuslife.entity.MiniGameQuestionsResponse;
import com.example.campuslife.entity.Minigame;
import com.example.campuslife.entity.Option;
import com.example.campuslife.entity.Question;
import com.example.campuslife.entity.SubmitResultResponse;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MiniGameActivity extends AppCompatActivity {

    private TextView tvQuestionIndex;
    private TextView tvQuestion;
    private TextView tvTimer;
    private TextView tvIntroTitle;
    private TextView tvIntroDescription;
    private TextView tvIntroQuestionCount;
    private TextView tvIntroTimeLimit;
    private TextView tvIntroRequired;
    private TextView tvIntroAttempts;

    private RadioGroup radioGroupOptions;
    private RadioButton rbOption1;
    private RadioButton rbOption2;
    private RadioButton rbOption3;
    private RadioButton rbOption4;

    private MaterialButton btnNext;
    private MaterialButton btnPrev;
    private MaterialButton btnStartQuiz;
    private ImageView btnBack;
    private LinearProgressIndicator progressQuiz;

    private MaterialCardView cardIntro;
    private MaterialCardView cardQuestion;
    private MaterialCardView cardOptions;
    private View layoutQuizMeta;
    private View footerButtons;
    private ProgressBar pb;

    private final List<Question> questions = new ArrayList<>();
    private final LongSparseArray<Long> chosen = new LongSparseArray<>();

    private int current = 0;
    private long activityId;
    private long miniGameId;
    private long attemptId;
    private int timeLimit = 0;
    private CountDownTimer countDownTimer;
    private Minigame miniGame;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minigame);

        bindViews();

        activityId = getIntent().getLongExtra("activity_id", -1);
        if (activityId <= 0) {
            Toast.makeText(this, R.string.minigame_missing_activity, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnBack.setOnClickListener(v -> finish());
        btnStartQuiz.setOnClickListener(v -> startAttempt());

        showIntroState();
        loadMiniGame();
    }

    private void bindViews() {
        pb = findViewById(R.id.pbLoading);

        tvQuestionIndex = findViewById(R.id.tvQuestionIndex);
        tvQuestion = findViewById(R.id.tvQuestion);
        tvTimer = findViewById(R.id.tvTimer);
        tvIntroTitle = findViewById(R.id.tvIntroTitle);
        tvIntroDescription = findViewById(R.id.tvIntroDescription);
        tvIntroQuestionCount = findViewById(R.id.tvIntroQuestionCount);
        tvIntroTimeLimit = findViewById(R.id.tvIntroTimeLimit);
        tvIntroRequired = findViewById(R.id.tvIntroRequired);
        tvIntroAttempts = findViewById(R.id.tvIntroAttempts);

        radioGroupOptions = findViewById(R.id.radioGroupOptions);
        rbOption1 = findViewById(R.id.rbOption1);
        rbOption2 = findViewById(R.id.rbOption2);
        rbOption3 = findViewById(R.id.rbOption3);
        rbOption4 = findViewById(R.id.rbOption4);

        btnNext = findViewById(R.id.btnNext);
        btnPrev = findViewById(R.id.btnPrev);
        btnStartQuiz = findViewById(R.id.btnStartQuiz);
        btnBack = findViewById(R.id.btnBack);
        progressQuiz = findViewById(R.id.progressQuiz);

        cardIntro = findViewById(R.id.cardIntro);
        cardQuestion = findViewById(R.id.cardQuestion);
        cardOptions = findViewById(R.id.cardOptions);
        layoutQuizMeta = findViewById(R.id.layoutQuizMeta);
        footerButtons = findViewById(R.id.footerButtons);
    }

    private void loadMiniGame() {
        pb.setVisibility(View.VISIBLE);

        ApiClient.miniGames(this)
                .getMinigameByActivityId(activityId)
                .enqueue(new Callback<ApiResponse<Minigame>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Minigame>> call,
                                           Response<ApiResponse<Minigame>> resp) {
                        pb.setVisibility(View.GONE);

                        if (!resp.isSuccessful() || resp.body() == null || !resp.body().isStatus()) {
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_not_found, Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        Minigame data = resp.body().getData();
                        if (data == null || data.getId() == null) {
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_not_found, Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        miniGame = data;
                        miniGameId = data.getId();
                        timeLimit = Math.max(0, safeInt(data.getTimeLimit()));
                        bindIntro(data);
                        showIntroState();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Minigame>> call, Throwable t) {
                        pb.setVisibility(View.GONE);
                        Toast.makeText(MiniGameActivity.this, R.string.minigame_load_error, Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    private void bindIntro(Minigame data) {
        String title = safeText(data.getTitle(), getString(R.string.minigame_title));
        String description = safeText(data.getDescription(), getString(R.string.minigame_subtitle));

        tvIntroTitle.setText(title);
        tvIntroDescription.setText(description);
        tvIntroQuestionCount.setText(getString(
                R.string.minigame_intro_question_count_value,
                safeInt(data.getQuestionCount())
        ));
        tvIntroTimeLimit.setText(formatTimeLimitText(safeInt(data.getTimeLimit())));
        tvIntroRequired.setText(getString(
                R.string.minigame_intro_required_value,
                safeInt(data.getRequiredCorrectAnswers()),
                Math.max(1, safeInt(data.getQuestionCount()))
        ));

        if (data.getMaxAttempts() != null && data.getMaxAttempts() > 0) {
            tvIntroAttempts.setVisibility(View.VISIBLE);
            tvIntroAttempts.setText(getString(
                    R.string.minigame_intro_attempts_value,
                    data.getMaxAttempts()
            ));
        } else {
            tvIntroAttempts.setText(getString(
                    R.string.minigame_intro_attempts_value,
                    0
            ));
        }
    }

    private void showIntroState() {
        cardIntro.setVisibility(View.VISIBLE);
        cardQuestion.setVisibility(View.GONE);
        cardOptions.setVisibility(View.GONE);
        footerButtons.setVisibility(View.GONE);
        layoutQuizMeta.setVisibility(View.GONE);
        progressQuiz.setVisibility(View.GONE);
        tvTimer.setVisibility(View.GONE);
    }

    private void showQuizState() {
        cardIntro.setVisibility(View.GONE);
        cardQuestion.setVisibility(View.VISIBLE);
        cardOptions.setVisibility(View.VISIBLE);
        footerButtons.setVisibility(View.VISIBLE);
        layoutQuizMeta.setVisibility(View.VISIBLE);
        progressQuiz.setVisibility(View.VISIBLE);
        tvTimer.setVisibility(View.VISIBLE);
    }

    private void startAttempt() {
        if (miniGameId <= 0) {
            Toast.makeText(this, R.string.minigame_not_found, Toast.LENGTH_LONG).show();
            return;
        }

        setStartButtonEnabled(false);
        pb.setVisibility(View.VISIBLE);

        ApiClient.miniGames(this)
                .start(miniGameId)
                .enqueue(new Callback<ApiResponse<AttemptDetailResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<AttemptDetailResponse>> call,
                                           Response<ApiResponse<AttemptDetailResponse>> resp) {
                        setStartButtonEnabled(true);

                        if (!resp.isSuccessful() || resp.body() == null || !resp.body().isStatus()) {
                            pb.setVisibility(View.GONE);
                            showApiMessage(resp.body(), R.string.minigame_start_failed);
                            return;
                        }

                        AttemptDetailResponse detail = resp.body().getData();
                        if (detail == null || detail.getId() == null) {
                            pb.setVisibility(View.GONE);
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_attempt_invalid, Toast.LENGTH_LONG).show();
                            return;
                        }

                        attemptId = detail.getId();
                        loadQuestions();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AttemptDetailResponse>> call, Throwable t) {
                        setStartButtonEnabled(true);
                        pb.setVisibility(View.GONE);
                        Toast.makeText(MiniGameActivity.this, R.string.minigame_start_error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadQuestions() {
        ApiClient.miniGames(this)
                .getQuestions(miniGameId)
                .enqueue(new Callback<ApiResponse<MiniGameQuestionsResponse>>() {

                    @Override
                    public void onResponse(Call<ApiResponse<MiniGameQuestionsResponse>> call,
                                           Response<ApiResponse<MiniGameQuestionsResponse>> resp) {

                        pb.setVisibility(View.GONE);

                        if (!resp.isSuccessful() || resp.body() == null || !resp.body().isStatus()) {
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_question_failed, Toast.LENGTH_LONG).show();
                            return;
                        }

                        MiniGameQuestionsResponse data = resp.body().getData();
                        if (data == null || data.questions == null || data.questions.isEmpty()) {
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_question_empty, Toast.LENGTH_LONG).show();
                            return;
                        }

                        questions.clear();
                        chosen.clear();
                        questions.addAll(data.questions);

                        progressQuiz.setMax(questions.size());
                        current = 0;
                        showQuizState();
                        showQuestion();
                        startTimer();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<MiniGameQuestionsResponse>> call, Throwable t) {
                        pb.setVisibility(View.GONE);
                        Toast.makeText(MiniGameActivity.this, R.string.minigame_question_error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showQuestion() {
        if (current < 0 || current >= questions.size()) {
            return;
        }

        Question q = questions.get(current);
        tvQuestionIndex.setText(getString(R.string.minigame_question_index, current + 1, questions.size()));
        tvQuestion.setText(q.questionText == null ? "" : q.questionText);
        progressQuiz.setProgress(current + 1);

        List<RadioButton> radios = List.of(rbOption1, rbOption2, rbOption3, rbOption4);

        radioGroupOptions.setOnCheckedChangeListener(null);
        radioGroupOptions.clearCheck();

        for (RadioButton rb : radios) {
            rb.setVisibility(View.GONE);
        }

        List<Option> options = q.options == null ? new ArrayList<>() : q.options;
        for (int i = 0; i < options.size() && i < radios.size(); i++) {
            Option opt = options.get(i);
            RadioButton rb = radios.get(i);

            rb.setVisibility(View.VISIBLE);
            rb.setText(opt.text);
            rb.setTag(opt.id);

            long chosenOpt = chosen.get(q.id, -1L);
            if (chosenOpt == opt.id) {
                rb.setChecked(true);
            }
        }

        radioGroupOptions.setOnCheckedChangeListener((group, checkedId) -> {
            RadioButton checked = findViewById(checkedId);
            if (checked != null && checked.getTag() instanceof Long) {
                long optId = (long) checked.getTag();
                chosen.put(q.id, optId);
            }
        });

        btnPrev.setEnabled(current > 0);
        btnPrev.setAlpha(current > 0 ? 1f : 0.45f);
        btnNext.setText(current == questions.size() - 1 ? R.string.minigame_submit : R.string.minigame_next);

        btnPrev.setOnClickListener(v -> {
            if (current > 0) {
                current--;
                showQuestion();
            }
        });

        btnNext.setOnClickListener(v -> {
            if (chosen.get(q.id, -1L) == -1L) {
                Toast.makeText(this, R.string.minigame_choose_answer, Toast.LENGTH_SHORT).show();
                return;
            }

            if (current == questions.size() - 1) {
                submitAnswers();
            } else {
                current++;
                showQuestion();
            }
        });
    }

    private void startTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        if (timeLimit <= 0) {
            tvTimer.setText("00:00");
            return;
        }

        countDownTimer = new CountDownTimer(timeLimit * 1000L, 1000L) {
            @Override
            public void onTick(long ms) {
                long sec = ms / 1000;
                tvTimer.setText(formatSeconds(sec));
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                submitAnswers();
            }
        }.start();
    }

    private String formatSeconds(long totalSec) {
        long minutes = totalSec / 60;
        long seconds = totalSec % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private String formatTimeLimitText(int totalSeconds) {
        if (totalSeconds <= 0) {
            return getString(R.string.minigame_intro_time_limit_seconds, 0);
        }
        if (totalSeconds % 60 == 0) {
            return getString(R.string.minigame_intro_time_limit_minutes, totalSeconds / 60);
        }
        return getString(R.string.minigame_intro_time_limit_seconds, totalSeconds);
    }

    private void submitAnswers() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        pb.setVisibility(View.VISIBLE);

        Map<String, Long> ans = new HashMap<>();
        for (Question q : questions) {
            long opt = chosen.get(q.id, -1L);
            if (opt != -1L) {
                ans.put(String.valueOf(q.id), opt);
            }
        }

        Map<String, Object> body = new HashMap<>();
        body.put("answers", ans);

        ApiClient.miniGames(this)
                .submit(attemptId, body)
                .enqueue(new Callback<ApiResponse<SubmitResultResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<SubmitResultResponse>> call,
                                           Response<ApiResponse<SubmitResultResponse>> resp) {

                        pb.setVisibility(View.GONE);

                        if (!resp.isSuccessful() || resp.body() == null || !resp.body().isStatus()) {
                            Toast.makeText(MiniGameActivity.this, R.string.minigame_submit_failed, Toast.LENGTH_LONG).show();
                            return;
                        }

                        SubmitResultResponse data = resp.body().getData();

                        Intent i = new Intent(MiniGameActivity.this, MiniGameResultActivity.class);
                        i.putExtra("attemptId", attemptId);
                        i.putExtra("activity_id", activityId);
                        if (data != null) {
                            i.putExtra("passed", data.passed);
                            i.putExtra("correctCount", data.correctCount);
                        }
                        i.putExtra("totalCount", questions.size());
                        startActivity(i);
                        finish();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<SubmitResultResponse>> call, Throwable t) {
                        pb.setVisibility(View.GONE);
                        Toast.makeText(MiniGameActivity.this, R.string.minigame_submit_error, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setStartButtonEnabled(boolean enabled) {
        btnStartQuiz.setEnabled(enabled);
        btnStartQuiz.setAlpha(enabled ? 1f : 0.7f);
    }

    private void showApiMessage(ApiResponse<?> response, int fallbackRes) {
        String message = response != null ? response.getMessage() : null;
        if (message == null || message.trim().isEmpty()) {
            Toast.makeText(this, fallbackRes, Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private String safeText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    @Override
    protected void onDestroy() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        super.onDestroy();
    }
}

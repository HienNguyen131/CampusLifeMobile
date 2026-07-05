package com.example.campuslife.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.ActivityListAdapter;
import com.example.campuslife.api.ActivityApi;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.RecommendApi;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.RecommendResponse;
import com.example.campuslife.entity.Student;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ListActivity extends AppCompatActivity {
    private static final String FILTER_ALL = "ALL";
    private static final String FILTER_EVENT_STANDARD = "EVENT_STANDARD";
    private static final String FILTER_EVENT_MINIGAME = "MINIGAME";
    private static final String FILTER_EVENT_SOCIAL = "CONG_TAC_XA_HOI";
    private static final String FILTER_EVENT_BUSINESS = "CHUYEN_DE";
    private static final String FILTER_TIME_ONGOING = "ONGOING";
    private static final String FILTER_TIME_UPCOMING = "UPCOMING";
    private static final String FILTER_TIME_PAST = "PAST";
    private static final String LABEL_ALL = "Tất cả";
    private static final String LABEL_EVENT = "Sự kiện";
    private static final String LABEL_MINIGAME = "Mini game";
    private static final String LABEL_SOCIAL = "Hoạt động xã hội";
    private static final String LABEL_BUSINESS = "Chuyên đề";
    private static final String LABEL_TRAINING = "Rèn luyện";
    private static final String LABEL_BUSINESS_SCORE = "Chuyên đề";
    private static final String LABEL_ONGOING = "Đang diễn ra";
    private static final String LABEL_UPCOMING = "Sắp diễn ra";
    private static final String LABEL_PAST = "Đã kết thúc";

    private ActivityListAdapter adapter;
    private RecyclerView rvEvents;
    private View progress;
    private ImageView btnBack;
    private ImageView imgFilterArrow,ivSearch;
    private LinearLayout filterContent;
    private TextView tvEmpty;
    private MaterialAutoCompleteTextView dropdownEventType;
    private MaterialAutoCompleteTextView dropdownScoreType;
    private MaterialAutoCompleteTextView dropdownTimeStatus;
    private final List<Activity> allActivities = new ArrayList<>();
    private String selectedEventFilter = FILTER_ALL;
    private String selectedScoreFilter = FILTER_ALL;
    private String selectedTimeFilter = FILTER_ALL;
    private boolean isFilterExpanded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.acitvity_category);

        String mode  = getIntent().getStringExtra("EXTRA_MODE");
        String type  = getIntent().getStringExtra("EXTRA_TYPE");

        TextView txtTitle = findViewById(R.id.txtNameCategory);
        txtTitle.setText(getIntent().getStringExtra("EXTRA_TITLE"));
        ivSearch = findViewById(R.id.ivSearch);
        rvEvents = findViewById(R.id.rvEvents);
        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        filterContent = findViewById(R.id.filterContent);
        imgFilterArrow = findViewById(R.id.imgFilterArrow);
        dropdownEventType = findViewById(R.id.dropdownEventType);
        dropdownScoreType = findViewById(R.id.dropdownScoreType);
        dropdownTimeStatus = findViewById(R.id.dropdownTimeStatus);

        rvEvents.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new ActivityListAdapter();
        rvEvents.setAdapter(adapter);

        btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.filterToggle).setOnClickListener(v -> toggleFilterVisibility());
        setupFilters(mode, type);
        ivSearch.setOnClickListener(t -> {
            Intent intent = new Intent(ListActivity.this, SearchActivity.class);
            startActivity(intent);
        });
        fetch(mode, type);
    }

    private void fetch(String mode, String type) {
        showLoading(true);
        ActivityApi api = ApiClient.activities(this);
        if ("MONTH".equals(mode)) {
            fetchActivities(api.thisMonth());
        } else if ("FORYOU".equals(mode)) {
            fetchRecommendedActivities();
        } else {
            fetchActivities(api.byType(type));
        }
    }

    private void fetchActivities(Call<List<Activity>> call) {
        call.enqueue(new Callback<List<Activity>>() {
            @Override
            public void onResponse(Call<List<Activity>> c, Response<List<Activity>> r) {
                showLoading(false);
                if (r.isSuccessful() && r.body() != null) {
                    Log.d("LIST_FETCH", "Loaded " + r.body().size() + " activities");
                    updateLoadedActivities(r.body());
                } else {
                    Toast.makeText(ListActivity.this, "HTTP " + r.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Activity>> c, Throwable t) {
                showLoading(false);
                Toast.makeText(ListActivity.this, "Lỗi mạng: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("ACTIVITY_DETAIL", "onFailure", t);
            }
        });
    }

    private void fetchRecommendedActivities() {
        ApiClient.profile(this)
                .getMyProfile()
                .enqueue(new Callback<ApiResponse<Student>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Student>> call, Response<ApiResponse<Student>> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().getData() == null) {
                            showLoading(false);
                            Toast.makeText(ListActivity.this, "Không tải được thông tin sinh viên", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        Student student = response.body().getData();
                        Long studentId = student.getId();
                        if (studentId == null || studentId <= 0) {
                            showLoading(false);
                            Toast.makeText(ListActivity.this, "Student ID không hợp lệ", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        requestRecommendations(studentId);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                        showLoading(false);
                        Toast.makeText(ListActivity.this, "Lỗi mạng: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e("LIST_FETCH", "fetchRecommendedActivities profile failure", t);
                    }
                });
    }

    private void requestRecommendations(Long studentId) {
        RecommendApi recommendApi = ApiClient.recommended(this);
        recommendApi.getRecommendations(studentId).enqueue(new Callback<List<RecommendResponse>>() {
            @Override
            public void onResponse(Call<List<RecommendResponse>> call, Response<List<RecommendResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    resolveRecommendedActivities(response.body());
                } else {
                    showLoading(false);
                    Toast.makeText(ListActivity.this, "HTTP " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<RecommendResponse>> call, Throwable t) {
                showLoading(false);
                Toast.makeText(ListActivity.this, "Lỗi mạng: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("LIST_FETCH", "requestRecommendations failure", t);
            }
        });
    }

    private void resolveRecommendedActivities(List<RecommendResponse> recommendations) {
        List<Activity> fallbackActivities = mapRecommendations(recommendations);
        if (fallbackActivities.isEmpty()) {
            showLoading(false);
            updateLoadedActivities(fallbackActivities);
            return;
        }

        ActivityApi activityApi = ApiClient.activities(this);
        Map<Long, Activity> resolvedActivities = new LinkedHashMap<>();
        for (Activity activity : fallbackActivities) {
            resolvedActivities.put(activity.getId(), activity);
        }

        AtomicInteger remaining = new AtomicInteger(fallbackActivities.size());
        for (Activity fallbackActivity : fallbackActivities) {
            Long activityId = fallbackActivity.getId();
            if (activityId == null || activityId <= 0) {
                if (remaining.decrementAndGet() == 0) {
                    showLoading(false);
                    updateLoadedActivities(new ArrayList<>(resolvedActivities.values()));
                }
                continue;
            }

            activityApi.detail(activityId).enqueue(new Callback<ApiResponse<Activity>>() {
                @Override
                public void onResponse(Call<ApiResponse<Activity>> call, Response<ApiResponse<Activity>> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                        resolvedActivities.put(activityId, mergeFallbackActivity(response.body().getData(), fallbackActivity));
                    }
                    completeRecommendationResolution(remaining, resolvedActivities);
                }

                @Override
                public void onFailure(Call<ApiResponse<Activity>> call, Throwable t) {
                    completeRecommendationResolution(remaining, resolvedActivities);
                }
            });
        }
    }

    private void completeRecommendationResolution(AtomicInteger remaining, Map<Long, Activity> resolvedActivities) {
        if (remaining.decrementAndGet() == 0) {
            showLoading(false);
            updateLoadedActivities(new ArrayList<>(resolvedActivities.values()));
        }
    }

    private Activity mergeFallbackActivity(Activity detailedActivity, Activity fallbackActivity) {
        if (detailedActivity.getBannerUrl() == null || detailedActivity.getBannerUrl().trim().isEmpty()) {
            detailedActivity.setBannerUrl(fallbackActivity.getBannerUrl());
        }
        if (detailedActivity.getStartDate() == null || detailedActivity.getStartDate().trim().isEmpty()) {
            detailedActivity.setStartDate(fallbackActivity.getStartDate());
        }
        if (detailedActivity.getEndDate() == null || detailedActivity.getEndDate().trim().isEmpty()) {
            detailedActivity.setEndDate(fallbackActivity.getEndDate());
        }
        if (detailedActivity.getRegistrationStartDate() == null || detailedActivity.getRegistrationStartDate().trim().isEmpty()) {
            detailedActivity.setRegistrationStartDate(fallbackActivity.getRegistrationStartDate());
        }
        if (detailedActivity.getRegistrationDeadline() == null || detailedActivity.getRegistrationDeadline().trim().isEmpty()) {
            detailedActivity.setRegistrationDeadline(fallbackActivity.getRegistrationDeadline());
        }
        if (detailedActivity.getLocation() == null || detailedActivity.getLocation().trim().isEmpty()) {
            detailedActivity.setLocation(fallbackActivity.getLocation());
        }
        return detailedActivity;
    }

    private List<Activity> mapRecommendations(List<RecommendResponse> recommendations) {
        List<Activity> mappedActivities = new ArrayList<>();
        for (RecommendResponse recommendation : recommendations) {
            Activity activity = new Activity();
            activity.setId(recommendation.getId());
            activity.setName(recommendation.getName());
            activity.setBannerUrl(recommendation.getBannerUrl());
            activity.setStartDate(recommendation.getStartDate());
            activity.setEndDate(recommendation.getRegistrationDeadline());
            activity.setRegistrationStartDate(recommendation.getRegistrationStart());
            activity.setRegistrationDeadline(recommendation.getRegistrationDeadline());
            activity.setLocation(recommendation.getLocation());
            mappedActivities.add(activity);
        }
        return mappedActivities;
    }

    private void setupFilters(String mode, String type) {
        selectedEventFilter = FILTER_ALL;

        bindDropdown(dropdownScoreType, new String[]{
                LABEL_ALL,
                LABEL_TRAINING,
                LABEL_SOCIAL,
                LABEL_BUSINESS_SCORE
        }, this::onScoreFilterSelected);

        bindDropdown(dropdownTimeStatus, new String[]{
                LABEL_ALL,
                LABEL_ONGOING,
                LABEL_UPCOMING,
                LABEL_PAST
        }, this::onTimeFilterSelected);

        applyInitialFilters(mode, type);
    }

    private void applyInitialFilters(String mode, String type) {
        if ("MONTH".equals(mode)) {
            setDropdownValue(dropdownScoreType, LABEL_ALL);
            setDropdownValue(dropdownTimeStatus, LABEL_ALL);
            return;
        }

        String normalizedType = normalize(type);

        if ("REN_LUYEN".equals(normalizedType)) {
            setDropdownValue(dropdownScoreType, LABEL_TRAINING);
        } else if ("CONG_TAC_XA_HOI".equals(normalizedType)) {
            setDropdownValue(dropdownScoreType, LABEL_SOCIAL);
        } else if ("CHUYEN_DE".equals(normalizedType)) {
            setDropdownValue(dropdownScoreType, LABEL_BUSINESS_SCORE);
        } else {
            setDropdownValue(dropdownScoreType, LABEL_ALL);
            setDropdownValue(dropdownTimeStatus, LABEL_ALL);
        }
    }

    private void bindDropdown(MaterialAutoCompleteTextView dropdown, String[] items, AdapterView.OnItemClickListener listener) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        dropdown.setAdapter(adapter);
        dropdown.setText(items[0], false);
        dropdown.setOnItemClickListener(listener);
    }

    private void setDropdownValue(MaterialAutoCompleteTextView dropdown, String value) {
        if (dropdown == null) {
            return;
        }
        dropdown.setText(value, false);
        if (dropdown == dropdownEventType) {
            onEventFilterSelected(null, null, 0, 0);
        } else if (dropdown == dropdownScoreType) {
            onScoreFilterSelected(null, null, 0, 0);
        } else if (dropdown == dropdownTimeStatus) {
            onTimeFilterSelected(null, null, 0, 0);
        }
    }

    private void onEventFilterSelected(AdapterView<?> parent, View view, int position, long id) {
        String value = dropdownEventType.getText() != null ? dropdownEventType.getText().toString() : LABEL_ALL;
        if (LABEL_EVENT.equals(value)) {
            selectedEventFilter = FILTER_EVENT_STANDARD;
        } else if (LABEL_MINIGAME.equals(value)) {
            selectedEventFilter = FILTER_EVENT_MINIGAME;
        } else if (LABEL_SOCIAL.equals(value)) {
            selectedEventFilter = FILTER_EVENT_SOCIAL;
        } else if (LABEL_BUSINESS.equals(value)) {
            selectedEventFilter = FILTER_EVENT_BUSINESS;
        } else {
            selectedEventFilter = FILTER_ALL;
        }
        applyFilters();
    }

    private void onScoreFilterSelected(AdapterView<?> parent, View view, int position, long id) {
        String value = dropdownScoreType.getText() != null ? dropdownScoreType.getText().toString() : LABEL_ALL;
        if (LABEL_TRAINING.equals(value)) {
            selectedScoreFilter = "REN_LUYEN";
        } else if (LABEL_SOCIAL.equals(value)) {
            selectedScoreFilter = "CONG_TAC_XA_HOI";
        } else if (LABEL_BUSINESS_SCORE.equals(value)) {
            selectedScoreFilter = "CHUYEN_DE";
        } else {
            selectedScoreFilter = FILTER_ALL;
        }
        applyFilters();
    }

    private void onTimeFilterSelected(AdapterView<?> parent, View view, int position, long id) {
        String value = dropdownTimeStatus.getText() != null ? dropdownTimeStatus.getText().toString() : LABEL_ALL;
        if (LABEL_ONGOING.equals(value)) {
            selectedTimeFilter = FILTER_TIME_ONGOING;
        } else if (LABEL_UPCOMING.equals(value)) {
            selectedTimeFilter = FILTER_TIME_UPCOMING;
        } else if (LABEL_PAST.equals(value)) {
            selectedTimeFilter = FILTER_TIME_PAST;
        } else {
            selectedTimeFilter = FILTER_ALL;
        }
        applyFilters();
    }

    private void updateLoadedActivities(List<Activity> activities) {
        allActivities.clear();
        if (activities != null) {
            allActivities.addAll(activities);
        }
        applyFilters();
    }

    private void applyFilters() {
        List<Activity> filteredActivities = new ArrayList<>();
        for (Activity activity : allActivities) {
            if (matchesEventFilter(activity) && matchesScoreFilter(activity) && matchesTimeFilter(activity)) {
                filteredActivities.add(activity);
            }
        }

        adapter.updateData(filteredActivities);
        if (tvEmpty != null) {
            tvEmpty.setVisibility(filteredActivities.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (rvEvents != null) {
            rvEvents.setVisibility(filteredActivities.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private boolean matchesEventFilter(Activity activity) {
        if (FILTER_ALL.equals(selectedEventFilter)) {
            return true;
        }

        String activityType = normalize(activity.getType());
        String scoreType = normalize(activity.getScoreType());

        switch (selectedEventFilter) {
            case FILTER_EVENT_MINIGAME:
                return "MINIGAME".equals(activityType) || "MINIGAME".equals(scoreType);
            case FILTER_EVENT_SOCIAL:
                return FILTER_EVENT_SOCIAL.equals(activityType) || FILTER_EVENT_SOCIAL.equals(scoreType);
            case FILTER_EVENT_BUSINESS:
                return FILTER_EVENT_BUSINESS.equals(activityType) || FILTER_EVENT_BUSINESS.equals(scoreType);
            case FILTER_EVENT_STANDARD:
                return !"MINIGAME".equals(activityType)
                        && !FILTER_EVENT_SOCIAL.equals(activityType)
                        && !FILTER_EVENT_BUSINESS.equals(activityType);
            default:
                return true;
        }
    }

    private boolean matchesScoreFilter(Activity activity) {
        if (FILTER_ALL.equals(selectedScoreFilter)) {
            return true;
        }
        String activityType = normalize(activity.getType());
        String scoreType = normalize(activity.getScoreType());
        return selectedScoreFilter.equals(scoreType) || selectedScoreFilter.equals(activityType);
    }

    private boolean matchesTimeFilter(Activity activity) {
        if (FILTER_ALL.equals(selectedTimeFilter)) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = parseDateTime(activity.getStartDate());
        LocalDateTime endDate = parseDateTime(activity.getEndDate());
        if (endDate == null) {
            endDate = parseDateTime(activity.getRegistrationDeadline());
        }

        switch (selectedTimeFilter) {
            case FILTER_TIME_UPCOMING:
                return startDate != null && startDate.isAfter(now);
            case FILTER_TIME_ONGOING:
                if (startDate != null && endDate != null) {
                    return !now.isBefore(startDate) && !now.isAfter(endDate);
                }
                if (startDate != null) {
                    return !now.isBefore(startDate);
                }
                return endDate != null && !now.isAfter(endDate);
            case FILTER_TIME_PAST:
                return endDate != null && endDate.isBefore(now);
            default:
                return true;
        }
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        String normalized = value.trim().replace(" ", "T");
        try {
            return LocalDateTime.parse(normalized);
        } catch (Exception ignored) {
        }

        try {
            return OffsetDateTime.parse(normalized).toLocalDateTime();
        } catch (Exception ignored) {
        }

        try {
            return ZonedDateTime.parse(normalized).toLocalDateTime();
        } catch (Exception ignored) {
        }

        try {
            return LocalDate.parse(normalized.substring(0, 10)).atStartOfDay();
        } catch (Exception ignored) {
        }

        return null;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private void showLoading(boolean b) {
        if (progress != null) progress.setVisibility(b ? View.VISIBLE : View.GONE);
        if (rvEvents != null) rvEvents.setAlpha(b ? 0.4f : 1f);
        if (tvEmpty != null) tvEmpty.setAlpha(b ? 0.4f : 1f);
    }

    private void toggleFilterVisibility() {
        isFilterExpanded = !isFilterExpanded;
        if (filterContent != null) {
            filterContent.setVisibility(isFilterExpanded ? View.VISIBLE : View.GONE);
        }
        if (imgFilterArrow != null) {
            imgFilterArrow.animate().rotation(isFilterExpanded ? 180f : 0f).setDuration(180).start();
        }
    }
}


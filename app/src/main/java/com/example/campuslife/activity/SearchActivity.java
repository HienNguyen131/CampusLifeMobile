package com.example.campuslife.activity;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.example.campuslife.R;
import com.example.campuslife.adapter.ActivityListAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.entity.Activity;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SearchActivity extends AppCompatActivity {

    private EditText edtSearch;
    private ImageView btnClear;
    private ImageView btnBack;
    private RecyclerView rvEvents;
    private ActivityListAdapter adapter;
    private TextView txtTitle;
    private TextView txtSubtitle;
    private TextView tvResultSummary;
    private TextView txtSectionSubtitle;
    private TextView tvEmpty;
    private MaterialCardView cardSearchBar;
    private final List<Activity> allActivities = new ArrayList<>();
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_activities);

        initViews();
        setupSearchListeners();
        loadAllActivities();
    }

    private void initViews() {
        edtSearch = findViewById(R.id.edtSearch);
        btnClear = findViewById(R.id.btnClear);
        btnBack = findViewById(R.id.btnBack);
        rvEvents = findViewById(R.id.rvEvents);
        txtTitle = findViewById(R.id.txtTitle);
        txtSubtitle = findViewById(R.id.txtSubtitle);
        tvResultSummary = findViewById(R.id.tvResultSummary);
        txtSectionSubtitle = findViewById(R.id.txtSectionSubtitle);
        tvEmpty = findViewById(R.id.tvEmpty);
        cardSearchBar = findViewById(R.id.cardSearchBar);

        rvEvents.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new ActivityListAdapter();
        rvEvents.setAdapter(adapter);

        txtTitle.setText(R.string.search_activities_title);
        txtSubtitle.setText(R.string.search_activities_subtitle);
        tvResultSummary.setText(R.string.search_explorer_subtitle);
        txtSectionSubtitle.setText(R.string.search_results_subtitle);

        btnBack.setOnClickListener(v -> finish());
        updateSearchFocusState(false);
    }

    private void setupSearchListeners() {
        btnClear.setOnClickListener(v -> {
            edtSearch.setText("");
            btnClear.setVisibility(View.GONE);
            applySearch("");
        });

        edtSearch.setOnFocusChangeListener((v, hasFocus) -> updateSearchFocusState(hasFocus));

        edtSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                applySearch(edtSearch.getText().toString());
                return true;
            }
            return false;
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClear.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                applySearch(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadAllActivities() {
        ApiClient.activities(this).listAllRaw(null)
                .enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            allActivities.clear();
                            allActivities.addAll(parseActivities(response.body()));
                            applySearch(edtSearch.getText() != null ? edtSearch.getText().toString() : "");
                        }
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                    }
                });
    }

    private List<Activity> parseActivities(ResponseBody responseBody) {
        List<Activity> parsedActivities = new ArrayList<>();
        try {
            String rawJson = responseBody.string();
            if (rawJson == null || rawJson.trim().isEmpty()) {
                return parsedActivities;
            }

            JsonElement root = JsonParser.parseString(rawJson);
            JsonArray activityArray = null;

            if (root.isJsonArray()) {
                activityArray = root.getAsJsonArray();
            } else if (root.isJsonObject()) {
                JsonObject object = root.getAsJsonObject();
                activityArray = extractActivityArray(object, "data");
                if (activityArray == null) {
                    activityArray = extractActivityArray(object, "body");
                }
                if (activityArray == null) {
                    activityArray = extractActivityArray(object, "content");
                }
                if (activityArray == null) {
                    activityArray = extractActivityArray(object, "items");
                }
                if (activityArray == null) {
                    activityArray = extractActivityArray(object, "results");
                }
            }

            if (activityArray == null) {
                return parsedActivities;
            }

            List<Activity> items = gson.fromJson(
                    activityArray,
                    new TypeToken<List<Activity>>() { }.getType()
            );
            if (items != null) {
                parsedActivities.addAll(items);
            }
        } catch (Exception ignored) {
        }
        return parsedActivities;
    }

    private JsonArray extractActivityArray(JsonObject object, String key) {
        if (object == null || !object.has(key) || object.get(key) == null) {
            return null;
        }
        JsonElement element = object.get(key);
        if (element.isJsonArray()) {
            return element.getAsJsonArray();
        }
        if (element.isJsonObject()) {
            JsonObject nestedObject = element.getAsJsonObject();
            JsonArray nestedArray = extractActivityArray(nestedObject, "content");
            if (nestedArray != null) {
                return nestedArray;
            }
            nestedArray = extractActivityArray(nestedObject, "items");
            if (nestedArray != null) {
                return nestedArray;
            }
            return extractActivityArray(nestedObject, "results");
        }
        return null;
    }

    private void applySearch(String keyword) {
        List<Activity> results = filterActivities(keyword);
        adapter.updateData(results);
        updateResultSummary(keyword, results);
        updateEmptyState(keyword, results);
    }

    private List<Activity> filterActivities(String keyword) {
        List<Activity> filtered = new ArrayList<>();
        String normalizedKeyword = normalize(keyword);

        for (Activity activity : allActivities) {
            if (activity == null) {
                continue;
            }
            if (normalizedKeyword.isEmpty() || matchesKeyword(activity, normalizedKeyword)) {
                filtered.add(activity);
            }
        }
        return filtered;
    }

    private boolean matchesKeyword(Activity activity, String normalizedKeyword) {
        return normalize(activity.getName()).contains(normalizedKeyword)
                || normalize(activity.getLocation()).contains(normalizedKeyword)
                || normalize(activity.getType()).contains(normalizedKeyword)
                || normalize(activity.getScoreType()).contains(normalizedKeyword)
                || normalize(activity.getDescription()).contains(normalizedKeyword);
    }

    private void updateSearchFocusState(boolean focused) {
        int strokeColor = ContextCompat.getColor(this,
                focused ? R.color.feed_accent : R.color.feed_card_stroke);
        cardSearchBar.setStrokeColor(strokeColor);
    }

    private void updateResultSummary(String keyword, List<Activity> results) {
        int count = results == null ? 0 : results.size();
        String trimmed = keyword == null ? "" : keyword.trim();

        if (trimmed.isEmpty()) {
            tvResultSummary.setText(count == 1
                    ? getString(R.string.search_summary_all_single)
                    : getString(R.string.search_summary_all_plural, count));
            txtSectionSubtitle.setText(R.string.search_section_subtitle_default);
            return;
        }

        tvResultSummary.setText(count == 1
                ? getString(R.string.search_summary_keyword_single, trimmed)
                : getString(R.string.search_summary_keyword_plural, count, trimmed));
        txtSectionSubtitle.setText(R.string.search_section_subtitle_keyword);
    }

    private void updateEmptyState(String keyword, List<Activity> results) {
        boolean isEmpty = results == null || results.isEmpty();
        rvEvents.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);

        if (!isEmpty) {
            return;
        }

        String trimmed = keyword == null ? "" : keyword.trim();
        if (trimmed.isEmpty()) {
            tvEmpty.setText(R.string.search_empty_all);
        } else {
            tvEmpty.setText(getString(R.string.search_empty_keyword, trimmed));
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }
}

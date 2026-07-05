package com.example.campuslife.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.StudentPreparationDetailActivity;
import com.example.campuslife.adapter.PreparationEventAdapter;
import com.example.campuslife.api.ActivityApi;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.PreparationApi;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.preparation.PreparationDashboardDto;
import com.example.campuslife.entity.preparation.PreparationTaskDto;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StudentPreparationFragment extends Fragment {

    private ProgressBar progress;
    private TextView tvEmpty;
    private RecyclerView rvEvents;
    private PreparationEventAdapter adapter;
    private boolean taskErrorShown = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_student_preparation, container, false);

        progress = view.findViewById(R.id.progress);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        rvEvents = view.findViewById(R.id.rvEvents);

        adapter = new PreparationEventAdapter(activityId -> {
            Intent intent = new Intent(getContext(), StudentPreparationDetailActivity.class);
            intent.putExtra("activityId", activityId);
            startActivity(intent);
        });

        rvEvents.setLayoutManager(new LinearLayoutManager(getContext(), RecyclerView.VERTICAL, false));
        rvEvents.setAdapter(adapter);

        load();
        return view;
    }

    private void load() {
        showLoading(true);
        tvEmpty.setVisibility(View.GONE);

        PreparationApi api = ApiClient.preparation(getContext());
        api.myPreparationActivityIds().enqueue(new Callback<ApiResponse<List<Long>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<Long>>> call, Response<ApiResponse<List<Long>>> resp) {
                if (!resp.isSuccessful()) {
                    showLoading(false);
                    toast(extractHttpMessage(resp));
                    return;
                }
                if (resp.body() == null || !resp.body().isStatus()) {
                    showLoading(false);
                    toast(resp.body() != null ? resp.body().getMessage() : "Lỗi dữ liệu");
                    return;
                }

                List<Long> ids = resp.body().getData();
                if (ids == null || ids.isEmpty()) {
                    showLoading(false);
                    adapter.submit(new ArrayList<>());
                    tvEmpty.setVisibility(View.VISIBLE);
                    return;
                }

                fetchActivitiesAndMyTasks(ids);
            }

            @Override
            public void onFailure(Call<ApiResponse<List<Long>>> call, Throwable t) {
                showLoading(false);
                toast("Lỗi mạng: " + (t.getMessage() != null ? t.getMessage() : ""));
            }
        });
    }

    private static class PendingItem {
        public long activityId;
        public Activity activity;
        public List<PreparationTaskDto> myTasks;
        public boolean gotActivity;
        public boolean gotTasks;
        public boolean finished;
    }

    private void fetchActivitiesAndMyTasks(List<Long> ids) {
        PreparationApi prep = ApiClient.preparation(getContext());
        ActivityApi activities = ApiClient.activities(getContext());

        List<PreparationEventAdapter.Item> out = new ArrayList<>();
        final int total = ids.size();
        final int[] done = {0};

        for (Long idObj : ids) {
            long activityId = idObj != null ? idObj : -1L;
            if (activityId <= 0) {
                done[0]++;
                if (done[0] >= total) {
                    finishItems(out);
                }
                continue;
            }

            PendingItem pending = new PendingItem();
            pending.activityId = activityId;

            prep.getMyTasks(activityId).enqueue(new Callback<ApiResponse<List<PreparationTaskDto>>>() {
                @Override
                public void onResponse(Call<ApiResponse<List<PreparationTaskDto>>> call,
                                       Response<ApiResponse<List<PreparationTaskDto>>> resp) {
                    if (!resp.isSuccessful()) {
                        if (!taskErrorShown) {
                            taskErrorShown = true;
                            toast("Công việc của tôi: " + extractHttpMessage(resp));
                        }
                    } else if (resp.body() != null && resp.body().isStatus()) {
                        pending.myTasks = resp.body().getBody();
                    }
                    pending.gotTasks = true;
                    tryFinishOne(pending, out, done, total);
                }

                @Override
                public void onFailure(Call<ApiResponse<List<PreparationTaskDto>>> call, Throwable t) {
                    if (!taskErrorShown) {
                        taskErrorShown = true;
                        toast("Công việc của tôi: Lỗi mạng");
                    }
                    pending.gotTasks = true;
                    tryFinishOne(pending, out, done, total);
                }
            });

            activities.detail(activityId).enqueue(new Callback<ApiResponse<Activity>>() {
                @Override
                public void onResponse(Call<ApiResponse<Activity>> call, Response<ApiResponse<Activity>> resp) {
                    if (resp.isSuccessful() && resp.body() != null && resp.body().isStatus()) {
                        pending.activity = resp.body().getData();
                    } else {
                        Activity fallback = new Activity();
                        fallback.id = activityId;
                        fallback.name = "Sự kiện #" + activityId;
                        pending.activity = fallback;
                    }
                    pending.gotActivity = true;
                    tryFinishOne(pending, out, done, total);
                }

                @Override
                public void onFailure(Call<ApiResponse<Activity>> call, Throwable t) {
                    Activity fallback = new Activity();
                    fallback.id = activityId;
                    fallback.name = "Sự kiện #" + activityId;
                    pending.activity = fallback;
                    pending.gotActivity = true;
                    tryFinishOne(pending, out, done, total);
                }
            });
        }
    }

    private void tryFinishOne(PendingItem pending, List<PreparationEventAdapter.Item> out, int[] done, int total) {
        if (pending.finished || !pending.gotActivity || !pending.gotTasks) {
            return;
        }
        pending.finished = true;

        PreparationEventAdapter.Item item = new PreparationEventAdapter.Item();
        item.activity = pending.activity;

        PreparationDashboardDto dashboard = new PreparationDashboardDto();
        dashboard.hasPreparation = true;
        dashboard.tasks = pending.myTasks != null ? pending.myTasks : new ArrayList<>();
        item.dashboard = dashboard;

        out.add(item);

        done[0]++;
        if (done[0] >= total) {
            finishItems(out);
        }
    }

    private void finishItems(List<PreparationEventAdapter.Item> out) {
        showLoading(false);
        adapter.submit(out);
        tvEmpty.setVisibility(out == null || out.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showLoading(boolean show) {
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void toast(String msg) {
        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
    }

    private String extractHttpMessage(Response<?> resp) {
        if (resp == null) {
            return "Lỗi";
        }
        try {
            ResponseBody err = resp.errorBody();
            if (err != null) {
                String raw = err.string();
                JsonElement el = JsonParser.parseString(raw);
                if (el != null && el.isJsonObject()) {
                    JsonObject obj = el.getAsJsonObject();
                    if (obj.has("message") && !obj.get("message").isJsonNull()) {
                        String message = obj.get("message").getAsString();
                        if (message != null && !message.trim().isEmpty()) {
                            return message;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "HTTP " + resp.code();
    }
}

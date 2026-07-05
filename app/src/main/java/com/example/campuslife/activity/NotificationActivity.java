package com.example.campuslife.activity;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.NotificationAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.AppNotification;
import com.example.campuslife.entity.NotificationPage;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationActivity extends AppCompatActivity {

    RecyclerView rv;
    NotificationAdapter adapter;
    ImageView btnBack;
    TextView txtTilte;
    TextView txtSubtitle;
    TextView txtUnreadSummary;
    TextView tvEmpty;
    List<AppNotification> data = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_notification);

        rv = findViewById(R.id.rvNotification);
        btnBack = findViewById(R.id.btnBack);
        txtTilte = findViewById(R.id.txtTilte);
        txtSubtitle = findViewById(R.id.txtSubtitle);
        txtUnreadSummary = findViewById(R.id.txtUnreadSummary);
        tvEmpty = findViewById(R.id.tvEmpty);

        txtTilte.setText("Notifications");
        txtSubtitle.setText("Recent activity updates");

        adapter = new NotificationAdapter(data, this::openNotification);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        updateHeaderSummary();
        updateEmptyState();
        loadNotifications();
    }

    private void loadNotifications() {
        ApiClient.notifications(this)
                .getMyNotifications(0, 20)
                .enqueue(new Callback<ApiResponse<NotificationPage>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<NotificationPage>> call,
                                           Response<ApiResponse<NotificationPage>> resp) {

                        if (!resp.isSuccessful() || resp.body() == null) return;

                        NotificationPage page = resp.body().getData();
                        data.clear();
                        if (page != null && page.getContent() != null) {
                            data.addAll(page.getContent());
                        }

                        adapter.notifyDataSetChanged();
                        updateHeaderSummary();
                        updateEmptyState();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<NotificationPage>> call, Throwable t) {
                        Log.e("NOTI", "ERROR: " + t.getMessage());
                    }
                });
    }

    private void openNotification(AppNotification n) {
        ApiClient.notifications(this)
                .markAsRead(n.getId())
                .enqueue(new Callback<ApiResponse<AppNotification>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<AppNotification>> call,
                                           Response<ApiResponse<AppNotification>> resp) {
                        n.setStatus("READ");
                        int index = data.indexOf(n);
                        if (index >= 0) {
                            adapter.notifyItemChanged(index);
                        } else {
                            adapter.notifyDataSetChanged();
                        }
                        updateHeaderSummary();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<AppNotification>> call, Throwable t) {
                    }
                });
    }

    private void updateHeaderSummary() {
        int unreadCount = 0;
        for (AppNotification notification : data) {
            if (notification.isUnread()) unreadCount++;
        }

        if (data.isEmpty()) {
            txtSubtitle.setText("No notifications yet");
            txtUnreadSummary.setText("0 unread");
            return;
        }

        if (unreadCount > 0) {
            txtSubtitle.setText(unreadCount == 1
                    ? "1 unread notification"
                    : unreadCount + " unread notifications");
            txtUnreadSummary.setText(unreadCount == 1 ? "1 new" : unreadCount + " new");
        } else {
            txtSubtitle.setText("Recent activity updates");
            txtUnreadSummary.setText("All read");
        }
    }

    private void updateEmptyState() {
        boolean isEmpty = data.isEmpty();
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rv.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }
}

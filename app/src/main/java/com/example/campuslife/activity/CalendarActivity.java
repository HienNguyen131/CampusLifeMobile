package com.example.campuslife.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.adapter.CalendarAdapter;
import com.example.campuslife.adapter.TicketAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.entity.ActivityRegistrationResponse;

import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CalendarActivity extends AppCompatActivity {

    private static final Locale VI_LOCALE = new Locale("vi", "VN");

    ImageView btnBack, btnPrevMonth, btnNextMonth;
    TextView txtTitle, txtSubtitle, txtMonth, tvMonthActivityCount, tvMonthDayCount, tvSelectedActivityCount;
    TextView tvPreviewTitle, tvPreviewSubtitle, tvEmptyState;
    RecyclerView calendarRecycler, rvSelectedActivities;

    LocalDate currentMonth;
    LocalDate selectedDate;


    List<ActivityRegistrationResponse> registrations = new ArrayList<>();
    private TicketAdapter selectedDateAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        initViews();

        currentMonth = LocalDate.now();
        setMonthTitle();

        fetchMyRegistrations();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        txtMonth = findViewById(R.id.txtMonth);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        btnNextMonth = findViewById(R.id.btnNextMonth);
        calendarRecycler = findViewById(R.id.calendarRecycler);
        txtTitle = findViewById(R.id.txtTilte);
        txtSubtitle = findViewById(R.id.txtSubtitle);
        tvMonthActivityCount = findViewById(R.id.tvMonthActivityCount);
        tvMonthDayCount = findViewById(R.id.tvMonthDayCount);
        tvSelectedActivityCount = findViewById(R.id.tvSelectedActivityCount);
        tvPreviewTitle = findViewById(R.id.tvPreviewTitle);
        tvPreviewSubtitle = findViewById(R.id.tvPreviewSubtitle);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        rvSelectedActivities = findViewById(R.id.rvSelectedActivities);

        txtTitle.setText(R.string.calendar_title);
        selectedDateAdapter = new TicketAdapter(new ArrayList<>());
        rvSelectedActivities.setLayoutManager(new LinearLayoutManager(this));
        rvSelectedActivities.setAdapter(selectedDateAdapter);

        btnBack.setOnClickListener(v -> finish());

        btnPrevMonth.setOnClickListener(v -> {
            currentMonth = currentMonth.minusMonths(1);
            setupCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentMonth = currentMonth.plusMonths(1);
            setupCalendar();
        });
    }

    private void setMonthTitle() {
        txtMonth.setText(currentMonth.format(DateTimeFormatter.ofPattern("MM/yyyy", VI_LOCALE)));
    }

    private void fetchMyRegistrations() {

        ApiClient.activityRegistrations(this)
                .getMyRegistrationsStatus("APPROVED")
                .enqueue(new Callback<ApiResponse<List<ActivityRegistrationResponse>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ActivityRegistrationResponse>>> call,
                                           Response<ApiResponse<List<ActivityRegistrationResponse>>> resp) {

                        if (!resp.isSuccessful() || resp.body() == null) {
                            Toast.makeText(CalendarActivity.this,
                                    getString(R.string.calendar_api_error, resp.code()),
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }

                        registrations = resp.body().getData();
                        setupCalendar();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ActivityRegistrationResponse>>> call, Throwable t) {
                        Toast.makeText(CalendarActivity.this,
                                getString(R.string.calendar_error, t.getMessage()),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupCalendar() {
        setMonthTitle();

        List<LocalDate> days = getDaysInMonth(currentMonth);
        Map<String, List<ActivityRegistrationResponse>> eventMap = buildEventMap();
        ensureSelectedDate();
        updateMonthSummary(eventMap);
        updateSelectedDatePreview(eventMap);

        CalendarAdapter adapter = new CalendarAdapter(
                days,
                eventMap,
                currentMonth,
                selectedDate,
                (date, events) -> {
                    selectedDate = date;
                    updateMonthSummary(eventMap);
                    updateSelectedDatePreview(eventMap);
                    showEventDialog(date, events);
                }
        );

        calendarRecycler.setLayoutManager(new GridLayoutManager(this, 7));
        calendarRecycler.setAdapter(adapter);
    }

    private void ensureSelectedDate() {
        LocalDate today = LocalDate.now();
        if (selectedDate == null) {
            if (today.getMonth().equals(currentMonth.getMonth()) && today.getYear() == currentMonth.getYear()) {
                selectedDate = today;
            } else {
                selectedDate = currentMonth.withDayOfMonth(1);
            }
            return;
        }

        if (!selectedDate.getMonth().equals(currentMonth.getMonth()) || selectedDate.getYear() != currentMonth.getYear()) {
            selectedDate = currentMonth.withDayOfMonth(1);
        }
    }

    private List<LocalDate> getDaysInMonth(LocalDate month) {

        List<LocalDate> days = new ArrayList<>();

        LocalDate firstDay = month.withDayOfMonth(1);
        int startDayOfWeek = firstDay.getDayOfWeek().getValue();

        LocalDate startDate = firstDay.minusDays(startDayOfWeek - 1);

        for (int i = 0; i < 42; i++) {
            days.add(startDate.plusDays(i));
        }

        return days;
    }


    private Map<String, List<ActivityRegistrationResponse>> buildEventMap() {

        Map<String, List<ActivityRegistrationResponse>> map = new HashMap<>();

        for (ActivityRegistrationResponse r : registrations) {

            if (r.getActivityStartDate() == null) continue;

            String key = r.getActivityStartDate().substring(0, 10); // yyyy-MM-dd

            map.putIfAbsent(key, new ArrayList<>());
            map.get(key).add(r);
        }

        return map;
    }

    private void updateMonthSummary(Map<String, List<ActivityRegistrationResponse>> eventMap) {
        int monthCount = 0;
        Set<String> activeDays = new HashSet<>();

        for (ActivityRegistrationResponse registration : registrations) {
            if (registration.getActivityStartDate() == null || registration.getActivityStartDate().length() < 10) {
                continue;
            }

            LocalDate date = LocalDate.parse(registration.getActivityStartDate().substring(0, 10));
            if (date.getMonth().equals(currentMonth.getMonth()) && date.getYear() == currentMonth.getYear()) {
                monthCount++;
                activeDays.add(date.toString());
            }
        }

        List<ActivityRegistrationResponse> selectedEvents = eventMap.getOrDefault(selectedDate.toString(), new ArrayList<>());

        txtSubtitle.setText(getString(R.string.calendar_month_subtitle, monthCount));
        tvMonthActivityCount.setText(String.valueOf(monthCount));
        tvMonthDayCount.setText(String.valueOf(activeDays.size()));
        tvSelectedActivityCount.setText(String.valueOf(selectedEvents.size()));
    }

    private void updateSelectedDatePreview(Map<String, List<ActivityRegistrationResponse>> eventMap) {
        DateTimeFormatter previewFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", VI_LOCALE);
        List<ActivityRegistrationResponse> selectedEvents = eventMap.getOrDefault(selectedDate.toString(), new ArrayList<>());

        tvPreviewTitle.setText(getString(R.string.calendar_preview_title_date, selectedDate.format(previewFormatter)));
        tvPreviewSubtitle.setText(getString(R.string.calendar_preview_subtitle_date, selectedEvents.size()));

        selectedDateAdapter.updateData(selectedEvents);
        boolean isEmpty = selectedEvents.isEmpty();
        tvEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvSelectedActivities.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }


    private void showEventDialog(LocalDate date, List<ActivityRegistrationResponse> events) {

        if (events.isEmpty()) {
            Toast.makeText(this, R.string.calendar_no_event, Toast.LENGTH_SHORT).show();
            return;
        }

        if (events.size() == 1) {
            openTicketDetail(events.get(0).getId());
            return;
        }

        String[] items = new String[events.size()];
        for (int i = 0; i < events.size(); i++) {
            items[i] = events.get(i).getActivityName() +
                    " @ " +
                    events.get(i).getActivityLocation();
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.calendar_select_event)
                .setItems(items, (dialog, which) ->
                        openTicketDetail(events.get(which).getId()))
                .show();
    }

    private void openTicketDetail(Long registrationId) {
        Intent i = new Intent(this, TicketDetailActivity.class);
        i.putExtra("registration_id", registrationId);
        startActivity(i);
    }
}

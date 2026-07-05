package com.example.campuslife.fragment;


import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campuslife.R;
import com.example.campuslife.activity.CalendarActivity;
import com.example.campuslife.activity.ScanQRActivity;
import com.example.campuslife.activity.SearchRegisActivity;
import com.example.campuslife.adapter.ActivityParticipationAdapter;
import com.example.campuslife.adapter.TicketAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.RegistrationApi;
import com.example.campuslife.entity.AcademicYear;
import com.example.campuslife.entity.ActivityParticipationResponse;
import com.example.campuslife.entity.ActivityRegistrationResponse;
import com.example.campuslife.entity.ScoreHistoryResponse;
import com.example.campuslife.entity.ScoreItem;
import com.example.campuslife.entity.ScoreResponse;
import com.example.campuslife.entity.ScoreSummary;
import com.example.campuslife.entity.Semester;
import com.example.campuslife.entity.Student;
import com.google.android.material.button.MaterialButton;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TicketFragment extends Fragment {
    private static final int PARTICIPATION_PREVIEW_COUNT = 1;

    private RecyclerView rvMyTicket;
    private RecyclerView rvParticipation;
    private TicketAdapter adapter;
    private ActivityParticipationAdapter participationAdapter;
    private ImageButton btnCalendar,btnSearch,btnQR;
    private MaterialButton btnAll,btnUpcoming,btnPast,btnCancel;
    private TextView tvScore1, tvScore2, tvScore3;
    private TextView tvSemesterTitle, tvAcademicYear, tvSemesterDate;
    private TextView btnSeeMoreParticipation;
    private View btnSelectSemester;

    private List<ActivityRegistrationResponse> ticketList = new ArrayList<>();
    private final ArrayList<ActivityParticipationResponse> participationList = new ArrayList<>();
    private final ArrayList<ActivityParticipationResponse> allParticipationList = new ArrayList<>();
    private long studentId = -1;
    private boolean participationExpanded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        return inflater.inflate(R.layout.fragment_ticketcode, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);


        ImageButton btnSearch = view.findViewById(R.id.btnSearch);
        btnCalendar=view.findViewById(R.id.btnCalendar);
        btnCalendar.setOnClickListener(v->{
            Intent intent = new Intent(requireContext(), CalendarActivity.class);
            startActivity(intent);
        });
        btnQR=view.findViewById(R.id.btnQR);
        btnQR.setOnClickListener(v->{
            Intent intent = new Intent(requireContext(), ScanQRActivity.class);
            startActivity(intent);
        });
        tvScore1 = view.findViewById(R.id.tvScore1);
        tvScore2 = view.findViewById(R.id.tvScore2);
        tvScore3 = view.findViewById(R.id.tvScore3);
        tvSemesterTitle = view.findViewById(R.id.tvSemesterTitle);
        tvAcademicYear = view.findViewById(R.id.tvAcademicYear);
        tvSemesterDate = view.findViewById(R.id.tvSemesterDate);
        btnSeeMoreParticipation = view.findViewById(R.id.btnSeeMoreParticipation);
        btnSelectSemester = view.findViewById(R.id.btnSelectSemester);
        rvParticipation = view.findViewById(R.id.rvParticipationTraing);
        rvParticipation.setLayoutManager(new LinearLayoutManager(requireContext()));
        participationAdapter = new ActivityParticipationAdapter(participationList);
        rvParticipation.setAdapter(participationAdapter);
        btnSeeMoreParticipation.setOnClickListener(v -> toggleParticipationExpanded());
        rvMyTicket = view.findViewById(R.id.rvMyTicket);
        rvMyTicket.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TicketAdapter(ticketList);
        rvMyTicket.setAdapter(adapter);
        btnAll = view.findViewById(R.id.btnAll);
        btnUpcoming = view.findViewById(R.id.btnUpcoming);
        btnPast = view.findViewById(R.id.btnPast);
        btnSearch = view.findViewById(R.id.btnSearch);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnSearch.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SearchRegisActivity.class);
            startActivity(intent);
        });
        btnSelectSemester.setOnClickListener(v -> showYearDialog());
        autoLoadDefaultSemester();
        loadTicketsAll();
        btnAll.setOnClickListener(v -> {
            selectButton(btnAll);
            loadTicketsAll();
        });

        btnUpcoming.setOnClickListener(v -> {
            selectButton(btnUpcoming);
            loadTickets("APPROVED");
        });

        btnPast.setOnClickListener(v -> {
            selectButton(btnPast);
            loadTickets("ATTENDED");
        });

        btnCancel.setOnClickListener(v -> {
            selectButton(btnCancel);
            loadTickets("CANCELLED");
        });
        selectButton(btnAll);
        loadTicketsAll();


    }

    private void selectButton(MaterialButton selectedBtn) {

        btnAll.setChecked(false);
        btnUpcoming.setChecked(false);
        btnPast.setChecked(false);
        btnCancel.setChecked(false);

        selectedBtn.setChecked(true);
    }

    private void fetchStudentId(Consumer<Long> callback) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        ApiClient.profile(context)
                .getMyProfile()
                .enqueue(new Callback<ApiResponse<Student>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Student>> call,
                                           Response<ApiResponse<Student>> response) {
                        if (!isAdded() || getView() == null) return;
                        if (!response.isSuccessful() || response.body() == null) return;

                        Student student = response.body().getData();
                        if (student == null) return;

                        studentId = student.getId();
                        Log.d("TICKET_SCORE", "Loaded studentId = " + studentId);
                        callback.accept(studentId);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                    }
                });
    }

    private void autoLoadDefaultSemester() {
        ApiClient.semester(requireContext()).listYears()
                .enqueue(new Callback<ApiResponse<List<AcademicYear>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<AcademicYear>>> call,
                                           Response<ApiResponse<List<AcademicYear>>> response) {
                        if (!response.isSuccessful() || response.body() == null) return;

                        List<AcademicYear> years = response.body().getData();
                        if (years == null || years.isEmpty()) return;

                        AcademicYear newest = years.get(years.size() - 1);
                        loadFirstSemesterOfYear(newest);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AcademicYear>>> call, Throwable t) {
                    }
                });
    }

    private void loadFirstSemesterOfYear(AcademicYear year) {
        ApiClient.semester(requireContext()).listSemesters(year.getId())
                .enqueue(new Callback<ApiResponse<List<Semester>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<Semester>>> call,
                                           Response<ApiResponse<List<Semester>>> response) {
                        if (!response.isSuccessful() || response.body() == null) return;

                        List<Semester> list = response.body().getData();
                        if (list == null || list.isEmpty()) return;

                        updateSemesterUI(year, list.get(0));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Semester>>> call, Throwable t) {
                    }
                });
    }

    private void showYearDialog() {
        ApiClient.semester(requireContext()).listYears()
                .enqueue(new Callback<ApiResponse<List<AcademicYear>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<AcademicYear>>> call,
                                           Response<ApiResponse<List<AcademicYear>>> response) {
                        if (!response.isSuccessful() || response.body() == null) return;

                        List<AcademicYear> years = response.body().getData();
                        if (years == null || years.isEmpty()) return;

                        String[] items = new String[years.size()];
                        for (int index = 0; index < years.size(); index++) {
                            items[index] = years.get(index).getName();
                        }

                        new AlertDialog.Builder(requireContext())
                                .setTitle(R.string.ticketcode_select_academic_year)
                                .setItems(items, (dialog, which) -> fetchSemesters(years.get(which)))
                                .show();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<AcademicYear>>> call, Throwable t) {
                    }
                });
    }

    private void fetchSemesters(AcademicYear year) {
        ApiClient.semester(requireContext()).listSemesters(year.getId())
                .enqueue(new Callback<ApiResponse<List<Semester>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<Semester>>> call,
                                           Response<ApiResponse<List<Semester>>> response) {
                        if (!response.isSuccessful() || response.body() == null) return;

                        List<Semester> list = response.body().getData();
                        if (list == null || list.isEmpty()) return;

                        String[] items = new String[list.size()];
                        for (int index = 0; index < list.size(); index++) {
                            items[index] = list.get(index).getName();
                        }

                        new AlertDialog.Builder(requireContext())
                                .setTitle(R.string.ticketcode_select_semester)
                                .setItems(items, (dialog, which) -> updateSemesterUI(year, list.get(which)))
                                .show();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<Semester>>> call, Throwable t) {
                    }
                });
    }

    private void updateSemesterUI(AcademicYear year, Semester semester) {
        if (!isAdded() || getView() == null) {
            return;
        }
        tvSemesterTitle.setText(semester.getName());
        tvAcademicYear.setText(year.getName());
        tvSemesterDate.setText(semester.getStartDate() + " - " + semester.getEndDate());

        fetchStudentId(id -> {
            loadScores(id, semester.getId());
            loadScoreHistory(id, semester.getId());
        });
    }

    private void loadScores(long studentId, long semesterId) {
        Context context = getContext();
        if (context == null || getView() == null) {
            return;
        }
        tvScore1.setText("0.0");
        tvScore2.setText("0.0");
        tvScore3.setText("0.0");

        ApiClient.score(context).getScores(studentId, semesterId)
                .enqueue(new Callback<ApiResponse<ScoreResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ScoreResponse>> call,
                                           Response<ApiResponse<ScoreResponse>> response) {
                        if (!isAdded() || getView() == null) return;
                        if (!response.isSuccessful() || response.body() == null) return;

                        ScoreResponse score = response.body().getData();
                        if (score == null || score.getSummaries() == null) return;

                        for (ScoreSummary summary : score.getSummaries()) {
                            if (summary == null || summary.getScoreType() == null) {
                                continue;
                            }
                            switch (summary.getScoreType()) {
                                case "REN_LUYEN":
                                    tvScore1.setText(String.valueOf(summary.getTotal()));
                                    break;
                                case "CONG_TAC_XA_HOI":
                                    tvScore2.setText(String.valueOf(summary.getTotal()));
                                    break;
                                case "CHUYEN_DE":
                                    tvScore3.setText(String.valueOf(summary.getTotal()));
                                    break;
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ScoreResponse>> call, Throwable t) {
                    }
                });
    }

    private void loadScoreHistory(long studentId, long semesterId) {
        Context context = getContext();
        if (context == null || getView() == null) {
            return;
        }
        participationExpanded = false;
        allParticipationList.clear();
        participationList.clear();
        participationAdapter.notifyDataSetChanged();
        updateParticipationSection();

        ApiClient.score(context)
                .getScoreHistory(studentId, semesterId, null, 0, 50)
                .enqueue(new Callback<ApiResponse<ScoreHistoryResponse>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<ScoreHistoryResponse>> call,
                                           Response<ApiResponse<ScoreHistoryResponse>> response) {
                        if (!isAdded() || getView() == null) return;
                        if (!response.isSuccessful() || response.body() == null) return;

                        ScoreHistoryResponse history = response.body().getData();
                        if (history == null || history.getScoreHistories() == null) return;

                        allParticipationList.clear();

                        for (ScoreItem item : history.getScoreHistories()) {
                            ActivityParticipationResponse mapped = new ActivityParticipationResponse();

                            String title = item.getActivityName();
                            if (title == null || title.trim().isEmpty()) {
                                title = item.getReason();
                            }

                            mapped.setActivityName(title);
                            mapped.setActivityType(item.getSourceType());
                            mapped.setDate(item.getChangeDate());
                            mapped.setPointsEarned(item.getNewScore());
                            allParticipationList.add(mapped);
                        }

                        updateParticipationSection();
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<ScoreHistoryResponse>> call, Throwable t) {
                    }
                });
    }

    private void toggleParticipationExpanded() {
        participationExpanded = !participationExpanded;
        updateParticipationSection();
    }

    private void updateParticipationSection() {
        participationList.clear();

        if (participationExpanded || allParticipationList.size() <= PARTICIPATION_PREVIEW_COUNT) {
            participationList.addAll(allParticipationList);
        } else {
            participationList.addAll(allParticipationList.subList(0, PARTICIPATION_PREVIEW_COUNT));
        }

        participationAdapter.notifyDataSetChanged();

        if (allParticipationList.size() > PARTICIPATION_PREVIEW_COUNT) {
            btnSeeMoreParticipation.setVisibility(View.VISIBLE);
            btnSeeMoreParticipation.setText(participationExpanded
                    ? R.string.ticketcode_see_less
                    : R.string.ticketcode_see_more);
        } else {
            btnSeeMoreParticipation.setVisibility(View.GONE);
        }
    }



    private void loadTicketsAll() {
        RegistrationApi api = ApiClient.activityRegistrations(requireContext());

        api.getMyRegistrations().enqueue(new Callback<ApiResponse<List<ActivityRegistrationResponse>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<ActivityRegistrationResponse>>> call,
                                   Response<ApiResponse<List<ActivityRegistrationResponse>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                    ticketList.clear();
                    ticketList.addAll(response.body().getData());
                    sortTicketsByEventDateDesc(ticketList);
                    adapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(requireContext(), R.string.ticketcode_load_failed, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<ActivityRegistrationResponse>>> call, Throwable t) {
                Toast.makeText(
                        requireContext(),
                        getString(R.string.ticketcode_error_prefix, t.getMessage()),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void loadTickets(String status) {
        RegistrationApi api = ApiClient.activityRegistrations(requireContext());

        api.getMyRegistrationsStatus(status).enqueue(new Callback<ApiResponse<List<ActivityRegistrationResponse>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<ActivityRegistrationResponse>>> call,
                                   Response<ApiResponse<List<ActivityRegistrationResponse>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                    ticketList.clear();
                    ticketList.addAll(response.body().getData());
                    sortTicketsByEventDateDesc(ticketList);
                    adapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(requireContext(), R.string.ticketcode_load_failed, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<ActivityRegistrationResponse>>> call, Throwable t) {
                Toast.makeText(
                        requireContext(),
                        getString(R.string.ticketcode_error_prefix, t.getMessage()),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void sortTicketsByEventDateDesc(List<ActivityRegistrationResponse> tickets) {
        Collections.sort(tickets, (left, right) -> {
            LocalDateTime rightDate = parseEventDate(right != null ? right.getActivityStartDate() : null);
            LocalDateTime leftDate = parseEventDate(left != null ? left.getActivityStartDate() : null);

            if (leftDate == null && rightDate == null) {
                return 0;
            }
            if (leftDate == null) {
                return 1;
            }
            if (rightDate == null) {
                return -1;
            }
            return rightDate.compareTo(leftDate);
        });
    }

    private LocalDateTime parseEventDate(String value) {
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
}

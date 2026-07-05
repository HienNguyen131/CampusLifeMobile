package com.example.campuslife.fragment;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.campuslife.R;
import com.example.campuslife.activity.ChatActivity;
import com.example.campuslife.activity.ListActivity;
import com.example.campuslife.activity.ListSeriesActivity;
import com.example.campuslife.activity.LoginActivity;
import com.example.campuslife.activity.NotificationActivity;
import com.example.campuslife.activity.ProfileDetailActivity;
import com.example.campuslife.activity.SearchActivity;
import com.example.campuslife.adapter.ActivityForYouAdapter;
import com.example.campuslife.adapter.ActivityUpcomingAdapter;
import com.example.campuslife.adapter.SeriesAdapter;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.ProfileAPI;
import com.example.campuslife.auth.TokenStore;
import com.example.campuslife.entity.Activity;
import com.example.campuslife.entity.ActivitySeries;
import com.example.campuslife.entity.RecommendResponse;
import com.example.campuslife.entity.Student;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {
    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");

    private RecyclerView rvUpcoming;
    private RecyclerView rvForYou;
    private RecyclerView rvSeries;
    private ActivityUpcomingAdapter upcomingAdapter;
    private ActivityForYouAdapter forYouAdapter;
    private SeriesAdapter seriesAdapter;
    private ProgressBar pbLoading;
    private ProgressBar pbForYou;
    private ProgressBar pbSeries;
    private TextView tvEmpty;
    private TextView tvEmptyForYou;
    private TextView tvEmptySeries;
    private TextView txtUpcoming;
    private TextView txtUserName;
    private TextView txtStudentCode;
    private TextView tvTrainingCount;
    private TextView tvBusinessCount;
    private TextView tvSocialCount;
    private ImageView ivProfile;
    private ImageView ivSearch;
    private ImageView ivNoti;
    private ImageView ivChatFloating;
    private View cardChatGreeting;
    private String username;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        username = TokenStore.getUsername(requireContext());
        txtUserName = view.findViewById(R.id.txtUserName);
        txtStudentCode = view.findViewById(R.id.txtStudentCode);
        tvTrainingCount = view.findViewById(R.id.tvTrainingCount);
        tvBusinessCount = view.findViewById(R.id.tvBusinessCount);
        tvSocialCount = view.findViewById(R.id.tvSocialCount);

        txtUserName.setText(hasText(username)
                ? username
                : getString(R.string.home_username_fallback));
        txtStudentCode.setText(getString(R.string.home_student_code_format, "--"));
        resetCategoryCounts();

        rvUpcoming = view.findViewById(R.id.rvUpcoming);
        pbLoading = view.findViewById(R.id.pbLoading);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        ivProfile = view.findViewById(R.id.ivProfile);
        ivSearch = view.findViewById(R.id.ivSearch);
        ivNoti = view.findViewById(R.id.ivNoti);
        ivChatFloating = view.findViewById(R.id.ivChatFloating);
        cardChatGreeting = view.findViewById(R.id.cardChatGreeting);
        txtUpcoming = view.findViewById(R.id.txtUpcoming);

        ivSearch.setOnClickListener(v -> startActivity(new Intent(requireContext(), SearchActivity.class)));
        ivNoti.setOnClickListener(v -> startActivity(new Intent(requireContext(), NotificationActivity.class)));
        ivChatFloating.setOnClickListener(v -> openChat());
        cardChatGreeting.setOnClickListener(v -> openChat());
        ivProfile.setOnClickListener(v -> startActivity(new Intent(requireContext(), ProfileDetailActivity.class)));

        imgProfile();

        upcomingAdapter = new ActivityUpcomingAdapter();
        rvUpcoming.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvUpcoming.setAdapter(upcomingAdapter);
        if (rvUpcoming.getOnFlingListener() == null) {
            new LinearSnapHelper().attachToRecyclerView(rvUpcoming);
        }
        loadUpcoming();

        rvForYou = view.findViewById(R.id.rvForYou);
        pbForYou = view.findViewById(R.id.pbForYou);
        tvEmptyForYou = view.findViewById(R.id.tvEmptyForYou);
        forYouAdapter = new ActivityForYouAdapter();
        rvForYou.setLayoutManager(new GridLayoutManager(getContext(), 2));
        rvForYou.setAdapter(forYouAdapter);
        loadStudentId();

        rvSeries = view.findViewById(R.id.rvSeries);
        pbSeries = view.findViewById(R.id.pbSeries);
        tvEmptySeries = view.findViewById(R.id.tvEmptySeries);
        seriesAdapter = new SeriesAdapter();
        rvSeries.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSeries.setAdapter(seriesAdapter);
        loadSeries();

        view.findViewById(R.id.txtAllupcoming).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ListActivity.class);
            intent.putExtra("EXTRA_MODE", "MONTH");
            intent.putExtra("EXTRA_TITLE", getString(R.string.home_list_title_month));
            startActivity(intent);
        });

        view.findViewById(R.id.txtAllForYou).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ListActivity.class);
            intent.putExtra("EXTRA_MODE", "FORYOU");
            intent.putExtra("EXTRA_TITLE", getString(R.string.home_list_title_for_you));
            startActivity(intent);
        });

        view.findViewById(R.id.txtAllSeries).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ListSeriesActivity.class)));

        String currentMonth = LocalDate.now()
                .getMonth()
                .getDisplayName(TextStyle.FULL, VI_LOCALE);
        txtUpcoming.setText(getString(
                R.string.home_upcoming_title_month,
                capitalize(currentMonth)
        ));

        view.findViewById(R.id.chipTranningPoint)
                .setOnClickListener(v -> openCategory("REN_LUYEN", getString(R.string.home_category_training)));
        view.findViewById(R.id.chipBussiness)
                .setOnClickListener(v -> openCategory("CHUYEN_DE", getString(R.string.home_category_business)));
        view.findViewById(R.id.chipSocial)
                .setOnClickListener(v -> openCategory("CONG_TAC_XA_HOI", getString(R.string.home_category_social)));
    }

    private void loadSeries() {
        showSeriesLoading(true);
        ApiClient.series(requireContext())
                .getAllSeries()
                .enqueue(new Callback<ApiResponse<List<ActivitySeries>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<ActivitySeries>>> call,
                                           Response<ApiResponse<List<ActivitySeries>>> response) {
                        if (!isUiReady()) {
                            return;
                        }

                        showSeriesLoading(false);

                        if (response.isSuccessful() && response.body() != null) {
                            List<ActivitySeries> data = response.body().getData();
                            if (data == null || data.isEmpty()) {
                                rvSeries.setVisibility(View.GONE);
                                tvEmptySeries.setVisibility(View.VISIBLE);
                            } else {
                                tvEmptySeries.setVisibility(View.GONE);
                                rvSeries.setVisibility(View.VISIBLE);
                                seriesAdapter.submit(data);
                            }
                            return;
                        }

                        toast(getString(R.string.home_http_error, response.code()));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<ActivitySeries>>> call, Throwable t) {
                        if (!isUiReady()) {
                            return;
                        }

                        showSeriesLoading(false);
                        toast(getString(R.string.home_network_error, safeMessage(t)));
                        Log.e("HOME_DEBUG", "loadSeries failed", t);
                    }
                });
    }

    private void openCategory(String type, String title) {
        Intent intent = new Intent(requireContext(), ListActivity.class);
        intent.putExtra("EXTRA_TYPE", type);
        intent.putExtra("EXTRA_TITLE", title);
        startActivity(intent);
    }

    private void imgProfile() {
        Context context = getContext();
        if (context == null) {
            return;
        }

        ProfileAPI api = ApiClient.profile(context);
        api.getMyProfile().enqueue(new Callback<ApiResponse<Student>>() {
            @Override
            public void onResponse(Call<ApiResponse<Student>> call, Response<ApiResponse<Student>> response) {
                if (!isAdded() || getContext() == null) {
                    return;
                }

                if (response.isSuccessful() && response.body() != null && response.body().isStatus()) {
                    Student student = response.body().getData();
                    String url = student != null && student.getAvatarUrl() != null
                            ? student.getAvatarUrl().replace("http://localhost:8080", "http://10.0.2.2:8080")
                            : "";

                    if (hasText(url) && url.startsWith("http")) {
                        Glide.with(HomeFragment.this)
                                .load(url)
                                .placeholder(R.drawable.ic_profile_2)
                                .error(R.drawable.ic_profile_2)
                                .circleCrop()
                                .into(ivProfile);
                    } else {
                        ivProfile.setImageResource(R.drawable.ic_profile_2);
                    }

                    if (student != null) {
                        txtUserName.setText(hasText(student.getFullName())
                                ? student.getFullName().trim()
                                : (hasText(username) ? username : getString(R.string.home_username_fallback)));
                        txtStudentCode.setText(getString(
                                R.string.home_student_code_format,
                                hasText(student.getStudentCode()) ? student.getStudentCode().trim() : "--"
                        ));
                    }
                    return;
                }

                toast(getString(R.string.home_profile_load_failed));
            }

            @Override
            public void onFailure(Call<ApiResponse<Student>> call, Throwable throwable) {
                if (!isAdded() || getContext() == null) {
                    return;
                }
                toast(getString(R.string.home_error_prefix, safeMessage(throwable)));
            }
        });
    }

    private void loadUpcoming() {
        showLoading(true);
        ApiClient.activities(requireContext())
                .thisMonth()
                .enqueue(new Callback<List<Activity>>() {
                    @Override
                    public void onResponse(Call<List<Activity>> call, Response<List<Activity>> response) {
                        if (!isUiReady()) {
                            return;
                        }

                        showLoading(false);
                        if (response.isSuccessful() && response.body() != null) {
                            List<Activity> data = response.body();
                            updateCategoryCounts(data);
                            if (data.isEmpty()) {
                                rvUpcoming.setVisibility(View.GONE);
                                tvEmpty.setVisibility(View.VISIBLE);
                            } else {
                                tvEmpty.setVisibility(View.GONE);
                                rvUpcoming.setVisibility(View.VISIBLE);
                                upcomingAdapter.submit(data);
                            }
                            return;
                        }

                        toast(getString(R.string.home_http_error, response.code()));
                    }

                    @Override
                    public void onFailure(Call<List<Activity>> call, Throwable t) {
                        if (!isUiReady()) {
                            return;
                        }

                        showLoading(false);
                        toast(getString(R.string.home_network_error, safeMessage(t)));
                        Log.e("HOME_DEBUG", "loadUpcoming failed", t);
                    }
                });
    }

    private void loadStudentId() {
        showLoadingForYou(true);
        ApiClient.profile(requireContext())
                .getMyProfile()
                .enqueue(new Callback<ApiResponse<Student>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Student>> call,
                                           Response<ApiResponse<Student>> response) {
                        if (!isUiReady()) {
                            return;
                        }

                        if (response.code() == 401 || response.code() == 403) {
                            showLoadingForYou(false);
                            TokenStore.clearAll(requireContext());
                            startActivity(new Intent(requireContext(), LoginActivity.class));
                            requireActivity().finish();
                            return;
                        }

                        if (response.isSuccessful()
                                && response.body() != null
                                && response.body().isStatus()) {
                            Student student = response.body().getData();
                            long id = student != null && student.getId() != null ? student.getId() : -1L;

                            if (id > 0) {
                                TokenStore.saveStudentId(requireContext(), id);
                                loadForYou(id);
                            } else {
                                showLoadingForYou(false);
                                rvForYou.setVisibility(View.GONE);
                                tvEmptyForYou.setVisibility(View.VISIBLE);
                                toast(getString(R.string.home_student_id_missing));
                            }
                            return;
                        }

                        showLoadingForYou(false);
                        rvForYou.setVisibility(View.GONE);
                        tvEmptyForYou.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                        if (!isUiReady()) {
                            return;
                        }

                        showLoadingForYou(false);
                        toast(getString(R.string.home_student_info_error, safeMessage(t)));
                        Log.e("HOME_DEBUG", "loadStudentId failed", t);
                    }
                });
    }

    private void loadForYou(long studentId) {
        if (studentId <= 0) {
            showLoadingForYou(false);
            toast(getString(R.string.home_student_id_missing));
            return;
        }

        ApiClient.recommended(requireContext())
                .getRecommendations(studentId)
                .enqueue(new Callback<List<RecommendResponse>>() {
                    @Override
                    public void onResponse(Call<List<RecommendResponse>> call,
                                           Response<List<RecommendResponse>> response) {
                        if (!isUiReady()) {
                            return;
                        }

                        showLoadingForYou(false);

                        if (response.code() == 401 || response.code() == 403) {
                            TokenStore.clearAll(requireContext());
                            startActivity(new Intent(requireContext(), LoginActivity.class));
                            requireActivity().finish();
                            return;
                        }

                        if (response.isSuccessful() && response.body() != null) {
                            List<RecommendResponse> data = response.body();
                            if (data.isEmpty()) {
                                rvForYou.setVisibility(View.GONE);
                                tvEmptyForYou.setVisibility(View.VISIBLE);
                            } else {
                                tvEmptyForYou.setVisibility(View.GONE);
                                rvForYou.setVisibility(View.VISIBLE);
                                forYouAdapter.submit(data);
                            }
                            return;
                        }

                        toast(getString(R.string.home_http_error, response.code()));
                    }

                    @Override
                    public void onFailure(Call<List<RecommendResponse>> call, Throwable t) {
                        if (!isUiReady()) {
                            return;
                        }

                        showLoadingForYou(false);
                        toast(getString(R.string.home_network_error, safeMessage(t)));
                        Log.e("FOR_YOU", "loadForYou failed", t);
                    }
                });
    }

    private void showLoading(boolean loading) {
        if (pbLoading != null) {
            pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (rvUpcoming != null) {
            rvUpcoming.setAlpha(loading ? 0.4f : 1f);
        }
    }

    private void showLoadingForYou(boolean loading) {
        if (pbForYou != null) {
            pbForYou.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (rvForYou != null) {
            rvForYou.setAlpha(loading ? 0.4f : 1f);
        }
    }

    private void showSeriesLoading(boolean loading) {
        if (pbSeries != null) {
            pbSeries.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
        if (rvSeries != null) {
            rvSeries.setAlpha(loading ? 0.4f : 1f);
        }
    }

    private void toast(String message) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    private void openChat() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        startActivity(new Intent(context, ChatActivity.class));
    }

    private boolean isUiReady() {
        return isAdded() && getContext() != null;
    }

    private void resetCategoryCounts() {
        String updating = getString(R.string.home_category_count_updating);
        tvTrainingCount.setText(updating);
        tvBusinessCount.setText(updating);
        tvSocialCount.setText(updating);
    }

    private void updateCategoryCounts(List<Activity> activities) {
        if (activities == null || activities.isEmpty()) {
            tvTrainingCount.setText(getString(R.string.home_category_count, 0));
            tvBusinessCount.setText(getString(R.string.home_category_count, 0));
            tvSocialCount.setText(getString(R.string.home_category_count, 0));
            return;
        }

        int trainingCount = 0;
        int businessCount = 0;
        int socialCount = 0;

        for (Activity activity : activities) {
            if (activity == null || !hasText(activity.getScoreType())) {
                continue;
            }

            String scoreType = activity.getScoreType().trim().toUpperCase(VI_LOCALE);
            switch (scoreType) {
                case "REN_LUYEN":
                    trainingCount++;
                    break;
                case "CHUYEN_DE":
                    businessCount++;
                    break;
                case "CONG_TAC_XA_HOI":
                    socialCount++;
                    break;
                default:
                    break;
            }
        }

        tvTrainingCount.setText(getString(R.string.home_category_count, trainingCount));
        tvBusinessCount.setText(getString(R.string.home_category_count, businessCount));
        tvSocialCount.setText(getString(R.string.home_category_count, socialCount));
    }

    private String safeMessage(Throwable throwable) {
        if (throwable == null || throwable.getMessage() == null || throwable.getMessage().trim().isEmpty()) {
            return getString(R.string.feed_detail_unknown_error);
        }
        return throwable.getMessage().trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private String capitalize(String value) {
        if (!hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        return Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }
}

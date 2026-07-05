package com.example.campuslife.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.example.campuslife.BuildConfig;
import com.example.campuslife.R;
import com.example.campuslife.api.AddressApi;
import com.example.campuslife.api.ApiClient;
import com.example.campuslife.api.ApiResponse;
import com.example.campuslife.api.ProfileAPI;
import com.example.campuslife.entity.Address;
import com.example.campuslife.entity.Department;
import com.example.campuslife.entity.Student;
import com.example.campuslife.entity.StudentClass;
import com.example.campuslife.entity.StudentProfileUpdateRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileDetailActivity extends AppCompatActivity {

    private ImageView imgAvatar;
    private ImageButton btnBack;
    private TextView btnChangePhoto, tvTitle, tvEditState;
    private TextInputEditText edtFullName, edtPhone, edtBirthDate, edtEmail, edtStudentCode, edtAddress;
    private AutoCompleteTextView edtDepartment, edtClassName, edtCity, edtDistrict;
    private MaterialButton btnSave;

    private boolean isEditing = false;

    private String avatarUrl = null;
    private String avatarDisplayUrl = null;

    private String originalFullName;
    private String originalStudentCode;
    private String originalPhone;
    private String originalDob;
    private String originalAvatarUrl;

    private boolean hasAddress = false;
    private int originalProvinceCode = 0;
    private int originalWardCode = 0;

    private final List<Province> provinceList = new ArrayList<>();
    private final List<String> provinceNames = new ArrayList<>();
    private ArrayAdapter<String> cityAdapter;
    private ArrayAdapter<String> districtAdapter;
    private Province selectedProvince = null;
    private Ward selectedWard = null;

    private final List<Department> departmentList = new ArrayList<>();
    private final List<String> departmentNames = new ArrayList<>();

    private final List<StudentClass> classList = new ArrayList<>();
    private final List<String> classNames = new ArrayList<>();

    private Uri imageUri;

    private final ActivityResultLauncher<Intent> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }

                imageUri = result.getData().getData();
                if (imageUri == null) {
                    return;
                }

                Glide.with(this).load(imageUri).into(imgAvatar);
                uploadImageToServer(imageUri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_detail);

        initViews();
        lockAllFields();

        loadProvincesJson();
        setupCityDropdown();
        loadDepartments();
        loadProfile();
        loadAddress();

        btnBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        btnChangePhoto.setOnClickListener(v -> openGallery());

        btnSave.setOnClickListener(v -> {
            if (!isEditing) {
                enableEditingMode();
            } else {
                saveAll();
            }
        });

        edtCity.setOnItemClickListener((parent, view, position, id) -> onProvinceSelected(position));

        edtDepartment.setOnItemClickListener((parent, view, position, id) -> {
            Department selected = departmentList.get(position);
            loadClasses(selected.getId());
        });
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        imgAvatar = findViewById(R.id.imgAvatar);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);
        tvTitle = findViewById(R.id.tvTitle);
        tvEditState = findViewById(R.id.tvEditState);

        edtFullName = findViewById(R.id.edtFullName);
        edtPhone = findViewById(R.id.edtPhone);
        edtBirthDate = findViewById(R.id.edtBirthDate);
        edtEmail = findViewById(R.id.edtEmail);
        edtStudentCode = findViewById(R.id.edtStudentCode);
        edtAddress = findViewById(R.id.edtAddress);

        edtDepartment = findViewById(R.id.edtDepartment);
        edtClassName = findViewById(R.id.edtClassName);
        edtCity = findViewById(R.id.edtCity);
        edtDistrict = findViewById(R.id.edtDistrict);

        btnSave = findViewById(R.id.btnSave);

        edtBirthDate.setFocusable(false);
        edtBirthDate.setOnClickListener(v -> showDatePickerDialog());
    }

    private void lockAllFields() {
        setEditable(edtPhone, false);
        setEditable(edtBirthDate, false);
        setEditable(edtDepartment, false);
        setEditable(edtClassName, false);
        setEditable(edtCity, false);
        setEditable(edtDistrict, false);
        setEditable(edtAddress, false);
        setEditable(edtFullName, false);
        setEditable(edtEmail, false);
        setEditable(edtStudentCode, false);

        btnChangePhoto.setEnabled(false);
        btnChangePhoto.setAlpha(0.5f);
        tvTitle.setText(R.string.profile_detail_title);
        tvEditState.setText(R.string.profile_detail_view_mode);
        tvEditState.setBackgroundResource(R.drawable.bg_profile_detail_state_view);
        tvEditState.setTextColor(ContextCompat.getColor(this, R.color.profile_detail_state_view_text));

        btnSave.setText(R.string.profile_detail_edit_button);
        btnSave.setEnabled(true);
        isEditing = false;
    }

    private void enableEditingMode() {
        setEditable(edtPhone, true);
        setEditable(edtBirthDate, true);
        setEditable(edtDepartment, true);
        setEditable(edtClassName, true);
        setEditable(edtCity, true);
        setEditable(edtDistrict, true);
        setEditable(edtAddress, true);

        setEditable(edtFullName, false);
        setEditable(edtEmail, false);
        setEditable(edtStudentCode, false);

        btnChangePhoto.setEnabled(true);
        btnChangePhoto.setAlpha(1f);
        tvTitle.setText(R.string.profile_detail_title);
        tvEditState.setText(R.string.profile_detail_edit_mode);
        tvEditState.setBackgroundResource(R.drawable.bg_profile_detail_state_edit);
        tvEditState.setTextColor(ContextCompat.getColor(this, R.color.profile_detail_state_edit_text));

        btnSave.setText(R.string.profile_detail_update_button);
        isEditing = true;
    }

    private void setEditable(TextInputEditText view, boolean editable) {
        view.setFocusable(editable);
        view.setFocusableInTouchMode(editable);
        view.setClickable(editable);
        view.setCursorVisible(editable);
    }

    private void setEditable(AutoCompleteTextView view, boolean editable) {
        view.setFocusable(editable);
        view.setFocusableInTouchMode(editable);
        view.setClickable(editable);
    }

    private void loadProfile() {
        ProfileAPI api = ApiClient.profile(this);
        api.getMyProfile().enqueue(new Callback<ApiResponse<Student>>() {
            @Override
            public void onResponse(Call<ApiResponse<Student>> call, Response<ApiResponse<Student>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }

                Student s = response.body().getData();
                if (s == null) {
                    return;
                }

                edtFullName.setText(s.getFullName());
                edtEmail.setText(s.getEmail());
                edtStudentCode.setText(s.getStudentCode());
                edtPhone.setText(s.getPhone());

                if (s.getDob() != null) {
                    edtBirthDate.setText(s.getDob());
                }

                avatarUrl = s.getAvatarUrl();
                avatarDisplayUrl = normalizeMediaUrl(avatarUrl);

                Glide.with(ProfileDetailActivity.this)
                        .load(avatarDisplayUrl)
                        .placeholder(R.drawable.ic_profile_2)
                        .error(R.drawable.ic_profile_2)
                        .into(imgAvatar);

                if (s.getDepartmentName() != null) {
                    edtDepartment.setText(s.getDepartmentName(), false);
                }

                if (s.getClassName() != null) {
                    edtClassName.setText(s.getClassName(), false);
                }

                originalFullName = s.getFullName();
                originalStudentCode = s.getStudentCode();
                originalPhone = s.getPhone();
                originalDob = s.getDob();
                originalAvatarUrl = s.getAvatarUrl();
            }

            @Override
            public void onFailure(Call<ApiResponse<Student>> call, Throwable t) {
                Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_load_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadAddress() {
        AddressApi api = ApiClient.address(this);
        api.getMyAddress().enqueue(new Callback<ApiResponse<Address>>() {
            @Override
            public void onResponse(Call<ApiResponse<Address>> call, Response<ApiResponse<Address>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }

                Address address = response.body().getData();
                if (address == null) {
                    hasAddress = false;
                    return;
                }

                hasAddress = true;
                originalProvinceCode = Math.toIntExact(address.getProvinceCode());
                originalWardCode = Math.toIntExact(address.getWardCode());

                edtCity.setText(address.getProvinceName(), false);
                edtDistrict.setText(address.getWardName(), false);
                edtAddress.setText(address.getStreet());
            }

            @Override
            public void onFailure(Call<ApiResponse<Address>> call, Throwable t) {
                Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_address_load_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveAll() {
        btnSave.setEnabled(false);

        updateProfile(new ApiActionCallback() {
            @Override
            public void onSuccess() {
                updateAddress(new ApiActionCallback() {
                    @Override
                    public void onSuccess() {
                        btnSave.setEnabled(true);
                        lockAllFields();
                        Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_update_success, Toast.LENGTH_SHORT).show();
                        loadProfile();
                        loadAddress();
                    }

                    @Override
                    public void onError(String message) {
                        btnSave.setEnabled(true);
                        Toast.makeText(ProfileDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                btnSave.setEnabled(true);
                Toast.makeText(ProfileDetailActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateProfile(ApiActionCallback callback) {
        StudentProfileUpdateRequest req = new StudentProfileUpdateRequest();

        req.setFullName(originalFullName);
        req.setStudentCode(originalStudentCode);
        req.setPhone(edtPhone.getText().toString().trim());
        req.setAvatarUrl(isBlank(avatarUrl) ? originalAvatarUrl : avatarUrl);

        String dobInput = edtBirthDate.getText().toString().trim();
        if (!dobInput.isEmpty()) {
            req.setDob(convertDob(dobInput));
        } else {
            req.setDob(originalDob);
        }

        String depName = edtDepartment.getText().toString().trim();
        Long depId = null;
        for (Department d : departmentList) {
            if (d.getName().equals(depName)) {
                depId = d.getId();
                break;
            }
        }
        req.setDepartmentId(depId);

        String className = edtClassName.getText().toString().trim();
        Long classId = null;
        for (StudentClass sc : classList) {
            if (sc.getClassName().equals(className)) {
                classId = sc.getId();
                break;
            }
        }
        req.setClassId(classId);

        ApiClient.profile(this).updateMyProfile(req).enqueue(new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                if (!response.isSuccessful()) {
                    callback.onError(getString(R.string.profile_detail_update_failed));
                    return;
                }
                callback.onSuccess();
            }

            @Override
            public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                callback.onError(getString(R.string.profile_detail_update_error));
            }
        });
    }

    private void updateAddress(ApiActionCallback callback) {
        AddressApi api = ApiClient.address(this);

        String provinceName = edtCity.getText().toString().trim();
        String wardName = edtDistrict.getText().toString().trim();
        String street = edtAddress.getText().toString().trim();

        int provinceCode = selectedProvince != null ? selectedProvince.code : originalProvinceCode;
        int wardCode = selectedWard != null ? selectedWard.code : originalWardCode;

        Callback<ApiResponse<Object>> commonCallback = new Callback<ApiResponse<Object>>() {
            @Override
            public void onResponse(Call<ApiResponse<Object>> call, Response<ApiResponse<Object>> response) {
                if (!response.isSuccessful()) {
                    callback.onError(getString(R.string.profile_detail_address_update_failed));
                    return;
                }
                callback.onSuccess();
            }

            @Override
            public void onFailure(Call<ApiResponse<Object>> call, Throwable t) {
                callback.onError(getString(R.string.profile_detail_address_update_error));
            }
        };

        if (!hasAddress) {
            api.createMyAddress(
                    provinceCode,
                    provinceName,
                    wardCode,
                    wardName,
                    street,
                    ""
            ).enqueue(commonCallback);
        } else {
            api.updateMyAddress(
                    provinceCode,
                    provinceName,
                    wardCode,
                    wardName,
                    street,
                    ""
            ).enqueue(commonCallback);
        }
    }

    private void loadProvincesJson() {
        try {
            InputStream is = getAssets().open("danhmucxaphuong.json");
            byte[] buffer = new byte[is.available()];
            is.read(buffer);
            is.close();

            String json = new String(buffer, StandardCharsets.UTF_8);

            JSONArray arr = new JSONArray(json);
            provinceList.clear();
            provinceNames.clear();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);

                Province p = new Province();
                p.code = obj.getInt("matinhTMS");
                p.name = obj.getString("tentinhmoi");
                p.wards = new ArrayList<>();

                JSONArray wardArr = obj.getJSONArray("phuongxa");
                for (int j = 0; j < wardArr.length(); j++) {
                    JSONObject w = wardArr.getJSONObject(j);
                    Ward ward = new Ward();
                    ward.code = w.getInt("maphuongxa");
                    ward.name = w.getString("tenphuongxa");
                    p.wards.add(ward);
                }

                provinceList.add(p);
                provinceNames.add(p.name);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupCityDropdown() {
        cityAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, provinceNames);
        edtCity.setAdapter(cityAdapter);
    }

    private void onProvinceSelected(int index) {
        if (index < 0 || index >= provinceList.size()) {
            return;
        }

        selectedProvince = provinceList.get(index);
        selectedWard = null;
        edtDistrict.setText("", false);

        List<String> wardNames = new ArrayList<>();
        for (Ward w : selectedProvince.wards) {
            wardNames.add(w.name);
        }

        districtAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, wardNames);
        edtDistrict.setAdapter(districtAdapter);

        edtDistrict.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < selectedProvince.wards.size()) {
                selectedWard = selectedProvince.wards.get(position);
            }
        });
    }

    private void loadDepartments() {
        ApiClient.address(this).getAll().enqueue(new Callback<List<Department>>() {
            @Override
            public void onResponse(Call<List<Department>> call, Response<List<Department>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }

                departmentList.clear();
                departmentNames.clear();

                departmentList.addAll(response.body());
                for (Department d : departmentList) {
                    departmentNames.add(d.getName());
                }

                ArrayAdapter<String> departmentAdapter = new ArrayAdapter<>(
                        ProfileDetailActivity.this,
                        android.R.layout.simple_list_item_1,
                        departmentNames
                );
                edtDepartment.setAdapter(departmentAdapter);
            }

            @Override
            public void onFailure(Call<List<Department>> call, Throwable t) {
                Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_department_load_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadClasses(Long departmentId) {
        ApiClient.departments(this)
                .getClassByDepartment(departmentId)
                .enqueue(new Callback<ApiResponse<List<StudentClass>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<StudentClass>>> call,
                                           Response<ApiResponse<List<StudentClass>>> response) {

                        if (!response.isSuccessful() || response.body() == null) {
                            return;
                        }

                        List<StudentClass> list = response.body().getData();
                        if (list == null) {
                            return;
                        }

                        classList.clear();
                        classNames.clear();

                        classList.addAll(list);
                        for (StudentClass sc : classList) {
                            classNames.add(sc.getClassName());
                        }

                        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(
                                ProfileDetailActivity.this,
                                android.R.layout.simple_list_item_1,
                                classNames
                        );
                        edtClassName.setAdapter(classAdapter);
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<StudentClass>>> call, Throwable t) {
                        Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_class_load_failed, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        pickImageLauncher.launch(intent);
    }

    private File getFileFromUri(Uri uri) throws IOException {
        InputStream inputStream = getContentResolver().openInputStream(uri);
        File tempFile = File.createTempFile("upload", ".jpg", getCacheDir());
        FileOutputStream outputStream = new FileOutputStream(tempFile);

        byte[] buffer = new byte[1024];
        int length;
        while ((length = inputStream.read(buffer)) > 0) {
            outputStream.write(buffer, 0, length);
        }

        outputStream.close();
        inputStream.close();

        return tempFile;
    }

    private void uploadImageToServer(Uri uri) {
        File file;
        try {
            file = getFileFromUri(uri);
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.profile_detail_file_read_error, e.getMessage()), Toast.LENGTH_SHORT).show();
            return;
        }

        RequestBody reqFile = RequestBody.create(MediaType.parse("image/*"), file);

        MultipartBody.Part body = MultipartBody.Part.createFormData(
                "file",
                file.getName(),
                reqFile
        );

        ApiClient.profile(this).uploadImage(body).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_upload_failed, Toast.LENGTH_SHORT).show();
                    return;
                }

                Object data = response.body().get("data");
                if (data == null) {
                    Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_upload_invalid, Toast.LENGTH_SHORT).show();
                    return;
                }

                avatarUrl = data.toString();
                avatarDisplayUrl = normalizeMediaUrl(avatarUrl);
                Glide.with(ProfileDetailActivity.this)
                        .load(avatarDisplayUrl)
                        .placeholder(R.drawable.ic_profile_2)
                        .error(R.drawable.ic_profile_2)
                        .into(imgAvatar);
                Toast.makeText(ProfileDetailActivity.this, R.string.profile_detail_upload_success, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                Toast.makeText(ProfileDetailActivity.this, getString(R.string.profile_detail_upload_error, t.getMessage()), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDatePickerDialog() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        int year = c.get(java.util.Calendar.YEAR);
        int month = c.get(java.util.Calendar.MONTH);
        int day = c.get(java.util.Calendar.DAY_OF_MONTH);

        android.app.DatePickerDialog dialog = new android.app.DatePickerDialog(
                this,
                (view, y, m, d) -> {
                    String ui = String.format("%02d/%02d/%04d", d, m + 1, y);
                    edtBirthDate.setText(ui);
                },
                year,
                month,
                day
        );
        dialog.show();
    }

    private String convertDob(String input) {
        if (input.contains("/")) {
            String[] parts = input.split("/");
            if (parts.length == 3) {
                String day = parts[0];
                String month = parts[1];
                String year = parts[2];
                return year + "-" + two(month) + "-" + two(day);
            }
        }
        return input;
    }

    private String two(String s) {
        return s.length() == 1 ? "0" + s : s;
    }

    private String normalizeMediaUrl(String rawUrl) {
        if (isBlank(rawUrl)) {
            return null;
        }

        String url = rawUrl.trim();
        String baseOrigin = getBaseOrigin();

        if (url.startsWith("http://localhost:8080")) {
            return baseOrigin + url.substring("http://localhost:8080".length());
        }
        if (url.startsWith("https://localhost:8080")) {
            return baseOrigin + url.substring("https://localhost:8080".length());
        }
        if (url.startsWith("http://127.0.0.1:8080")) {
            return baseOrigin + url.substring("http://127.0.0.1:8080".length());
        }
        if (url.startsWith("https://127.0.0.1:8080")) {
            return baseOrigin + url.substring("https://127.0.0.1:8080".length());
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        if (url.startsWith("/")) {
            return baseOrigin + url;
        }
        return baseOrigin + "/" + url;
    }

    private String getBaseOrigin() {
        String base = BuildConfig.BASE_URL;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private interface ApiActionCallback {
        void onSuccess();

        void onError(String message);
    }

    private static class Province {
        int code;
        String name;
        List<Ward> wards;
    }

    private static class Ward {
        int code;
        String name;
    }
}

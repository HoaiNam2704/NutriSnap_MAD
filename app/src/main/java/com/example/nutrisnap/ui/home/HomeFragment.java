package com.example.nutrisnap.ui.home;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.nutrisnap.R;
import com.example.nutrisnap.controller.DailyController;
import com.example.nutrisnap.model.DailyDataCallback;
import com.example.nutrisnap.model.DailySummaryData;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class HomeFragment extends Fragment {

    // Các view hiển thị ngày hiện tại, lượng nước và các chỉ số dinh dưỡng.
    private TextView tvHomeDate, tvWaterProgressCircular;
    private ProgressBar progressWaterCircular;
    private TextView tvKcalLeft, tvCarbs, tvProtein, tvFat;
    private ProgressBar progressKcal, progressCarbs, progressProtein, progressFat;
    private TextView tvBreakfastKcal, tvLunchKcal, tvDinnerKcal, tvSnacksKcal;
    private ProgressBar progressBreakfast, progressLunch, progressDinner, progressSnacks;

    // Calendar dùng để đổi ngày xem dữ liệu.
    private final Calendar calendar = Calendar.getInstance();
    // Controller chịu trách nhiệm lấy dữ liệu tổng hợp trong ngày từ backend / Firestore.
    private DailyController dailyController;
    // ID của user hiện tại để truy vấn dữ liệu riêng cho từng tài khoản.
    private String currentUserId;
    // Ngày đang được chọn theo định dạng lưu trong database.
    private String currentDateStr;
    // Dùng để tránh spam Toast cảnh báo vượt calo nhiều lần trong cùng một ngày.
    private String lastWarningDate = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate layout của màn hình Home.
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Khởi tạo controller lấy dữ liệu theo ngày.
        dailyController = new DailyController();
        // Lấy user hiện tại từ Firebase Auth; nếu chưa đăng nhập thì dùng một user mặc định để tránh null.
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } else {
            currentUserId = "dS9TNWPv9llMeaRfRFi9";
        }

        // Gắn các view trong layout với biến Java.
        tvHomeDate = view.findViewById(R.id.tv_home_date);
        tvWaterProgressCircular = view.findViewById(R.id.tv_water_progress_circular);
        progressWaterCircular = view.findViewById(R.id.progress_water_circular);

        tvKcalLeft = view.findViewById(R.id.tv_kcal_left);
        tvCarbs = view.findViewById(R.id.tv_carbs);
        tvProtein = view.findViewById(R.id.tv_protein);
        tvFat = view.findViewById(R.id.tv_fat);

        progressKcal = view.findViewById(R.id.progress_kcal);
        progressCarbs = view.findViewById(R.id.progress_carbs);
        progressProtein = view.findViewById(R.id.progress_protein);
        progressFat = view.findViewById(R.id.progress_fat);

        tvBreakfastKcal = view.findViewById(R.id.tv_breakfast_kcal);
        tvLunchKcal = view.findViewById(R.id.tv_lunch_kcal);
        tvDinnerKcal = view.findViewById(R.id.tv_dinner_kcal);
        tvSnacksKcal = view.findViewById(R.id.tv_snacks_kcal);

        progressBreakfast = view.findViewById(R.id.progress_breakfast);
        progressLunch = view.findViewById(R.id.progress_lunch);
        progressDinner = view.findViewById(R.id.progress_dinner);
        progressSnacks = view.findViewById(R.id.progress_snacks);

        // Các nút điều hướng và thao tác nhanh trên dashboard.
        ImageView imgCalendarPicker = view.findViewById(R.id.img_calendar_picker);
        ImageView imgPrevDate = view.findViewById(R.id.img_prev_date);
        ImageView imgNextDate = view.findViewById(R.id.img_next_date);
        ImageView btnAddWaterTop = view.findViewById(R.id.btn_add_water_top);
        ImageView btnNotification = view.findViewById(R.id.btn_notification);

        // Nạp dữ liệu cho ngày hiện tại ngay khi mở màn hình.
        updateDateLabelAndFetchData();

        // Chọn ngày bằng lịch.
        imgCalendarPicker.setOnClickListener(v -> showDatePicker());
        // Chuyển sang ngày trước đó.
        imgPrevDate.setOnClickListener(v -> {
            calendar.add(Calendar.DAY_OF_MONTH, -1);
            updateDateLabelAndFetchData();
        });
        // Chuyển sang ngày kế tiếp.
        imgNextDate.setOnClickListener(v -> {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            updateDateLabelAndFetchData();
        });

        // Mở dialog ghi nhận lượng nước uống.
        if (btnAddWaterTop != null) btnAddWaterTop.setOnClickListener(v -> showDrinkWaterDialog());

        // Chuyển sang màn hình thông báo.
        if (btnNotification != null) btnNotification.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_notification));
        // Chuyển sang các tab chi tiết theo từng bữa ăn.
        view.findViewById(R.id.layout_breakfast).setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_breakfast));
        view.findViewById(R.id.layout_lunch).setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_lunch));
        view.findViewById(R.id.layout_dinner).setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_dinner));
        view.findViewById(R.id.layout_snacks).setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_snacks));

        return view;
    }

    private void updateDateLabelAndFetchData() {
        // Lấy thông tin ngày hiện tại để so sánh với ngày đang chọn.
        Calendar today = Calendar.getInstance();
        // Lấy locale hệ thống để format ngày theo ngôn ngữ thiết bị.
        Locale locale = Locale.getDefault();
        // Nếu đang xem đúng ngày hôm nay thì hiển thị nhãn "Hôm nay".
        if (calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
            tvHomeDate.setText(getString(R.string.today) + ", " + new SimpleDateFormat("dd 'Th'M", locale).format(calendar.getTime()));
        } else {
            // Nếu là ngày khác thì hiển thị đầy đủ thứ, ngày, tháng.
            tvHomeDate.setText(new SimpleDateFormat("EEE, dd 'Th'M", locale).format(calendar.getTime()));
        }

        // Định dạng ngày theo chuẩn lưu trong database.
        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        currentDateStr = dbFormat.format(calendar.getTime());
        // Sau khi đổi ngày thì tải dữ liệu tương ứng.
        fetchDataForSelectedDate();
    }

    private void fetchDataForSelectedDate() {
        // Gọi controller để lấy toàn bộ chỉ số trong ngày của user hiện tại.
        dailyController.fetchDailySummary(currentUserId, currentDateStr, new DailyDataCallback() {
            @Override
            public void onSuccess(DailySummaryData data) {
                // Nếu fragment không còn gắn vào activity thì không chạm vào UI nữa.
                if (!isAdded()) return;

                // Cập nhật lượng calo còn lại hoặc cảnh báo nếu vượt mục tiêu.
                if(tvKcalLeft != null) {
                    if (data.totalCaloriesIn > data.targetCalories) {
                        int exceeded = data.totalCaloriesIn - data.targetCalories;
                        tvKcalLeft.setText("-" + exceeded);
                        tvKcalLeft.setTextColor(Color.RED);
                        
                        // Hiển thị cảnh báo đúng một lần cho mỗi ngày để tránh spam Toast.
                        if (!currentDateStr.equals(lastWarningDate)) {
                            Toast.makeText(getContext(), "Cảnh báo: Bạn đã ăn vượt " + exceeded + " kcal mục tiêu trong ngày!", Toast.LENGTH_SHORT).show();
                            lastWarningDate = currentDateStr;
                        }
                    } else {
                        // Nếu chưa vượt thì hiển thị số kcal còn lại.
                        tvKcalLeft.setText(String.valueOf(data.kcalLeft));
                        tvKcalLeft.setTextColor(Color.BLACK);
                        
                        // Nếu trước đó đã cảnh báo mà bây giờ quay về trong ngưỡng thì xóa trạng thái cảnh báo.
                        if (currentDateStr.equals(lastWarningDate)) {
                            lastWarningDate = "";
                        }
                    }
                }

                // Cập nhật thanh tiến trình calo tổng.
                if(progressKcal != null) {
                    progressKcal.setMax(data.targetCalories);
                    progressKcal.setProgress(data.totalCaloriesIn);
                }

                // Cập nhật các chỉ số macro với format tổng quát giống nhau.
                if(tvCarbs != null) tvCarbs.setText(getString(R.string.nutrient_format, data.carbsEaten, data.carbsTarget));
                if(progressCarbs != null) {
                    progressCarbs.setMax(data.carbsTarget); progressCarbs.setProgress(data.carbsEaten);
                }

                if(tvProtein != null) tvProtein.setText(getString(R.string.nutrient_format, data.proteinEaten, data.proteinTarget));
                if(progressProtein != null) {
                    progressProtein.setMax(data.proteinTarget); progressProtein.setProgress(data.proteinEaten);
                }

                if(tvFat != null) tvFat.setText(getString(R.string.nutrient_format, data.fatEaten, data.fatTarget));
                if(progressFat != null) {
                    progressFat.setMax(data.fatTarget); progressFat.setProgress(data.fatEaten);
                }

                if(tvWaterProgressCircular != null) tvWaterProgressCircular.setText(getString(R.string.water_unit, data.waterDrank, data.waterTarget));
                if(progressWaterCircular != null) {
                    progressWaterCircular.setMax(data.waterTarget); progressWaterCircular.setProgress(data.waterDrank);
                }

                // Cập nhật UI cho từng bữa ăn riêng biệt.
                updateMealUI(tvBreakfastKcal, progressBreakfast, data.breakfastKcal, data.breakfastTarget);
                updateMealUI(tvLunchKcal, progressLunch, data.lunchKcal, data.lunchTarget);
                updateMealUI(tvDinnerKcal, progressDinner, data.dinnerKcal, data.dinnerTarget);
                updateMealUI(tvSnacksKcal, progressSnacks, data.snackKcal, data.snackTarget);
            }

            @Override
            public void onFailure(Exception e) {
                // Chỉ log lỗi vì fragment có thể đã rời khỏi màn hình khi callback trả về.
                if (!isAdded()) return;
                Log.e("HomeFragment", "Error: " + e.getMessage());
            }
        });
    }

    private void updateMealUI(TextView tvKcal, ProgressBar progress, int current, int target) {
        // Hiển thị dạng "đã ăn / mục tiêu" cho từng bữa.
        if (tvKcal != null) {
            tvKcal.setText(getString(R.string.meal_kcal_format, current, target));
        }
        // Đồng bộ progress bar với giá trị hiện tại và mục tiêu.
        if (progress != null) {
            progress.setMax(target);
            progress.setProgress(current);
        }
    }

    private void showDrinkWaterDialog() {
        // Nạp layout dialog ghi nước uống.
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_drink_water, null);
        // Dùng AlertDialog để tạo popup nhẹ, không chiếm toàn màn hình.
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // Các control bên trong dialog.
        EditText edtAmount = dialogView.findViewById(R.id.edt_water_amount);
        Button btnDrink = dialogView.findViewById(R.id.btn_drink_dialog);
        Button btnRemove = dialogView.findViewById(R.id.btn_remove_water_dialog);

        Button btnCancel = dialogView.findViewById(R.id.btn_cancel_dialog);

        ImageView btnClose = dialogView.findViewById(R.id.btn_close_dialog);

        btnDrink.setOnClickListener(v -> {
            // Cộng nước nếu người dùng nhập số hợp lệ.
            String amountStr = edtAmount.getText().toString();
            if (!amountStr.isEmpty()) {
                saveWaterToFirebase(Integer.parseInt(amountStr));
                dialog.dismiss();
            }
        });

        btnRemove.setOnClickListener(v -> {
            // Trừ nước nếu người dùng muốn chỉnh lại số liệu.
            String amountStr = edtAmount.getText().toString();
            if (!amountStr.isEmpty()) {
                saveWaterToFirebase(-Integer.parseInt(amountStr));
                dialog.dismiss();
            }
        });

        // Đóng dialog bằng các nút hủy / đóng.
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void saveWaterToFirebase(int amount) {
        // Gửi mức thay đổi nước uống về controller để lưu vào backend.
        dailyController.updateWaterIntake(currentUserId, currentDateStr, amount, new DailyController.UpdateCallback() {
            @Override
            public void onSuccess() {
                // Sau khi lưu xong thì tải lại dữ liệu để UI cập nhật ngay.
                if (isAdded()) {
                    fetchDataForSelectedDate();
                }
            }
            @Override
            public void onFailure(Exception e) {}
        });
    }

    private void showDatePicker() {
        // Dialog chọn ngày cho phép xem lại lịch sử ăn uống.
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    // Khi chọn ngày mới thì cập nhật Calendar hiện tại.
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateLabelAndFetchData();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }
}

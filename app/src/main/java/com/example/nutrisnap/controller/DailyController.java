package com.example.nutrisnap.controller;

import android.util.Log;
import androidx.annotation.NonNull;

import com.example.nutrisnap.model.DailyDataCallback;
import com.example.nutrisnap.model.DailySummaryData;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DailyController {

    // Firestore là nguồn dữ liệu chính cho toàn bộ thống kê ngày của người dùng.
    private FirebaseFirestore db;

    public DailyController() {
        // Lấy instance Firestore dùng chung cho mọi truy vấn trong controller này.
        db = FirebaseFirestore.getInstance();
    }

    // Callback trả về nhiều ngày dữ liệu một lúc để phục vụ biểu đồ / thống kê.
    public interface DailyListCallback {
        void onSuccess(Map<String, DailySummaryData> dataMap);
        void onFailure(Exception e);
    }

    // Callback dùng cho các thao tác cập nhật như nước uống hoặc cân nặng.
    public interface UpdateCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    // Callback trả về cân nặng gần nhất trước một mốc ngày.
    public interface LastWeightCallback {
        void onSuccess(float weight);
        void onFailure(Exception e);
    }

    public void fetchDailySummary(String userId, String date, DailyDataCallback callback) {
        // Bước 1: đọc hồ sơ user để lấy các mục tiêu dinh dưỡng hiện tại.
        db.collection("users").document(userId).get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot userDoc) {
                        if (!userDoc.exists()) {
                            // Nếu user không tồn tại thì dừng sớm và báo lỗi cho UI.
                            callback.onFailure(new Exception("Không tìm thấy thông tin người dùng"));
                            return;
                        }

                        // Tạo object tổng hợp sẽ được đổ lên màn hình Home / thống kê.
                        DailySummaryData summary = new DailySummaryData();
                        // Nếu user đã lưu mục tiêu cụ thể thì dùng chúng, nếu không thì dùng giá trị mặc định.
                        summary.targetCalories = userDoc.contains("targetCalories") ? userDoc.getDouble("targetCalories").intValue() : 2500;
                        summary.carbsTarget = userDoc.contains("targetCarbs") ? userDoc.getDouble("targetCarbs").intValue() : 224;
                        summary.proteinTarget = userDoc.contains("targetProtein") ? userDoc.getDouble("targetProtein").intValue() : 128;
                        summary.fatTarget = userDoc.contains("targetFat") ? userDoc.getDouble("targetFat").intValue() : 128;
                        summary.waterTarget = userDoc.contains("targetWater") ? userDoc.getDouble("targetWater").intValue() : 2000;

                        // Tách mục tiêu calo thành tỷ lệ cho từng bữa để hiển thị trên dashboard.
                        summary.breakfastTarget = (int) (summary.targetCalories * 0.3);
                        summary.lunchTarget = (int) (summary.targetCalories * 0.35);
                        summary.dinnerTarget = (int) (summary.targetCalories * 0.25);
                        summary.snackTarget = (int) (summary.targetCalories * 0.1);

                        // Sau khi có mục tiêu, đọc dữ liệu tiêu thụ thực tế trong ngày được chọn.
                        fetchDailyLogs(userId, date, summary, callback);
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e));
    }

    private void fetchDailyLogs(String userId, String date, DailySummaryData summary, DailyDataCallback callback) {
        // daily_logs/{date} lưu tổng hợp một ngày, bao gồm calo, macro, nước và cân nặng.
        db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot dailyDoc) {
                        if (dailyDoc.exists()) {
                            // Nếu có dữ liệu thì lấy từng trường một cách an toàn.
                            summary.totalCaloriesIn = dailyDoc.contains("totalCaloriesIn") ? dailyDoc.getDouble("totalCaloriesIn").intValue() : 0;
                            summary.carbsEaten = dailyDoc.contains("totalCarbs") ? dailyDoc.getDouble("totalCarbs").intValue() : 0;
                            summary.proteinEaten = dailyDoc.contains("totalProtein") ? dailyDoc.getDouble("totalProtein").intValue() : 0;
                            summary.fatEaten = dailyDoc.contains("totalFat") ? dailyDoc.getDouble("totalFat").intValue() : 0;
                            summary.waterDrank = dailyDoc.contains("totalWater") ? dailyDoc.getDouble("totalWater").intValue() : 0;
                            
                            summary.breakfastKcal = dailyDoc.contains("breakfastKcal") ? dailyDoc.getDouble("breakfastKcal").intValue() : 0;
                            summary.lunchKcal = dailyDoc.contains("lunchKcal") ? dailyDoc.getDouble("lunchKcal").intValue() : 0;
                            summary.dinnerKcal = dailyDoc.contains("dinnerKcal") ? dailyDoc.getDouble("dinnerKcal").intValue() : 0;
                            summary.snackKcal = dailyDoc.contains("snackKcal") ? dailyDoc.getDouble("snackKcal").intValue() : 0;

                            if (dailyDoc.contains("weight")) {
                                summary.weight = dailyDoc.getDouble("weight").floatValue();
                            }
                        } else {
                            // Nếu ngày này chưa có dữ liệu thì mặc định tất cả về 0.
                            summary.totalCaloriesIn = 0;
                            summary.carbsEaten = 0;
                            summary.proteinEaten = 0;
                            summary.fatEaten = 0;
                            summary.waterDrank = 0;
                            summary.breakfastKcal = 0;
                            summary.lunchKcal = 0;
                            summary.dinnerKcal = 0;
                            summary.snackKcal = 0;
                        }

                        // Tính số kcal còn lại bằng mục tiêu trừ đi lượng đã ăn.
                        summary.kcalLeft = summary.targetCalories - summary.totalCaloriesIn;
                        if (summary.kcalLeft < 0) summary.kcalLeft = 0;

                        // Trả kết quả tổng hợp cho UI.
                        callback.onSuccess(summary);
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e));
    }

    public void fetchRangeSummary(String userId, List<String> dates, DailyListCallback callback) {
        // Đọc mục tiêu dinh dưỡng một lần rồi áp dụng cho toàn bộ các ngày cần thống kê.
        db.collection("users").document(userId).get()
                .addOnSuccessListener(userDoc -> {
                    // Mục tiêu này được dùng chung cho toàn bộ dataset trong khoảng thời gian.
                    int targetCal = userDoc.contains("targetCalories") ? userDoc.getDouble("targetCalories").intValue() : 2500;
                    int targetCarbs = userDoc.contains("targetCarbs") ? userDoc.getDouble("targetCarbs").intValue() : 224;
                    int targetProtein = userDoc.contains("targetProtein") ? userDoc.getDouble("targetProtein").intValue() : 128;
                    int targetFat = userDoc.contains("targetFat") ? userDoc.getDouble("targetFat").intValue() : 128;

                    // Map kết quả theo ngày để fragment biểu đồ lấy dữ liệu nhanh.
                    Map<String, DailySummaryData> resultMap = new HashMap<>();
                    // Danh sách task truy vấn từng ngày một.
                    List<Task<DocumentSnapshot>> tasks = new ArrayList<>();

                    for (String date : dates) {
                        // Mỗi ngày là một document riêng trong collection daily_logs.
                        tasks.add(db.collection("users").document(userId)
                                .collection("daily_logs").document(date).get());
                    }

                    // Chờ toàn bộ truy vấn hoàn tất rồi mới ghép kết quả.
                    Tasks.whenAllComplete(tasks).addOnCompleteListener(t -> {
                        for (int i = 0; i < dates.size(); i++) {
                            // Lấy kết quả của từng task tương ứng với ngày hiện tại trong vòng lặp.
                            DocumentSnapshot doc = (DocumentSnapshot) tasks.get(i).getResult();
                            DailySummaryData data = new DailySummaryData();
                            data.targetCalories = targetCal;
                            data.carbsTarget = targetCarbs;
                            data.proteinTarget = targetProtein;
                            data.fatTarget = targetFat;

                            if (doc != null && doc.exists()) {
                                data.totalCaloriesIn = doc.contains("totalCaloriesIn") ? doc.getDouble("totalCaloriesIn").intValue() : 0;
                                data.carbsEaten = doc.contains("totalCarbs") ? doc.getDouble("totalCarbs").intValue() : 0;
                                data.proteinEaten = doc.contains("totalProtein") ? doc.getDouble("totalProtein").intValue() : 0;
                                data.fatEaten = doc.contains("totalFat") ? doc.getDouble("totalFat").intValue() : 0;
                                if (doc.contains("weight")) {
                                    data.weight = doc.getDouble("weight").floatValue();
                                }
                            } else {
                                data.totalCaloriesIn = 0;
                            }
                            // Gán data vào map theo key là ngày để dễ tra cứu.
                            resultMap.put(dates.get(i), data);
                        }
                        // Trả toàn bộ dữ liệu một lần cho UI.
                        callback.onSuccess(resultMap);
                    });
                })
                .addOnFailureListener(callback::onFailure);
    }

    public void fetchLastKnownWeightBefore(String userId, String beforeDate, LastWeightCallback callback) {
        // Tìm bản ghi gần nhất trước ngày được chọn để dùng làm mốc so sánh cân nặng.
        db.collection("users").document(userId)
                .collection("daily_logs")
                .whereLessThan("date", beforeDate)
                .orderBy("date", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(0);
                        if (doc.contains("weight")) {
                            // Nếu có cân nặng thì trả về ngay.
                            callback.onSuccess(doc.getDouble("weight").floatValue());
                            return;
                        }
                    }
                    // Không tìm thấy bản ghi phù hợp thì trả về 0 để phía UI tự xử lý.
                    callback.onSuccess(0f);
                })
                .addOnFailureListener(callback::onFailure);
    }

    public void updateWaterIntake(String userId, String date, int amountToAdd, UpdateCallback callback) {
        // Dùng FieldValue.increment để cộng / trừ nước an toàn khi nhiều thao tác đồng thời.
        Map<String, Object> updates = new HashMap<>();
        updates.put("totalWater", FieldValue.increment(amountToAdd));

        // Merge để chỉ cập nhật trường totalWater, không ghi đè các dữ liệu khác của ngày đó.
        db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(e));
    }

    public void updateWeight(String userId, String date, float weight, UpdateCallback callback) {
        // Lưu cân nặng vào daily log của ngày hiện tại.
        Map<String, Object> updates = new HashMap<>();
        updates.put("weight", weight);
        // Lưu kèm date để dùng cho các truy vấn lịch sử hoặc so sánh theo mốc thời gian.
        updates.put("date", date);

        db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    // Đồng bộ cân nặng mới lên document user gốc để Profile / Dashboard đọc nhanh hơn.
                    db.collection("users").document(userId)
                            .update("weight", weight)
                            .addOnSuccessListener(v -> callback.onSuccess())
                            .addOnFailureListener(e -> callback.onFailure(e));
                })
                .addOnFailureListener(e -> callback.onFailure(e));
    }
}

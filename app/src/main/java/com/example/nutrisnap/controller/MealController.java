package com.example.nutrisnap.controller;

import android.net.Uri;

import com.example.nutrisnap.model.AIOnResultListener;
import com.example.nutrisnap.model.FoodItem;
import com.example.nutrisnap.model.MealCallback;
import com.example.nutrisnap.model.MealRecord;
import com.example.nutrisnap.service.LogMealService;
import com.example.nutrisnap.utils.Config;
import com.google.firebase.firestore.*;
import java.io.File;
import java.util.*;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import org.json.JSONArray;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MealController {
    // Firestore lưu dữ liệu bữa ăn và tổng hợp dinh dưỡng theo ngày.
    private FirebaseFirestore db;
    // Retrofit service dùng để gọi API nhận diện món ăn từ ảnh.
    private LogMealService logMealService;

    public MealController() {
        // Khởi tạo Firestore.
        db = FirebaseFirestore.getInstance();

        // Retrofit wrapper cho API LogMeal.
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(Config.LOGMEAL_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        logMealService = retrofit.create(LogMealService.class);
    }

    public void recognizeMealFromImage(File imageFile, AIOnResultListener listener) {
        // Đóng gói file ảnh thành multipart để gửi lên API.
        RequestBody requestFile = RequestBody.create(MediaType.parse("image/*"), imageFile);
        MultipartBody.Part body = MultipartBody.Part.createFormData("image", imageFile.getName(), requestFile);

        // Bước 1: gọi API phân tích ảnh để lấy kết quả segmentation.
        logMealService.analyzeImage(Config.LOGMEAL_API_TOKEN, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        // Đọc JSON trả về từ API rồi chuyển sang bước lấy thông tin dinh dưỡng chi tiết.
                        String jsonString = response.body().string();
                        fetchDetailedNutritionalInfo(jsonString, listener);
                    } catch (Exception e) {
                        listener.onError("Lỗi xử lý dữ liệu AI: " + e.getMessage());
                    }
                } else {
                    // API trả lỗi thì báo lại cho UI.
                    listener.onError("Không thể nhận diện hình ảnh. Mã lỗi: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                // Lỗi mạng hoặc lỗi kết nối server AI.
                listener.onError("Lỗi kết nối server AI: " + t.getMessage());
            }
        });
    }

    private void fetchDetailedNutritionalInfo(String segmentationJson, AIOnResultListener listener) throws Exception {
        // Giữ lại object phân vùng món ăn để ghép với kết quả dinh dưỡng ở bước sau.
        JSONObject segmentationObj = new JSONObject(segmentationJson);
        
        // LogMeal yêu cầu gửi lại segmentation results để tính toán dinh dưỡng chi tiết.
        RequestBody body = RequestBody.create(
                MediaType.parse("application/json"),
                segmentationJson
        );

        // Bước 2: gọi API dinh dưỡng chi tiết dựa trên kết quả phân tích ảnh.
        logMealService.getNutritionalInfo(Config.LOGMEAL_API_TOKEN, body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                try {
                    if (response.isSuccessful() && response.body() != null) {
                        // Nếu lấy được dinh dưỡng chi tiết thì ghép vào MealRecord hoàn chỉnh.
                        String nutritionJson = response.body().string();
                        MealRecord mealRecord = parseFullMealData(segmentationObj, new JSONObject(nutritionJson));
                        listener.onSuccess(mealRecord);
                    } else {
                        // Nếu API dinh dưỡng thất bại thì vẫn trả về dữ liệu nhận diện cơ bản.
                        listener.onSuccess(parseLogMealJSON(segmentationJson));
                    }
                } catch (Exception e) {
                    listener.onError("Lỗi phân tích dinh dưỡng: " + e.getMessage());
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                // Fallback về parsing cơ bản nếu lỗi mạng ở bước lấy dinh dưỡng.
                try {
                    listener.onSuccess(parseLogMealJSON(segmentationJson));
                } catch (Exception e) {
                    listener.onError("Lỗi AI: " + t.getMessage());
                }
            }
        });
    }

    private MealRecord parseFullMealData(JSONObject segmentationObj, JSONObject nutritionObj) throws Exception {
        // Danh sách món ăn được nhận diện trong bữa.
        List<FoodItem> items = new ArrayList<>();
        JSONArray segmentationResults = segmentationObj.optJSONArray("segmentation_results");
        
        if (segmentationResults != null) {
            for (int i = 0; i < segmentationResults.length(); i++) {
                // Mỗi segment là một vùng ảnh được model nhận diện riêng.
                JSONObject segment = segmentationResults.getJSONObject(i);
                JSONArray recognitionResults = segment.optJSONArray("recognition_results");
                
                if (recognitionResults != null && recognitionResults.length() > 0) {
                    // Lấy kết quả top-1 vì app hiện chỉ dùng món dự đoán cao nhất.
                    JSONObject topResult = recognitionResults.getJSONObject(0);
                    String foodName = topResult.optString("name", "Món ăn lạ");
                    
                    // Lấy thông tin dinh dưỡng đã tính sẵn từ response nutrition.
                    JSONObject nutrition = nutritionObj.optJSONObject("nutritional_info");
                    
                    // Giá trị mặc định dùng khi API không trả đủ thông tin.
                    int calories = 200;
                    double protein = 5, carbs = 25, fat = 5;

                    if (nutrition != null) {
                        calories = nutrition.optInt("calories", calories);
                        JSONObject nutrients = nutrition.optJSONObject("total_nutrients");
                        if (nutrients != null) {
                            // Mỗi macro được đọc một cách an toàn để tránh null.
                            protein = nutrients.optJSONObject("PROCNT") != null ? nutrients.optJSONObject("PROCNT").optDouble("quantity", 5) : 5;
                            carbs = nutrients.optJSONObject("CHOCDF") != null ? nutrients.optJSONObject("CHOCDF").optDouble("quantity", 25) : 25;
                            fat = nutrients.optJSONObject("FAT") != null ? nutrients.optJSONObject("FAT").optDouble("quantity", 5) : 5;
                        }
                    }
                    
                    // Mỗi món được gom vào FoodItem với số lượng mặc định là 1.
                    items.add(new FoodItem(foodName, 1, calories, protein, carbs, fat, ""));
                }
            }
        }
        
        // Trả lại bữa ăn với timestamp hiện tại, còn loại bữa sẽ được gán ở chỗ gọi nếu cần.
        return new MealRecord("Chưa xác định", System.currentTimeMillis(), items);
    }

    public void addMeal(String userId, String date, MealRecord meal, MealCallback callback) {
        // Dùng batch để đảm bảo ghi meal và cập nhật daily summary cùng lúc.
        WriteBatch batch = db.batch();
        DocumentReference mealRef = db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .collection("meals").document();

        // Tạo ID trước rồi mới lưu để document có thể được tham chiếu lại.
        meal.setId(mealRef.getId());
        batch.set(mealRef, meal);
        
        // Cộng số liệu của bữa ăn vào tổng ngày.
        updateDailySummary(batch, userId, date, meal.getFoods(), 1, meal.getMealType());

        batch.commit()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(e));
    }

    public void getMealsByType(String userId, String date, String mealType, OnMealsLoadedListener listener) {
        // Lấy danh sách meal trong một ngày theo loại bữa.
        db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .collection("meals")
                .whereEqualTo("mealType", mealType)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    // Chuyển từng document thành MealRecord để dùng trực tiếp ở UI.
                    List<MealRecord> meals = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        MealRecord meal = doc.toObject(MealRecord.class);
                        if (meal != null) {
                            meal.setId(doc.getId());
                            meals.add(meal);
                        }
                    }
                    listener.onSuccess(meals);
                })
                .addOnFailureListener(e -> listener.onError(e.getMessage()));
    }

    public void deleteMeal(String userId, String date, MealRecord meal, MealCallback callback) {
            // Xóa meal và trừ lại số liệu khỏi summary của ngày.
        WriteBatch batch = db.batch();
        DocumentReference mealRef = db.collection("users").document(userId)
                .collection("daily_logs").document(date)
                .collection("meals").document(meal.getId());

        batch.delete(mealRef);
        
            // Trừ bớt calo và dinh dưỡng trong summary theo chính thực phẩm của bữa đó.
        updateDailySummary(batch, userId, date, meal.getFoods(), -1, meal.getMealType());

        batch.commit()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(e));
    }

    public interface OnMealsLoadedListener {
        void onSuccess(List<MealRecord> meals);
        void onError(String error);
    }

    private void updateDailySummary(WriteBatch batch, String userId, String date, List<FoodItem> foods, int multiplier, String mealType) {
        // multiplier = 1 khi thêm, = -1 khi xóa để cộng / trừ cùng một công thức.
        double cal = 0, pro = 0, carb = 0, fat = 0;
        for (FoodItem f : foods) {
            cal += f.getCalories() * multiplier;
            pro += f.getProtein() * multiplier;
            carb += f.getCarbs() * multiplier;
            fat += f.getFat() * multiplier;
        }

        // daily_logs/{date} giữ tổng hợp trong ngày.
        DocumentReference dailyLogRef = db.collection("users").document(userId)
                .collection("daily_logs").document(date);

        // Chỉ cập nhật các field tổng cộng; các field khác của document sẽ giữ nguyên nhờ merge.
        Map<String, Object> update = new HashMap<>();
        update.put("totalCaloriesIn", FieldValue.increment(cal));
        update.put("totalProtein", FieldValue.increment(pro));
        update.put("totalCarbs", FieldValue.increment(carb));
        update.put("totalFat", FieldValue.increment(fat));

        // Mỗi loại bữa sẽ cộng vào một cột riêng để dashboard có thể vẽ biểu đồ theo bữa.
        String mealKcalField = "";
        switch (mealType) {
            case "Sáng": mealKcalField = "breakfastKcal"; break;
            case "Trưa": mealKcalField = "lunchKcal"; break;
            case "Tối": mealKcalField = "dinnerKcal"; break;
            case "Snacks": mealKcalField = "snackKcal"; break;
        }
        if (!mealKcalField.isEmpty()) {
            update.put(mealKcalField, FieldValue.increment(cal));
        }

        // Thêm thao tác merge vào batch thay vì ghi đè toàn bộ daily log.
        batch.set(dailyLogRef, update, SetOptions.merge());
    }

    private MealRecord parseLogMealJSON(String json) throws Exception {
        // Parser fallback khi API nutrition chi tiết không dùng được.
        JSONObject obj = new JSONObject(json);
        List<FoodItem> items = new ArrayList<>();
        JSONArray segmentationResults = obj.optJSONArray("segmentation_results");
        if (segmentationResults != null) {
            for (int i = 0; i < segmentationResults.length(); i++) {
                JSONObject segment = segmentationResults.getJSONObject(i);
                JSONArray recognitionResults = segment.optJSONArray("recognition_results");
                if (recognitionResults != null && recognitionResults.length() > 0) {
                    // Fallback chỉ giữ tên món, chưa tính macro chi tiết.
                    items.add(new FoodItem(recognitionResults.getJSONObject(0).optString("name", "Unknown"), 1, 0, 0, 0, 0, ""));
                }
            }
        }
        return new MealRecord("Chưa xác định", System.currentTimeMillis(), items);
    }
}

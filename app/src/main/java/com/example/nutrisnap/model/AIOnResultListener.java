package com.example.nutrisnap.model;

// Callback trả về kết quả nhận diện món ăn từ ảnh.
public interface AIOnResultListener {
    void onSuccess(MealRecord recognizedMeal);
    void onError(String message);
}

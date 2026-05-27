package com.example.nutrisnap.model;

// Callback dùng cho thao tác thêm/xóa meal trên Firestore.
public interface MealCallback {
    void onSuccess();
    void onFailure(Exception e);
}

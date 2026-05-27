package com.example.nutrisnap.model;

// Callback dùng cho các truy vấn dữ liệu tổng hợp theo ngày.
public interface DailyDataCallback {
    void onSuccess(DailySummaryData data);
    void onFailure(Exception e);
}

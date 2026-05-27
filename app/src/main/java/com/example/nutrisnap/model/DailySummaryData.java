package com.example.nutrisnap.model;

// DTO gom toàn bộ số liệu để hiển thị ở màn home và các biểu đồ tiến độ.
public class DailySummaryData {
    // Calo còn lại trong ngày sau khi trừ phần đã ăn.
    public int kcalLeft;
    public int totalCaloriesIn;
    public int targetCalories;

    // Macro đã ăn và mục tiêu tương ứng.
    public int carbsEaten;
    public int carbsTarget;

    public int proteinEaten;
    public int proteinTarget;

    public int fatEaten;
    public int fatTarget;

    // Nước uống trong ngày.
    public int waterDrank;
    public int waterTarget;

    // Cân nặng theo dõi trong ngày.
    public float weight;

    // Calo tách theo từng bữa để hiển thị progress riêng.
    public int breakfastKcal;
    public int lunchKcal;
    public int dinnerKcal;
    public int snackKcal;

    // Mục tiêu calo theo bữa nếu có lưu riêng trong database.
    public int breakfastTarget;
    public int lunchTarget;
    public int dinnerTarget;
    public int snackTarget;

    public DailySummaryData() {}
}

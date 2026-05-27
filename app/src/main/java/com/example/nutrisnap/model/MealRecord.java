package com.example.nutrisnap.model;

import java.util.List;

// Một bản ghi meal đại diện cho một bữa ăn đã ghi lại tại một thời điểm cụ thể.
public class MealRecord {
    private String id;
    private String mealType; // Ví dụ: "Sáng", "Trưa", "Tối", "Bữa phụ"
    private long timeLogged; // Thời điểm ghi nhận, lưu dạng epoch millis.
    private List<FoodItem> foods; // Danh sách món ăn thuộc bữa này.

    // Constructor rỗng để Firestore deserialize document.
    public MealRecord() {}

    public MealRecord(String mealType, long timeLogged, List<FoodItem> foods) {
        this.mealType = mealType;
        this.timeLogged = timeLogged;
        this.foods = foods;
    }

    // Getter/setter phục vụ map dữ liệu từ database và truyền qua navigation.
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMealType() { return mealType; }
    public void setMealType(String mealType) { this.mealType = mealType; }

    public long getTimeLogged() { return timeLogged; }
    public void setTimeLogged(long timeLogged) { this.timeLogged = timeLogged; }

    public List<FoodItem> getFoods() { return foods; }
    public void setFoods(List<FoodItem> foods) { this.foods = foods; }
}

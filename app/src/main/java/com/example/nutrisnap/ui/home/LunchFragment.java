package com.example.nutrisnap.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.nutrisnap.R;

public class LunchFragment extends BaseMealFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Fragment trưa cũng dùng chung base logic, khác nhau chủ yếu ở layout và nhãn bữa.
        View view = inflater.inflate(R.layout.fragment_lunch_detail, container, false);
        setupBaseViews(view);
        return view;
    }

    @Override
    protected String getMealType() {
        // Loại bữa này được gửi xuống controller khi lưu dữ liệu.
        return "Trưa";
    }
}

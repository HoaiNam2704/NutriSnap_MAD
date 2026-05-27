package com.example.nutrisnap.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.nutrisnap.R;

public class DinnerFragment extends BaseMealFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Fragment tối chỉ thay layout và tên bữa, mọi tương tác đều dùng base class.
        View view = inflater.inflate(R.layout.fragment_dinner_detail, container, false);
        setupBaseViews(view);
        return view;
    }

    @Override
    protected String getMealType() {
        // Giá trị này được ghi vào MealRecord để phân nhóm dữ liệu.
        return "Tối";
    }
}

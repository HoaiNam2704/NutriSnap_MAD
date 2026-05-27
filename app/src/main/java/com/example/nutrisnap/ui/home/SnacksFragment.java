package com.example.nutrisnap.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.nutrisnap.R;

public class SnacksFragment extends BaseMealFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Màn bữa phụ dùng cùng luồng thêm món, xóa món và nhận diện ảnh như các bữa chính.
        View view = inflater.inflate(R.layout.fragment_snacks_detail, container, false);
        setupBaseViews(view);
        return view;
    }

    @Override
    protected String getMealType() {
        // Nhãn bữa phụ được lưu để màn home có thể tính tổng calo theo từng nhóm.
        return "Bữa phụ";
    }
}

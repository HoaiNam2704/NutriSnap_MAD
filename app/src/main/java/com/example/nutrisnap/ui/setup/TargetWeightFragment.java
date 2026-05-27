package com.example.nutrisnap.ui.setup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.nutrisnap.R;

public class TargetWeightFragment extends Fragment implements SetupProfileActivity.SetupDataInterface {

    // Nút chọn đơn vị cân nặng mục tiêu.
    private TextView tvUnitKg, tvUnitLb;
    // Ô nhập cân nặng mục tiêu.
    private EditText etWeight;
    // Mặc định dùng kg.
    private boolean isKgSelected = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout mục tiêu cân nặng.
        View view = inflater.inflate(R.layout.fragment_target_weight, container, false);

        // Ánh xạ view.
        tvUnitKg = view.findViewById(R.id.tv_target_unit_kg);
        tvUnitLb = view.findViewById(R.id.tv_target_unit_lb);
        etWeight = view.findViewById(R.id.et_setup_target_weight);

        // Chạm vào nút nào thì chuyển sang đơn vị đó.
        tvUnitKg.setOnClickListener(v -> selectUnit(true));
        tvUnitLb.setOnClickListener(v -> selectUnit(false));

        // Khởi tạo giao diện với kg.
        selectUnit(true);
        return view;
    }

    private void selectUnit(boolean isKg) {
        // Lưu trạng thái đơn vị đang chọn.
        isKgSelected = isKg;
        if (isKg) {
            // Làm nổi bật kg.
            tvUnitKg.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitKg.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitLb.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitLb.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etWeight.setHint("65");
        } else {
            // Làm nổi bật lb.
            tvUnitLb.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitLb.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitKg.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitKg.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etWeight.setHint("143");
        }
    }

    @Override
    public void saveData() {
        // Lưu khi người dùng đã nhập giá trị.
        String weightStr = etWeight.getText().toString();
        if (!weightStr.isEmpty()) {
            try {
                // Cho phép nhập số thập phân.
                double weight = Double.parseDouble(weightStr);
                if (!isKgSelected) {
                    // Chuẩn hóa về kg trước khi lưu.
                    weight = weight * 0.453592;
                }
                // Ghi targetWeight vào hồ sơ.
                ((SetupProfileActivity) requireActivity()).updateUserField("targetWeight", weight);
            } catch (NumberFormatException e) {
                // Nhập sai định dạng thì bỏ qua.
            }
        }
    }
}

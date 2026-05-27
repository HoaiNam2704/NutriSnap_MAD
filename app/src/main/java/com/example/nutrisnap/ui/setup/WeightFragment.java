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

public class WeightFragment extends Fragment implements SetupProfileActivity.SetupDataInterface {

    // Hai nút đổi đơn vị cân nặng.
    private TextView tvUnitKg, tvUnitLb;
    // Ô nhập cân nặng hiện tại.
    private EditText etWeight;
    // Mặc định lưu theo kg.
    private boolean isKgSelected = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout cân nặng.
        View view = inflater.inflate(R.layout.fragment_weight, container, false);

        // Ánh xạ các view cần dùng.
        tvUnitKg = view.findViewById(R.id.tv_unit_kg);
        tvUnitLb = view.findViewById(R.id.tv_unit_lb);
        etWeight = view.findViewById(R.id.et_setup_weight);

        // Cho phép đổi đơn vị bằng cách chạm vào nút.
        tvUnitKg.setOnClickListener(v -> selectUnit(true));
        tvUnitLb.setOnClickListener(v -> selectUnit(false));

        // Thiết lập mặc định là kg khi mở màn hình.
        selectUnit(true);

        return view;
    }

    private void selectUnit(boolean isKg) {
        // Ghi nhận đơn vị hiện tại.
        isKgSelected = isKg;
        if (isKg) {
            // Highlight kg và làm mờ lb.
            tvUnitKg.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitKg.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitLb.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitLb.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etWeight.setHint("70");
        } else {
            // Highlight lb và làm mờ kg.
            tvUnitLb.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitLb.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitKg.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitKg.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etWeight.setHint("154");
        }
    }

    @Override
    public void saveData() {
        // Chỉ lưu khi người dùng nhập giá trị.
        if (etWeight != null) {
            String weightStr = etWeight.getText().toString().trim();
            if (!weightStr.isEmpty()) {
                try {
                    // Chuyển sang số thực để hỗ trợ cả kg lẫn lb.
                    double weight = Double.parseDouble(weightStr);
                    if (!isKgSelected) {
                        // Chuẩn hóa từ pounds sang kilogram trước khi lưu.
                        weight = weight * 0.453592;
                    }
                    // Ghi cân nặng hiện tại vào hồ sơ.
                    ((SetupProfileActivity) requireActivity()).updateUserField("weight", weight);
                } catch (NumberFormatException e) {
                    // Nếu nhập sai định dạng thì bỏ qua.
                }
            }
        }
    }
}
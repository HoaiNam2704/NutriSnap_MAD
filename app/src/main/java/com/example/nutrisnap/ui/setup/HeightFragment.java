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

public class HeightFragment extends Fragment implements SetupProfileActivity.SetupDataInterface {

    // Hai nút chọn đơn vị chiều cao.
    private TextView tvUnitCm, tvUnitFt;
    // Ô nhập chiều cao.
    private EditText etHeight;
    // Mặc định dùng centimet.
    private boolean isCmSelected = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout nhập chiều cao.
        View view = inflater.inflate(R.layout.fragment_height, container, false);

        // Ánh xạ view.
        tvUnitCm = view.findViewById(R.id.tv_unit_cm);
        tvUnitFt = view.findViewById(R.id.tv_unit_ft);
        etHeight = view.findViewById(R.id.et_setup_height);

        // Người dùng có thể đổi giữa cm và feet.
        tvUnitCm.setOnClickListener(v -> selectUnit(true));
        tvUnitFt.setOnClickListener(v -> selectUnit(false));

        // Khởi tạo giao diện ở đơn vị cm.
        selectUnit(true);
        return view;
    }

    private void selectUnit(boolean isCm) {
        // Lưu trạng thái đơn vị đang được chọn.
        isCmSelected = isCm;
        if (isCm) {
            // Khi chọn cm thì nút cm được highlight còn feet bị làm mờ.
            tvUnitCm.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitCm.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitFt.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitFt.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etHeight.setHint("170");
        } else {
            // Khi chọn feet thì đảo lại trạng thái UI.
            tvUnitFt.setBackgroundResource(R.drawable.bg_button_green);
            tvUnitFt.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            tvUnitCm.setBackgroundResource(R.drawable.bg_unit_toggle);
            tvUnitCm.setTextColor(ContextCompat.getColor(requireContext(), R.color.black));
            etHeight.setHint("5.6");
        }
    }

    @Override
    public void saveData() {
        // Đọc dữ liệu người dùng đã nhập.
        String heightStr = etHeight.getText().toString();
        if (!heightStr.isEmpty()) {
            try {
                // Chuyển sang số thực để hỗ trợ feet dạng 5.6.
                double height = Double.parseDouble(heightStr);
                // Nếu là feet thì đổi sang cm để lưu thống nhất trong database.
                if (!isCmSelected) {
                    height = height * 30.48;
                }
                // Ghi chiều cao đã chuẩn hóa vào profile user.
                ((SetupProfileActivity) requireActivity()).updateUserField("height", height);
            } catch (NumberFormatException e) {
                // Nếu người dùng nhập sai định dạng thì bỏ qua.
            }
        }
    }
}

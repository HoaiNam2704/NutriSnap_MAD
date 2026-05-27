package com.example.nutrisnap.ui.setup;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.nutrisnap.R;

public class GenderFragment extends Fragment {

    // Hai vùng chọn giới tính nam và nữ.
    private LinearLayout layoutMale, layoutFemale;
    // Biểu tượng hiển thị trạng thái được chọn.
    private ImageView imgMale, imgFemale;
    // Nhãn text của từng lựa chọn.
    private TextView tvMale, tvFemale;
    // Mặc định chọn nam để có một trạng thái ban đầu rõ ràng.
    private boolean isMaleSelected = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout chọn giới tính.
        View view = inflater.inflate(R.layout.fragment_gender, container, false);

        // Ánh xạ toàn bộ view cần dùng.
        layoutMale = view.findViewById(R.id.layout_male);
        layoutFemale = view.findViewById(R.id.layout_female);
        imgMale = view.findViewById(R.id.img_male);
        imgFemale = view.findViewById(R.id.img_female);
        tvMale = view.findViewById(R.id.tv_male);
        tvFemale = view.findViewById(R.id.tv_female);

        // Chạm vào từng vùng để đổi lựa chọn.
        layoutMale.setOnClickListener(v -> selectGender(true));
        layoutFemale.setOnClickListener(v -> selectGender(false));

        // Thiết lập lựa chọn mặc định ngay khi mở màn hình.
        selectGender(true);

        return view;
    }

    private void selectGender(boolean isMale) {
        // Lưu trạng thái hiện tại để fragment khác có thể đọc nếu cần.
        isMaleSelected = isMale;
        if (isMale) {
            // Khi chọn nam thì tô nổi bật phần nam và làm mờ phần nữ.
            imgMale.setBackgroundResource(R.drawable.bg_circle_green);
            tvMale.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_green));
            tvMale.setTypeface(null, android.graphics.Typeface.BOLD);

            imgFemale.setBackgroundResource(R.drawable.bg_circle_gray);
            tvFemale.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvFemale.setTypeface(null, android.graphics.Typeface.NORMAL);
        } else {
            // Khi chọn nữ thì đảo ngược highlight giữa hai lựa chọn.
            imgFemale.setBackgroundResource(R.drawable.bg_circle_green);
            tvFemale.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_green));
            tvFemale.setTypeface(null, android.graphics.Typeface.BOLD);

            imgMale.setBackgroundResource(R.drawable.bg_circle_gray);
            tvMale.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvMale.setTypeface(null, android.graphics.Typeface.NORMAL);
        }
    }

    // Getter này hữu ích nếu Activity cha cần đọc lựa chọn giới tính.
    public boolean isMaleSelected() {
        return isMaleSelected;
    }
}
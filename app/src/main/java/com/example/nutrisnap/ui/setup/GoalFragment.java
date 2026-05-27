package com.example.nutrisnap.ui.setup;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import com.example.nutrisnap.MainActivity;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GoalFragment extends Fragment implements SetupProfileActivity.SetupDataInterface {

    // Danh sách các lựa chọn mục tiêu.
    private List<LinearLayout> options = new ArrayList<>();
    // Dấu tick hiển thị ở mục đang chọn.
    private List<View> checks = new ArrayList<>();
    // Chỉ số option đang được chọn.
    private int selectedIndex = -1;
    
    // Firestore và Auth dùng để lấy hồ sơ user hiện tại và lưu mục tiêu.
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout chọn mục tiêu.
        View view = inflater.inflate(R.layout.fragment_goal, container, false);

        // Khởi tạo backend.
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Gắn các lựa chọn mục tiêu vào list để xử lý lặp.
        options.add(view.findViewById(R.id.btn_lose_weight));
        options.add(view.findViewById(R.id.btn_gain_muscle));
        options.add(view.findViewById(R.id.btn_improve_health));
        options.add(view.findViewById(R.id.btn_clear_skin));

        // Các icon tick tương ứng từng lựa chọn.
        checks.add(view.findViewById(R.id.iv_check_lose_weight));
        checks.add(view.findViewById(R.id.iv_check_gain_muscle));
        checks.add(view.findViewById(R.id.iv_check_improve_health));
        checks.add(view.findViewById(R.id.iv_check_clear_skin));

        // Mỗi option khi nhấn sẽ đổi trạng thái sang đang được chọn.
        for (int i = 0; i < options.size(); i++) {
            final int index = i;
            options.get(i).setOnClickListener(v -> selectGoal(index));
        }

        // Nút continue chỉ cho đi tiếp khi người dùng đã chọn mục tiêu.
        AppCompatButton btnContinue = view.findViewById(R.id.btn_continue);
        btnContinue.setOnClickListener(v -> {
            if (selectedIndex != -1) {
                // Tính toán target và lưu vào Firestore.
                calculateAndSaveTargets();
            } else {
                Toast.makeText(getContext(), "Please select a goal first", Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    private void selectGoal(int index) {
        // Nếu đã chọn trước đó thì bỏ highlight cũ.
        if (selectedIndex != -1) {
            options.get(selectedIndex).setBackgroundResource(R.drawable.bg_goal_item_normal);
            checks.get(selectedIndex).setVisibility(View.GONE);
        }
        // Đánh dấu mục mới được chọn.
        selectedIndex = index;
        options.get(index).setBackgroundResource(R.drawable.bg_goal_item_selected);
        checks.get(index).setVisibility(View.VISIBLE);
    }

    private void calculateAndSaveTargets() {
        // UID là khóa để đọc / ghi dữ liệu user hiện tại.
        String uid = mAuth.getUid();
        if (uid == null) return;

        // Đọc toàn bộ profile để tính chỉ số dinh dưỡng.
        db.collection("users").document(uid).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Lấy cân nặng hiện tại, hỗ trợ cả kiểu số và kiểu chuỗi để tránh crash dữ liệu cũ.
                    Double currentWeight = documentSnapshot.getDouble("weight");
                    if (currentWeight == null) {
                        String wStr = documentSnapshot.getString("weight");
                        currentWeight = (wStr != null) ? Double.parseDouble(wStr) : 60.0;
                    }

                    // Lấy chiều cao, có fallback nếu chưa được lưu đúng kiểu.
                    Double currentHeight = documentSnapshot.getDouble("height");
                    if (currentHeight == null) {
                        String hStr = documentSnapshot.getString("height");
                        currentHeight = (hStr != null) ? Double.parseDouble(hStr) : 165.0;
                    }

                    // Lấy tuổi với giá trị mặc định nếu chưa có.
                    Long ageLong = documentSnapshot.getLong("age");
                    int age = (ageLong != null) ? ageLong.intValue() : 25;

                    // Mục tiêu cân nặng có thể chính là cân nặng hiện tại nếu user không nhập riêng.
                    Double targetWeight = documentSnapshot.getDouble("targetWeight");
                    if (targetWeight == null) targetWeight = currentWeight;

                    // BMR là mức năng lượng cơ bản cơ thể tiêu thụ khi nghỉ ngơi.
                    double bmr = (10 * currentWeight) + (6.25 * currentHeight) - (5 * age) - 161;

                    // TDEE là BMR nhân với hệ số hoạt động.
                    double tdee = bmr * 1.375;

                    // Mục tiêu calo được đặt thấp hơn TDEE để hỗ trợ giảm cân / kiểm soát cân nặng.
                    double targetCalories = tdee * 0.8;

                    // Không cho phép mục tiêu calo quá thấp.
                    if (targetCalories < 1200) {
                        targetCalories = 1200;
                    }

                    // Từ mục tiêu cân nặng và calo, suy ra macro hằng ngày.
                    double targetProtein = 1.8 * targetWeight;
                    double targetCarbs = (0.45 * targetCalories) / 4;
                    double targetFat = (0.25 * targetCalories) / 9;

                    // Gom toàn bộ target vào map để ghi Firestore một lần.
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("targetCalories", targetCalories);
                    updates.put("targetProtein", targetProtein);
                    updates.put("targetCarbs", targetCarbs);
                    updates.put("targetFat", targetFat);
                    
                    // Lưu tên mục tiêu để profile và report dễ hiển thị.
                    String goalText = "";
                    switch(selectedIndex) {
                        case 0: goalText = "Lose weight"; break;
                        case 1: goalText = "Gain muscle"; break;
                        case 2: goalText = "Improve health"; break;
                        case 3: goalText = "Clear skin"; break;
                    }
                    updates.put("goal", goalText);

                    // Ghi dữ liệu mục tiêu vào hồ sơ user.
                    db.collection("users").document(uid).set(updates, SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            // Sau khi lưu xong thì vào thẳng màn hình chính.
                            Intent intent = new Intent(getActivity(), MainActivity.class);
                            startActivity(intent);
                            if (getActivity() != null) getActivity().finish();
                        });
                }
            });
    }

    @Override
    public void saveData() {
        // Dữ liệu được lưu ở calculateAndSaveTargets() khi người dùng bấm Continue.
    }
}

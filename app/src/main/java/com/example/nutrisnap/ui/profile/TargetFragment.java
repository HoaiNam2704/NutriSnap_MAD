package com.example.nutrisnap.ui.profile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TargetFragment extends Fragment {

    // Danh sách các lựa chọn mục tiêu sức khỏe.
    private final List<LinearLayout> options = new ArrayList<>();
    // Các dấu tick tương ứng để highlight lựa chọn.
    private final List<View> checks = new ArrayList<>();
    // Các giá trị mục tiêu lưu vào Firestore.
    private final String[] goalKeys = {"Lose Weight", "Gain Muscle", "Improve Health", "Clear Skin"};
    // Vị trí lựa chọn hiện tại, -1 nghĩa là chưa chọn.
    private int selectedIndex = -1;
    // Ô nhập cân nặng mục tiêu.
    private EditText edtTargetWeight;
    // Firestore lưu hồ sơ người dùng.
    private FirebaseFirestore db;
    // UID của user hiện tại.
    private String userId;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Khởi tạo Firestore và lấy user hiện tại.
        db = FirebaseFirestore.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            userId = user.getUid();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout chỉnh mục tiêu.
        View view = inflater.inflate(R.layout.fragment_target, container, false);

        // Ánh xạ các control chính.
        ImageView btnBack = view.findViewById(R.id.btn_back_target);
        edtTargetWeight = view.findViewById(R.id.edt_target_weight);
        AppCompatButton btnSave = view.findViewById(R.id.btn_save_target);

        // Quay về màn trước.
        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        // Làm sạch list trước khi add lại để tránh duplicate nếu view được tạo lại.
        options.clear();
        checks.clear();

        // Gắn 4 lựa chọn mục tiêu.
        options.add(view.findViewById(R.id.btn_target_lose_weight));
        options.add(view.findViewById(R.id.btn_target_gain_muscle));
        options.add(view.findViewById(R.id.btn_target_improve_health));
        options.add(view.findViewById(R.id.btn_target_clear_skin));

        // Gắn 4 dấu tick đi kèm.
        checks.add(view.findViewById(R.id.iv_check_target_lose_weight));
        checks.add(view.findViewById(R.id.iv_check_target_gain_muscle));
        checks.add(view.findViewById(R.id.iv_check_target_improve_health));
        checks.add(view.findViewById(R.id.iv_check_target_clear_skin));

        // Nhấn vào lựa chọn nào thì set mục tiêu đó.
        for (int i = 0; i < options.size(); i++) {
            final int index = i;
            options.get(i).setOnClickListener(v -> selectGoal(index));
        }

        // Nút lưu target.
        btnSave.setOnClickListener(v -> saveTarget());

        // Load dữ liệu hiện có lên form.
        loadCurrentTarget();

        return view;
    }

    private void loadCurrentTarget() {
        // Không có user thì không thể load dữ liệu.
        if (userId == null) return;

        // Đọc profile để đổ targetWeight và goal cũ lên form.
        db.collection("users").document(userId).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // targetWeight có thể được lưu ở nhiều kiểu dữ liệu khác nhau nên đọc linh hoạt.
                    Object targetWeightObj = documentSnapshot.get("targetWeight");
                    String targetWeight = (targetWeightObj != null) ? String.valueOf(targetWeightObj) : "";
                    
                    // Mục tiêu hiện tại của user.
                    String goal = documentSnapshot.getString("goal");
                    
                    if (!targetWeight.isEmpty()) {
                        edtTargetWeight.setText(targetWeight);
                    }
                    
                    if (goal != null) {
                        // Đồng bộ lại trạng thái UI theo mục tiêu đã lưu.
                        for (int i = 0; i < goalKeys.length; i++) {
                            if (goal.equals(goalKeys[i])) {
                                selectGoal(i);
                                break;
                            }
                        }
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    // Tạm thời báo lỗi bằng toast chung nếu không load được dữ liệu.
                    Toast.makeText(getContext(), getString(R.string.help), Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void saveTarget() {
        // Không có user thì không lưu được.
        if (userId == null) return;

        // Đọc giá trị mục tiêu cân nặng.
        String weight = edtTargetWeight.getText().toString().trim();
        if (weight.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.enter_target_weight), Toast.LENGTH_SHORT).show();
            return;
        }
        // Bắt buộc người dùng phải chọn một goal.
        if (selectedIndex == -1) {
            Toast.makeText(getContext(), getString(R.string.select_goal), Toast.LENGTH_SHORT).show();
            return;
        }

        // Gom dữ liệu cần cập nhật vào một map.
        Map<String, Object> updates = new HashMap<>();
        updates.put("targetWeight", weight);
        updates.put("goal", goalKeys[selectedIndex]);

        // Cập nhật trực tiếp vào document user.
        db.collection("users").document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                if (isAdded()) {
                    // Sau khi lưu xong thì quay lại màn trước.
                    Toast.makeText(getContext(), getString(R.string.target_updated), Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).popBackStack();
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    // Log để debug khi update thất bại.
                    Log.e("NutriSnap_Error", "Update target failed: " + e.getMessage());
                    Toast.makeText(getContext(), "Error", Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void selectGoal(int index) {
        // Bỏ highlight cũ nếu đã chọn trước đó.
        if (selectedIndex != -1 && selectedIndex < options.size()) {
            options.get(selectedIndex).setBackgroundResource(R.drawable.bg_goal_item_normal);
            checks.get(selectedIndex).setVisibility(View.GONE);
        }

        // Đánh dấu lựa chọn mới.
        selectedIndex = index;
        if (index >= 0 && index < options.size()) {
            options.get(index).setBackgroundResource(R.drawable.bg_goal_item_selected);
            checks.get(index).setVisibility(View.VISIBLE);
        }
    }
}

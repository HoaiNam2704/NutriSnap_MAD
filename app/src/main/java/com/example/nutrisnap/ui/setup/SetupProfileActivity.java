package com.example.nutrisnap.ui.setup;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.example.nutrisnap.MainActivity;
import com.example.nutrisnap.R;
import com.example.nutrisnap.utils.LocaleHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class SetupProfileActivity extends AppCompatActivity {

    // Thanh tiến trình thể hiện user đang ở bước nào trong onboarding.
    private ProgressBar progressBar;
    // Nút tiếp tục để đi sang bước tiếp theo sau khi lưu dữ liệu.
    private AppCompatButton btnContinue;
    // Chỉ số bước hiện tại của luồng setup.
    private int currentStep = 1;
    // Tổng số bước trong quy trình thiết lập hồ sơ.
    private final int TOTAL_STEPS = 7;
    
    // Firestore lưu dữ liệu hồ sơ của user.
    private FirebaseFirestore db;
    // Firebase Auth để lấy UID người dùng đang đăng nhập.
    private FirebaseAuth mAuth;

    @Override
    protected void attachBaseContext(Context newBase) {
        // Đảm bảo ngôn ngữ của màn setup khớp với ngôn ngữ người dùng đã chọn.
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Layout chứa fragment container và thanh tiến trình của luồng setup.
        setContentView(R.layout.activity_setup_profile);

        // Khởi tạo các dịch vụ Firebase.
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Ánh xạ view từ layout.
        progressBar = findViewById(R.id.setup_progress_bar);
        btnContinue = findViewById(R.id.btn_setup_continue);
        ImageButton btnBack = findViewById(R.id.btn_back_setup);

        // Nếu đây là lần mở đầu tiên thì nạp bước 1.
        if (savedInstanceState == null) {
            updateStep(1);
        }

        // Nút tiếp tục sẽ lưu dữ liệu của fragment hiện tại rồi chuyển bước.
        btnContinue.setOnClickListener(v -> handleContinue());

        // Nút quay lại sẽ lùi một bước hoặc thoát nếu đang ở bước đầu.
        btnBack.setOnClickListener(v -> {
            if (currentStep > 1) {
                updateStep(currentStep - 1);
            } else {
                finish();
            }
        });
    }

    private void handleContinue() {
        // Lấy fragment đang hiển thị ở container setup.
        Fragment currentFragment = getSupportFragmentManager().findFragmentById(R.id.setup_fragment_container);
        if (currentFragment instanceof SetupDataInterface) {
            // Nếu fragment có hỗ trợ lưu dữ liệu thì gọi trước khi sang bước kế tiếp.
            ((SetupDataInterface) currentFragment).saveData();
        }

        if (currentStep < TOTAL_STEPS) {
            // Còn bước tiếp theo thì chuyển fragment.
            updateStep(currentStep + 1);
        } else {
            // Hoàn thành toàn bộ onboarding thì đi vào màn hình chính.
            startActivity(new Intent(SetupProfileActivity.this, MainActivity.class));
            finish();
        }
    }

    public void updateUserField(String field, Object value) {
        // Lấy UID hiện tại để ghi đúng hồ sơ của user đang đăng nhập.
        String uid = mAuth.getUid();
        if (uid != null) {
            // Tạo map động để chỉ cập nhật một field duy nhất.
            Map<String, Object> data = new HashMap<>();
            data.put(field, value);
            db.collection("users").document(uid)
                    .set(data, SetOptions.merge())
                    // Chỉ báo lỗi ở đây vì UI đã lưu được phần còn lại của flow.
                    .addOnFailureListener(e -> Toast.makeText(this, "Error saving " + field, Toast.LENGTH_SHORT).show());
        }
    }

    private void updateStep(int step) {
        // Cập nhật bước hiện tại và đồng bộ thanh tiến trình.
        currentStep = step;
        progressBar.setProgress((currentStep * 100) / TOTAL_STEPS);

        // Bước cuối cùng sẽ ẩn nút continue vì chuyển sang MainActivity sau khi save.
        if (currentStep == TOTAL_STEPS) {
            btnContinue.setVisibility(View.GONE);
        } else {
            btnContinue.setVisibility(View.VISIBLE);
        }

        // Chọn fragment tương ứng với từng bước setup.
        Fragment fragment;
        switch (step) {
            case 1: fragment = new InputNameFragment(); break;
            case 2: fragment = new GenderFragment(); break;
            case 3: fragment = new AgeFragment(); break;
            case 4: fragment = new HeightFragment(); break;
            case 5: fragment = new WeightFragment(); break;
            case 6: fragment = new TargetWeightFragment(); break;
            case 7: fragment = new GoalFragment(); break;
            default: fragment = new InputNameFragment();
        }
        // Thay fragment cũ bằng fragment mới trong cùng container.
        loadFragment(fragment);
    }

    private void loadFragment(Fragment fragment) {
        // Dùng transaction để thực hiện chuyển bước mượt hơn với animation.
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left);
        transaction.replace(R.id.setup_fragment_container, fragment);
        transaction.commit();
    }

    // Fragment trong luồng setup cần implement interface này để lưu dữ liệu trước khi chuyển bước.
    public interface SetupDataInterface {
        void saveData();
    }
}

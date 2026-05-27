package com.example.nutrisnap.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    // Theo dõi trạng thái hiển thị của ô mật khẩu và ô xác nhận mật khẩu.
    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    // Firebase Auth tạo tài khoản mới; Firestore lưu thông tin profile bổ sung.
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Gắn layout đăng ký cho màn hình này.
        setContentView(R.layout.activity_register);

        // Khởi tạo hai dịch vụ backend dùng trong luồng đăng ký.
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Lấy các ô nhập liệu và nút thao tác trong giao diện.
        EditText etUsername = findViewById(R.id.et_username);
        EditText etEmail = findViewById(R.id.et_email);
        EditText etPassword = findViewById(R.id.et_password);
        EditText etConfirmPassword = findViewById(R.id.et_confirm_password);
        AppCompatButton btnCreate = findViewById(R.id.btn_create);
        TextView tvReturn = findViewById(R.id.tv_return);

        // Gắn logic ẩn / hiện cho cả hai ô mật khẩu.
        setupPasswordToggles(etPassword, etConfirmPassword);

        btnCreate.setOnClickListener(v -> {
            // Chuẩn hóa dữ liệu nhập vào để tránh lỗi khoảng trắng đầu / cuối.
            String username = etUsername.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String confirmPass = etConfirmPassword.getText().toString().trim();

            // Không cho tạo tài khoản nếu thiếu thông tin bắt buộc.
            if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                return;
            }

            // Bắt buộc mật khẩu xác nhận phải khớp với mật khẩu chính.
            if (!password.equals(confirmPass)) {
                Toast.makeText(this, "Mật khẩu không khớp", Toast.LENGTH_SHORT).show();
                return;
            }

            // Bước chính: tạo user bằng Firebase Auth.
            mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    // Lấy UID do Firebase sinh ra để lưu document Firestore tương ứng.
                    String userId = authResult.getUser().getUid();
                    
                    // Tạo dữ liệu profile ban đầu cho user.
                    Map<String, Object> user = new HashMap<>();
                    user.put("username", username);
                    user.put("email", email);
                    // Dự án hiện lưu mật khẩu vào Firestore để phục vụ luồng khôi phục mật khẩu.
                    user.put("password", password);

                    // Ghi profile user vào collection users.
                    db.collection("users").document(userId).set(user)
                        .addOnSuccessListener(aVoid -> {
                            // Đăng ký thành công thì quay về màn hình chào mừng.
                            Toast.makeText(RegisterActivity.this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(RegisterActivity.this, WelcomeActivity.class));
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            // Log lỗi để dễ debug nếu Firestore ghi thất bại.
                            Log.e("NutriSnap_Error", "Firestore Save Failed: " + e.getMessage());
                        });
                })
                .addOnFailureListener(e -> {
                    // Trả lỗi từ Firebase Auth, ví dụ email đã tồn tại hoặc mật khẩu không hợp lệ.
                    Toast.makeText(RegisterActivity.this, "Lỗi đăng ký: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
        });

        // Quay lại màn trước đó.
        tvReturn.setOnClickListener(v -> finish());
    }

    private void setupPasswordToggles(EditText etPassword, EditText etConfirmPassword) {
        // Chạm vào icon ở ô mật khẩu để đổi chế độ ẩn / hiện.
        etPassword.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getRawX() >= (etPassword.getRight() - etPassword.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width() - 50)) {
                    togglePasswordVisibility(etPassword);
                    return true;
                }
            }
            return false;
        });

        // Chạm vào icon ở ô xác nhận mật khẩu để đổi chế độ ẩn / hiện riêng.
        etConfirmPassword.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getRawX() >= (etConfirmPassword.getRight() - etConfirmPassword.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width() - 50)) {
                    toggleConfirmPasswordVisibility(etConfirmPassword);
                    return true;
                }
            }
            return false;
        });
    }

    private void togglePasswordVisibility(EditText editText) {
        // Đổi giữa mật khẩu dạng dấu chấm và dạng text thường.
        if (isPasswordVisible) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_hidden, 0);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_visible, 0);
        }
        // Đảo trạng thái để lần chạm tiếp theo đi theo nhánh còn lại.
        isPasswordVisible = !isPasswordVisible;
        editText.setSelection(editText.getText().length());
    }

    private void toggleConfirmPasswordVisibility(EditText editText) {
        // Logic giống ô mật khẩu chính nhưng áp dụng cho ô xác nhận.
        if (isConfirmPasswordVisible) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_hidden, 0);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_visible, 0);
        }
        // Đổi trạng thái hiển thị của ô xác nhận mật khẩu.
        isConfirmPasswordVisible = !isConfirmPasswordVisible;
        editText.setSelection(editText.getText().length());
    }
}

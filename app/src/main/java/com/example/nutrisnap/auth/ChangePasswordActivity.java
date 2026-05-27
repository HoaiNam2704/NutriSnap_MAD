package com.example.nutrisnap.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.example.nutrisnap.R;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ChangePasswordActivity extends AppCompatActivity {

    // Trạng thái hiển thị của ba ô mật khẩu.
    private boolean isCurrentPasswordVisible = false;
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    // Email được dùng để tìm user trong Firestore.
    private String email;
    // Firestore giữ bản ghi user và mật khẩu cũ của app.
    private FirebaseFirestore db;
    // Firebase Auth phục vụ xác thực và cập nhật mật khẩu thật.
    private FirebaseAuth mAuth;

    // Các ô nhập mật khẩu được giữ ở cấp lớp để dùng trong nhiều hàm.
    private EditText etCurrentPassword, etNewPassword, etConfirmNewPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Gắn layout đổi mật khẩu.
        setContentView(R.layout.activity_change_password);

        // Khởi tạo dịch vụ dữ liệu.
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        
        // Lấy email truyền từ màn hình trước hoặc từ user hiện tại.
        email = getIntent().getStringExtra("email");
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (email == null && currentUser != null) {
            email = currentUser.getEmail();
        }

        // Ánh xạ các view trên màn hình.
        ImageView btnBack = findViewById(R.id.btn_back_change_password);
        etCurrentPassword = findViewById(R.id.et_current_password);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmNewPassword = findViewById(R.id.et_confirm_new_password);
        AppCompatButton btnSave = findViewById(R.id.btn_save_password);

        // Quay lại trang trước.
        btnBack.setOnClickListener(v -> finish());
        // Gắn logic ẩn / hiện cho cả 3 ô mật khẩu.
        setupPasswordToggles();

        btnSave.setOnClickListener(v -> {
            // Chuẩn hóa giá trị nhập vào.
            String currentPass = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();
            String confirmPass = etConfirmNewPassword.getText().toString().trim();

            // Bắt buộc nhập mật khẩu hiện tại.
            if (currentPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mật khẩu hiện tại", Toast.LENGTH_SHORT).show();
                return;
            }

            // Bắt buộc nhập mật khẩu mới.
            if (newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mật khẩu mới", Toast.LENGTH_SHORT).show();
                return;
            }

            // Hai ô mật khẩu mới phải trùng nhau.
            if (!newPass.equals(confirmPass)) {
                Toast.makeText(this, "Mật khẩu xác nhận không khớp", Toast.LENGTH_SHORT).show();
                return;
            }

            // Mật khẩu mới phải đủ độ dài tối thiểu.
            if (newPass.length() < 6) {
                Toast.makeText(this, "Mật khẩu mới phải từ 6 ký tự", Toast.LENGTH_SHORT).show();
                return;
            }

            // Sau khi kiểm tra xong thì thực hiện re-authenticate và đổi mật khẩu.
            reauthenticateAndChangePassword(currentPass, newPass);
        });
    }

    private void reauthenticateAndChangePassword(String currentPass, String newPass) {
        // Lấy user hiện tại đang đăng nhập.
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            // Không có session hợp lệ thì dừng.
            Toast.makeText(this, "Phiên đăng nhập hết hạn", Toast.LENGTH_SHORT).show();
            return;
        }

        // Tạo credential từ email + mật khẩu hiện tại để xác thực lại.
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPass);

        // Bước 1: xác thực lại bằng mật khẩu cũ trước khi được phép đổi.
        user.reauthenticate(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Bước 2: đổi mật khẩu trên Firebase Auth.
                user.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                    if (updateTask.isSuccessful()) {
                        // Bước 3: đồng bộ mật khẩu mới sang Firestore.
                        updateFirestorePassword(newPass);
                    } else {
                        Toast.makeText(this, "Lỗi cập nhật mật khẩu: " + updateTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                // Mật khẩu hiện tại sai.
                Toast.makeText(this, "Mật khẩu hiện tại không chính xác", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateFirestorePassword(String newPass) {
        // Tìm đúng document user theo email để cập nhật password.
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    // Lấy document đầu tiên vì email là duy nhất trong app.
                    String docId = queryDocumentSnapshots.getDocuments().get(0).getId();
                    db.collection("users").document(docId).update("password", newPass)
                        .addOnSuccessListener(aVoid -> {
                            // Thông báo thành công rồi đóng màn hình.
                            Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        });
                } else {
                    // Nếu Firestore không có bản ghi nhưng Auth đổi thành công thì vẫn báo xong để không chặn người dùng.
                    Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
    }

    private void setupPasswordToggles() {
        // Mỗi ô mật khẩu có icon con mắt riêng để bật / tắt hiển thị.
        etCurrentPassword.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getRawX() >= (etCurrentPassword.getRight() - 100)) {
                isCurrentPasswordVisible = !isCurrentPasswordVisible;
                toggleVisibility(etCurrentPassword, isCurrentPasswordVisible);
                return true;
            }
            return false;
        });

        etNewPassword.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getRawX() >= (etNewPassword.getRight() - 100)) {
                isNewPasswordVisible = !isNewPasswordVisible;
                toggleVisibility(etNewPassword, isNewPasswordVisible);
                return true;
            }
            return false;
        });

        etConfirmNewPassword.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getRawX() >= (etConfirmNewPassword.getRight() - 100)) {
                isConfirmPasswordVisible = !isConfirmPasswordVisible;
                toggleVisibility(etConfirmNewPassword, isConfirmPasswordVisible);
                return true;
            }
            return false;
        });
    }

    private void toggleVisibility(EditText editText, boolean isVisible) {
        // Đổi kiểu input và icon theo trạng thái hiển thị.
        editText.setInputType(isVisible ? InputType.TYPE_CLASS_TEXT : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
        editText.setCompoundDrawablesWithIntrinsicBounds(0, 0, isVisible ? R.drawable.ic_eye_visible : R.drawable.ic_eye_hidden, 0);
        editText.setSelection(editText.getText().length());
    }
}

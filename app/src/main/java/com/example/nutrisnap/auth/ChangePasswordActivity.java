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

    private boolean isCurrentPasswordVisible = false;
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private String email;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private EditText etCurrentPassword, etNewPassword, etConfirmNewPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        
        email = getIntent().getStringExtra("email");
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (email == null && currentUser != null) {
            email = currentUser.getEmail();
        }

        ImageView btnBack = findViewById(R.id.btn_back_change_password);
        etCurrentPassword = findViewById(R.id.et_current_password);
        etNewPassword = findViewById(R.id.et_new_password);
        etConfirmNewPassword = findViewById(R.id.et_confirm_new_password);
        AppCompatButton btnSave = findViewById(R.id.btn_save_password);

        btnBack.setOnClickListener(v -> finish());
        setupPasswordToggles();

        btnSave.setOnClickListener(v -> {
            String currentPass = etCurrentPassword.getText().toString().trim();
            String newPass = etNewPassword.getText().toString().trim();
            String confirmPass = etConfirmNewPassword.getText().toString().trim();

            if (currentPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mật khẩu hiện tại", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập mật khẩu mới", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPass.equals(confirmPass)) {
                Toast.makeText(this, "Mật khẩu xác nhận không khớp", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPass.length() < 6) {
                Toast.makeText(this, "Mật khẩu mới phải từ 6 ký tự", Toast.LENGTH_SHORT).show();
                return;
            }

            reauthenticateAndChangePassword(currentPass, newPass);
        });
    }

    private void reauthenticateAndChangePassword(String currentPass, String newPass) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Phiên đăng nhập hết hạn", Toast.LENGTH_SHORT).show();
            return;
        }

        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPass);

        // Bước 1: Xác thực lại bằng mật khẩu cũ
        user.reauthenticate(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Bước 2: Đổi mật khẩu mới
                user.updatePassword(newPass).addOnCompleteListener(updateTask -> {
                    if (updateTask.isSuccessful()) {
                        // Bước 3: Cập nhật Database (nếu bạn đang lưu pass trong Firestore)
                        updateFirestorePassword(newPass);
                    } else {
                        Toast.makeText(this, "Lỗi cập nhật mật khẩu: " + updateTask.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                Toast.makeText(this, "Mật khẩu hiện tại không chính xác", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateFirestorePassword(String newPass) {
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    String docId = queryDocumentSnapshots.getDocuments().get(0).getId();
                    db.collection("users").document(docId).update("password", newPass)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        });
                } else {
                    // Nếu không tìm thấy user trong Firestore nhưng đổi ở Auth thành công thì vẫn báo xong
                    Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
    }

    private void setupPasswordToggles() {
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
        editText.setInputType(isVisible ? InputType.TYPE_CLASS_TEXT : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
        editText.setCompoundDrawablesWithIntrinsicBounds(0, 0, isVisible ? R.drawable.ic_eye_visible : R.drawable.ic_eye_hidden, 0);
        editText.setSelection(editText.getText().length());
    }
}

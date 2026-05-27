package com.example.nutrisnap.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ResetPasswordActivity extends AppCompatActivity {

    // Email người dùng được truyền từ màn OTP hoặc quên mật khẩu.
    private String email;
    // Firestore dùng để đồng bộ lại mật khẩu mới vào collection users.
    private FirebaseFirestore db;
    // Firebase Auth để đổi mật khẩu thật trên hệ thống xác thực.
    private FirebaseAuth mAuth;
    // Trạng thái hiển thị mật khẩu cho hai ô nhập.
    private boolean isVisible1 = false, isVisible2 = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Dùng chung layout đổi mật khẩu.
        setContentView(R.layout.activity_change_password); // Dùng chung layout với ChangePassword

        // Khởi tạo Firebase và lấy email được truyền sang.
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        email = getIntent().getStringExtra("email");

        // Ánh xạ các control cần dùng.
        ImageView btnBack = findViewById(R.id.btn_back_change_password);
        EditText etNewPass = findViewById(R.id.et_new_password);
        EditText etConfirmPass = findViewById(R.id.et_confirm_new_password);
        AppCompatButton btnSave = findViewById(R.id.btn_save_password);

        // Quay lại màn trước đó nếu người dùng đổi ý.
        btnBack.setOnClickListener(v -> finish());
        // Gắn logic ẩn / hiện cho hai ô mật khẩu mới.
        setupToggles(etNewPass, etConfirmPass);

        btnSave.setOnClickListener(v -> {
            // Lấy mật khẩu mới và xác nhận mới.
            String newPass = etNewPass.getText().toString().trim();
            String confirmPass = etConfirmPass.getText().toString().trim();

            // Mật khẩu mới phải đủ mạnh tối thiểu 6 ký tự.
            if (newPass.length() < 6) {
                Toast.makeText(this, "Mật khẩu phải ít nhất 6 ký tự", Toast.LENGTH_SHORT).show();
                return;
            }
            // Hai ô phải khớp nhau.
            if (!newPass.equals(confirmPass)) {
                Toast.makeText(this, "Mật khẩu không khớp", Toast.LENGTH_SHORT).show();
                return;
            }

            // Chuyển sang luồng đổi mật khẩu thực tế.
            resetPasswordLogic(newPass);
        });
    }

    private void resetPasswordLogic(String newPass) {
        // Luồng quên mật khẩu của dự án đang dựa trên Firestore để lấy password cũ,
        // sau đó đăng nhập lại Firebase Auth rồi mới cho đổi mật khẩu.
        db.collection("users").whereEqualTo("email", email).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (!queryDocumentSnapshots.isEmpty()) {
                    // Lấy mật khẩu cũ và document id của user.
                    String oldPass = queryDocumentSnapshots.getDocuments().get(0).getString("password");
                    String docId = queryDocumentSnapshots.getDocuments().get(0).getId();
                    
                    // Đăng nhập lại để có quyền cập nhật mật khẩu trong Auth.
                    mAuth.signInWithEmailAndPassword(email, oldPass != null ? oldPass : "")
                        .addOnSuccessListener(authResult -> {
                            // Nếu có user hợp lệ thì updatePassword.
                            FirebaseUser user = authResult.getUser();
                            if (user != null) {
                                user.updatePassword(newPass).addOnCompleteListener(task -> {
                                    if (task.isSuccessful()) {
                                        // Sau khi Auth đổi thành công thì đồng bộ lại Firestore.
                                        updateFirestore(docId, newPass);
                                    }
                                });
                            }
                        })
                        // Nếu không xác thực lại được thì báo lỗi cho người dùng.
                        .addOnFailureListener(e -> Toast.makeText(this, "Lỗi xác thực hệ thống", Toast.LENGTH_SHORT).show());
                }
            });
    }

    private void updateFirestore(String docId, String newPass) {
        // Cập nhật password mới vào collection users để app đồng bộ dữ liệu.
        db.collection("users").document(docId).update("password", newPass)
            .addOnSuccessListener(aVoid -> {
                // Đổi mật khẩu thành công thì chuyển sang màn hình thông báo.
                Toast.makeText(this, "Đặt lại mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, NotificationSuccessActivity.class));
                finish();
            });
    }

    private void setupToggles(EditText e1, EditText e2) {
        // Chạm icon ở ô mật khẩu mới để bật / tắt chế độ hiển thị.
        e1.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getRawX() >= (e1.getRight() - 100)) {
                isVisible1 = !isVisible1;
                toggle(e1, isVisible1);
                return true;
            }
            return false;
        });
        // Chạm icon ở ô xác nhận để đồng bộ trải nghiệm.
        e2.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getRawX() >= (e2.getRight() - 100)) {
                isVisible2 = !isVisible2;
                toggle(e2, isVisible2);
                return true;
            }
            return false;
        });
    }

    private void toggle(EditText e, boolean visible) {
        // Thay đổi kiểu nhập và icon theo trạng thái visible.
        e.setInputType(visible ? InputType.TYPE_CLASS_TEXT : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
        e.setCompoundDrawablesWithIntrinsicBounds(0, 0, visible ? R.drawable.ic_eye_visible : R.drawable.ic_eye_hidden, 0);
        e.setSelection(e.getText().length());
    }
}

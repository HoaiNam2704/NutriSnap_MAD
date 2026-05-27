package com.example.nutrisnap.auth;

import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {
    // Firebase Auth dùng để gửi email reset password.
    private FirebaseAuth mAuth;
    // TAG phục vụ log debug.
    private static final String TAG = "ForgotPassword";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Layout nhập email quên mật khẩu.
        setContentView(R.layout.activity_forgot_password);

        // Khởi tạo Firebase Auth và ánh xạ view.
        mAuth = FirebaseAuth.getInstance();
        EditText etEmail = findViewById(R.id.et_email_forgot);
        AppCompatButton btnSendLink = findViewById(R.id.btn_send_otp);

        // Đổi nhãn nút để người dùng hiểu đây là link reset.
        btnSendLink.setText("Send Reset Link");

        btnSendLink.setOnClickListener(v -> {
            // Lấy email từ form và kiểm tra trống.
            String email = etEmail.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show();
                return;
            }

            // Khóa nút trong lúc chờ Firebase gửi email để tránh bấm nhiều lần.
            btnSendLink.setEnabled(false);
            btnSendLink.setText("Sending...");

            // Firebase sẽ gửi link đặt lại mật khẩu vào email đã đăng ký.
            mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    // Trả lại trạng thái nút sau khi request hoàn tất.
                    btnSendLink.setEnabled(true);
                    btnSendLink.setText("Send Reset Link");

                    if (task.isSuccessful()) {
                        // Ghi log và thông báo thành công cho user.
                        Log.d(TAG, "Email sent successfully to: " + email);
                        Toast.makeText(this, "Success! Check your email (and Spam folder) for the reset link.", Toast.LENGTH_LONG).show();
                        // Đợi một chút để user kịp đọc thông báo rồi mới quay lại.
                        btnSendLink.postDelayed(this::finish, 2000);
                    } else {
                        // Tách lỗi để log và hiển thị lại cho người dùng.
                        String error = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                        Log.e(TAG, "Failed to send reset email: " + error);
                        
                        // Nếu email chưa tồn tại thì báo rõ ràng hơn.
                        if (error.contains("no user record")) {
                            Toast.makeText(this, "This email is not registered in our system.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Error: " + error, Toast.LENGTH_LONG).show();
                        }
                    }
                });
        });
    }
}

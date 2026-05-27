package com.example.nutrisnap.auth;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import com.example.nutrisnap.R;

public class NotificationSuccessActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Màn hình thông báo thành công sau khi xong reset mật khẩu hoặc thao tác xác thực.
        setContentView(R.layout.activity_notification_success);

        // Nút đưa người dùng quay lại màn hình đăng nhập.
        AppCompatButton btnSignIn = findViewById(R.id.btn_back_to_signin);
        btnSignIn.setOnClickListener(v -> {
            // Xóa toàn bộ back stack để user không quay lại màn reset mật khẩu bằng nút Back.
            Intent intent = new Intent(NotificationSuccessActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
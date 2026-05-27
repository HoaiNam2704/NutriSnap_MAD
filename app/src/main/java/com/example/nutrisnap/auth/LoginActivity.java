package com.example.nutrisnap.auth;

import android.content.Context;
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
import com.example.nutrisnap.MainActivity;
import com.example.nutrisnap.R;
import com.example.nutrisnap.utils.LocaleHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    // Cờ trạng thái để biết hiện đang hiển thị mật khẩu hay đang ẩn bằng dấu chấm.
    private boolean isPasswordVisible = false;
    // FirebaseAuth dùng để xác thực email + mật khẩu.
    private FirebaseAuth mAuth;
    // Firestore dùng để tra cứu user theo username hoặc email.
    private FirebaseFirestore db;

    @Override
    protected void attachBaseContext(Context newBase) {
        // Áp dụng locale người dùng đã chọn trước khi nạp layout.
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Nếu user đã có session hợp lệ thì không cần đứng ở màn login nữa.
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if(currentUser != null){
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Gắn layout màn hình đăng nhập.
        setContentView(R.layout.activity_login);

        // Khởi tạo hai dịch vụ backend chính của màn hình này.
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Ánh xạ các thành phần giao diện từ XML.
        EditText etUsername = findViewById(R.id.et_username); 
        EditText etPassword = findViewById(R.id.et_password);
        TextView tvGoToSignup = findViewById(R.id.tv_go_to_signup);
        TextView tvForgotPassword = findViewById(R.id.tv_forgot_password);
        AppCompatButton btnLogin = findViewById(R.id.btn_login);

        // Bắt sự kiện chạm vào icon con mắt trong ô mật khẩu.
        etPassword.setOnTouchListener((v, event) -> {
            final int DRAWABLE_RIGHT = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (etPassword.getCompoundDrawables()[DRAWABLE_RIGHT] != null) {
                    // Chỉ xử lý khi người dùng chạm đúng vùng icon bên phải.
                    if (event.getRawX() >= (etPassword.getRight() - etPassword.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width() - 50)) {
                        togglePasswordVisibility(etPassword);
                        return true;
                    }
                }
            }
            return false;
        });

        btnLogin.setOnClickListener(v -> {
            // Lấy dữ liệu từ form và chuẩn hóa bằng trim().
            String usernameInput = etUsername.getText().toString().trim();
            String passwordInput = etPassword.getText().toString().trim();

            // Không cho đăng nhập nếu chưa nhập đủ thông tin.
            if (usernameInput.isEmpty() || passwordInput.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập Username và Mật khẩu", Toast.LENGTH_SHORT).show();
                return;
            }

            // Tìm user theo username trước, sau đó mới fallback sang email.
            db.collection("users")
                .whereEqualTo("username", usernameInput)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        // Nếu không có username khớp thì thử tìm theo email.
                        db.collection("users")
                            .whereEqualTo("email", usernameInput)
                            .get()
                            .addOnSuccessListener(snapshots -> {
                                if (snapshots.isEmpty()) {
                                    // Không có bản ghi nào khớp.
                                    Toast.makeText(this, "Tài khoản không tồn tại", Toast.LENGTH_SHORT).show();
                                } else {
                                    // Lấy document đầu tiên vì username/email phải là duy nhất.
                                    verifyAndLoginFlow(snapshots.getDocuments().get(0), passwordInput);
                                }
                            });
                    } else {
                        // Đã tìm thấy theo username thì xác thực ngay.
                        verifyAndLoginFlow(queryDocumentSnapshots.getDocuments().get(0), passwordInput);
                    }
                })
                // Xử lý lỗi truy vấn Firestore, ví dụ mất mạng hoặc cấu hình sai.
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        // Chuyển sang màn hình đăng ký.
        tvGoToSignup.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
        // Chuyển sang màn hình quên mật khẩu.
        tvForgotPassword.setOnClickListener(v -> startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class)));
    }

    private void verifyAndLoginFlow(com.google.firebase.firestore.DocumentSnapshot document, String passwordInput) {
        // Lấy email và mật khẩu đã lưu để đối chiếu với Firebase Auth.
        String email = document.getString("email");
        String storedPassword = document.getString("password");

        // Bước xác thực chính: Firebase Auth.
        mAuth.signInWithEmailAndPassword(email, passwordInput)
            .addOnSuccessListener(authResult -> {
                // Nếu Auth trả về thành công thì coi như đã đăng nhập xong.
                onLoginSuccess();
            })
            .addOnFailureListener(e -> {
                // Nếu Auth thất bại, kiểm tra xem mật khẩu người dùng nhập có khớp dữ liệu Firestore hay không.
                if (storedPassword != null && storedPassword.equals(passwordInput)) {
                    // Trường hợp này thường là Firestore và Auth chưa đồng bộ mật khẩu.
                    Toast.makeText(this, "Hệ thống đang đồng bộ mật khẩu mới...", Toast.LENGTH_SHORT).show();
                    
                    // Thông báo rõ ràng cho người dùng để đi đúng luồng khôi phục mật khẩu.
                    Toast.makeText(this, "Vui lòng sử dụng mật khẩu cũ để đăng nhập lần cuối hoặc dùng tính năng Quên mật khẩu", Toast.LENGTH_LONG).show();
                } else {
                    // Mật khẩu thực sự sai.
                    Toast.makeText(this, "Mật khẩu không chính xác", Toast.LENGTH_SHORT).show();
                }
            });
    }

    private void onLoginSuccess() {
        // Báo đăng nhập thành công rồi chuyển sang màn hình chính.
        Toast.makeText(LoginActivity.this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish();
    }

    private void togglePasswordVisibility(EditText editText) {
        if (isPasswordVisible) {
            // Đang hiển thị thì quay về trạng thái ẩn.
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_hidden, 0);
        } else {
            // Đang ẩn thì cho phép nhìn rõ ký tự.
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            editText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_password, 0, R.drawable.ic_eye_visible, 0);
        }
        // Đảo trạng thái để icon và kiểu nhập đổi theo lần nhấn tiếp theo.
        isPasswordVisible = !isPasswordVisible;
        // Sau khi đổi kiểu hiển thị, giữ con trỏ ở cuối chuỗi.
        editText.setSelection(editText.getText().length());
    }
}

package com.example.nutrisnap;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.cloudinary.android.MediaManager;
import com.example.nutrisnap.databinding.ActivityMainBinding;
import com.example.nutrisnap.utils.LocaleHelper;
import com.example.nutrisnap.utils.NotificationHelper;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    // Lưu ý: file này hiện đang chứa thêm một lớp LoginActivity lồng bên trong.
    // Đây là cấu trúc bất thường và nên được tách ra thành file riêng sau khi bạn hoàn tất việc đọc / chú thích mã.
    public class LoginActivity extends AppCompatActivity {    // ... Khai báo biến (mAuth, db, isPasswordVisible) ...

        /**
         * onStart() được gọi khi Activity sắp hiển thị ra màn hình.
         * Ở đây ứng dụng kiểm tra session Firebase để tự động bỏ qua màn hình login nếu người dùng đã đăng nhập.
         */
        @Override
        protected void onStart() {
            super.onStart();
            // Lấy user hiện tại từ Firebase Auth; nếu không null nghĩa là đã có phiên đăng nhập hợp lệ.
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser != null) {
                // Đã đăng nhập thì đi thẳng vào màn hình chính và đóng màn hình login hiện tại.
                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                finish();
            }
        }

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            // Gắn layout giao diện đăng nhập cho Activity này.
            setContentView(R.layout.activity_login);

            // ... Ánh xạ View (findViewById) ...

            /**
             * Xử lý sự kiện khi người dùng nhấn nút đăng nhập.
             * Luồng này nhận username/email + mật khẩu, tìm dữ liệu trong Firestore rồi mới xác thực bằng Firebase Auth.
             */
            btnLogin.setOnClickListener(v -> {
                // Lấy dữ liệu người dùng nhập vào và loại bỏ khoảng trắng thừa.
                String usernameInput = etUsername.getText().toString().trim();
                String passwordInput = etPassword.getText().toString().trim();

                // Bước 1: Không cho phép đăng nhập nếu bỏ trống username hoặc mật khẩu.
                if (usernameInput.isEmpty() || passwordInput.isEmpty()) {
                    Toast.makeText(this, "Vui lòng nhập Username và Mật khẩu", Toast.LENGTH_SHORT).show();
                    return;
                }

                /**
                 * Bước 2: Tìm user trong Firestore.
                 * Firebase Auth chỉ xác thực theo email, trong khi UI cho phép nhập username.
                 * Vì vậy app tìm theo username trước, nếu không có thì thử tìm theo email.
                 */
                db.collection("users")
                        .whereEqualTo("username", usernameInput)
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            if (queryDocumentSnapshots.isEmpty()) {
                                /**
                                 * Nếu không thấy username trùng khớp thì thử tra cứu theo email.
                                 */
                                db.collection("users")
                                        .whereEqualTo("email", usernameInput)
                                        .get()
                                        .addOnSuccessListener(snapshots -> {
                                            if (snapshots.isEmpty()) {
                                                // Không có bản ghi nào khớp cả username lẫn email.
                                                Toast.makeText(this, "Tài khoản không tồn tại", Toast.LENGTH_SHORT).show();
                                            } else {
                                                // Tìm thấy theo email -> chuyển sang bước xác thực mật khẩu.
                                                verifyAndLoginFlow(snapshots.getDocuments().get(0), passwordInput);
                                            }
                                        });
                            } else {
                                // Tìm thấy theo username -> tiếp tục xác thực bằng Firebase Auth.
                                verifyAndLoginFlow(queryDocumentSnapshots.getDocuments().get(0), passwordInput);
                            }
                        });
            });

            // ... Chuyển hướng sang Đăng ký / Quên mật khẩu ...
        }

        /**
         * verifyAndLoginFlow() thực hiện bước đăng nhập thật sự bằng Firebase Auth.
         * Firestore ở đây chỉ dùng để tìm email và lấy dữ liệu user tương ứng.
         */
        private void verifyAndLoginFlow(DocumentSnapshot document, String passwordInput) {
            // Lấy email và mật khẩu đã lưu trong Firestore để so sánh khi cần.
            String email = document.getString("email");
            String storedPassword = document.getString("password");

            // Firebase Auth sẽ xác thực cặp email + password.
            mAuth.signInWithEmailAndPassword(email, passwordInput)
                    .addOnSuccessListener(authResult -> {
                        // Nếu Auth xác thực thành công thì chuyển sang màn hình chính.
                        onLoginSuccess();
                    })
                    .addOnFailureListener(e -> {
                        /**
                         * Trường hợp lỗi: mật khẩu nhập vào có thể đúng với dữ liệu Firestore
                         * nhưng chưa đồng bộ với Firebase Auth, thường xảy ra sau các luồng đổi / đặt lại mật khẩu.
                         */
                        if (storedPassword != null && storedPassword.equals(passwordInput)) {
                            Toast.makeText(this, "Vui lòng sử dụng mật khẩu cũ hoặc tính năng Quên mật khẩu để đồng bộ lại.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this, "Mật khẩu không chính xác", Toast.LENGTH_SHORT).show();
                        }
                    });
        }

        /**
         * Chuyển người dùng vào màn hình chính sau khi đăng nhập thành công.
         */
        private void onLoginSuccess() {
            Toast.makeText(LoginActivity.this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
        }

        /**
         * Chuyển đổi chế độ ẩn / hiện mật khẩu khi nhấn biểu tượng con mắt.
         */
        private void togglePasswordVisibility(EditText editText) {
            if (isPasswordVisible) {
                // Nếu đang hiện mật khẩu thì chuyển về kiểu nhập password thông thường.
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            } else {
                // Nếu đang ẩn thì chuyển sang hiển thị plain text để người dùng kiểm tra lại ký tự.
                editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            }
            // Đảo trạng thái hiển thị để lần nhấn sau đi theo nhánh còn lại.
            isPasswordVisible = !isPasswordVisible;
            // Giữ con trỏ ở cuối chuỗi sau khi đổi kiểu hiển thị.
            editText.setSelection(editText.getText().length());
        }
    }

    // ViewBinding cho layout activity_main.
    private ActivityMainBinding binding;
    // Đối tượng điều hướng của Android Navigation Component.
    private NavController navController;
    // Mã yêu cầu quyền POST_NOTIFICATIONS trên Android 13+.
    private static final int NOTIFICATION_PERMISSION_CODE = 101;

    @Override
    protected void attachBaseContext(Context newBase) {
        // Gắn locale đã lưu trước khi Activity được tạo để giao diện theo đúng ngôn ngữ người dùng.
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Khởi tạo ViewBinding và gắn layout chính cho activity.
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Khởi tạo Cloudinary một lần khi app vào màn hình chính.
        initCloudinary();

        // Xin quyền hiển thị thông báo nếu thiết bị yêu cầu.
        requestNotificationPermission();

        // Lấy NavHostFragment từ layout để truy cập NavController.
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);
        if (navHostFragment != null) {
            // Gắn bottom navigation với navigation graph.
            navController = navHostFragment.getNavController();
            NavigationUI.setupWithNavController(binding.navView, navController);
            
            // Ẩn bottom nav ở các màn hình chi tiết để giữ UI sạch hơn.
            navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
                int id = destination.getId();
                if (id == R.id.nav_breakfast || id == R.id.nav_lunch || id == R.id.nav_dinner || 
                    id == R.id.nav_snacks || id == R.id.nav_chatbot) {
                    binding.navView.setVisibility(View.GONE);
                } else {
                    binding.navView.setVisibility(View.VISIBLE);
                }
            });
        }

        // Đặt lịch sẵn các nhắc nhở mặc định cho người dùng.
        setupDefaultReminders();
    }

    private void initCloudinary() {
        try {
            // Cấu hình tối thiểu để SDK Cloudinary hoạt động.
            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", "dadim1ace");
            MediaManager.init(this, config);
            // Ghi log để dễ xác minh quá trình khởi tạo.
            Log.d("CLOUDINARY", "Initialized successfully");
        } catch (IllegalStateException e) {
            // Nếu SDK đã được khởi tạo trước đó thì chỉ cần bỏ qua.
            Log.d("CLOUDINARY", "Already initialized");
        }
    }

    private void requestNotificationPermission() {
        // Quyền thông báo chỉ bắt buộc từ Android 13 (TIRAMISU) trở lên.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Nếu chưa được cấp quyền thì yêu cầu người dùng cho phép.
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_CODE);
            }
        }
    }

    private void setupDefaultReminders() {
        // Các nhắc nhở này giúp người dùng nhớ ghi lại bữa ăn và cân nặng vào giờ cố định.
        NotificationHelper.scheduleNotification(this, "Bữa sáng tới rồi!", "Đừng quên chụp ảnh bữa sáng để theo dõi calo nhé 🥗", 1001, 7, 0);
        NotificationHelper.scheduleNotification(this, "Đã đến giờ ăn trưa", "Một bữa trưa lành mạnh đang chờ bạn ghi lại đó!", 1002, 12, 0);
        NotificationHelper.scheduleNotification(this, "Ghi lại bữa tối thôi", "Kết thúc ngày bằng việc ghi chép bữa tối đầy đủ nào 🌙", 1003, 19, 30);
        NotificationHelper.scheduleNotification(this, "Kiểm tra cân nặng", "Hôm nay bạn cảm thấy thế nào? Hãy cập nhật cân nặng mới nhé ⚖️", 1004, 21, 0);
        NotificationHelper.scheduleNotification(this, "Chào ngày mới!", "Một cơ thể khỏe mạnh bắt đầu từ một bữa ăn lành mạnh. Cố lên! 💪", 1005, 6, 30);
    }

    public void navigateToHome() {
        // Cho phép các màn hình khác điều hướng nhanh về tab Home nếu cần.
        if (navController != null) {
            navController.navigate(R.id.nav_home);
        }
    }
}

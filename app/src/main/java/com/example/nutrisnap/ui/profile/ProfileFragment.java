package com.example.nutrisnap.ui.profile;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.signature.ObjectKey;
import com.example.nutrisnap.R;
import com.example.nutrisnap.auth.ChangePasswordActivity;
import com.example.nutrisnap.auth.LoginActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class ProfileFragment extends Fragment {

    // Firebase Auth và Firestore dùng để đọc dữ liệu hồ sơ người dùng hiện tại.
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    // Listener realtime để tự cập nhật khi dữ liệu profile thay đổi.
    private ListenerRegistration userListener;
    
    // Các view hiển thị thông tin cá nhân.
    private TextView tvName, tvEmail, tvWeight, tvHeight;
    private ImageView imgAvatar;
    // Email người dùng được lưu lại để chuyển sang màn đổi mật khẩu.
    private String userEmail;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout trang profile.
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // Khởi tạo hai dịch vụ backend chính của màn hình này.
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Ánh xạ các thành phần giao diện.
        tvName = view.findViewById(R.id.tv_profile_name);
        tvEmail = view.findViewById(R.id.tv_profile_email);
        tvWeight = view.findViewById(R.id.tv_profile_weight);
        tvHeight = view.findViewById(R.id.tv_profile_height);
        imgAvatar = view.findViewById(R.id.img_avatar);

        CardView cardProfileInfo = view.findViewById(R.id.card_profile_info);
        CardView btnLanguage = view.findViewById(R.id.btn_menu_language);
        CardView btnHelp = view.findViewById(R.id.btn_menu_help);
        CardView btnPassword = view.findViewById(R.id.btn_menu_password);
        CardView btnTarget = view.findViewById(R.id.btn_menu_target);
        CardView btnPlan = view.findViewById(R.id.btn_menu_plan);
        Button btnLogout = view.findViewById(R.id.btn_log_out);

        // Bắt đầu lắng nghe realtime dữ liệu user để UI luôn đồng bộ.
        startUserListener();

        // Các nút menu điều hướng sang các màn cài đặt / chức năng phụ.
        cardProfileInfo.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_edit_profile));
        btnLanguage.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_language));
        btnHelp.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_help));
        btnTarget.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_target));
        btnPlan.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_plan));

        // Chuyển sang màn đổi mật khẩu nếu đã có email hợp lệ.
        btnPassword.setOnClickListener(v -> {
            if (userEmail != null && !userEmail.isEmpty()) {
                Intent intent = new Intent(getActivity(), ChangePasswordActivity.class);
                intent.putExtra("email", userEmail);
                startActivity(intent);
            } else {
                Toast.makeText(getContext(), "Đang tải thông tin người dùng, vui lòng thử lại sau", Toast.LENGTH_SHORT).show();
            }
        });

        // Mở dialog xác nhận đăng xuất.
        btnLogout.setOnClickListener(v -> showLogoutDialog());

        return view;
    }

    private void startUserListener() {
        // UID là khóa để đọc đúng document của user đang đăng nhập.
        String userId = mAuth.getUid();
        if (userId == null) return;

        // Lắng nghe document user để profile tự cập nhật nếu Firestore thay đổi.
        userListener = db.collection("users").document(userId)
            .addSnapshotListener((documentSnapshot, e) -> {
                if (e != null) {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Error loading profile", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }

                if (documentSnapshot != null && documentSnapshot.exists()) {
                    // Đọc các field cơ bản của profile.
                    String name = documentSnapshot.getString("username");
                    String email = documentSnapshot.getString("email");
                    
                    Object weight = documentSnapshot.get("weight");
                    Object height = documentSnapshot.get("height");
                    String avatarUrl = documentSnapshot.getString("avatarUrl");
                    Object lastUpdated = documentSnapshot.get("lastAvatarUpdate");

                    // Lưu email để dùng ở màn đổi mật khẩu.
                    userEmail = email;
                    tvName.setText(name != null ? name : "N/A");
                    tvEmail.setText(email != null ? email : "N/A");
                    
                    // Hiển thị cân nặng / chiều cao, nếu chưa có thì dùng placeholder.
                    String weightVal = (weight != null) ? String.valueOf(weight) : "--";
                    String heightVal = (height != null) ? String.valueOf(height) : "--";
                    
                    tvWeight.setText(getString(R.string.weight_display, weightVal));
                    tvHeight.setText(getString(R.string.height_display, heightVal));

                    if (avatarUrl != null && !avatarUrl.isEmpty() && isAdded()) {
                        // Dùng lastAvatarUpdate làm signature để Glide bỏ cache cũ khi avatar thay đổi.
                        String signatureKey = lastUpdated != null ? lastUpdated.toString() : avatarUrl;

                        Glide.with(this)
                            .load(avatarUrl)
                            .signature(new ObjectKey(signatureKey))
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .placeholder(R.drawable.img_avatar_placeholder)
                            .into(imgAvatar);
                    }
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Hủy listener khi fragment bị destroy để tránh leak.
        if (userListener != null) {
            userListener.remove();
        }
    }

    private void showLogoutDialog() {
        // Dialog riêng cho xác nhận đăng xuất.
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_logout);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        Button btnCancel = dialog.findViewById(R.id.btn_cancel_logout);
        Button btnConfirm = dialog.findViewById(R.id.btn_confirm_logout);
        ImageView btnClose = dialog.findViewById(R.id.btn_close_logout);

        // Hủy dialog nếu người dùng đổi ý.
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnClose.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            // Đăng xuất khỏi Firebase rồi xóa toàn bộ back stack bằng LoginActivity.
            mAuth.signOut();
            dialog.dismiss();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        dialog.show();
    }
}
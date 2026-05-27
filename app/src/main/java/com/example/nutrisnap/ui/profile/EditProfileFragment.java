package com.example.nutrisnap.ui.profile;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.signature.ObjectKey;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.UploadRequest;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.example.nutrisnap.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FieldValue;
import com.example.nutrisnap.controller.DailyController;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class EditProfileFragment extends Fragment {

    // Các ô nhập dữ liệu hồ sơ.
    private EditText edtName, edtEmail, edtPhone, edtWeight, edtHeight;
    // Ảnh avatar hiển thị trên màn chỉnh sửa.
    private ImageView imgAvatar;
    // Firestore và Auth để đọc / ghi profile người dùng.
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    // UID của user hiện tại.
    private String userId;
    // Listener realtime giúp form tự cập nhật nếu data thay đổi.
    private ListenerRegistration profileListener;
    // Controller dùng để đồng bộ cân nặng vào daily logs khi cần.
    private DailyController dailyController;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Khởi tạo các dịch vụ backend.
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        dailyController = new DailyController();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            userId = currentUser.getUid();
        }

        // Nhận kết quả ảnh đã chỉnh từ PhotoAdjustmentFragment.
        getParentFragmentManager().setFragmentResultListener("avatar_request", this, (requestKey, bundle) -> {
            byte[] bytes = bundle.getByteArray("selected_avatar_bytes");
            if (bytes != null) {
                uploadAvatarToCloudinary(bytes);
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout chỉnh sửa profile.
        View view = inflater.inflate(R.layout.fragment_edit_profile, container, false);

        // Ánh xạ các view chính.
        imgAvatar = view.findViewById(R.id.img_edit_avatar);
        CardView btnChangeAvatar = view.findViewById(R.id.btn_change_avatar);
        ImageView btnBack = view.findViewById(R.id.btn_back_edit_profile);
        
        edtName = view.findViewById(R.id.edt_edit_name);
        edtEmail = view.findViewById(R.id.edt_edit_email);
        edtPhone = view.findViewById(R.id.edt_edit_phone);
        edtWeight = view.findViewById(R.id.edt_edit_weight);
        edtHeight = view.findViewById(R.id.edt_edit_height);
        
        AppCompatButton btnUpdate = view.findViewById(R.id.btn_save_profile);

        // Quay lại màn trước.
        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        // Chuyển sang luồng chọn / chỉnh ảnh đại diện.
        btnChangeAvatar.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.nav_photo_selection));
        // Lưu profile người dùng.
        btnUpdate.setOnClickListener(v -> saveProfile());

        // Bắt đầu listener realtime để load dữ liệu sẵn có.
        startProfileListener();

        return view;
    }

    private void startProfileListener() {
        // Nếu chưa có userId thì không thể đọc hồ sơ.
        if (userId == null) return;

        // Lắng nghe document user để tự đổ dữ liệu vào form.
        profileListener = db.collection("users").document(userId)
            .addSnapshotListener((documentSnapshot, e) -> {
                if (e != null || documentSnapshot == null || !documentSnapshot.exists() || !isAdded()) return;

                // Không ghi đè dữ liệu khi người dùng đang nhập vào ô đó.
                if (!edtName.hasFocus()) edtName.setText(documentSnapshot.getString("username"));
                if (!edtEmail.hasFocus()) edtEmail.setText(documentSnapshot.getString("email"));
                if (!edtPhone.hasFocus()) edtPhone.setText(documentSnapshot.getString("phone"));
                
                Object wObj = documentSnapshot.get("weight");
                Object hObj = documentSnapshot.get("height");
                if (!edtWeight.hasFocus()) edtWeight.setText(wObj != null ? String.valueOf(wObj) : "");
                if (!edtHeight.hasFocus()) edtHeight.setText(hObj != null ? String.valueOf(hObj) : "");
                
                String avatarUrl = documentSnapshot.getString("avatarUrl");
                Object lastUpdated = documentSnapshot.get("lastAvatarUpdate");

                if (avatarUrl != null && !avatarUrl.isEmpty()) {
                    // signature giúp Glide nhận ra khi avatar đã thay đổi.
                    String signatureKey = lastUpdated != null ? lastUpdated.toString() : avatarUrl;
                    
                    Glide.with(this)
                        .load(avatarUrl)
                        .signature(new ObjectKey(signatureKey)) 
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .placeholder(R.drawable.img_avatar_placeholder)
                        .into(imgAvatar);
                }
                // Email không cho chỉnh trực tiếp ở màn này.
                edtEmail.setEnabled(false);
            });
    }

    private void uploadAvatarToCloudinary(byte[] bytes) {
            // Chỉ upload khi có user hợp lệ và có dữ liệu ảnh.
        if (userId == null || bytes == null) return;

        Toast.makeText(getContext(), "Đang tải ảnh lên Cloudinary...", Toast.LENGTH_SHORT).show();

            // Upload unsigned để phù hợp preset hiện tại; Cloudinary tự tạo ID mới.
        MediaManager.get().upload(bytes)
                .unsigned("avatar_upload_preset")
                .option("folder", "avatars")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) { Log.d("CLOUDINARY", "Start"); }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) { }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        // Lấy secure_url và lưu lại vào Firestore.
                        String imageUrl = resultData.get("secure_url").toString();
                        updateAvatarUrlInFirestore(imageUrl);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e("CLOUDINARY", "Error: " + error.getDescription());
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Lỗi Cloudinary: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) { }
                }).dispatch();
    }

    private void updateAvatarUrlInFirestore(String imageUrl) {
        // Ghi URL avatar mới và timestamp để listener nhận biết thay đổi.
        Map<String, Object> data = new HashMap<>();
        data.put("avatarUrl", imageUrl);
        data.put("lastAvatarUpdate", FieldValue.serverTimestamp());

        db.collection("users").document(userId)
                .update(data)
                .addOnSuccessListener(aVoid -> {
                    if (isAdded()) {
                        Toast.makeText(getContext(), "Cập nhật ảnh thành công!", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void saveProfile() {
        // Không có userId thì không thể cập nhật.
        if (userId == null) return;

        // Đọc dữ liệu từ form.
        String name = edtName.getText().toString().trim();
        String phone = edtPhone.getText().toString().trim();
        String weightStr = edtWeight.getText().toString().trim();
        String heightStr = edtHeight.getText().toString().trim();

        // Tên là trường bắt buộc.
        if (name.isEmpty()) {
            edtName.setError(getString(R.string.name_empty_error));
            return;
        }

        // Chuẩn bị map cập nhật cho Firestore.
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", name);
        updates.put("phone", phone);
        
        float weight = 0;
        try {
            // Có nhập thì mới parse và lưu.
            if (!weightStr.isEmpty()) {
                weight = Float.parseFloat(weightStr);
                updates.put("weight", weight);
            }
            if (!heightStr.isEmpty()) updates.put("height", Float.parseFloat(heightStr));
        } catch (NumberFormatException e) {
            // Dữ liệu nhập sai định dạng sẽ bị bỏ qua.
        }

        final float finalWeight = weight;
        // Cập nhật hồ sơ gốc của user trước.
        db.collection("users").document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                if (isAdded()) {
                    // Nếu có cân nặng mới thì đồng bộ luôn vào daily_logs của ngày hôm nay.
                    if (finalWeight > 0) {
                        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().getTime());
                        dailyController.updateWeight(userId, today, finalWeight, new DailyController.UpdateCallback() {
                            @Override
                            public void onSuccess() {
                                if (isAdded()) {
                                    Toast.makeText(getContext(), R.string.update_success, Toast.LENGTH_SHORT).show();
                                    Navigation.findNavController(requireView()).popBackStack();
                                }
                            }

                            @Override
                            public void onFailure(Exception e) {
                                // Dù đồng bộ daily_logs thất bại vẫn quay lại vì profile chính đã lưu.
                                if (isAdded()) {
                                    Toast.makeText(getContext(), R.string.update_success, Toast.LENGTH_SHORT).show();
                                    Navigation.findNavController(requireView()).popBackStack();
                                }
                            }
                        });
                    } else {
                        // Không đổi cân nặng thì chỉ báo thành công và quay lại.
                        Toast.makeText(getContext(), R.string.update_success, Toast.LENGTH_SHORT).show();
                        Navigation.findNavController(requireView()).popBackStack();
                    }
                }
            })
            .addOnFailureListener(e -> {
                if (isAdded()) {
                    // Báo lỗi nếu Firestore không cập nhật được hồ sơ.
                    Toast.makeText(getContext(), R.string.update_data_error, Toast.LENGTH_SHORT).show();
                }
            });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Hủy listener để tránh giữ tham chiếu view cũ.
        if (profileListener != null) profileListener.remove();
    }
}

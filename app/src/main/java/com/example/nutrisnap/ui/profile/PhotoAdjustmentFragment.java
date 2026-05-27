package com.example.nutrisnap.ui.profile;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.nutrisnap.R;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class PhotoAdjustmentFragment extends Fragment {

    // Key đọc Uri ảnh từ fragment trước.
    private static final String ARG_IMAGE_URI = "image_uri";
    // Ảnh đang được xem và chỉnh sửa.
    private Uri imageUri;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout xem trước ảnh.
        View view = inflater.inflate(R.layout.fragment_photo_adjustment, container, false);

        // Lấy Uri được truyền sang từ màn chọn ảnh.
        if (getArguments() != null) {
            imageUri = getArguments().getParcelable(ARG_IMAGE_URI);
        }

        // Ánh xạ các control chính trên màn preview.
        ImageView imgPreview = view.findViewById(R.id.img_adjust_preview);
        ImageView btnBack = view.findViewById(R.id.btn_back_adjust_photo);
        View btnRetake = view.findViewById(R.id.btn_adjust_camera);
        TextView btnSaveHeader = view.findViewById(R.id.btn_save_adjust_header);

        // Hiển thị ảnh bằng Glide, tắt cache để luôn thấy ảnh mới nhất.
        if (imageUri != null) {
            Glide.with(this)
                .load(imageUri)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .into(imgPreview);
        }

        // Quay lại màn chọn ảnh.
        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        // Bấm camera để quay lại chọn / chụp ảnh khác.
        btnRetake.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        // Nút Save trên header sẽ xử lý ảnh và trả kết quả về EditProfileFragment.
        btnSaveHeader.setOnClickListener(v -> {
            processAndReturnImage();
        });

        return view;
    }

    private void processAndReturnImage() {
        // Không có ảnh thì không xử lý.
        if (imageUri == null) return;
        
        try {
            // Bước 1: đọc hướng xoay EXIF để ảnh không bị lệch.
            int rotation = getRotationFromExif(imageUri);

            // Bước 2: decode ảnh từ Uri thành Bitmap.
            InputStream inputStream = requireContext().getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();
            
            if (bitmap == null) {
                Toast.makeText(getContext(), "Không thể đọc ảnh", Toast.LENGTH_SHORT).show();
                return;
            }

            // Bước 3: xoay ảnh nếu EXIF cho biết ảnh bị nghiêng.
            if (rotation != 0) {
                bitmap = rotateBitmap(bitmap, rotation);
            }

            // Bước 4: giảm kích thước nếu ảnh quá lớn để upload nhẹ hơn.
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            if (width > 1024 || height > 1024) {
                float scale = Math.min(1024f / width, 1024f / height);
                bitmap = Bitmap.createScaledBitmap(bitmap, (int)(width * scale), (int)(height * scale), true);
            }

            // Bước 5: nén bitmap sang JPEG rồi chuyển thành byte array.
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
            byte[] imageData = baos.toByteArray();

            // Bước 6: trả dữ liệu ảnh về EditProfileFragment bằng FragmentResult API.
            Bundle result = new Bundle();
            result.putByteArray("selected_avatar_bytes", imageData);
            getParentFragmentManager().setFragmentResult("avatar_request", result);
            
            // Quay về màn chỉnh sửa profile sau khi đã trả kết quả.
            Navigation.findNavController(requireView()).popBackStack(R.id.nav_edit_profile, false);
            
        } catch (Exception e) {
            // Ghi log và báo lỗi nếu quá trình xử lý ảnh thất bại.
            Log.e("PhotoAdjust", "Error processing image", e);
            Toast.makeText(getContext(), "Lỗi xử lý ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private int getRotationFromExif(Uri uri) {
        try {
            // Mở stream ảnh để đọc metadata EXIF.
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) return 0;
            
            // Đọc orientation từ EXIF để biết ảnh cần xoay bao nhiêu độ.
            ExifInterface exif = new ExifInterface(inputStream);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            inputStream.close();
            
            // Chuyển orientation sang góc xoay thực tế.
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (Exception e) {
            // Nếu đọc EXIF thất bại thì giữ nguyên ảnh.
            Log.e("PhotoAdjust", "Exif error", e);
            return 0;
        }
    }

    private Bitmap rotateBitmap(Bitmap bitmap, int degrees) {
        // Không cần xoay thì trả nguyên bitmap.
        if (degrees == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        // Tạo bitmap mới đã xoay theo ma trận.
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) {
            // Giải phóng bitmap cũ để tiết kiệm bộ nhớ.
            bitmap.recycle();
        }
        return rotated;
    }
}
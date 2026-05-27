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

    private static final String ARG_IMAGE_URI = "image_uri";
    private Uri imageUri;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_photo_adjustment, container, false);

        if (getArguments() != null) {
            imageUri = getArguments().getParcelable(ARG_IMAGE_URI);
        }

        ImageView imgPreview = view.findViewById(R.id.img_adjust_preview);
        ImageView btnBack = view.findViewById(R.id.btn_back_adjust_photo);
        View btnRetake = view.findViewById(R.id.btn_adjust_camera);
        TextView btnSaveHeader = view.findViewById(R.id.btn_save_adjust_header);

        if (imageUri != null) {
            Glide.with(this)
                .load(imageUri)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .into(imgPreview);
        }

        btnBack.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());
        btnRetake.setOnClickListener(v -> Navigation.findNavController(v).popBackStack());

        btnSaveHeader.setOnClickListener(v -> {
            processAndReturnImage();
        });

        return view;
    }

    private void processAndReturnImage() {
        if (imageUri == null) return;
        
        try {
            // 1. Đọc hướng xoay từ EXIF trước khi stream bị đóng
            int rotation = getRotationFromExif(imageUri);

            // 2. Decode ảnh thành Bitmap
            InputStream inputStream = requireContext().getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();
            
            if (bitmap == null) {
                Toast.makeText(getContext(), "Không thể đọc ảnh", Toast.LENGTH_SHORT).show();
                return;
            }

            // 3. Xoay ảnh nếu cần
            if (rotation != 0) {
                bitmap = rotateBitmap(bitmap, rotation);
            }

            // 4. Resize ảnh nếu quá lớn (tối đa 1024px)
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();
            if (width > 1024 || height > 1024) {
                float scale = Math.min(1024f / width, 1024f / height);
                bitmap = Bitmap.createScaledBitmap(bitmap, (int)(width * scale), (int)(height * scale), true);
            }

            // 5. Nén và chuyển đổi sang mảng byte
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos);
            byte[] imageData = baos.toByteArray();

            // 6. Trả kết quả về EditProfileFragment
            Bundle result = new Bundle();
            result.putByteArray("selected_avatar_bytes", imageData);
            getParentFragmentManager().setFragmentResult("avatar_request", result);
            
            Navigation.findNavController(requireView()).popBackStack(R.id.nav_edit_profile, false);
            
        } catch (Exception e) {
            Log.e("PhotoAdjust", "Error processing image", e);
            Toast.makeText(getContext(), "Lỗi xử lý ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private int getRotationFromExif(Uri uri) {
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            if (inputStream == null) return 0;
            
            ExifInterface exif = new ExifInterface(inputStream);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            inputStream.close();
            
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (Exception e) {
            Log.e("PhotoAdjust", "Exif error", e);
            return 0;
        }
    }

    private Bitmap rotateBitmap(Bitmap bitmap, int degrees) {
        if (degrees == 0) return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) {
            bitmap.recycle();
        }
        return rotated;
    }
}
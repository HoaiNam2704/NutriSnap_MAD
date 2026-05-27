package com.example.nutrisnap.ui.profile;

import android.os.Bundle;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.example.nutrisnap.R;

public class HelpDetailFragment extends Fragment {

    // Key dùng để truyền nội dung HTML từ HelpFragment.
    public static final String ARG_CONTENT = "help_content";


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Nạp layout hiển thị chi tiết.
        View view = inflater.inflate(R.layout.fragment_help_detail, container, false);

        // Nút quay lại.
        ImageView btnBack = view.findViewById(R.id.btn_back_help_detail);
        TextView tvContent = view.findViewById(R.id.tv_help_content);

        btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Nếu có dữ liệu truyền sang thì render HTML thành text có định dạng.
        if (getArguments() != null) {
            String content = getArguments().getString(ARG_CONTENT);
            if (content != null) {
                tvContent.setText(Html.fromHtml(content, Html.FROM_HTML_MODE_COMPACT));
            }
        }

        return view;
    }
}
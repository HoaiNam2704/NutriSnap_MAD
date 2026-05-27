package com.example.nutrisnap.auth;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nutrisnap.R;

public class VerifyOtpActivity extends AppCompatActivity {

    // Các ô hiển thị 4 số OTP trên giao diện.
    private TextView[] otpBoxes;
    // EditText ẩn dùng để nhận dữ liệu từ bàn phím và đồng bộ UI OTP.
    private EditText hiddenEditText;
    // OTP của ứng dụng là 4 chữ số.
    private final int OTP_LENGTH = 4;
    // Email người dùng được truyền sang để tiếp tục luồng reset password.
    private String email;
    // Mã OTP đã gửi trước đó để so sánh với dữ liệu nhập vào.
    private String receivedOtp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Màn hình nhập OTP.
        setContentView(R.layout.activity_verify_otp);

        // Nhận email và mã OTP từ màn hình trước.
        email = getIntent().getStringExtra("email");
        receivedOtp = getIntent().getStringExtra("otp_code");

        // Ánh xạ 4 ô OTP.
        otpBoxes = new TextView[OTP_LENGTH];
        otpBoxes[0] = findViewById(R.id.tv_otp_1);
        otpBoxes[1] = findViewById(R.id.tv_otp_2);
        otpBoxes[2] = findViewById(R.id.tv_otp_3);
        otpBoxes[3] = findViewById(R.id.tv_otp_4);

        // Tạo một EditText ẩn để nhận sự kiện bàn phím và giữ logic nhập OTP đơn giản hơn.
        setupHiddenEditText();

        // Cho phép nhập OTP bằng bàn phím số custom nếu người dùng chạm vào các phím trên UI.
        setupNumericKeyboard();

        // Nút xác nhận OTP.
        ImageView btnVerify = findViewById(R.id.btn_verify);
        btnVerify.setOnClickListener(v -> verifyOtp());

        // Nút xóa một ký tự OTP cuối cùng.
        ImageView btnDelete = findViewById(R.id.btn_delete);
        btnDelete.setOnClickListener(v -> {
            String currentText = hiddenEditText.getText().toString();
            if (currentText.length() > 0) {
                hiddenEditText.setText(currentText.substring(0, currentText.length() - 1));
            }
        });

        // Tự động mở bàn phím khi vào màn hình để người dùng nhập ngay.
        showKeyboard();
    }

    private void setupHiddenEditText() {
        // EditText này không hiển thị ra UI nhưng vẫn nhận dữ liệu số.
        hiddenEditText = new EditText(this);
        hiddenEditText.setLayoutParams(new ViewGroup.LayoutParams(0, 0));
        hiddenEditText.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        hiddenEditText.setFocusable(true);
        hiddenEditText.setFocusableInTouchMode(true);
        
        // Thêm vào root layout để nó vẫn hoạt động như một input field thật.
        ViewGroup rootView = (ViewGroup) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        rootView.addView(hiddenEditText);

        // Mỗi lần text thay đổi thì cập nhật giao diện 4 ô OTP.
        hiddenEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s.toString();
                // Không cho OTP vượt quá 4 ký tự.
                if (text.length() > OTP_LENGTH) {
                    hiddenEditText.setText(text.substring(0, OTP_LENGTH));
                    hiddenEditText.setSelection(OTP_LENGTH);
                    return;
                }
                // Đồng bộ từng ký tự vào 4 ô hiển thị.
                updateOtpUI(text);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Chạm vào bất kỳ ô nào cũng sẽ bật bàn phím.
        View.OnClickListener focusListener = v -> showKeyboard();
        for (TextView box : otpBoxes) {
            box.setOnClickListener(focusListener);
        }
    }

    private void showKeyboard() {
        // Ép focus vào input ẩn rồi mở bàn phím số.
        hiddenEditText.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(hiddenEditText, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void verifyOtp() {
        // Lấy OTP người dùng đã nhập từ input ẩn.
        String enteredOtp = hiddenEditText.getText().toString();
        if (enteredOtp.length() == OTP_LENGTH) {
            // Chỉ hợp lệ khi nhập đủ 4 số và khớp mã đã gửi.
            if (enteredOtp.equals(receivedOtp)) {
                Toast.makeText(this, "Xác thực thành công", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(VerifyOtpActivity.this, ResetPasswordActivity.class);
                intent.putExtra("email", email);
                startActivity(intent);
                finish();
            } else {
                // OTP sai thì báo lại để nhập lại.
                Toast.makeText(this, "Mã OTP không chính xác", Toast.LENGTH_SHORT).show();
            }
        } else {
            // Thiếu ký tự OTP.
            Toast.makeText(this, "Vui lòng nhập đủ 4 chữ số", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateOtpUI(String otp) {
        // Gán từng ký tự OTP vào từng TextView tương ứng.
        for (int i = 0; i < OTP_LENGTH; i++) {
            if (i < otp.length()) {
                otpBoxes[i].setText(String.valueOf(otp.charAt(i)));
            } else {
                otpBoxes[i].setText("");
            }
        }
    }

    private void setupNumericKeyboard() {
        // Tìm bàn phím số custom trên layout.
        View view = findViewById(R.id.tv_resend);
        if (view != null) {
            ViewParent parent = view.getParent();
            if (parent instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) parent;
                for (int i = 0; i < vg.getChildCount(); i++) {
                    View child = vg.getChildAt(i);
                    if (child instanceof GridLayout) {
                        // Duyệt qua từng phím số để gắn sự kiện nhấn.
                        GridLayout grid = (GridLayout) child;
                        for (int j = 0; j < grid.getChildCount(); j++) {
                            View key = grid.getChildAt(j);
                            if (key instanceof TextView) {
                                TextView tvKey = (TextView) key;
                                String text = tvKey.getText().toString();
                                if (text.length() == 1 && Character.isDigit(text.charAt(0))) {
                                    // Mỗi phím số sẽ append vào input ẩn nếu chưa đủ độ dài.
                                    tvKey.setOnClickListener(v -> {
                                        if (hiddenEditText.getText().length() < OTP_LENGTH) {
                                            hiddenEditText.append(text);
                                        }
                                    });
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

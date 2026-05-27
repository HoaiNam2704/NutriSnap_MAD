# NutriSnap Code Guide

Tài liệu này giải thích vai trò của từng file nguồn chính trong `app/src/main/java`. Mục tiêu là giúp bạn đọc code nhanh hơn mà không phải lần từng lớp, từng fragment.

## Root package `com.example.nutrisnap`

- `MainActivity.java`: Activity gốc của app, chứa container điều hướng chính, khởi tạo Cloudinary, yêu cầu quyền thông báo và gắn bottom navigation với NavController.

## `com.example.nutrisnap.auth`

- `WelcomeActivity.java`: Màn hình chào mừng / splash, dẫn người dùng sang luồng thiết lập hoặc đăng nhập.
- `LoginActivity.java`: Xử lý đăng nhập bằng Firebase Auth, hỗ trợ nhập username hoặc email và chuyển sang `MainActivity` khi đăng nhập thành công.
- `RegisterActivity.java`: Tạo tài khoản mới, kiểm tra dữ liệu đầu vào và lưu thông tin người dùng.
- `VerifyOtpActivity.java`: Xác thực OTP trong các luồng đăng ký hoặc đặt lại mật khẩu.
- `ForgotPasswordActivity.java`: Gửi yêu cầu quên mật khẩu qua Firebase.
- `ResetPasswordActivity.java`: Đặt lại mật khẩu mới sau khi xác minh.
- `ChangePasswordActivity.java`: Đổi mật khẩu khi người dùng đang đăng nhập.
- `NotificationSuccessActivity.java`: Màn hình báo thành công sau khi hoàn thành một thao tác xác thực hoặc khôi phục.

## `com.example.nutrisnap.controller`

- `MealController.java`: Điều phối luồng thêm bữa ăn, gọi API AI / LogMeal, sau đó lưu dữ liệu xuống Firestore.
- `DailyController.java`: Lấy và cập nhật tổng quan theo ngày, gồm calo, macro và nước uống.

## `com.example.nutrisnap.model`

- `User.java`: Mô hình dữ liệu người dùng.
- `FoodItem.java`: Mô tả một món ăn hoặc thành phần thực phẩm với calories, protein, carbs, fat và ảnh.
- `MealRecord.java`: Bản ghi của một bữa ăn gồm loại bữa, thời gian và danh sách món.
- `DailySummary.java`: Dữ liệu tổng hợp theo ngày ở tầng lưu trữ / backend.
- `DailySummaryData.java`: Dữ liệu tổng hợp phục vụ UI dashboard, có cả calo còn lại, macro và nước.
- `NotificationItem.java`: Mô hình một thông báo trong app.
- `AIOnResultListener.java`: Interface callback cho kết quả AI.
- `DailyDataCallback.java`: Interface callback cho dữ liệu tổng hợp theo ngày.
- `MealCallback.java`: Interface callback cho thao tác bữa ăn.

## `com.example.nutrisnap.service`

- `LogMealService.java`: Khai báo API Retrofit để gọi dịch vụ phân tích món ăn từ ảnh.

## `com.example.nutrisnap.utils`

- `Config.java`: Chứa hằng số cấu hình cho API / dịch vụ ngoài.
- `LocaleHelper.java`: Hỗ trợ đổi ngôn ngữ động cho app.
- `NotificationHelper.java`: Tạo, lên lịch và hiển thị thông báo nhắc nhở.

## `com.example.nutrisnap.ui.setup`

- `SetupProfileActivity.java`: Activity chứa toàn bộ luồng onboarding nhiều bước.
- `InputNameFragment.java`: Bước nhập tên người dùng.
- `AgeFragment.java`: Bước nhập tuổi.
- `GenderFragment.java`: Bước chọn giới tính.
- `HeightFragment.java`: Bước nhập chiều cao, hỗ trợ nhiều đơn vị.
- `WeightFragment.java`: Bước nhập cân nặng hiện tại.
- `TargetWeightFragment.java`: Bước nhập cân nặng mục tiêu.
- `GoalFragment.java`: Bước chọn mục tiêu sức khỏe / thể hình.

## `com.example.nutrisnap.ui.home`

- `HomeFragment.java`: Dashboard chính, hiển thị tổng calo, macro, nước uống và điều hướng theo ngày.
- `BaseMealFragment.java`: Lớp nền cho các màn hình bữa ăn, gom logic chung như chụp ảnh, nhận diện và hiển thị món.
- `BreakfastFragment.java`: Màn hình ghi bữa sáng.
- `LunchFragment.java`: Màn hình ghi bữa trưa.
- `DinnerFragment.java`: Màn hình ghi bữa tối.
- `SnacksFragment.java`: Màn hình ghi bữa phụ.
- `AnalysisFragment.java`: Màn hình xem kết quả phân tích món ăn, chỉnh lại số lượng và macro trước khi lưu.
- `NutriChartView.java`: Custom view vẽ biểu đồ dinh dưỡng.

## `com.example.nutrisnap.ui.profile`

- `ProfileFragment.java`: Trang hồ sơ cá nhân và điểm vào các cài đặt.
- `EditProfileFragment.java`: Sửa thông tin cá nhân và ảnh đại diện.
- `LanguageFragment.java`: Chọn ngôn ngữ của ứng dụng.
- `PlanFragment.java`: Xem kế hoạch dinh dưỡng và trạng thái hiện tại.
- `TargetFragment.java`: Chỉnh mục tiêu cân nặng và mục tiêu sức khỏe.
- `HelpFragment.java`: Danh sách mục trợ giúp.
- `HelpDetailFragment.java`: Nội dung trợ giúp chi tiết.
- `PhotoSelectionFragment.java`: Chọn ảnh từ camera hoặc thư viện.
- `PhotoAdjustmentFragment.java`: Xoay / căn chỉnh ảnh trước khi dùng.

## `com.example.nutrisnap.ui.notification`

- `NotificationFragment.java`: Màn hình danh sách thông báo và tạo nhắc nhở mới.
- `NotificationAdapter.java`: Adapter cho RecyclerView hiển thị danh sách thông báo.

## `com.example.nutrisnap.ui.chatbot`

- `ChatbotFragment.java`: Giao diện chat AI, xử lý gửi / nhận câu trả lời theo luồng streaming.

## `com.example.nutrisnap.ui.report`

- `InsightsFragment.java`: Màn hình thống kê và phân tích dữ liệu dinh dưỡng, cân nặng và xu hướng.

## Ghi chú cấu trúc

- `MainActivity.java` đang có dấu hiệu lẫn thêm phần `LoginActivity` bên trong file, nên cần kiểm tra lại để tránh nhầm lẫn khi đọc hoặc bảo trì.
- `Config.java` nên tránh hardcode secret nếu bạn muốn đưa dự án lên môi trường thật.
- Các controller hiện dùng callback khá nhiều, nên khi đọc code bạn sẽ thấy luồng bất đồng bộ chạy theo kiểu lồng nhau.

## Cách dùng tài liệu này

- Nếu bạn muốn đọc nhanh luồng app, hãy đi theo thứ tự: `WelcomeActivity` → `LoginActivity` → `SetupProfileActivity` → `MainActivity` → các fragment trong `ui.home` và `ui.profile`.
- Nếu bạn muốn mình chú thích inline trực tiếp trong code, mình có thể làm tiếp theo từng file, ưu tiên các file lõi trước.
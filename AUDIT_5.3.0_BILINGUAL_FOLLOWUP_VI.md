# VutaCallGuard 5.3.0 – Song ngữ UI audit (đợt tiếp theo)

## Phạm vi đã rà soát
- `MainActivity.kt` (màn hình chính và các hộp thoại được tạo bằng Kotlin)
- `values/strings.xml`, `values-en/strings.xml`
- `values/styles.xml`, `values-night/styles.xml`
- Các luồng đổi ngôn ngữ, đổi giao diện, hồ sơ, sao lưu, bảo mật, quyền, nhật ký và Family.

## Thay đổi trong đợt này
1. Mở rộng bảng dịch trung tâm `tx()` cho các thao tác sao lưu/khôi phục, PIN, sinh trắc học, thống kê sử dụng, quyền, hồ sơ, SMS và Family.
2. Các tiêu đề, nội dung, nút bấm, hint và Toast dạng chuỗi cố định trong nhiều hộp thoại đã được chuyển qua `tx()`.
3. Bổ sung thêm bản dịch cho các luồng quản lý liên hệ, quyền, khóa màn hình, Family, báo cáo và tìm kiếm.
3. Các lựa chọn sao lưu và chế độ xử lý cuộc gọi được ánh xạ ngôn ngữ trước khi hiển thị.
4. Các nhãn thời gian bắt đầu/kết thúc được chuyển qua bảng dịch.
5. Giữ nguyên cơ chế lưu lựa chọn ngôn ngữ và `recreate()` để áp dụng ngôn ngữ ngay sau khi chọn.

## Các điểm còn tồn tại / cần xác minh
- `MainActivity.kt` vẫn còn nhiều chuỗi động ghép bằng nội suy Kotlin, thông báo từ các service/worker và nội dung nhật ký. Chúng chưa được chuyển toàn bộ sang tài nguyên Android.
- Một số câu dài hoặc thông báo lỗi có phần biến động (`${...}`) cần tách thành string resource có placeholder để dịch đầy đủ, không nên dịch bằng thay thế chuỗi đơn giản.
- Các lớp Kotlin ngoài `MainActivity` (receiver, worker, service, analyzer) vẫn cần rà soát riêng để thống nhất thông báo/notification.
- `strings.xml` hiện mới có `app_name` và nhãn mô tả Device Admin; chưa phải bộ tài nguyên hoàn chỉnh cho toàn bộ giao diện.
- Chưa có bộ test UI tự động xác minh đổi ngôn ngữ tại runtime.
- Chưa biên dịch APK: môi trường rà soát không có lệnh `gradle` cài sẵn và chưa xác nhận Android SDK. Vì vậy gói này là source patch, không được xem là APK đã build hoặc bản phát hành.

## Kiểm thử tĩnh đã làm
- Chạy Kotlin parser/compiler frontend trên `MainActivity.kt`; không còn lỗi cú pháp `expecting` / `unexpected tokens`. Việc biên dịch đầy đủ không thể xác nhận vì thiếu Android/AndroidX classpath.
- Phân tích XML: 30 tệp XML được parse thành công.
- Đọc và chỉnh trực tiếp source Kotlin.
- Kiểm tra cú pháp XML của tài nguyên hiện có.
- Kiểm tra các điểm đổi ngôn ngữ và theme trong `MainActivity`.
- Cần chạy `./gradlew assembleDebug` trong Android Studio hoặc môi trường có Android SDK để xác nhận biên dịch cuối cùng.

## Khuyến nghị trước phát hành
Chuyển dần toàn bộ chuỗi giao diện sang `strings.xml` và `values-en/strings.xml`, ưu tiên màn hình chính, PIN/biometric, backup, permissions, call log và SMS inbox; sau đó chạy test trên ít nhất một thiết bị Android ở Light/Dark và Vietnamese/English.

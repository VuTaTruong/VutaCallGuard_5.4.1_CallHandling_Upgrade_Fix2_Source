# VutaCallGuard 5.3.0 – Notification locale follow-up

## Phạm vi
- Đồng bộ ngôn ngữ đã chọn trong ứng dụng cho notification được tạo ngoài Activity.
- Áp dụng cho thông báo SMS đến/cảnh báo SMS và cảnh báo thời gian sử dụng.

## Thay đổi
- Thêm `VutaLocale.wrap(Context)` để tạo Context theo ngôn ngữ `vi` hoặc `en` đã lưu trong `vuta_ui`.
- Chuyển tên notification channel, tiêu đề và nội dung cảnh báo sang Android string resources.
- Thêm bộ chuỗi tương ứng trong `values/strings.xml` và `values-en/strings.xml` với placeholder định dạng.
- Giữ nguyên nội dung SMS gốc do người gửi cung cấp; chỉ dịch phần giao diện/cảnh báo do ứng dụng tạo.

## Kiểm tra
- Tất cả XML tài nguyên trong source đã parse thành công.
- Hai bộ `strings.xml` có cùng 10 resource name, không thiếu khóa dịch đối ứng.
- Hai luồng notification hiện dùng resource đã bản địa hóa thay vì chuỗi tiếng Việt cố định.
- Chưa thể xác nhận build APK hoặc kiểm tra notification trên thiết bị: gói source không có `gradlew`, máy hiện tại không có Gradle CLI và Android SDK.

## Giới hạn còn lại
- Đây là một bước tiếp theo có phạm vi hẹp; chưa chuyển toàn bộ chuỗi của `MainActivity.kt` và các service khác sang Android resources.
- `tx()` vẫn là cơ chế dịch thủ công bằng map và vẫn có thể bỏ sót câu động/nội dung mới.
- Cần kiểm thử trên thiết bị ở cả Vietnamese/English và Light/Dark trước khi phát hành.

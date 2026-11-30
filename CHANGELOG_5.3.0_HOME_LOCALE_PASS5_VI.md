# VutaCallGuard 5.3.0 – Home Locale Pass 5

## Thay đổi

- Hoàn thiện bản địa hóa màn hình chính: 30 tiêu đề/mô tả mục chức năng trước đây chưa có cặp resource tiếng Việt/English.
- Bổ sung 3 resource có tham số cho số liên hệ gia đình, số bị chặn và số được cho phép; không ghép câu tiếng Việt trực tiếp trong Kotlin nữa.
- Giữ nguyên callback, thứ tự mục, quyền truy cập và logic bảo vệ; chỉ thay cách lấy nội dung hiển thị.

## Xác minh tĩnh

- XML `values/strings.xml` và `values-en/strings.xml` parse thành công.
- 729/729 string keys có mặt ở cả hai locale; 0 resource rỗng; 0 tên resource trùng.
- Placeholder format giữa VI/EN: 0 sai khác.
- 30/30 chuỗi tĩnh thuộc nhóm màn hình chính đã có resource cho cả hai ngôn ngữ.
- 3/3 mẫu số lượng động đã chuyển sang `getString(R.string..., count)`.
- Các tham chiếu `R.string` trong MainActivity được đối chiếu: không thiếu resource.

## Giới hạn

- Đây là xác minh tĩnh; chưa build APK hoặc chạy UI test trên thiết bị.
- Các chuỗi sinh từ dữ liệu người dùng, tên ứng dụng bên ngoài, trạng thái hệ thống và nội dung lịch sử đã lưu cần được xử lý theo ngữ cảnh riêng, không thể dịch an toàn bằng thay thế chuỗi toàn cục.

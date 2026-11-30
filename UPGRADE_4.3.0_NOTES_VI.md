# VutaCallGuard 4.3.0 – Call & Privacy Upgrade

## Đã nâng cấp trong source
- Chặn một hoặc nhiều liên hệ được chọn từ danh bạ; có thao tác riêng để chặn toàn bộ số điện thoại tìm thấy trong danh bạ.
- Giới hạn truy vấn tìm kiếm nhật ký nội bộ còn 50 sự kiện mới nhất.
- Màn hình lịch sử, hộp thư SMS, phân tích, xuất và xóa nhật ký đều yêu cầu mở khóa quản trị (PIN; có thể xác thực sinh trắc học tại màn hình khóa ứng dụng).
- Nâng versionCode lên 430 và versionName lên 4.3.0.

## Các giới hạn cần biết trước khi phát hành
- **Ghi âm cuộc gọi:** Android hiện đại và nhiều nhà sản xuất hạn chế/khóa audio nguồn cuộc gọi cho ứng dụng thông thường. Không thể cam kết ghi âm hai chiều trên mọi máy; một số thiết bị chỉ hỗ trợ khi nhà sản xuất cung cấp API hoặc ứng dụng hệ thống. Source này chưa tuyên bố có ghi âm cuộc gọi hoạt động.
- **Nhật ký 50 cuộc gọi:** nhật ký hiện có trong ứng dụng là sự kiện cuộc gọi/SMS bị chặn do VutaCallGuard ghi nhận, không phải toàn bộ lịch sử cuộc gọi hệ thống. Đọc Call Log hệ thống cần READ_CALL_LOG và chịu chính sách quyền riêng tư/Google Play; chưa bật quyền này.
- **Khóa điện thoại Android:** ứng dụng thông thường không được tự ý khóa thiết bị. Muốn có nút khóa màn hình cần người dùng chủ động kích hoạt Device Admin (hoặc triển khai dưới dạng Device Owner/MDM). Chưa thêm quyền quản trị thiết bị trong bản này.
- **Khóa ứng dụng riêng:** khóa PIN/vân tay hiện áp dụng cho VutaCallGuard và các màn hình dữ liệu nhạy cảm bên trong; không thể khóa tùy ý ứng dụng khác nếu không có cơ chế đặc quyền/Accessibility được người dùng cấp.
- **Hộp thư SMS:** chỉ đọc SMS khi VutaCallGuard được đặt làm ứng dụng SMS mặc định và được Android cấp quyền phù hợp.

## Build và kiểm thử
- Cần JDK 17, Android SDK và Gradle/Android Studio tương thích với Android Gradle Plugin trong dự án.
- Chạy `:app:assembleDebug` và `:app:testDebugUnitTest`.
- Kiểm tra thao tác chọn nhiều/toàn bộ danh bạ, xác thực PIN/vân tay, SMS role, Call Screening role và migration trên thiết bị Android thật.
- Không có APK được tạo hoặc kiểm thử thiết bị trong môi trường chỉnh sửa này.

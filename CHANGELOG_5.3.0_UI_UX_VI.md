# VutaCallGuard 5.3.0 — UI/UX & Brand Polish

## Thay đổi trong đợt nâng cấp giao diện
- Làm mới hộp thoại hồ sơ người dùng với avatar tròn, vòng viền xanh dịu, trường nhập liệu bo góc và phân nhóm thông tin cá nhân.
- Bổ sung avatar mini bo tròn có viền phát sáng nhẹ trong thẻ thông tin nhà phát triển; ưu tiên ảnh đại diện người dùng đã lưu và dùng logo VutaCallGuard làm ảnh mặc định.
- Chuẩn hóa thêm màu chữ chính/phụ và màu liên kết theo chế độ sáng/tối; giảm trường hợp chữ màu tối trên nền tối.
- Bổ sung thêm cặp nhãn dịch Anh–Việt cho các mục hồ sơ, cài đặt, bảo mật và nhận diện thương hiệu; cập nhật hộp thoại chọn ngôn ngữ/giao diện theo ngôn ngữ hiện tại.
- Đồng bộ versionName/versionCode ứng dụng thành 5.3.0 / 530.

## Phạm vi và lưu ý kiểm thử
- Đây là đợt UI/UX đầu tiên trên source 5.2.0 Phase8 BuildFix2; không thay đổi cơ sở dữ liệu, logic lọc cuộc gọi/SMS, PIN hoặc cơ chế sao lưu.
- Bộ dịch hiện vẫn là lớp ánh xạ trong MainActivity; cần tiếp tục rà soát mọi dialog/toast và chuyển dần chuỗi sang Android string resources để đạt bao phủ 100%.
- Chưa thể xác nhận APK build trong môi trường này vì gói source không kèm `gradle-wrapper.jar` và môi trường không có lệnh Gradle cài sẵn. Cần build bằng Android Studio/JDK 17/SDK 35 theo hướng dẫn dự án, sau đó kiểm thử trên thiết bị thật.

# VutaCallGuard 5.2.0 – Phase 5: Hoàn thiện trải nghiệm & quản lý dữ liệu

## Đã thêm vào source
- Hồ sơ người dùng: tên hiển thị, số điện thoại tùy chọn, ảnh đại diện.
- Chọn ảnh từ bộ chọn tài liệu Android; ảnh được lưu nội bộ, thu nhỏ tối đa 512 px và nén JPEG.
- Thay/xóa avatar; avatar tách biệt logo chính thức VutaCallGuard.
- Tìm kiếm toàn ứng dụng trên danh sách chặn/cho phép, bản lưu cuộc gọi, SMS và lịch sử chặn.
- Tìm kiếm giới hạn kết quả: tối đa 1.000 cuộc gọi, 500 SMS mỗi hộp và lịch sử chặn 90 ngày; kết quả hiển thị tối đa 100 mục.
- Các chức năng CSV, backup/restore, xóa kho lưu có sẵn tiếp tục được giữ.

## Lưu ý / chưa hoàn tất
- Hồ sơ/avatar lưu cục bộ; chưa được tích hợp vào định dạng backup/restore trong nhánh này.
- Tìm kiếm chỉ quét dữ liệu đã lưu trong VutaCallGuard, không quét toàn bộ dữ liệu hệ thống Android.
- Không có ảnh crop UI; avatar hiển thị crop tròn và ảnh lưu được thu nhỏ.
- Source chưa được build hoặc thử trên thiết bị. Cần kiểm thử Android Studio/Gradle trước khi phát hành.
- Đây là nhánh source Phase 5 dựa trên package Phase 4, chưa phải hợp nhất hoàn chỉnh các Phase 1–5.

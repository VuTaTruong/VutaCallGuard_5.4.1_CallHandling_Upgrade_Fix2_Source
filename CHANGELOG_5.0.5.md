# VutaCallGuard 5.0.5

## Unified dialog redesign
- Chuẩn hóa giao diện AlertDialog toàn ứng dụng bằng một theme dùng chung.
- Bề mặt hộp thoại bo góc 24dp, viền xanh nhạt, chiều rộng tối thiểu 90% màn hình và nền được làm tối vừa phải.
- Đồng bộ màu navy / xanh dương, màu chữ và kiểu nút hành động; giữ nguyên bố cục nội dung và luồng thao tác hiện có.
- Có bề mặt riêng cho chế độ sáng và tối; chế độ Theo hệ thống tiếp tục dựa trên DayNight theme.
- Áp dụng cho chọn ngôn ngữ, PIN / sinh trắc học, chọn giao diện, sao lưu / khôi phục, xác nhận / cảnh báo, quản lý danh sách, mở khóa và các AlertDialog khác.
- Hộp thoại mở khóa dùng chung bề mặt theme, vẫn giữ nguyên xác thực PIN, sinh trắc học và cơ chế khóa khi nhập sai.
- Cập nhật nhãn phiên bản hiển thị trong ứng dụng thành 5.0.5.

## Version
- `versionCode = 505`
- `versionName = 5.0.5`

## Validation
- Source-level resource and Kotlin edits completed.
- Android Gradle build and device rendering have not been run in this environment.

### Theme contrast correction (Light / Dark)
- Added explicit high-contrast text, hint, edit-field, and background colors to the DayNight app/dialog themes.
- Made contact-picker and call-log search fields, list cards, labels, secondary text, selection outlines, and checkbox accents adapt to the active theme.
- Updated security-dialog action colors so buttons remain readable in both Light and Dark modes.

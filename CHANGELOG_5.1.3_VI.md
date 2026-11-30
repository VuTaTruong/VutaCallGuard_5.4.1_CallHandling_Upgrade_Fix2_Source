# VutaCallGuard 5.1.3 – Google Drive Backup & Restore

- Thêm tùy chọn kết nối thư mục lưu trữ Google Drive thông qua Android Storage Access Framework (không nhúng Google OAuth client/API key).
- Sao lưu Drive thủ công và tự động theo ngày/tuần, yêu cầu kết nối mạng hoặc Wi-Fi-only.
- Dùng WorkManager để thực thi tác vụ nền, có thể trì hoãn khi điều kiện mạng không đạt.
- Tệp backup vẫn được mã hóa AES-GCM với mật khẩu người dùng. Mật khẩu dành cho tác vụ tự động được lưu mã hóa bằng Android Keystore trên thiết bị hiện tại.
- Mở rộng backup/restore để bao gồm bản sao cuộc gọi, SMS đã lưu, lịch sử chặn, sự kiện bảo mật, danh sách số/đầu số, thống kê và một số cấu hình ứng dụng. Không sao lưu PIN, thông tin xác thực bảo mật hay mật khẩu tự động.
- Có trang trạng thái hiển thị thư mục kết nối, bật/tắt tự động, thời điểm thành công gần nhất, tệp gần nhất và lỗi gần nhất.

## Lưu ý
- Người dùng phải chọn thư mục Google Drive qua trình chọn Android (nếu ứng dụng Drive được cài và cung cấp Documents Provider) và cấp quyền.
- Tự động backup trên thiết bị mới cần thiết lập lại thư mục và mật khẩu. Dùng mật khẩu đã đặt để giải mã bản backup khi khôi phục.
- Backup định kỳ tạo tệp mới theo timestamp; chưa tự xóa các bản cũ.
- Cần build và thử thực tế trên Android Studio/thiết bị, đặc biệt kiểm tra khả năng tạo tệp của provider Google Drive.

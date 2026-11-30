# VutaCallGuard 5.2.0 – Giai đoạn 2: SMS Archive & SMS Protection

## Nền tảng
- Tiếp tục từ source 5.1.3 Google Backup/Restore.
- Không thay logo/thương hiệu bản quyền.
- Không yêu cầu ứng dụng trở thành SMS mặc định.

## Cập nhật mã nguồn
- Nâng SQLite schema lên version 6, thêm `sms_flags` để lưu trạng thái quan trọng, điểm/ngưỡng phân tích và lý do cảnh báo.
- SMS Archive: tìm theo số gửi hoặc nội dung, lọc chỉ tin quan trọng, phân trang 50 tin.
- Chạm một tin để bật/tắt đánh dấu quan trọng; nhấn giữ mở lựa chọn đánh dấu hoặc xóa bản sao riêng.
- Tin có điểm phân tích >= 30 hiển thị mức rủi ro, điểm và lý do trên kho SMS.
- SMS nhận mới lưu metadata đánh giá offline; lọc SMS giữ bản copy và ghi sự kiện, không tác động app SMS chính.
- Backup/Restore JSON giữ lại metadata quan trọng/rủi ro; các file backup cũ không có metadata được mặc định LOW, không quan trọng.

## Giới hạn Android
- Nếu VutaCallGuard không phải app SMS mặc định, bộ lọc chỉ có thể đánh dấu/lọc bản sao và thông báo riêng; không ngăn SMS gốc vào app SMS mặc định.
- Bộ phân tích offline chỉ phát hiện tín hiệu; không khẳng định tin nhắn là lừa đảo.

## Cần kiểm thử thủ công
1. Nâng cấp database từ version 5 lên 6, kiểm tra SMS cũ còn nguyên.
2. Tìm theo số và từ khóa; lọc tin quan trọng; kiểm tra phân trang.
3. Đánh dấu/bỏ đánh dấu, xóa bản sao riêng; xác minh SMS gốc không bị xóa.
4. Tin có tín hiệu scam hiển thị điểm và lý do; tin bình thường không hiện cảnh báo rủi ro.
5. Backup/Restore cả metadata; khôi phục file cũ không có trường metadata.
6. Kiểm tra bộ lọc ngoài danh bạ/số ẩn danh và xác nhận không ảnh hưởng app SMS chính.

## Trạng thái
Source đã được cập nhật và đóng gói; chưa build APK hoặc kiểm thử trên thiết bị do môi trường không có Gradle Wrapper/Android SDK.

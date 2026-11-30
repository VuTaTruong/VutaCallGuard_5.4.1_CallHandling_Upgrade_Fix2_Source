# VutaCallGuard 5.0.1

## Nhật ký cuộc gọi và SMS lưu độc lập
- Đồng bộ tối đa 200 mục gần nhất từ nhật ký cuộc gọi và hộp thư SMS hệ thống vào cơ sở dữ liệu riêng của ứng dụng khi người dùng mở các màn hình nhật ký.
- Hiển thị 50 cuộc gọi gần nhất và danh sách riêng 50 cuộc gọi đến, kèm số điện thoại, tên liên hệ (nếu hệ thống cung cấp), thời gian và thời lượng.
- Hộp thư có hai mục SMS đến và SMS đi, mỗi mục hiển thị tối đa 50 tin nhắn cùng số gửi/nhận và thời gian.
- Dữ liệu đã sao chép vẫn tồn tại trong cơ sở dữ liệu ứng dụng kể cả khi người dùng xóa bản gốc khỏi ứng dụng Điện thoại/Tin nhắn. Chỉ xóa kho bản sao trong VutaCallGuard bằng thao tác yêu cầu PIN hoặc sinh trắc học.
- Việc sao chép cần người dùng cấp quyền READ_CALL_LOG / READ_SMS và (đối với SMS) đặt VutaCallGuard làm ứng dụng SMS mặc định theo yêu cầu Android. Ứng dụng không thể khôi phục các bản ghi đã bị xóa trước lần đồng bộ đầu tiên.

## Bảo vệ thiết lập
- Các mục thay đổi ngôn ngữ, giao diện, sao lưu/khôi phục và thao tác cấu hình khác được đưa qua cổng xác thực quản trị.
- Cổng xác thực quản trị hỗ trợ PIN hoặc sinh trắc học thiết bị.
- Thêm thao tác xóa kho bản sao cuộc gọi/SMS độc lập với nhật ký chặn.

## Giao diện
- Giữ hệ thống thẻ bo góc, phân cấp tiêu đề và giao diện tối xanh hiện có; cập nhật nhãn phiên bản và bổ sung nội dung cho nhật ký cuộc gọi/SMS.
- Các chuỗi bổ sung được khai báo song ngữ cho những nhãn chính.

## Kiểm thử
- Chưa thể chạy Gradle build trong môi trường tạo gói vì không có lệnh `gradle` hoặc Android SDK được cấu hình. Cần kiểm tra build và quyền runtime trên Android Studio/thiết bị thật.

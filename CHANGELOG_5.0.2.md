# VutaCallGuard 5.0.2

## Nhật ký cuộc gọi
- Tách đồng bộ 50 cuộc gọi gần nhất và 50 cuộc gọi đến gần nhất.
- Truy vấn có giới hạn số bản ghi ở tầng ứng dụng, xử lý ngoại lệ quyền/provider.
- Giao diện nhật ký dạng danh sách thẻ, có tìm kiếm theo tên, số, ngày giờ và loại cuộc gọi; hiển thị số điện thoại và thời lượng.

## Chặn cuộc gọi
- Chặn số ngoài danh bạ và chặn số ẩn danh yêu cầu xác thực PIN hoặc sinh trắc học mỗi lần thay đổi trạng thái.
- Không lưu thay đổi nếu xác thực bị hủy hoặc thất bại.

## Chặn liên hệ
- Hộp chọn danh bạ có giao diện thẻ, tìm kiếm tên/số điện thoại.
- Chọn nhiều số hoặc chặn toàn bộ danh bạ.

## Bảo mật
- Bổ sung luồng xác thực mới cho thao tác bật/tắt hai chính sách chặn.
- Các màn hình thay đổi thiết lập quản trị tiếp tục yêu cầu xác thực quản trị.
- Giữ nguyên database và dữ liệu người dùng hiện tại.

## Sửa lỗi biên dịch sau phản hồi Gradle 8.9
- Xóa hàm `showIncomingCalls()` cũ bị khai báo trùng; giữ phiên bản có tìm kiếm.
- Sửa callback của `SwitchMaterial` để sử dụng đúng kiểu `SwitchMaterial`, tránh lỗi `CompoundButton!` không tương thích.
- Đổi `singleLine=true` thành `setSingleLine(true)` cho `EditText`.

## Trạng thái kiểm thử
- Chưa chạy Gradle assemble/unit tests do môi trường không có Android SDK và Gradle wrapper JAR.
- Chưa xác nhận hành vi trên thiết bị thật.

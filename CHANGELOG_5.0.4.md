# VutaCallGuard 5.0.4

## Xác thực theo từng thao tác
- Mỗi lần bật/tắt Chặn số ngoài danh bạ và Chặn số ẩn danh đều yêu cầu PIN hoặc sinh trắc học.
- Công tắc Bảo vệ tự động cũng yêu cầu xác thực mới mỗi lần thay đổi.
- Thêm số chặn thủ công, thêm số từ danh bạ, chặn nhiều liên hệ hoặc chặn toàn bộ danh bạ đều xác thực trước khi ghi dữ liệu.
- Bỏ chặn một số và bỏ chặn toàn bộ danh sách đều xác thực trước khi xóa dữ liệu.
- Thay đổi danh sách chặn được bảo vệ ở thời điểm thêm/xóa, không phụ thuộc việc màn hình đã được mở khóa trước đó.

## PIN và phương thức xác thực
- Đổi PIN quản trị yêu cầu PIN hiện tại hoặc sinh trắc học.
- Tắt PIN quản trị, tạo/cấp lại mã khôi phục và thay đổi phương thức xác thực đều yêu cầu xác thực mới.
- Bổ sung lựa chọn "PIN + vân tay/sinh trắc học" hoặc "Chỉ sử dụng PIN"; PIN vẫn là phương thức dự phòng.
- Khi thiết lập PIN lần đầu, thao tác được yêu cầu sẽ tiếp tục sau khi PIN được lưu thành công.
- Giữ giới hạn 3 lần nhập PIN sai; sau lần sai thứ ba, PIN bị khóa 5 phút. Trạng thái khóa tồn tại qua lần đóng/mở lại ứng dụng; sinh trắc học vẫn có thể sử dụng nếu được bật.

## Tương thích dữ liệu
- Giữ nguyên applicationId, namespace và cơ sở dữ liệu hiện tại.
- Version code 504, version name 5.0.4.

## Trạng thái kiểm thử
- Đã kiểm tra đóng gói mã nguồn và rà soát cú pháp Kotlin ở mức parser.
- Chưa chạy Gradle assembleDebug, unit test, tạo APK hoặc thử nghiệm thiết bị thật do môi trường không có Android SDK / Gradle wrapper JAR.

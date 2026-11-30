# VutaCallGuard 5.0.0 – Pro Security Upgrade

## Thay đổi
- Nâng versionCode lên 500 và versionName lên 5.0.0.
- Bổ sung màn hình đọc 50 cuộc gọi hệ thống gần nhất qua `CallLog.Calls`; yêu cầu người dùng cấp `READ_CALL_LOG` lúc sử dụng.
- Bổ sung Device Admin opt-in chỉ với chính sách `force-lock`; người dùng chủ động kích hoạt và bấm xác nhận trước khi khóa màn hình.
- Bổ sung màn hình giải thích trung thực về giới hạn ghi âm cuộc gọi và khóa ứng dụng bên thứ ba.
- Giữ nguyên applicationId `vn.vuta.callguard`, cơ sở dữ liệu và các tính năng trước đó.

## Giới hạn / tuân thủ
- `READ_CALL_LOG` là quyền nhạy cảm, có thể không được Google Play chấp thuận nếu ứng dụng không đáp ứng chính sách Call Log/SMS. Phân phối ngoài Play vẫn phải xin quyền rõ ràng và tuân thủ pháp luật địa phương.
- Device Admin chỉ được bật khi người dùng đồng ý trên màn hình hệ thống. Ứng dụng không khóa thiết bị âm thầm.
- Ghi âm cuộc gọi hai chiều không được triển khai vì không có API công khai phổ quát bảo đảm hoạt động trên Android 10+ và mọi OEM. Không hiển thị trạng thái ghi âm thành công giả.
- Khóa ứng dụng khác chưa triển khai; cần Usage Access/Accessibility hoặc Device Owner/MDM với đánh giá riêng về quyền riêng tư.

## Build
- Yêu cầu JDK 17, Android SDK Platform 35 và Android Gradle Plugin tương thích.
- Chạy `gradle :app:assembleDebug` và `gradle :app:testDebugUnitTest` trong Android Studio/Gradle đã cài đặt.
- Kiểm thử cấp/thu hồi `READ_CALL_LOG`, từ chối quyền, bật/tắt Device Admin, khóa màn hình thủ công, SMS role, Call Screening role, PIN/biometric và nâng cấp dữ liệu từ 4.3.0.
- Chưa có APK hoặc kết quả kiểm thử thiết bị trong môi trường chỉnh sửa hiện tại.

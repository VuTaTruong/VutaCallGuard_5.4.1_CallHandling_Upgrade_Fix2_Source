# Báo cáo rà soát VutaCallGuard 5.3.0 – Pass 4

## Phạm vi rà soát

- `AndroidManifest.xml`: quyền, exported component và intent filter của screening service, SMS/MMS receiver, respond-via-message service và device-admin receiver.
- `SpamCallScreeningService`, `SpamPolicy`, `CallerIntelligence`: thứ tự ưu tiên VIP/số khẩn cấp, chế độ bảo vệ, quy tắc chặn và AI heuristic.
- `CloudBackupWorker`, `UsageLimitWorker`: điều kiện chạy, quyền hệ thống, thông báo và trạng thái sao lưu.
- `IncomingSmsReceiver`, `IncomingMmsReceiver`, `RespondViaMessageService`: phạm vi xử lý SMS/MMS và hành vi không can thiệp ứng dụng SMS mặc định.
- `SpamStore`: schema/migration, lưu trữ, tìm kiếm, phân trang, xóa và sao lưu lịch sử.
- Giao diện: theme sáng/tối/theo hệ thống, hồ sơ và avatar, PIN/sinh trắc học.

## Sửa lỗi trong Pass 4

1. **Ngăn AI heuristic vượt qua công tắc bảo vệ chính.** Trước đây `SpamCallScreeningService` có thể áp dụng `auto_block_high_risk_calls` ngay cả khi `SpamPolicy.ENABLED` đã tắt. Điều kiện AI block hiện bắt buộc `SpamPolicy.isEnabled(this)`; quy tắc whitelist VIP và số khẩn cấp tiếp tục được ưu tiên trong policy.
2. **Đồng nhất tìm kiếm SMS và số lượng kết quả.** Trước đây hàm đếm và hàm truy vấn SMS xử lý ký tự `%` / `_` không nhất quán; dấu gạch chéo ngược cũng chưa được escape đầy đủ. Đã dùng chung hàm escape LIKE và mệnh đề SQL `ESCAPE` cho cả truy vấn danh sách lẫn COUNT.
3. **Sửa tìm kiếm lịch sử.** Áp dụng cùng quy tắc escape LIKE cho tìm kiếm số điện thoại và lý do, để `%` và `_` được hiểu là ký tự người dùng nhập thay vì wildcard.

## Kết quả kiểm tra mã nguồn

- Manifest xác nhận các component được bảo vệ bằng permission hệ thống tương ứng (`BIND_SCREENING_SERVICE`, `BROADCAST_SMS`, `BROADCAST_WAP_PUSH`, `SEND_RESPOND_VIA_MESSAGE`, `BIND_DEVICE_ADMIN`).
- `IncomingMmsReceiver` hiện không xử lý/xóa MMS; `RespondViaMessageService` không tự gửi SMS.
- Receiver SMS lưu bản sao riêng và ghi rõ không thể chặn provider SMS mặc định nếu ứng dụng không giữ vai trò SMS mặc định. Không thay đổi hành vi này.
- Worker giới hạn sử dụng kiểm tra `enabled`, Usage Access và chỉ phát một cảnh báo mỗi ngày.
- Sao lưu cloud mã hóa AES-GCM; mật khẩu được lấy qua `BackupPassphraseVault`, file được ghi qua URI thư mục do người dùng cấp quyền.
- Schema `SpamStore` hiện ở version 6; các nhánh nâng cấp từ version 1–5 tạo bổ sung bảng tương ứng, không xóa dữ liệu cũ.
- Theme đã có `DayNight` và resource `values-night`; màn hình hồ sơ đã hỗ trợ avatar ảnh riêng; PIN dùng PBKDF2-HMAC-SHA256 với salt, so sánh constant-time và khóa tạm sau 5 lần sai. Sinh trắc học dùng AndroidX BiometricPrompt.
- Kiểm tra SQLite thực tế với `%`, `_` và `\\` xác nhận tìm kiếm literal hoạt động đúng; không có trường hợp wildcard làm sai số lượng kết quả.

## Lưu ý / việc cần xác minh trên thiết bị

- `SpamCallScreeningService` và receiver phụ thuộc vai trò/quyền Android và cấu hình OEM; phải kiểm tra trên thiết bị thật với số VIP, số chặn, số khẩn cấp, chế độ REJECT/SILENCE và khi tắt bảo vệ chính.
- Receiver SMS có thể nhận broadcast trong điều kiện Android cho phép; không được coi đây là quyền thay thế ứng dụng SMS mặc định hoặc cam kết chặn tin nhắn ở tầng hệ thống.
- Worker định kỳ chịu giới hạn lịch chạy của WorkManager/Doze; không cam kết thời điểm chạy chính xác.
- Chưa xác nhận khả năng tương thích thực tế với mọi nhà cung cấp SAF/Drive, thiết bị OEM hoặc phiên bản Android.
- Chưa có Gradle Wrapper JAR, Gradle CLI hay Android SDK trong môi trường; vì vậy không thể xác nhận compile/build APK, test instrumentation hoặc kiểm thử thiết bị ở lượt này.

## Kết luận

Pass 4 đã sửa hai nhóm lỗi logic có thể tái hiện bằng kiểm tra cục bộ (AI block không còn vượt công tắc bảo vệ chính; tìm kiếm và đếm SMS/lịch sử xử lý ký tự đặc biệt nhất quán). Các thành phần theme, hồ sơ/avatar và PIN/sinh trắc học đã được rà soát ở mức source nhưng chưa được xác nhận runtime.

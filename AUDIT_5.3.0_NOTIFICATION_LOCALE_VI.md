# Audit – Notification locale

## Đã xử lý
- `IncomingSmsReceiver`: localized context được dùng cho tên channel, tiêu đề cảnh báo, nội dung ngắn và nội dung mở rộng.
- `UsageLimitWorker`: localized context được dùng cho channel và nội dung cảnh báo giới hạn sử dụng.
- `VutaLocale`: đọc ngôn ngữ đã lưu trong `vuta_ui`, chỉ chấp nhận `vi`/`en`, mặc định `vi`.
- Resource placeholder dùng positional format (`%1$s`, `%2$s`, `%1$d`) để tránh phụ thuộc thứ tự từ trong bản dịch.

## Kết quả kiểm tra tĩnh
- XML parse: PASS.
- Resource key parity giữa `values` và `values-en`: PASS (10/10).
- Hard-coded Vietnamese notification title/body trong hai luồng được rà soát: đã chuyển sang resource.

## Chưa xác nhận
- Không chạy được `assembleDebug`: thiếu Gradle CLI, thiếu Android SDK và source zip không kèm Gradle wrapper script `gradlew`.
- Chưa chạy instrumentation/UI test trên thiết bị.
- Chưa audit toàn bộ chuỗi động trong Activity, service, worker và receiver còn lại.

# Audit Pass 7 — Background locale

## Kết quả
- SMS notification title/body/channel: dùng `VutaLocale.wrap` và Android string resources.
- Usage-limit notification title/body/channel: dùng `VutaLocale.wrap` và Android string resources.
- Cloud backup worker: không phát thông báo UI; trạng thái nội bộ/metadata không được dịch để tránh thay đổi định dạng dữ liệu.
- Call screening: logic quyết định block/silence/reject giữ nguyên; lịch sử Caller Intelligence được dịch tại tầng hiển thị.
- MMS receiver và respond-via-message service không có UI copy cần bản địa hóa.

## Giới hạn kiểm thử
Chưa build APK hoặc chạy kiểm thử trên thiết bị do môi trường source hiện tại không có Gradle Wrapper JAR/Gradle CLI/Android SDK.

# VutaCallGuard 5.3.0 – Service & History Pass 4

## Thay đổi

- Ngăn `auto_block_high_risk_calls` tự chặn cuộc gọi khi công tắc bảo vệ chính đã tắt.
- Chuẩn hóa escape ký tự `%`, `_`, `\\` cho tìm kiếm SMS, số lượng SMS phù hợp và tìm kiếm lịch sử.
- Rà soát manifest, service, worker, receiver, schema SQLite, sao lưu, theme, avatar và bảo vệ PIN/sinh trắc học.
- Giữ nguyên nguyên tắc không tự xóa/chỉnh sửa SMS của ứng dụng mặc định; MMS chưa được xử lý; không tự gửi SMS qua respond-via-message service.

## Xác minh

- Kiểm thử SQLite cục bộ với wildcard và ký tự escape: đạt.
- Rà soát logic/manifest bằng source: hoàn tất trong phạm vi báo cáo Pass 4.
- Chưa build APK hoặc chạy kiểm thử Android vì môi trường thiếu Gradle Wrapper JAR, Gradle CLI và Android SDK.
